package com.example.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.PortfolioRepository
import com.example.model.HoldingPosition
import com.example.model.PortfolioAnalytics
import com.example.widget.LedgexWidgetsUpdater
import java.text.DecimalFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object MarketBriefNotificationManager {

  const val CHANNEL_ID = "market_brief_channel"
  const val NOTIFICATION_ID = 2026
  const val WORK_NAME = "daily_market_brief_worker"

  const val PREF_MARKET_BRIEF_ENABLED = "market_brief_enabled"
  const val PREF_MARKET_BRIEF_HOUR = "market_brief_hour"
  const val PREF_MARKET_BRIEF_MINUTE = "market_brief_minute"
  const val PREF_SYNC_INTERVAL_HOURS = "market_sync_interval_hours"
  const val PREF_LAST_BRIEF_TIME = "market_brief_last_run_millis"

  val SUPPORTED_INTERVAL_HOURS = listOf(6, 8, 12, 24)
  const val DEFAULT_INTERVAL_HOURS = 24

  private val moneyFormat = DecimalFormat("#,##0.00")
  private val pctFormat = DecimalFormat("0.00")

  fun normalizeIntervalHours(hours: Int): Int {
    return if (hours in SUPPORTED_INTERVAL_HOURS) hours else DEFAULT_INTERVAL_HOURS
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
    appName: String = "Ledgex",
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
      }

    return title to body
  }

  fun buildBriefNotification(
    context: Context,
    analytics: PortfolioAnalytics,
    currencySymbol: String,
    appName: String = "Ledgex",
  ): Notification {
    createNotificationChannel(context)

    val (title, body) = formatProfitLossBrief(analytics, currencySymbol, appName)

    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra("widget_destination", "overview")
      }

    val pendingIntent =
      PendingIntent.getActivity(
        context,
        0,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    return NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_explosive_bull)
      .setContentTitle(title)
      .setContentText("Equity ${currencySymbol.ifBlank { "৳" }}${moneyFormat.format(analytics.totalEquity)} • Tap for full 5-metric brief")
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .setCategory(NotificationCompat.CATEGORY_STATUS)
      .build()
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
      val prefs = context.getSharedPreferences("stockfolio_prefs", Context.MODE_PRIVATE)
      val customAppName = prefs.getString("custom_app_name", "Ledgex")?.ifBlank { "Ledgex" } ?: "Ledgex"

      val notification =
        buildBriefNotification(
          context = context,
          analytics = freshAnalytics,
          currencySymbol = freshSettings.currencySymbol,
          appName = customAppName,
        )

      val notificationManager = NotificationManagerCompat.from(context)
      if (notificationManager.areNotificationsEnabled()) {
        notificationManager.notify(NOTIFICATION_ID, notification)
      }

      val now = System.currentTimeMillis()
      prefs.edit().putLong(PREF_LAST_BRIEF_TIME, now).apply()
      runCatching { LedgexWidgetsUpdater.refreshAllWidgets(context) }

      val (title, body) =
        formatProfitLossBrief(freshAnalytics, freshSettings.currencySymbol, customAppName)
      kotlin.Result.success("$title\n$body")
    } catch (e: Exception) {
      kotlin.Result.failure(e)
    }
  }

  fun scheduleDailyMarketBrief(
    context: Context,
    hour: Int,
    minute: Int,
    enabled: Boolean,
    intervalHours: Int = readSavedIntervalHours(context),
  ) {
    val normalizedInterval = normalizeIntervalHours(intervalHours)
    val prefs = context.getSharedPreferences("stockfolio_prefs", Context.MODE_PRIVATE)
    prefs
      .edit()
      .putBoolean(PREF_MARKET_BRIEF_ENABLED, enabled)
      .putInt(PREF_MARKET_BRIEF_HOUR, hour.coerceIn(0, 23))
      .putInt(PREF_MARKET_BRIEF_MINUTE, minute.coerceIn(0, 59))
      .putInt(PREF_SYNC_INTERVAL_HOURS, normalizedInterval)
      .apply()

    val workManager = WorkManager.getInstance(context.applicationContext)
    if (!enabled) {
      workManager.cancelUniqueWork(WORK_NAME)
      return
    }

    val initialDelayMillis =
      calculateDelayUntilNextTime(
        targetHour = hour,
        targetMinute = minute,
        intervalHours = normalizedInterval,
      )

    val constraints =
      Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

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

  fun rescheduleIfEnabled(context: Context) {
    val prefs = context.getSharedPreferences("stockfolio_prefs", Context.MODE_PRIVATE)
    val enabled = prefs.getBoolean(PREF_MARKET_BRIEF_ENABLED, false)
    if (!enabled) return
    val hour = prefs.getInt(PREF_MARKET_BRIEF_HOUR, 14)
    val minute = prefs.getInt(PREF_MARKET_BRIEF_MINUTE, 30)
    val interval = readSavedIntervalHours(context)
    scheduleDailyMarketBrief(context, hour, minute, true, interval)
  }

  fun readSavedIntervalHours(context: Context): Int {
    val prefs = context.getSharedPreferences("stockfolio_prefs", Context.MODE_PRIVATE)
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
