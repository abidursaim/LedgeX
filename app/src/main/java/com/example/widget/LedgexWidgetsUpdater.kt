package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object LedgexWidgetsUpdater {
  private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val providerClasses: List<Class<out AppWidgetProvider>> =
    listOf(
      TotalHoldingsWidgetProvider::class.java,
      UnrealizedPnLWidgetProvider::class.java,
      TotalEquityWidgetProvider::class.java,
      HoldingsListWidgetProvider::class.java,
      PortfolioChartWidgetProvider::class.java,
    )

  fun refreshAllWidgets(context: Context, notifyListData: Boolean = true) {
    val appCtx = context.applicationContext
    val manager = AppWidgetManager.getInstance(appCtx) ?: return

    providerClasses.forEach { clazz ->
      val component = ComponentName(appCtx, clazz)
      val ids = manager.getAppWidgetIds(component)
      if (ids != null && ids.isNotEmpty()) {
        if (clazz == HoldingsListWidgetProvider::class.java && notifyListData) {
          notifyWidgetListDataChanged(manager, ids)
        }
        val updateIntent =
          Intent(appCtx, clazz).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
          }
        appCtx.sendBroadcast(updateIntent)
        updateScope.launch {
          runCatching {
            val provider = clazz.getDeclaredConstructor().newInstance()
            provider.onUpdate(appCtx, manager, ids)
          }
        }
      }
    }
  }

  @Suppress("DEPRECATION")
  private fun notifyWidgetListDataChanged(manager: AppWidgetManager, widgetIds: IntArray) {
    manager.notifyAppWidgetViewDataChanged(widgetIds, R.id.widget_holdings_listview)
  }
}
