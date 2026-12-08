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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.PortfolioRepository
import com.example.model.PortfolioAnalytics
import java.text.DecimalFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object MarketBriefNotificationManager {

  const val CHANNEL_ID = "market_brief_channel"
  const val NOTIFICATION_ID = 2026
  const val WORK_NAME = "daily_market_brief_worker"

  const val PREF_MARKET_BRIEF_ENABLED = "market_brief_enabled"
  const val PREF_MARKET_BRIEF_HOUR = "market_brief_hour"
  const val PREF_MARKET_BRIEF_MINUTE = "market_brief_minute"
  const val PREF_LAST_BRIEF_TIME = "market_brief_last_run_millis"

  private val moneyFormat = DecimalFormat("#,##0.00")
  private val pctFormat = DecimalFormat("0.00")

  fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val name = "Market Brief & Portfolio P/L"
      val descriptionText = "Daily portfolio profit/loss update, market checks, and holdings summary"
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
  ): Long {
    val target =
      (nowCalendar.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, targetHour.coerceIn(0, 23))
        set(Calendar.MINUTE, targetMinute.coerceIn(0, 59))
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }

    if (target.timeInMillis <= nowCalendar.timeInMillis) {
      target.add(Calendar.DAY_OF_YEAR, 1)
    }

    return (target.timeInMillis - nowCalendar.timeInMillis).coerceAtLeast(0L)
  }

  fun formatProfitLossBrief(
    analytics: PortfolioAnalytics,
    currencySymbol: String,
    appName: String = "Ledgex",
  ): Pair<String, String> {
    val sym = currencySymbol.ifBlank { "৳" }
    val totalEquityStr = "$sym${moneyFormat.format(analytics.totalEquity)}"
    val netPnL = analytics.totalNetPnL
    val netPct = analytics.netReturnPct
    val holdingsCount = analytics.holdings.size

    val title: String
    val body: StringBuilder = StringBuilder()

    if (holdingsCount == 0) {
      title = "$appName Brief: Equity $totalEquityStr"
      body.append("No active stock positions held. Available cash: $sym${moneyFormat.format(analytics.cashBalance)}. Market check complete.")
      return title to body.toString()
    }

    if (netPnL >= 0.0) {
      title = "📈 $appName: +$sym${moneyFormat.format(netPnL)} (+${pctFormat.format(netPct)}%)"
      body.append("Total Equity: $totalEquityStr • $holdingsCount active holdings.")
      val best = analytics.bestHolding
      if (best != null) {
        val bestPnLStr = "+$sym${moneyFormat.format(best.totalCombinedPnL)}"
        body.append(" Top holding: ${best.symbol} ($bestPnLStr, +${pctFormat.format(best.unrealizedPnLPct)}%).")
      }
    } else {
      title = "📉 $appName: -$sym${moneyFormat.format(abs(netPnL))} (${pctFormat.format(netPct)}%)"
      body.append("Total Equity: $totalEquityStr • $holdingsCount active holdings.")
      val worst = analytics.worstHolding
      if (worst != null) {
        val worstPnLStr = "-$sym${moneyFormat.format(abs(worst.totalCombinedPnL))}"
        body.append(" Lagging: ${worst.symbol} ($worstPnLStr, ${pctFormat.format(worst.unrealizedPnLPct)}%).")
      }
    }

    return title to body.toString()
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
      .setContentText(body)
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
      val (initialAnalytics, settings) = repository.computeCurrentAnalytics()

      // If holdings exist, refresh market quotes for held securities
      if (initialAnalytics.holdings.isNotEmpty()) {
        repository.refreshActiveHoldingsQuotes(initialAnalytics.holdings)
      }

      // Re-read fresh analytics post refresh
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

      val (title, body) = formatProfitLossBrief(freshAnalytics, freshSettings.currencySymbol, customAppName)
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
  ) {
    val prefs = context.getSharedPreferences("stockfolio_prefs", Context.MODE_PRIVATE)
    prefs.edit()
      .putBoolean(PREF_MARKET_BRIEF_ENABLED, enabled)
      .putInt(PREF_MARKET_BRIEF_HOUR, hour)
      .putInt(PREF_MARKET_BRIEF_MINUTE, minute)
      .apply()

    val workManager = WorkManager.getInstance(context.applicationContext)
    if (!enabled) {
      workManager.cancelUniqueWork(WORK_NAME)
      return
    }

    val initialDelayMillis = calculateDelayUntilNextTime(hour, minute)

    val request =
      PeriodicWorkRequestBuilder<MarketBriefWorker>(24, TimeUnit.HOURS)
        .setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
        .addTag("market_brief")
        .build()

    workManager.enqueueUniquePeriodicWork(
      WORK_NAME,
      ExistingPeriodicWorkPolicy.UPDATE,
      request,
    )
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
