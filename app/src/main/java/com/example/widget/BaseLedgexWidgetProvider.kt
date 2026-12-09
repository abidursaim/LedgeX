package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

abstract class BaseLedgexWidgetProvider : AppWidgetProvider() {

  companion object {
    const val ACTION_TOGGLE_PRIVACY = "com.example.widget.ACTION_TOGGLE_PRIVACY"
    const val EXTRA_NAV_DESTINATION = "widget_destination"
  }

  @get:LayoutRes
  protected abstract val layoutResId: Int
  protected abstract val destinationRoute: String

  protected open fun usesCollectionView(): Boolean = false

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    if (intent.action == ACTION_TOGGLE_PRIVACY) {
      val appWidgetId =
        intent.getIntExtra(
          AppWidgetManager.EXTRA_APPWIDGET_ID,
          AppWidgetManager.INVALID_APPWIDGET_ID,
        )
      if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
        WidgetPrivacyManager.toggleWidgetVisibility(context, appWidgetId)
        val manager = AppWidgetManager.getInstance(context)
        if (usesCollectionView()) {
          manager.notifyAppWidgetViewDataChanged(intArrayOf(appWidgetId), R.id.widget_holdings_listview)
        }
        updateWidgetIds(context, manager, intArrayOf(appWidgetId))
      }
    }
  }

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    updateWidgetIds(context, appWidgetManager, appWidgetIds)
  }

  override fun onDeleted(context: Context, appWidgetIds: IntArray) {
    super.onDeleted(context, appWidgetIds)
    appWidgetIds.forEach { WidgetPrivacyManager.clearWidgetState(context, it) }
  }

  private fun updateWidgetIds(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val globalLocked = WidgetPrivacyManager.isGlobalPrivacyEnabled(context)
    val revealedIds = mutableListOf<Int>()

    appWidgetIds.forEach { widgetId ->
      val revealed = WidgetPrivacyManager.isWidgetRevealed(context, widgetId)
      if (!revealed) {
        // Always push masked RemoteViews synchronously so no value ever leaks transiently.
        val maskedViews = createBaseRemoteViews(context, widgetId, revealed = false)
        bindMaskedState(context, maskedViews, widgetId, globalLocked)
        appWidgetManager.updateAppWidget(widgetId, maskedViews)
      } else {
        revealedIds += widgetId
      }
    }

    if (revealedIds.isEmpty()) return

    val pendingResult = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        val snapshot = WidgetDataProvider.loadSnapshot(context)
        revealedIds.forEach { widgetId ->
          // Re-verify privacy state right before binding in case user locked during load.
          val stillRevealed = WidgetPrivacyManager.isWidgetRevealed(context, widgetId)
          val views = createBaseRemoteViews(context, widgetId, revealed = stillRevealed)
          if (stillRevealed) {
            bindRevealedState(context, views, widgetId, snapshot)
          } else {
            bindMaskedState(
              context = context,
              views = views,
              appWidgetId = widgetId,
              globalLocked = WidgetPrivacyManager.isGlobalPrivacyEnabled(context),
            )
          }
          appWidgetManager.updateAppWidget(widgetId, views)
        }
      } catch (_: Exception) {
        revealedIds.forEach { widgetId ->
          val fallbackViews = createBaseRemoteViews(context, widgetId, revealed = false)
          bindMaskedState(
            context = context,
            views = fallbackViews,
            appWidgetId = widgetId,
            globalLocked = WidgetPrivacyManager.isGlobalPrivacyEnabled(context),
          )
          appWidgetManager.updateAppWidget(widgetId, fallbackViews)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  protected fun createBaseRemoteViews(
    context: Context,
    appWidgetId: Int,
    revealed: Boolean,
  ): RemoteViews {
    val views = RemoteViews(context.packageName, layoutResId)
    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_NAV_DESTINATION, destinationRoute)
      }
    val launchPendingIntent =
      PendingIntent.getActivity(
        context,
        appWidgetId * 10 + 1,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    views.setOnClickPendingIntent(R.id.widget_root, launchPendingIntent)

    val toggleIntent =
      Intent(context, this::class.java).apply {
        action = ACTION_TOGGLE_PRIVACY
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
      }
    val togglePendingIntent =
      PendingIntent.getBroadcast(
        context,
        appWidgetId * 10 + 2,
        toggleIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    views.setOnClickPendingIntent(R.id.widget_privacy_toggle, togglePendingIntent)
    views.setImageViewResource(
      R.id.widget_privacy_toggle,
      if (revealed) R.drawable.ic_widget_eye_open else R.drawable.ic_widget_eye_closed,
    )
    val accentColor = WidgetThemeHelper.resolveAccentColor(context)
    runCatching {
      views.setTextColor(R.id.widget_title, accentColor)
    }
    return views
  }

  protected abstract fun bindMaskedState(
    context: Context,
    views: RemoteViews,
    appWidgetId: Int,
    globalLocked: Boolean,
  )

  protected abstract fun bindRevealedState(
    context: Context,
    views: RemoteViews,
    appWidgetId: Int,
    snapshot: WidgetSnapshot,
  )
}
