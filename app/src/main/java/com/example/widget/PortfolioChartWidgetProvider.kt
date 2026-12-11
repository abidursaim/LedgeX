package com.example.widget

import android.content.Context
import android.widget.RemoteViews
import com.example.R

class PortfolioChartWidgetProvider : BaseLedgexWidgetProvider() {
  override val layoutResId: Int = R.layout.widget_portfolio_chart
  override val destinationRoute: String = "overview"

  override fun bindMaskedState(
    context: Context,
    views: RemoteViews,
    appWidgetId: Int,
    globalLocked: Boolean,
  ) {
    views.setTextViewText(R.id.widget_primary_value, WidgetPrivacyPolicy.MASKED_VALUE)
    views.setTextViewText(R.id.widget_subtitle, "Portfolio Graph (Masked)")
  }

  override fun bindRevealedState(
    context: Context,
    views: RemoteViews,
    appWidgetId: Int,
    snapshot: WidgetSnapshot,
  ) {
    val totalEquity = snapshot.analytics.totalEquity
    val totalGain = snapshot.analytics.unrealizedPnL
    val totalReturnPct = snapshot.analytics.netReturnPct
    val sym = snapshot.currencySymbol

    views.setTextViewText(
      R.id.widget_primary_value,
      WidgetDataProvider.formatMoney(totalEquity, sym),
    )
    views.setTextViewText(
      R.id.widget_subtitle,
      "Return: ${WidgetDataProvider.formatSignedMoney(totalGain, sym)} (${WidgetDataProvider.formatSignedPct(totalReturnPct)})",
    )
  }
}
