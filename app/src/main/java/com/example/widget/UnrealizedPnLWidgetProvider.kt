package com.example.widget

import android.content.Context
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.R

class UnrealizedPnLWidgetProvider : BaseLedgexWidgetProvider() {

  override val layoutResId: Int = R.layout.widget_unrealized_pnl
  override val destinationRoute: String = "analytics"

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
      if (globalLocked) "Global lock" else WidgetPrivacyManager.MASKED_VALUE,
    )
    views.setTextColor(
      R.id.widget_subtitle,
      ContextCompat.getColor(context, R.color.widget_text_secondary),
    )
  }

  override fun bindRevealedState(
    context: Context,
    views: RemoteViews,
    appWidgetId: Int,
    snapshot: WidgetSnapshot,
  ) {
    val analytics = snapshot.analytics
    if (snapshot.holdings.isEmpty()) {
      views.setTextViewText(
        R.id.widget_primary_value,
        WidgetDataProvider.formatMoney(0.0, snapshot.currencySymbol),
      )
      views.setTextColor(
        R.id.widget_primary_value,
        ContextCompat.getColor(context, R.color.widget_text_primary),
      )
      views.setTextViewText(R.id.widget_subtitle, "No active holdings")
      views.setTextColor(
        R.id.widget_subtitle,
        ContextCompat.getColor(context, R.color.widget_text_secondary),
      )
      return
    }

    val pnl = analytics.unrealizedPnL
    val pct =
      if (analytics.investedCostBasis > 0.000001) {
        (pnl / analytics.investedCostBasis) * 100.0
      } else {
        0.0
      }
    val valueColor =
      when {
        pnl > 0.005 -> WidgetThemeHelper.resolveGainColor(context)
        pnl < -0.005 -> WidgetThemeHelper.resolveLossColor(context)
        else -> WidgetThemeHelper.resolveTextPrimaryColor(context)
      }

    views.setTextViewText(
      R.id.widget_primary_value,
      WidgetDataProvider.formatSignedMoney(pnl, snapshot.currencySymbol),
    )
    views.setTextColor(R.id.widget_primary_value, valueColor)

    val suffix = if (snapshot.isOfflineOrUnpriced) " • cached" else ""
    views.setTextViewText(R.id.widget_subtitle, "${WidgetDataProvider.formatSignedPct(pct)}$suffix")
    views.setTextColor(R.id.widget_subtitle, valueColor)
  }
}
