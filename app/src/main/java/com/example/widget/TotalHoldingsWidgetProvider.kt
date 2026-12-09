package com.example.widget

import android.content.Context
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.R

class TotalHoldingsWidgetProvider : BaseLedgexWidgetProvider() {

  override val layoutResId: Int = R.layout.widget_total_holdings
  override val destinationRoute: String = "holdings"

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
    val count = snapshot.holdings.size
    views.setTextViewText(R.id.widget_primary_value, count.toString())
    views.setTextColor(
      R.id.widget_primary_value,
      ContextCompat.getColor(context, R.color.widget_text_primary),
    )
    val subtitle =
      when {
        count == 0 -> "No active stocks"
        snapshot.isOfflineOrUnpriced -> "$count held • cached"
        count == 1 -> "1 stock position"
        else -> "$count stock positions"
      }
    views.setTextViewText(R.id.widget_subtitle, subtitle)
  }
}
