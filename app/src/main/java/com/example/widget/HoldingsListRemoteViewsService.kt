package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.HoldingPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class HoldingsListRemoteViewsService : RemoteViewsService() {
  override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
    val appWidgetId =
      intent.getIntExtra(
        AppWidgetManager.EXTRA_APPWIDGET_ID,
        AppWidgetManager.INVALID_APPWIDGET_ID,
      )
    return HoldingsRemoteViewsFactory(applicationContext, appWidgetId)
  }
}

private class HoldingsRemoteViewsFactory(
  private val context: Context,
  private val appWidgetId: Int,
) : RemoteViewsService.RemoteViewsFactory {

  private var holdings: List<HoldingPosition> = emptyList()
  private var currencySymbol: String = "৳"

  override fun onCreate() = Unit

  override fun onDataSetChanged() {
    if (!WidgetPrivacyManager.isWidgetRevealed(context, appWidgetId)) {
      holdings = emptyList()
      return
    }
    runCatching {
      val snapshot = runBlocking(Dispatchers.IO) { WidgetDataProvider.loadSnapshot(context) }
      holdings = snapshot.holdings
      currencySymbol = snapshot.currencySymbol
    }.onFailure {
      holdings = emptyList()
    }
  }

  override fun onDestroy() {
    holdings = emptyList()
  }

  override fun getCount(): Int {
    return if (WidgetPrivacyManager.isWidgetRevealed(context, appWidgetId)) holdings.size else 0
  }

  override fun getViewAt(position: Int): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_holding_row)
    val revealed = WidgetPrivacyManager.isWidgetRevealed(context, appWidgetId)
    val item = holdings.getOrNull(position)

    views.setInt(
      R.id.widget_row_root,
      "setBackgroundResource",
      WidgetThemeHelper.resolvePillDrawableRes(context),
    )

    if (!revealed || item == null) {
      val primaryColor = WidgetThemeHelper.resolveTextPrimaryColor(context)
      val secondaryColor = WidgetThemeHelper.resolveTextSecondaryColor(context)
      views.setTextViewText(R.id.row_stock_symbol, WidgetPrivacyManager.MASKED_VALUE)
      views.setTextColor(R.id.row_stock_symbol, primaryColor)
      views.setTextViewText(R.id.row_stock_qty_price, WidgetPrivacyManager.MASKED_VALUE)
      views.setTextColor(R.id.row_stock_qty_price, secondaryColor)
      views.setTextViewText(R.id.row_stock_pnl, WidgetPrivacyManager.MASKED_VALUE)
      views.setTextColor(R.id.row_stock_pnl, primaryColor)
      return views
    }

    val sym = currencySymbol
    views.setTextViewText(R.id.row_stock_symbol, "${item.symbol} (${item.marketType})")
    val priceStr =
      if (item.effectivePrice > 0.0) WidgetDataProvider.formatMoney(item.effectivePrice, sym)
      else "No quote"
    views.setTextViewText(
      R.id.row_stock_qty_price,
      "${WidgetDataProvider.formatQuantity(item.sharesHeld)} sh @ $priceStr",
    )
    views.setTextViewText(
      R.id.row_stock_pnl,
      WidgetDataProvider.formatSignedMoney(item.unrealizedPnL, sym),
    )

    val pnlColor =
      when {
        item.unrealizedPnL > 0.005 -> WidgetThemeHelper.resolveGainColor(context)
        item.unrealizedPnL < -0.005 -> WidgetThemeHelper.resolveLossColor(context)
        else -> WidgetThemeHelper.resolveTextPrimaryColor(context)
      }
    views.setTextColor(R.id.row_stock_pnl, pnlColor)
    views.setTextColor(R.id.row_stock_symbol, WidgetThemeHelper.resolveTextPrimaryColor(context))
    views.setTextColor(R.id.row_stock_qty_price, WidgetThemeHelper.resolveTextSecondaryColor(context))

    val fillInIntent =
      Intent().apply {
        putExtra(BaseLedgexWidgetProvider.EXTRA_NAV_DESTINATION, "holdings")
      }
    views.setOnClickFillInIntent(R.id.widget_row_root, fillInIntent)
    return views
  }

  override fun getLoadingView(): RemoteViews? = null

  override fun getViewTypeCount(): Int = 1

  override fun getItemId(position: Int): Long = position.toLong()

  override fun hasStableIds(): Boolean = false
}
