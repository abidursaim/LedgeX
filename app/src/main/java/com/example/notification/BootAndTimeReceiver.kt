package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.update.GitHubUpdateManager
import com.example.widget.LedgexWidgetsUpdater
import com.example.widget.WidgetPrivacyManager

class BootAndTimeReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    when (action) {
      Intent.ACTION_BOOT_COMPLETED -> {
        // Mask widgets safely across device reboots so values never stay exposed on unlock.
        WidgetPrivacyManager.clearAllRevealedWidgets(context)
        LedgexWidgetsUpdater.refreshAllWidgets(context)
        MarketBriefNotificationManager.rescheduleIfEnabled(context)
        GitHubUpdateManager.ensureScheduledIfEnabled(context)
      }
      Intent.ACTION_TIMEZONE_CHANGED,
      Intent.ACTION_TIME_CHANGED -> {
        MarketBriefNotificationManager.rescheduleIfEnabled(context)
        LedgexWidgetsUpdater.refreshAllWidgets(context, notifyListData = false)
      }
    }
  }
}
