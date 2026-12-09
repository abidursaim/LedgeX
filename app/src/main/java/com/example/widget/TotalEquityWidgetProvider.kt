package com.example.widget

import android.content.Context
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.R

class TotalEquityWidgetProvider : BaseLedgexWidgetProvider() {

  override val layoutResId: Int = R.layout.widget_total_equity
  override val destinationRoute: String = "overview"

  override fun bindMaskedState(
    context: Context,
    views: RemoteViews,
    appWidgetId: Int,
    globalLocked: Boolean,
  ) {
    views.setTextViewText(R.id.widget_primary_value, WidgetPrivacyManager.MASKED_VALUE)
    views.setTextColor(
      R.id.widget_primary_value,
      ContextCompat.getColor(context, R.color.widget_text_primary),
    )
    views.setTextViewText(
      R.id.widget_subtitle,
      if (globalLocked) "Global privacy active" else "Tap eye to reveal",
    )
  }

  override fun bindRevealedState(
    context: Context,
    views: RemoteViews,
    appWidgetId: Int,
    snapshot: WidgetSnapshot,
  ) {
    val analytics = snapshot.analytics
    views.setTextViewText(
      R.id.widget_primary_value,
      WidgetDataProvider.formatMoney(analytics.totalEquity, snapshot.currencySymbol),
    )
    views.setTextColor(
      R.id.widget_primary_value,
      ContextCompat.getColor(context, R.color.widget_text_primary),
    )
    val subtitle =
      when {
        analytics.holdings.isEmpty() && analytics.cashBalance <= 0.0 -> "Portfolio empty"
        snapshot.isOfflineOrUnpriced ->
          "Holdings ${WidgetDataProvider.formatMoney(analytics.currentHoldingsValue, snapshot.currencySymbol)} • cached"
        else ->
          "Holdings ${WidgetDataProvider.formatMoney(analytics.currentHoldingsValue, snapshot.currencySymbol)}"
      }
    views.setTextViewText(R.id.widget_subtitle, subtitle)
  }
}
