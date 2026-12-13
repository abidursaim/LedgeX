package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

class HoldingsListWidgetProvider : BaseLedgexWidgetProvider() {

  override val layoutResId: Int = R.layout.widget_holdings_list
  override val destinationRoute: String = "holdings"

  override fun usesCollectionView(): Boolean = true

  override fun bindMaskedState(
    context: Context,
    views: RemoteViews,
    appWidgetId: Int,
    globalLocked: Boolean,
  ) {
    val secondaryColor = WidgetThemeHelper.resolveTextSecondaryColor(context)
    views.setInt(
      R.id.widget_status_badge,
      "setBackgroundResource",
      WidgetThemeHelper.resolvePillDrawableRes(context),
    )
    views.setTextColor(R.id.widget_status_badge, secondaryColor)
    views.setTextColor(R.id.widget_empty_view, secondaryColor)
    views.setTextViewText(
      R.id.widget_status_badge,
      if (globalLocked) "Global Lock" else "Protected",
    )
    views.setViewVisibility(R.id.widget_holdings_listview, View.GONE)
    views.setViewVisibility(R.id.widget_empty_view, View.VISIBLE)
    views.setTextViewText(
      R.id.widget_empty_view,
      "${WidgetPrivacyManager.MASKED_VALUE}\n${if (globalLocked) "Hidden by Settings" else "Tap eye to view holdings"}",
    )
  }

  override fun bindRevealedState(
    context: Context,
    views: RemoteViews,
    appWidgetId: Int,
    snapshot: WidgetSnapshot,
  ) {
    val secondaryColor = WidgetThemeHelper.resolveTextSecondaryColor(context)
    views.setInt(
      R.id.widget_status_badge,
      "setBackgroundResource",
      WidgetThemeHelper.resolvePillDrawableRes(context),
    )
    views.setTextColor(R.id.widget_status_badge, secondaryColor)
    views.setTextColor(R.id.widget_empty_view, secondaryColor)

    val holdingsCount = snapshot.holdings.size
    val badgeText =
      when {
        holdingsCount == 0 -> "Empty"
        snapshot.isOfflineOrUnpriced -> "$holdingsCount • Cached"
        else -> "$holdingsCount Held"
      }
    views.setTextViewText(R.id.widget_status_badge, badgeText)

    if (holdingsCount == 0) {
      views.setViewVisibility(R.id.widget_holdings_listview, View.GONE)
      views.setViewVisibility(R.id.widget_empty_view, View.VISIBLE)
      views.setTextViewText(
        R.id.widget_empty_view,
        "No active stock holdings\nTap to add a trade in LedgeX",
      )
      return
    }

    views.setViewVisibility(R.id.widget_empty_view, View.GONE)
    views.setViewVisibility(R.id.widget_holdings_listview, View.VISIBLE)

    val serviceIntent =
      Intent(context, HoldingsListRemoteViewsService::class.java).apply {
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
      }
    @Suppress("DEPRECATION")
    views.setRemoteAdapter(R.id.widget_holdings_listview, serviceIntent)
    views.setEmptyView(R.id.widget_holdings_listview, R.id.widget_empty_view)

    val rowClickIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_NAV_DESTINATION, "holdings")
      }
    val rowPendingIntent =
      PendingIntent.getActivity(
        context,
        appWidgetId * 10 + 3,
        rowClickIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    views.setPendingIntentTemplate(R.id.widget_holdings_listview, rowPendingIntent)
  }
}
