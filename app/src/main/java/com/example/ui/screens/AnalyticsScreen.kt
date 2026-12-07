package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import com.example.model.HoldingPnLFilter
import com.example.model.HoldingPosition
import com.example.ui.FormatUtils
import com.example.ui.PortfolioDashboardState
import com.example.ui.components.AllocationDonutChart
import com.example.ui.components.BrokerageAccountFilterStrip
import com.example.ui.components.CashVsInvestedBar
import com.example.ui.components.DonutSlice
import com.example.ui.components.EquityCurveChart
import com.example.ui.theme.StockFolioThemeTokens
import com.example.ui.theme.tabularMono

private enum class AllocationBreakdownMode(val label: String) {
  CATEGORY("Category"),
  MARKET("Market"),
  CASH_VS_STOCK("Cash/Stock"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
  state: PortfolioDashboardState,
  onSelectAccount: (String) -> Unit = {},
  onUpdatePrice: (HoldingPosition) -> Unit,
  modifier: Modifier = Modifier,
) {
  val analytics = state.analytics
  val currency = state.settings.currencySymbol
  val financial = StockFolioThemeTokens.financial
  var allocationMode by remember { mutableStateOf(AllocationBreakdownMode.CATEGORY) }
  var holdingPnLFilter by remember { mutableStateOf(HoldingPnLFilter.ALL) }
  var sortHoldingsByReturnPct by remember { mutableStateOf(false) }

  val profitHoldings = remember(analytics.holdings) { analytics.holdings.filter { it.isInProfit } }
  val lossHoldings = remember(analytics.holdings) { analytics.holdings.filter { it.isInLoss } }
  val filteredHoldings =
    remember(analytics.holdings, holdingPnLFilter, sortHoldingsByReturnPct) {
      val base =
        when (holdingPnLFilter) {
          HoldingPnLFilter.ALL -> analytics.holdings
          HoldingPnLFilter.PROFIT -> analytics.holdings.filter { it.isInProfit }
          HoldingPnLFilter.LOSS -> analytics.holdings.filter { it.isInLoss }
        }
      if (sortHoldingsByReturnPct) {
        base.sortedByDescending { it.unrealizedPnLPct }
      } else {
        base
      }
    }

  val donutSlices =
    remember(analytics, allocationMode) {
      when (allocationMode) {
        AllocationBreakdownMode.CATEGORY ->
          analytics.categoryAllocations.map {
            DonutSlice(
              label = "Cat ${it.category}",
              value = it.marketValue,
              percentage = it.percentage,
            )
          }
        AllocationBreakdownMode.MARKET ->
          analytics.marketAllocations.map {
            DonutSlice(
              label = it.marketType,
              value = it.marketValue,
              percentage = it.percentage,
            )
          }
        AllocationBreakdownMode.CASH_VS_STOCK -> {
          val cash = analytics.buyingPower
          val stock = analytics.currentHoldingsValue
          val total = (cash + stock).coerceAtLeast(0.0001)
          listOfNotNull(
            if (stock > 0.0) {
              DonutSlice(
                label = "Equities",
                value = stock,
                percentage = ((stock / total) * 100.0).toFloat(),
              )
            } else null,
            if (cash > 0.0) {
              DonutSlice(
                label = "Cash",
                value = cash,
                percentage = ((cash / total) * 100.0).toFloat(),
              )
            } else null,
          )
        }
      }
    }

  val centerValue =
    when (allocationMode) {
      AllocationBreakdownMode.CASH_VS_STOCK ->
        FormatUtils.formatCompactCurrency(
          analytics.buyingPower + analytics.currentHoldingsValue,
          currency,
        )
      else -> FormatUtils.formatCompactCurrency(analytics.currentHoldingsValue, currency)
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      if (state.accounts.size > 1) {
        item {
          BrokerageAccountFilterStrip(
            accounts = state.accounts,
            selectedAccountId = state.selectedAccountId,
            onSelectAccount = onSelectAccount,
          )
        }
      }

      // 1. Equity, Balance & Buying Power Card
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(26.dp),
          modifier = Modifier.fillMaxWidth().testTag("analytics_equity_card"),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Top,
            ) {
              Column {
                Text(
                  text = "Portfolio Equity",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = FormatUtils.formatCurrency(analytics.totalEquity, currency),
                  style = MaterialTheme.typography.headlineLarge.tabularMono(),
                  fontWeight = FontWeight.Bold,
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = "Buying Power",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = FormatUtils.formatCurrency(analytics.buyingPower, currency),
                  style = MaterialTheme.typography.titleLarge.tabularMono(),
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            }

            CashVsInvestedBar(
              cashBalance = analytics.cashBalance,
              investedValue = analytics.currentHoldingsValue,
              currencySymbol = currency,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              AnalyticsKeyStat(
                label = "Cash Balance",
                value = FormatUtils.formatCurrency(analytics.cashBalance, currency),
              )
              AnalyticsKeyStat(
                label = "Invested Cost",
                value = FormatUtils.formatCurrency(analytics.investedCostBasis, currency),
                alignment = Alignment.CenterHorizontally,
              )
              AnalyticsKeyStat(
                label = "Market Value",
                value = FormatUtils.formatCurrency(analytics.currentHoldingsValue, currency),
                alignment = Alignment.End,
              )
            }
          }
        }
      }

      // 2. Profit / Loss & Fees Deep Breakdown
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(26.dp),
          modifier = Modifier.fillMaxWidth().testTag("analytics_pnl_card"),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Profit & Loss Breakdown",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )

            val netPositive = analytics.totalNetPnL >= 0.0
            Surface(
              color =
                if (netPositive) financial.gainContainer else financial.lossContainer,
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text(
                    text = "Total Net Profit / Loss",
                    style = MaterialTheme.typography.labelMedium,
                    color =
                      if (netPositive) financial.onGainContainer
                      else financial.onLossContainer,
                  )
                  Text(
                    text =
                      FormatUtils.formatCurrency(analytics.totalNetPnL, currency, showSign = true),
                    style = MaterialTheme.typography.headlineMedium.tabularMono(),
                    fontWeight = FontWeight.Bold,
                    color =
                      if (netPositive) financial.onGainContainer
                      else financial.onLossContainer,
                  )
                }
                Text(
                  text = FormatUtils.formatPercent(analytics.netReturnPct),
                  style = MaterialTheme.typography.titleLarge.tabularMono(),
                  fontWeight = FontWeight.Bold,
                  color =
                    if (netPositive) financial.onGainContainer else financial.onLossContainer,
                )
              }
            }

            AnalyticsLineRow(
              label = "Unrealized P/L (Open Holdings)",
              value = FormatUtils.formatCurrency(analytics.unrealizedPnL, currency, showSign = true),
              valueColor = if (analytics.unrealizedPnL >= 0.0) financial.gain else financial.loss,
            )
            AnalyticsLineRow(
              label = "Realized P/L (Closed & Sells)",
              value = FormatUtils.formatCurrency(analytics.realizedPnL, currency, showSign = true),
              valueColor = if (analytics.realizedPnL >= 0.0) financial.gain else financial.loss,
            )
            AnalyticsLineRow(
              label = "Total Brokerage & Trade Fees",
              value = FormatUtils.formatCurrency(analytics.totalFees, currency),
              valueColor = financial.feeAccent,
            )
            AnalyticsLineRow(
              label = "Buy / Sell Fee Split",
              value =
                "${FormatUtils.formatCurrency(analytics.totalBuyFees, currency)} / ${
                  FormatUtils.formatCurrency(analytics.totalSellFees, currency)
                }",
            )
            AnalyticsLineRow(
              label = "Sell Trade Win Rate",
              value =
                if (analytics.totalSellTradesCount > 0)
                  "${analytics.winTradesCount}/${analytics.totalSellTradesCount} (${
                    FormatUtils.formatPercent(analytics.winRatePct, showSign = false)
                  })"
                else "No sells yet",
            )
          }
        }
      }

      // 3. Equity Curve vs Net Deposits
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(26.dp),
          modifier = Modifier.fillMaxWidth().testTag("analytics_curve_card"),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Equity vs Net Deposits",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Touch or drag across the timeline to inspect historical equity.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            EquityCurveChart(
              points = analytics.equityCurve,
              currencySymbol = currency,
              lineColor = MaterialTheme.colorScheme.primary,
              baselineColor = financial.feeAccent,
              labelColor = MaterialTheme.colorScheme.onSurface,
              showBaseline = true,
            )
          }
        }
      }

      // 4. Allocation Donut Chart (Category / Market / Cash vs Stock)
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(26.dp),
          modifier = Modifier.fillMaxWidth().testTag("analytics_allocation_card"),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text(
              text = "Portfolio Allocation",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              AllocationBreakdownMode.entries.forEachIndexed { idx, mode ->
                SegmentedButton(
                  selected = allocationMode == mode,
                  onClick = { allocationMode = mode },
                  shape =
                    SegmentedButtonDefaults.itemShape(
                      index = idx,
                      count = AllocationBreakdownMode.entries.size,
                    ),
                ) {
                  Text(mode.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
              }
            }

            AllocationDonutChart(
              slices = donutSlices,
              centerTitle = allocationMode.label,
              centerValue = centerValue,
              currencySymbol = currency,
            )
          }
        }
      }

      // 5. Capital Flows & Trading Volume
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(26.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Capital Flow & Volume",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            AnalyticsLineRow(
              label = "Total Deposits",
              value = FormatUtils.formatCurrency(analytics.totalDeposits, currency),
              valueColor = financial.gain,
            )
            AnalyticsLineRow(
              label = "Total Withdrawals",
              value = FormatUtils.formatCurrency(analytics.totalWithdrawals, currency),
              valueColor = financial.loss,
            )
            AnalyticsLineRow(
              label = "Net Capital Contributed",
              value = FormatUtils.formatCurrency(analytics.netDeposits, currency),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            AnalyticsLineRow(
              label = "Total Share Buy Volume",
              value = FormatUtils.formatCurrency(analytics.totalBuyVolume, currency),
            )
            AnalyticsLineRow(
              label = "Total Share Sell Volume",
              value = FormatUtils.formatCurrency(analytics.totalSellVolume, currency),
            )
          }
        }
      }

      // 6. Holdings Profit vs Loss Summary + Per-Stock Breakdown (with Cost & %)
      if (analytics.holdings.isNotEmpty() || analytics.closedPositions.isNotEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Holdings Profit & Loss",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              if (analytics.holdings.isNotEmpty()) {
                FilterChip(
                  selected = sortHoldingsByReturnPct,
                  onClick = { sortHoldingsByReturnPct = !sortHoldingsByReturnPct },
                  label = { Text(if (sortHoldingsByReturnPct) "Sort: Return %" else "Sort: Value") },
                  shape = RoundedCornerShape(100.dp),
                )
              }
            }

            if (analytics.holdings.isNotEmpty()) {
              val profitSum = profitHoldings.sumOf { it.unrealizedPnL }
              val profitCost = profitHoldings.sumOf { it.totalCostBasis }
              val profitPct = if (profitCost > 0.0) (profitSum / profitCost) * 100.0 else 0.0
              val lossSum = lossHoldings.sumOf { it.unrealizedPnL }
              val lossCost = lossHoldings.sumOf { it.totalCostBasis }
              val lossPct = if (lossCost > 0.0) (lossSum / lossCost) * 100.0 else 0.0

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                MetricTile(
                  title = "In Profit (${profitHoldings.size})",
                  value = FormatUtils.formatCurrency(profitSum, currency, showSign = true),
                  subtitle =
                    if (profitHoldings.isNotEmpty())
                      "${FormatUtils.formatPercent(profitPct)} • Cost ${FormatUtils.formatCompactCurrency(profitCost, currency)}"
                    else "No winning holdings",
                  accentColor = financial.gain,
                  valueColor = financial.gain,
                  modifier = Modifier.weight(1f).testTag("analytics_profit_summary_tile"),
                )
                MetricTile(
                  title = "In Loss (${lossHoldings.size})",
                  value = FormatUtils.formatCurrency(lossSum, currency, showSign = true),
                  subtitle =
                    if (lossHoldings.isNotEmpty())
                      "${FormatUtils.formatPercent(lossPct)} • Cost ${FormatUtils.formatCompactCurrency(lossCost, currency)}"
                    else "No losing holdings",
                  accentColor = financial.loss,
                  valueColor = financial.loss,
                  modifier = Modifier.weight(1f).testTag("analytics_loss_summary_tile"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FilterChip(
                  selected = holdingPnLFilter == HoldingPnLFilter.ALL,
                  onClick = { holdingPnLFilter = HoldingPnLFilter.ALL },
                  label = { Text("All (${analytics.holdings.size})") },
                  shape = RoundedCornerShape(100.dp),
                  modifier = Modifier.testTag("analytics_holding_filter_all"),
                )
                FilterChip(
                  selected = holdingPnLFilter == HoldingPnLFilter.PROFIT,
                  onClick = {
                    holdingPnLFilter =
                      if (holdingPnLFilter == HoldingPnLFilter.PROFIT) HoldingPnLFilter.ALL
                      else HoldingPnLFilter.PROFIT
                  },
                  label = { Text("In Profit (${profitHoldings.size})") },
                  shape = RoundedCornerShape(100.dp),
                  modifier = Modifier.testTag("analytics_holding_filter_profit"),
                )
                FilterChip(
                  selected = holdingPnLFilter == HoldingPnLFilter.LOSS,
                  onClick = {
                    holdingPnLFilter =
                      if (holdingPnLFilter == HoldingPnLFilter.LOSS) HoldingPnLFilter.ALL
                      else HoldingPnLFilter.LOSS
                  },
                  label = { Text("In Loss (${lossHoldings.size})") },
                  shape = RoundedCornerShape(100.dp),
                  modifier = Modifier.testTag("analytics_holding_filter_loss"),
                )
              }
            }

            if (analytics.bestHolding != null || analytics.worstHolding != null) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                analytics.bestHolding?.let { best ->
                  MetricTile(
                    title = "Top Performer",
                    value = best.symbol,
                    subtitle =
                      FormatUtils.formatCurrency(best.totalCombinedPnL, currency, showSign = true),
                    accentColor = financial.gain,
                    valueColor = financial.gain,
                    modifier = Modifier.weight(1f),
                  )
                }
                analytics.worstHolding?.let { worst ->
                  MetricTile(
                    title = "Laggard",
                    value = worst.symbol,
                    subtitle =
                      FormatUtils.formatCurrency(worst.totalCombinedPnL, currency, showSign = true),
                    accentColor = financial.loss,
                    valueColor = financial.loss,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }
          }
        }

        items(filteredHoldings, key = { "open_${it.key}" }) { pos ->
          PositionPerformanceCard(
            position = pos,
            currencySymbol = currency,
            isClosed = false,
            onClick = { onUpdatePrice(pos) },
          )
        }

        if (holdingPnLFilter == HoldingPnLFilter.ALL) {
          items(analytics.closedPositions, key = { "closed_${it.key}" }) { pos ->
            PositionPerformanceCard(
              position = pos,
              currencySymbol = currency,
              isClosed = true,
              onClick = {},
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AnalyticsKeyStat(
  label: String,
  value: String,
  alignment: Alignment.Horizontal = Alignment.Start,
) {
  Column(horizontalAlignment = alignment) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.tabularMono(),
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun AnalyticsLineRow(
  label: String,
  value: String,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleSmall.tabularMono(),
      fontWeight = FontWeight.SemiBold,
      color = valueColor,
    )
  }
}

@Composable
private fun PositionPerformanceCard(
  position: HoldingPosition,
  currencySymbol: String,
  isClosed: Boolean,
  onClick: () -> Unit,
) {
  val financial = StockFolioThemeTokens.financial
  val primaryPnL = if (isClosed) position.realizedPnL else position.unrealizedPnL
  val statusBg =
    when {
      primaryPnL > 0.005 -> financial.gainContainer
      primaryPnL < -0.005 -> financial.lossContainer
      else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
  val statusFg =
    when {
      primaryPnL > 0.005 -> financial.onGainContainer
      primaryPnL < -0.005 -> financial.onLossContainer
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  val statusText =
    when {
      primaryPnL > 0.005 -> "PROFIT"
      primaryPnL < -0.005 -> "LOSS"
      else -> "EVEN"
    }
  val primaryColor =
    when {
      primaryPnL > 0.005 -> financial.gain
      primaryPnL < -0.005 -> financial.loss
      else -> MaterialTheme.colorScheme.onSurface
    }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(20.dp),
    onClick = onClick,
    enabled = !isClosed,
    modifier = Modifier.fillMaxWidth().testTag("analytics_position_${position.symbol}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = position.symbol,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(100.dp),
          ) {
            Text(
              text = "${position.marketType} • ${position.shareCategory}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
          Surface(
            color = statusBg,
            shape = RoundedCornerShape(100.dp),
          ) {
            Text(
              text = if (isClosed) "CLOSED" else statusText,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = statusFg,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }
        Column(horizontalAlignment = Alignment.End) {
          Text(
            text = FormatUtils.formatCurrency(primaryPnL, currencySymbol, showSign = true),
            style = MaterialTheme.typography.titleMedium.tabularMono(),
            fontWeight = FontWeight.Bold,
            color = primaryColor,
          )
          if (!isClosed) {
            Text(
              text = FormatUtils.formatPercent(position.unrealizedPnLPct),
              style = MaterialTheme.typography.labelSmall.tabularMono(),
              fontWeight = FontWeight.SemiBold,
              color = primaryColor,
            )
          }
        }
      }

      if (!isClosed) {
        AnalyticsLineRow(
          label = "Held • Avg Cost • Mkt",
          value =
            "${FormatUtils.formatQuantity(position.sharesHeld)} sh @ ${
              FormatUtils.formatCurrency(position.avgBuyPrice, currencySymbol)
            } → ${FormatUtils.formatCurrency(position.effectivePrice, currencySymbol)}",
        )
        AnalyticsLineRow(
          label = "Total Cost → Market Value",
          value =
            "${FormatUtils.formatCurrency(position.totalCostBasis, currencySymbol)} → ${
              FormatUtils.formatCurrency(position.marketValue, currencySymbol)
            }",
        )
        AnalyticsLineRow(
          label = "Unrealized P/L (%)",
          value =
            "${
              FormatUtils.formatCurrency(position.unrealizedPnL, currencySymbol, showSign = true)
            } (${FormatUtils.formatPercent(position.unrealizedPnLPct)})",
          valueColor = primaryColor,
        )
      }
      AnalyticsLineRow(
        label = "Realized P/L • Total Fees",
        value =
          "${
            FormatUtils.formatCurrency(position.realizedPnL, currencySymbol, showSign = true)
          } • ${
            FormatUtils.formatCurrency(position.totalBuyFees + position.totalSellFees, currencySymbol)
          }",
      )
    }
  }
}
