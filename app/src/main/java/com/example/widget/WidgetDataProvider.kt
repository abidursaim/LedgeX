package com.example.widget

import android.content.Context
import com.example.data.PortfolioRepository
import com.example.model.HoldingPosition
import com.example.model.PortfolioAnalytics
import com.example.model.UserPortfolioSettings
import java.text.DecimalFormat
import kotlin.math.abs

data class WidgetSnapshot(
  val analytics: PortfolioAnalytics,
  val settings: UserPortfolioSettings,
  val currencySymbol: String,
  val isOfflineOrUnpriced: Boolean,
) {
  val holdings: List<HoldingPosition>
    get() = analytics.holdings
}

object WidgetDataProvider {
  private val moneyFormat = DecimalFormat("#,##0.00")
  private val compactFormat = DecimalFormat("#,##0.##")
  private val pctFormat = DecimalFormat("0.00")

  suspend fun loadSnapshot(context: Context): WidgetSnapshot {
    val repo = PortfolioRepository(context.applicationContext)
    val (analytics, settings) = repo.computeCurrentAnalytics()
    val sym = settings.currencySymbol.ifBlank { "৳" }
    val unpriced = analytics.holdings.any { it.effectivePrice <= 0.0 }
    return WidgetSnapshot(
      analytics = analytics,
      settings = settings,
      currencySymbol = sym,
      isOfflineOrUnpriced = unpriced,
    )
  }

  fun formatMoney(amount: Double, currencySymbol: String): String {
    val sym = currencySymbol.ifBlank { "৳" }
    return if (amount < 0.0) "-$sym${moneyFormat.format(abs(amount))}"
    else "$sym${moneyFormat.format(amount)}"
  }

  fun formatSignedMoney(amount: Double, currencySymbol: String): String {
    val sym = currencySymbol.ifBlank { "৳" }
    return if (amount >= 0.0) "+$sym${moneyFormat.format(amount)}"
    else "-$sym${moneyFormat.format(abs(amount))}"
  }

  fun formatSignedPct(pct: Double): String {
    return if (pct >= 0.0) "+${pctFormat.format(pct)}%"
    else "-${pctFormat.format(abs(pct))}%"
  }

  fun formatQuantity(qty: Double): String {
    return compactFormat.format(qty)
  }
}
