package com.example.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.ai.AiAdvisorService
import com.example.ai.AiAnalysisReport
import com.example.ai.AiConfigStore
import com.example.ai.AiMultiProviderBatch
import com.example.data.PortfolioRepository
import com.example.model.HoldingPosition
import com.example.model.PortfolioAnalytics
import com.example.widget.BaseLedgexWidgetProvider
import com.example.widget.LedgexWidgetsUpdater
import java.text.DecimalFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs

data class BriefScheduleTime(
  val hour: Int,
  val minute: Int,
) {
  val normalizedHour: Int
    get() = hour.coerceIn(0, 23)

  val normalizedMinute: Int
    get() = minute.coerceIn(0, 59)

  fun format24h(): String =
    String.format(Locale.US, "%02d:%02d", normalizedHour, normalizedMinute)

  fun format12h(): String {
    val amPm = if (normalizedHour >= 12) "PM" else "AM"
    val h12 = if (normalizedHour % 12 == 0) 12 else normalizedHour % 12
    return String.format(Locale.US, "%d:%02d %s", h12, normalizedMinute, amPm)
  }
}

object MarketBriefNotificationManager {

  const val CHANNEL_ID = "market_brief_channel"
  const val NOTIFICATION_ID = 2026
  const val WORK_NAME = "daily_market_brief_worker"
  const val NAV_DEST_ADVISOR = "advisor"
  private const val SLOT_WORK_PREFIX = "daily_market_brief_slot_"

  const val PREF_MARKET_BRIEF_ENABLED = "market_brief_enabled"
  const val PREF_MARKET_BRIEF_HOUR = "market_brief_hour"
  const val PREF_MARKET_BRIEF_MINUTE = "market_brief_minute"
  const val PREF_MARKET_BRIEF_TIMES = "market_brief_times"
  const val PREF_MARKET_BRIEF_USE_CUSTOM_TIMES = "market_brief_use_custom_times"
  const val PREF_SYNC_INTERVAL_HOURS = "market_sync_interval_hours"
  const val PREF_LAST_BRIEF_TIME = "market_brief_last_run_millis"

  const val MAX_BRIEF_SLOTS = 4
  val SUPPORTED_INTERVAL_HOURS = listOf(6, 8, 12, 24)
  const val DEFAULT_INTERVAL_HOURS = 24
  val DEFAULT_MANUAL_BRIEF_TIMES =
    listOf(BriefScheduleTime(10, 0), BriefScheduleTime(14, 0))

  private val moneyFormat = DecimalFormat("#,##0.00")
  private val pctFormat = DecimalFormat("0.00")

  fun normalizeIntervalHours(hours: Int): Int {
    return if (hours in SUPPORTED_INTERVAL_HOURS) hours else DEFAULT_INTERVAL_HOURS
  }

  fun parseBriefTimes(raw: String?): List<BriefScheduleTime> {
    if (raw.isNullOrBlank()) return emptyList()
    return raw.split(",")
      .mapNotNull { token ->
        val parts = token.trim().split(":")
        if (parts.size != 2) return@mapNotNull null
        val h = parts[0].toIntOrNull() ?: return@mapNotNull null
        val m = parts[1].toIntOrNull() ?: return@mapNotNull null
        if (h !in 0..23 || m !in 0..59) return@mapNotNull null
        BriefScheduleTime(h, m)
      }
      .distinctBy { it.normalizedHour to it.normalizedMinute }
      .sortedWith(compareBy({ it.normalizedHour }, { it.normalizedMinute }))
      .take(MAX_BRIEF_SLOTS)
  }

  fun serializeBriefTimes(times: List<BriefScheduleTime>): String {
    return normalizeBriefTimes(times).joinToString(",") { it.format24h() }
  }

  fun normalizeBriefTimes(times: List<BriefScheduleTime>): List<BriefScheduleTime> {
    return times
      .map { BriefScheduleTime(it.normalizedHour, it.normalizedMinute) }
      .distinctBy { it.normalizedHour to it.normalizedMinute }
      .sortedWith(compareBy({ it.normalizedHour }, { it.normalizedMinute }))
      .take(MAX_BRIEF_SLOTS)
  }

  fun ordinalSlotLabel(index: Int): String =
    when (index) {
      0 -> "1st"
      1 -> "2nd"
      2 -> "3rd"
      else -> "${index + 1}th"
    }

  fun localTimezoneSummary(timeZone: TimeZone = TimeZone.getDefault()): String {
    val offsetMillis = timeZone.getOffset(System.currentTimeMillis())
    val sign = if (offsetMillis >= 0) "+" else "-"
    val totalMinutes = abs(offsetMillis) / 60_000
    val offsetHours = totalMinutes / 60
    val offsetMins = totalMinutes % 60
    val offsetText = String.format(Locale.US, "UTC%s%02d:%02d", sign, offsetHours, offsetMins)
    return "${timeZone.id} ($offsetText)"
  }

  fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val name = "Market Sync & Portfolio Brief"
      val descriptionText =
        "Regional market sync alerts with Total Equity, Buying Power, Unrealized P/L, and top movers"
      val importance = NotificationManager.IMPORTANCE_DEFAULT
      val channel =
        NotificationChannel(CHANNEL_ID, name, importance).apply {
          description = descriptionText
          enableVibration(true)
        }
      val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      notificationManager?.createNotificationChannel(channel)
    }
  }

  fun calculateDelayUntilNextTime(
    targetHour: Int,
    targetMinute: Int,
    nowCalendar: Calendar = Calendar.getInstance(),
    intervalHours: Int = DEFAULT_INTERVAL_HOURS,
  ): Long {
    val stepHours = normalizeIntervalHours(intervalHours)
    val target =
      (nowCalendar.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, targetHour.coerceIn(0, 23))
        set(Calendar.MINUTE, targetMinute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }

    if (stepHours >= 24) {
      if (target.timeInMillis <= nowCalendar.timeInMillis) {
        target.add(Calendar.DAY_OF_YEAR, 1)
      }
      return (target.timeInMillis - nowCalendar.timeInMillis).coerceAtLeast(0L)
    }

    val stepMillis = TimeUnit.HOURS.toMillis(stepHours.toLong())
    var candidateMillis = target.timeInMillis
    val nowMillis = nowCalendar.timeInMillis
    while (candidateMillis <= nowMillis) {
      candidateMillis += stepMillis
    }
    while (candidateMillis - stepMillis > nowMillis) {
      candidateMillis -= stepMillis
    }
    return (candidateMillis - nowMillis).coerceAtLeast(0L)
  }

  private fun formatSignedMoney(amount: Double, sym: String): String {
    return if (amount >= 0.0) "+$sym${moneyFormat.format(amount)}"
    else "-$sym${moneyFormat.format(abs(amount))}"
  }

  private fun formatSignedPct(pct: Double): String {
    return if (pct >= 0.0) "+${pctFormat.format(pct)}%"
    else "-${pctFormat.format(abs(pct))}%"
  }

  private fun formatHoldingMetric(holding: HoldingPosition, sym: String): String {
    if (holding.effectivePrice <= 0.0 && holding.totalCostBasis <= 0.0) {
      return "${holding.symbol} (quote unavailable)"
    }
    val pnlStr = formatSignedMoney(holding.unrealizedPnL, sym)
    val pctStr = formatSignedPct(holding.unrealizedPnLPct)
    return "${holding.symbol} ($pnlStr, $pctStr)"
  }

  fun formatProfitLossBrief(
    analytics: PortfolioAnalytics,
    currencySymbol: String,
    appName: String = "LedgeX",
    aiReport: AiAnalysisReport? = null,
    aiBatch: AiMultiProviderBatch? = null,
  ): Pair<String, String> {
    val sym = currencySymbol.ifBlank { "৳" }
    val totalEquityStr = "$sym${moneyFormat.format(analytics.totalEquity)}"
    val effectiveBuyingPower =
      if (analytics.buyingPower > 0.0) analytics.buyingPower else analytics.cashBalance.coerceAtLeast(0.0)
    val buyingPowerStr = "$sym${moneyFormat.format(effectiveBuyingPower)}"

    val holdingsCount = analytics.holdings.size
    val effectiveUnrealizedPnL =
      if (analytics.unrealizedPnL != 0.0 || holdingsCount == 0) analytics.unrealizedPnL
      else analytics.holdings.sumOf { it.unrealizedPnL }
    val costBasis =
      if (analytics.investedCostBasis > 0.0) analytics.investedCostBasis
      else analytics.holdings.sumOf { it.totalCostBasis }
    val unrealizedPct =
      if (costBasis > 0.000001) (effectiveUnrealizedPnL / costBasis) * 100.0
      else analytics.netReturnPct
    val unrealizedStr =
      "${formatSignedMoney(effectiveUnrealizedPnL, sym)} (${formatSignedPct(unrealizedPct)})"

    if (holdingsCount == 0) {
      val title = "$appName Brief: Equity $totalEquityStr"
      val body =
        buildString {
          appendLine("Total Equity: $totalEquityStr • No active stock positions held.")
          appendLine("Buying Power: $buyingPowerStr (Available cash: $sym${moneyFormat.format(analytics.cashBalance)})")
          appendLine("Unrealized P/L: ${sym}0.00 (0.00%)")
          appendLine("Best Holding: Unavailable (0 holdings)")
          append("Worst Holding: Unavailable (0 holdings)")
          if (aiReport != null) {
            appendLine()
            appendLine()
            append(AiAdvisorService.formatBriefSection(aiReport, aiBatch))
          }
        }
      return title to body
    }

    val netPnL = analytics.totalNetPnL
    val netPct = analytics.netReturnPct
    val title =
      if (netPnL >= 0.0) {
        "📈 $appName: +$sym${moneyFormat.format(netPnL)} (+${pctFormat.format(netPct)}%)"
      } else {
        "📉 $appName: -$sym${moneyFormat.format(abs(netPnL))} (${pctFormat.format(netPct)}%)"
      }

    val rankedActive = analytics.holdings.sortedByDescending { it.unrealizedPnL }
    val bestCandidate: HoldingPosition? =
      if (rankedActive.size == 1 && rankedActive.first().unrealizedPnL < 0.0 && analytics.bestHolding == null) {
        null
      } else {
        rankedActive.firstOrNull() ?: analytics.bestHolding
      }
    val worstCandidate: HoldingPosition? =
      when {
        rankedActive.size >= 2 -> rankedActive.last()
        rankedActive.size == 1 ->
          if (rankedActive.first().unrealizedPnL < 0.0) rankedActive.first()
          else analytics.worstHolding
        else -> analytics.worstHolding
      }

    val bestLine =
      when {
        bestCandidate != null -> formatHoldingMetric(bestCandidate, sym)
        rankedActive.size == 1 -> "N/A (1 holding in loss)"
        else -> "Unavailable"
      }

    val worstLine =
      when {
        worstCandidate != null -> formatHoldingMetric(worstCandidate, sym)
        rankedActive.size == 1 -> "N/A (1 holding)"
        else -> "Unavailable"
      }

    val hasMissingQuotes = analytics.holdings.any { it.effectivePrice <= 0.0 }

    val body =
      buildString {
        appendLine("Total Equity: $totalEquityStr • $holdingsCount active holdings.")
        appendLine("Buying Power: $buyingPowerStr")
        appendLine("Unrealized P/L: $unrealizedStr")
        appendLine("Best: $bestLine")
        append("Worst: $worstLine")
        if (hasMissingQuotes) {
          appendLine()
          append("Note: Some holdings are missing live market quotes.")
        }
        if (aiReport != null) {
          appendLine()
          appendLine()
          append(AiAdvisorService.formatBriefSection(aiReport, aiBatch))
        }
      }

    return title to body
  }

  fun buildBriefNotification(
    context: Context,
    analytics: PortfolioAnalytics,
    currencySymbol: String,
    appName: String = "LedgeX",
    aiReport: AiAnalysisReport? = null,
    aiBatch: AiMultiProviderBatch? = null,
  ): Notification {
    createNotificationChannel(context)

    val (title, body) = formatProfitLossBrief(analytics, currencySymbol, appName, aiReport, aiBatch)

    val targetRoute = if (aiReport != null) NAV_DEST_ADVISOR else "overview"
    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(BaseLedgexWidgetProvider.EXTRA_NAV_DESTINATION, targetRoute)
      }

    val pendingIntent =
      PendingIntent.getActivity(
        context,
        0,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val advisorIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(BaseLedgexWidgetProvider.EXTRA_NAV_DESTINATION, NAV_DEST_ADVISOR)
      }
    val advisorPendingIntent =
      PendingIntent.getActivity(
        context,
        1,
        advisorIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val okProviders = aiBatch?.successfulResults?.size ?: if (aiReport != null) 1 else 0
    val buyCount = aiReport?.buySuggestions?.size ?: 0
    val alertCount = aiReport?.holdingAdvice?.count { it.isSellSignal } ?: 0
    val aiMetricSummary =
      buildList {
        if (okProviders >= 2) add("$okProviders AIs")
        if (buyCount > 0) add(if (buyCount == 1) "1 buy" else "$buyCount buys")
        if (alertCount > 0) add(if (alertCount == 1) "1 alert" else "$alertCount alerts")
      }.joinToString(" • ")
    val summaryText =
      when {
        aiReport != null && aiMetricSummary.isNotEmpty() ->
          "Equity ${currencySymbol.ifBlank { "৳" }}${moneyFormat.format(analytics.totalEquity)} • $aiMetricSummary"
        okProviders >= 2 ->
          "Equity ${currencySymbol.ifBlank { "৳" }}${moneyFormat.format(analytics.totalEquity)} • $okProviders AIs synced"
        aiReport != null ->
          "Equity ${currencySymbol.ifBlank { "৳" }}${moneyFormat.format(analytics.totalEquity)} • AI Brief synced"
        else ->
          "Equity ${currencySymbol.ifBlank { "৳" }}${moneyFormat.format(analytics.totalEquity)} • Tap for full 5-metric brief"
      }

    val builder =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_explosive_bull)
        .setContentTitle(title)
        .setContentText(summaryText)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)
        .setCategory(NotificationCompat.CATEGORY_STATUS)
    if (aiReport != null) {
      builder.addAction(
        R.drawable.ic_explosive_bull,
        "Open AI Advisor",
        advisorPendingIntent,
      )
    }
    return builder.build()
  }

  suspend fun checkMarketAndSendBrief(
    context: Context,
    repository: PortfolioRepository,
  ): kotlin.Result<String> {
    return try {
      val (initialAnalytics, _) = repository.computeCurrentAnalytics()

      if (initialAnalytics.holdings.isNotEmpty()) {
        repository.refreshActiveHoldingsQuotes(initialAnalytics.holdings)
      }

      val (freshAnalytics, freshSettings) = repository.computeCurrentAnalytics()
      val prefs = context.getSharedPreferences("ledgex_prefs", Context.MODE_PRIVATE)
      val customAppName = prefs.getString("custom_app_name", "LedgeX")?.ifBlank { "LedgeX" } ?: "LedgeX"

      val aiPrefs = AiConfigStore.loadPreferences(context)
      val selectedReadyProviders = AiConfigStore.resolveSelectedReadyProviders(context)
      val activeProviderId = selectedReadyProviders.firstOrNull { it.isActive }?.id
      val syncedBatch: AiMultiProviderBatch? =
        if (aiPrefs.enabled && aiPrefs.syncWithDailyBrief) {
          if (selectedReadyProviders.isNotEmpty()) {
            AiAdvisorService.runMultiProviderAnalysis(
              context = context,
              repository = repository,
              providers = selectedReadyProviders,
            ).getOrNull() ?: AiConfigStore.loadLatestBatch(context)
          } else {
            AiConfigStore.loadLatestBatch(context)
          }
        } else {
          null
        }
      val syncedAiReport: AiAnalysisReport? =
        if (aiPrefs.enabled && aiPrefs.syncWithDailyBrief) {
          syncedBatch?.results
            ?.firstOrNull { it.report != null && activeProviderId != null && it.providerId == activeProviderId }
            ?.report
            ?: syncedBatch?.successfulResults?.firstOrNull()?.report
            ?: AiConfigStore.loadLatestReport(context)
        } else {
          null
        }

      val notification =
        buildBriefNotification(
          context = context,
          analytics = freshAnalytics,
          currencySymbol = freshSettings.currencySymbol,
          appName = customAppName,
          aiReport = syncedAiReport,
          aiBatch = syncedBatch,
        )

      val notificationManager = NotificationManagerCompat.from(context)
      val hasPostNotificationPerm =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
          ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
      if (hasPostNotificationPerm && notificationManager.areNotificationsEnabled()) {
        notificationManager.notify(NOTIFICATION_ID, notification)
      }

      val now = System.currentTimeMillis()
      prefs.edit().putLong(PREF_LAST_BRIEF_TIME, now).apply()
      runCatching { LedgexWidgetsUpdater.refreshAllWidgets(context) }

      val (title, body) =
        formatProfitLossBrief(
          analytics = freshAnalytics,
          currencySymbol = freshSettings.currencySymbol,
          appName = customAppName,
          aiReport = syncedAiReport,
          aiBatch = syncedBatch,
        )
      kotlin.Result.success("$title\n$body")
    } catch (e: Exception) {
      kotlin.Result.failure(e)
    }
  }

  fun scheduleMarketBriefSchedule(
    context: Context,
    enabled: Boolean,
    times: List<BriefScheduleTime>,
    useCustomTimes: Boolean = true,
    intervalHours: Int = readSavedIntervalHours(context),
  ) {
    val normalizedInterval = normalizeIntervalHours(intervalHours)
    val cleanedTimes = normalizeBriefTimes(times).ifEmpty { DEFAULT_MANUAL_BRIEF_TIMES }
    val primary = cleanedTimes.first()
    val prefs = context.getSharedPreferences("ledgex_prefs", Context.MODE_PRIVATE)
    prefs
      .edit()
      .putBoolean(PREF_MARKET_BRIEF_ENABLED, enabled)
      .putString(PREF_MARKET_BRIEF_TIMES, serializeBriefTimes(cleanedTimes))
      .putBoolean(PREF_MARKET_BRIEF_USE_CUSTOM_TIMES, useCustomTimes)
      .putInt(PREF_MARKET_BRIEF_HOUR, primary.normalizedHour)
      .putInt(PREF_MARKET_BRIEF_MINUTE, primary.normalizedMinute)
      .putInt(PREF_SYNC_INTERVAL_HOURS, normalizedInterval)
      .apply()

    val workManager = WorkManager.getInstance(context.applicationContext)
    if (!enabled) {
      workManager.cancelUniqueWork(WORK_NAME)
      for (slotIndex in 0 until MAX_BRIEF_SLOTS) {
        workManager.cancelUniqueWork("$SLOT_WORK_PREFIX$slotIndex")
      }
      return
    }

    val constraints =
      Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    if (useCustomTimes) {
      workManager.cancelUniqueWork(WORK_NAME)
      cleanedTimes.forEachIndexed { index, slot ->
        val initialDelayMillis =
          calculateDelayUntilNextTime(
            targetHour = slot.normalizedHour,
            targetMinute = slot.normalizedMinute,
            intervalHours = 24,
          )
        val request =
          PeriodicWorkRequestBuilder<MarketBriefWorker>(24L, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .addTag("market_brief")
            .build()
        workManager.enqueueUniquePeriodicWork(
          "$SLOT_WORK_PREFIX$index",
          ExistingPeriodicWorkPolicy.UPDATE,
          request,
        )
      }
      for (unusedIndex in cleanedTimes.size until MAX_BRIEF_SLOTS) {
        workManager.cancelUniqueWork("$SLOT_WORK_PREFIX$unusedIndex")
      }
    } else {
      for (slotIndex in 0 until MAX_BRIEF_SLOTS) {
        workManager.cancelUniqueWork("$SLOT_WORK_PREFIX$slotIndex")
      }
      val initialDelayMillis =
        calculateDelayUntilNextTime(
          targetHour = primary.normalizedHour,
          targetMinute = primary.normalizedMinute,
          intervalHours = normalizedInterval,
        )
      val request =
        PeriodicWorkRequestBuilder<MarketBriefWorker>(normalizedInterval.toLong(), TimeUnit.HOURS)
          .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
          .setConstraints(constraints)
          .addTag("market_brief")
          .build()

      workManager.enqueueUniquePeriodicWork(
        WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        request,
      )
    }
  }

  fun scheduleDailyMarketBrief(
    context: Context,
    hour: Int,
    minute: Int,
    enabled: Boolean,
    intervalHours: Int = readSavedIntervalHours(context),
  ) {
    scheduleMarketBriefSchedule(
      context = context,
      enabled = enabled,
      times = listOf(BriefScheduleTime(hour, minute)),
      useCustomTimes = false,
      intervalHours = intervalHours,
    )
  }

  fun rescheduleIfEnabled(context: Context) {
    val prefs = context.getSharedPreferences("ledgex_prefs", Context.MODE_PRIVATE)
    val enabled = prefs.getBoolean(PREF_MARKET_BRIEF_ENABLED, false)
    if (!enabled) return
    val times = readSavedBriefTimes(context)
    val useCustomTimes = readUseCustomTimes(context)
    val interval = readSavedIntervalHours(context)
    scheduleMarketBriefSchedule(
      context = context,
      enabled = true,
      times = times,
      useCustomTimes = useCustomTimes,
      intervalHours = interval,
    )
  }

  fun readSavedBriefTimes(context: Context): List<BriefScheduleTime> {
    val prefs = context.getSharedPreferences("ledgex_prefs", Context.MODE_PRIVATE)
    val parsed = parseBriefTimes(prefs.getString(PREF_MARKET_BRIEF_TIMES, null))
    if (parsed.isNotEmpty()) return parsed
    if (prefs.contains(PREF_MARKET_BRIEF_HOUR)) {
      val hour = prefs.getInt(PREF_MARKET_BRIEF_HOUR, 14).coerceIn(0, 23)
      val minute = prefs.getInt(PREF_MARKET_BRIEF_MINUTE, 30).coerceIn(0, 59)
      return listOf(BriefScheduleTime(hour, minute))
    }
    return DEFAULT_MANUAL_BRIEF_TIMES
  }

  fun readUseCustomTimes(context: Context): Boolean {
    val prefs = context.getSharedPreferences("ledgex_prefs", Context.MODE_PRIVATE)
    return prefs.getBoolean(PREF_MARKET_BRIEF_USE_CUSTOM_TIMES, true)
  }

  fun readSavedIntervalHours(context: Context): Int {
    val prefs = context.getSharedPreferences("ledgex_prefs", Context.MODE_PRIVATE)
    return normalizeIntervalHours(prefs.getInt(PREF_SYNC_INTERVAL_HOURS, DEFAULT_INTERVAL_HOURS))
  }
}

class MarketBriefWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    return try {
      val repo = PortfolioRepository(applicationContext)
      val res = MarketBriefNotificationManager.checkMarketAndSendBrief(applicationContext, repo)
      if (res.isSuccess) Result.success() else Result.retry()
    } catch (e: Exception) {
      Result.failure()
    }
  }
}
