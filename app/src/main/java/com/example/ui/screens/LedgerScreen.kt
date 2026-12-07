package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.HoldingPnLFilter
import com.example.model.HoldingPosition
import com.example.model.LedgerRecord
import com.example.model.RecordType
import com.example.ui.FormatUtils
import com.example.ui.PortfolioDashboardState
import com.example.ui.components.BrokerageAccountFilterStrip
import com.example.ui.theme.StockFolioThemeTokens
import com.example.ui.theme.tabularMono

private enum class LedgerSubTab(val label: String) {
  ACTIVITY("Activity"),
  HOLDINGS("Holdings"),
}

@Composable
fun LedgerScreen(
  state: PortfolioDashboardState,
  isRefreshingQuotes: Boolean = false,
  onSelectAccount: (String) -> Unit = {},
  onEditRecord: (LedgerRecord) -> Unit,
  onDeleteRecord: (LedgerRecord) -> Unit,
  onUpdateHoldingPrice: (HoldingPosition) -> Unit = {},
  onSellHolding: (HoldingPosition) -> Unit = {},
  onRefreshHeldQuotes: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var selectedSubTab by remember { mutableStateOf(LedgerSubTab.ACTIVITY) }
  var searchQuery by remember { mutableStateOf("") }
  var selectedTypeFilter by remember { mutableStateOf<RecordType?>(null) }
  var selectedHoldingPnLFilter by remember { mutableStateOf(HoldingPnLFilter.ALL) }
  var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }
  var pendingDelete by remember { mutableStateOf<LedgerRecord?>(null) }

  val currency = state.settings.currencySymbol
  val analytics = state.analytics
  val financial = StockFolioThemeTokens.financial

  val accountNamesById =
    remember(state.accounts) { state.accounts.associate { it.id to it.name } }

  val filteredRecords =
    remember(state.records, searchQuery, selectedTypeFilter, selectedCategoryFilter) {
      val q = searchQuery.trim().lowercase()
      state.records.filter { rec ->
        val matchesType = selectedTypeFilter == null || rec.recordType == selectedTypeFilter
        val matchesCat =
          selectedCategoryFilter == null ||
            rec.shareCategory.equals(selectedCategoryFilter, ignoreCase = true)
        val matchesQuery =
          q.isEmpty() ||
            rec.symbol.lowercase().contains(q) ||
            rec.marketType.lowercase().contains(q) ||
            rec.tradeMarketBoard.lowercase().contains(q) ||
            rec.shareCategory.lowercase().contains(q) ||
            rec.note.lowercase().contains(q) ||
            rec.recordType.label.lowercase().contains(q)
        matchesType && matchesCat && matchesQuery
      }
    }

  val filteredHoldings =
    remember(analytics.holdings, searchQuery, selectedHoldingPnLFilter, selectedCategoryFilter) {
      val q = searchQuery.trim().lowercase()
      analytics.holdings.filter { holding ->
        val matchesPnL =
          when (selectedHoldingPnLFilter) {
            HoldingPnLFilter.ALL -> true
            HoldingPnLFilter.PROFIT -> holding.isInProfit
            HoldingPnLFilter.LOSS -> holding.isInLoss
          }
        val matchesCat =
          selectedCategoryFilter == null ||
            holding.shareCategory.equals(selectedCategoryFilter, ignoreCase = true)
        val matchesQuery =
          q.isEmpty() ||
            holding.symbol.lowercase().contains(q) ||
            holding.marketType.lowercase().contains(q) ||
            holding.shareCategory.lowercase().contains(q)
        matchesPnL && matchesCat && matchesQuery
      }
    }

  val profitHoldingsCount = remember(analytics.holdings) { analytics.holdings.count { it.isInProfit } }
  val lossHoldingsCount = remember(analytics.holdings) { analytics.holdings.count { it.isInLoss } }

  val usedCategories =
    remember(state.settings.categories, state.records, analytics.holdings) {
      (state.settings.categories +
          state.records.mapNotNull { it.shareCategory.takeIf(String::isNotBlank) } +
          analytics.holdings.mapNotNull { it.shareCategory.takeIf(String::isNotBlank) })
        .distinct()
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
      // Search & Filters Header
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (state.accounts.size > 1) {
          BrokerageAccountFilterStrip(
            accounts = state.accounts,
            selectedAccountId = state.selectedAccountId,
            onSelectAccount = onSelectAccount,
          )
        }

        // Sub-tab switcher: Activity vs Holdings (with latest-price P/L)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          LedgerSubTab.entries.forEachIndexed { index, tab ->
            val count =
              if (tab == LedgerSubTab.ACTIVITY) state.records.size else analytics.holdings.size
            SegmentedButton(
              selected = selectedSubTab == tab,
              onClick = { selectedSubTab = tab },
              shape =
                SegmentedButtonDefaults.itemShape(
                  index = index,
                  count = LedgerSubTab.entries.size,
                ),
              modifier = Modifier.testTag("ledger_tab_${tab.name.lowercase()}"),
            ) {
              Text(
                text = "${tab.label} ($count)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
              )
            }
          }
        }

        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = {
            Text(
              if (selectedSubTab == LedgerSubTab.ACTIVITY)
                "Search symbol, market, category, or note"
              else "Search held symbol, market, or category"
            )
          },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(100.dp),
          modifier = Modifier.fillMaxWidth().testTag("ledger_search_input"),
        )

        if (selectedSubTab == LedgerSubTab.ACTIVITY) {
          // Record Type Filter Chips
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = selectedTypeFilter == null,
              onClick = { selectedTypeFilter = null },
              label = { Text("All (${state.records.size})") },
              shape = RoundedCornerShape(100.dp),
            )
            RecordType.entries.forEach { type ->
              FilterChip(
                selected = selectedTypeFilter == type,
                onClick = {
                  selectedTypeFilter = if (selectedTypeFilter == type) null else type
                },
                label = { Text(type.label) },
                shape = RoundedCornerShape(100.dp),
              )
            }
          }
        } else {
          // Holdings Profit/Loss Filter Chips
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = selectedHoldingPnLFilter == HoldingPnLFilter.ALL,
              onClick = { selectedHoldingPnLFilter = HoldingPnLFilter.ALL },
              label = { Text("All (${analytics.holdings.size})") },
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.testTag("ledger_holding_filter_all"),
            )
            FilterChip(
              selected = selectedHoldingPnLFilter == HoldingPnLFilter.PROFIT,
              onClick = {
                selectedHoldingPnLFilter =
                  if (selectedHoldingPnLFilter == HoldingPnLFilter.PROFIT) HoldingPnLFilter.ALL
                  else HoldingPnLFilter.PROFIT
              },
              label = { Text("Profit ($profitHoldingsCount)") },
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.testTag("ledger_holding_filter_profit"),
            )
            FilterChip(
              selected = selectedHoldingPnLFilter == HoldingPnLFilter.LOSS,
              onClick = {
                selectedHoldingPnLFilter =
                  if (selectedHoldingPnLFilter == HoldingPnLFilter.LOSS) HoldingPnLFilter.ALL
                  else HoldingPnLFilter.LOSS
              },
              label = { Text("Loss ($lossHoldingsCount)") },
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.testTag("ledger_holding_filter_loss"),
            )
          }
        }

        // Category Filter Row
        if (usedCategories.isNotEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Cat:",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilterChip(
              selected = selectedCategoryFilter == null,
              onClick = { selectedCategoryFilter = null },
              label = { Text("Any") },
              shape = RoundedCornerShape(100.dp),
            )
            usedCategories.forEach { cat ->
              FilterChip(
                selected = selectedCategoryFilter == cat,
                onClick = {
                  selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                },
                label = { Text(cat) },
                shape = RoundedCornerShape(100.dp),
              )
            }
          }
        }
      }

      if (selectedSubTab == LedgerSubTab.ACTIVITY) {
        if (filteredRecords.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp),
              )
              Text(
                text = if (state.records.isEmpty()) "No ledger records yet" else "No matching records",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text =
                  if (state.records.isEmpty())
                    "Tap + to record a deposit, withdrawal, share buy, or share sell."
                  else "Try adjusting your search or filter chips.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(filteredRecords, key = { it.id }) { record ->
              LedgerDetailCard(
                record = record,
                accountLabel =
                  if (state.accounts.size > 1) accountNamesById[record.accountId] ?: "" else "",
                currencySymbol = currency,
                onEdit = { onEditRecord(record) },
                onDelete = { pendingDelete = record },
                modifier = Modifier.animateItem(),
              )
            }
          }
        }
      } else {
        if (filteredHoldings.isEmpty()) {
          Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.AccountBalanceWallet,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp),
              )
              Text(
                text =
                  if (analytics.holdings.isEmpty()) "No active share holdings"
                  else "No matching holdings",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text =
                  if (analytics.holdings.isEmpty())
                    "Buy a stock to track its latest market price and profit/loss here."
                  else "Try adjusting your search or profit/loss filter chips.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          val totalCost = analytics.investedCostBasis
          val totalVal = analytics.currentHoldingsValue
          val totalUnrealized = analytics.unrealizedPnL
          val totalUnrealizedPct =
            if (totalCost > 0.000001) (totalUnrealized / totalCost) * 100.0 else 0.0
          val summaryPnLColor =
            when {
              totalUnrealized > 0.005 -> financial.gain
              totalUnrealized < -0.005 -> financial.loss
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item(key = "ledger_holdings_summary") {
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().testTag("ledger_holdings_summary_card"),
              ) {
                Column(
                  modifier = Modifier.padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column {
                      Text(
                        text = "Holdings Valuation (Latest Price)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Text(
                        text = FormatUtils.formatCurrency(totalVal, currency),
                        style = MaterialTheme.typography.titleLarge.tabularMono(),
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    OutlinedButton(
                      onClick = onRefreshHeldQuotes,
                      enabled = !isRefreshingQuotes,
                      shape = RoundedCornerShape(100.dp),
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                      modifier = Modifier.testTag("ledger_refresh_quotes_button"),
                    ) {
                      if (isRefreshingQuotes) {
                        CircularProgressIndicator(
                          modifier = Modifier.size(14.dp),
                          strokeWidth = 2.dp,
                        )
                      } else {
                        Icon(
                          imageVector = Icons.Rounded.Refresh,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                        )
                      }
                      Spacer(modifier = Modifier.size(6.dp))
                      Text("Latest Prices", style = MaterialTheme.typography.labelMedium)
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column {
                      Text(
                        text = "Total Cost",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Text(
                        text = FormatUtils.formatCurrency(totalCost, currency),
                        style = MaterialTheme.typography.bodyMedium.tabularMono(),
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                      Text(
                        text = "Total Unrealized P/L",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      Text(
                        text =
                          "${
                            FormatUtils.formatCurrency(totalUnrealized, currency, showSign = true)
                          } (${FormatUtils.formatPercent(totalUnrealizedPct)})",
                        style = MaterialTheme.typography.bodyMedium.tabularMono(),
                        fontWeight = FontWeight.Bold,
                        color = summaryPnLColor,
                      )
                    }
                  }
                }
              }
            }

            items(filteredHoldings, key = { it.key }) { holding ->
              LedgerHoldingPnLCard(
                holding = holding,
                currencySymbol = currency,
                onUpdatePrice = { onUpdateHoldingPrice(holding) },
                onSell = { onSellHolding(holding) },
                modifier = Modifier.animateItem(),
              )
            }
          }
        }
      }
    }
  }

  pendingDelete?.let { record ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      shape = RoundedCornerShape(28.dp),
      title = { Text("Delete Record?") },
      text = {
        Text(
          "This will remove the ${record.recordType.label} record${
            if (record.symbol.isNotBlank()) " for ${record.symbol}" else ""
          } and recalculate your portfolio balance and equity."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteRecord(record)
            pendingDelete = null
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          shape = RoundedCornerShape(100.dp),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LedgerDetailCard(
  record: LedgerRecord,
  accountLabel: String = "",
  currencySymbol: String,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val financial = StockFolioThemeTokens.financial
  val type = record.recordType
  val impact = record.netCashImpact
  val impactColor = if (impact >= 0.0) financial.gain else financial.loss

  val badgeBg =
    when (type) {
      RecordType.DEPOSIT -> MaterialTheme.colorScheme.primaryContainer
      RecordType.WITHDRAWAL -> MaterialTheme.colorScheme.secondaryContainer
      RecordType.BUY -> financial.gainContainer
      RecordType.SELL -> MaterialTheme.colorScheme.tertiaryContainer
    }
  val badgeFg =
    when (type) {
      RecordType.DEPOSIT -> MaterialTheme.colorScheme.onPrimaryContainer
      RecordType.WITHDRAWAL -> MaterialTheme.colorScheme.onSecondaryContainer
      RecordType.BUY -> financial.onGainContainer
      RecordType.SELL -> MaterialTheme.colorScheme.onTertiaryContainer
    }
  val icon =
    when (type) {
      RecordType.DEPOSIT -> Icons.Rounded.ArrowDownward
      RecordType.WITHDRAWAL -> Icons.Rounded.ArrowUpward
      RecordType.BUY -> Icons.Rounded.ShoppingBag
      RecordType.SELL -> Icons.Rounded.Sell
    }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(22.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Box(
          modifier = Modifier.size(44.dp).clip(CircleShape).background(badgeBg),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = type.label,
            tint = badgeFg,
            modifier = Modifier.size(22.dp),
          )
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Text(
              text =
                if (record.symbol.isNotBlank()) "${type.label} ${record.symbol}"
                else type.label,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f).padding(end = 8.dp),
            )

            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = FormatUtils.formatCurrency(impact, currencySymbol, showSign = true),
                style = MaterialTheme.typography.titleMedium.tabularMono(),
                fontWeight = FontWeight.Bold,
                color = impactColor,
              )
              Text(
                text = "Cash Impact",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          // Market, Execution Board & Category badges placed cleanly at the bottom of the activity name
          val hasTags =
            record.marketType.isNotBlank() ||
              record.tradeMarketBoard.isNotBlank() ||
              record.shareCategory.isNotBlank()
          if (hasTags) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (record.marketType.isNotBlank()) {
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  shape = RoundedCornerShape(100.dp),
                ) {
                  Text(
                    text = record.marketType,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
              if (record.tradeMarketBoard.isNotBlank()) {
                Surface(
                  color = MaterialTheme.colorScheme.tertiaryContainer,
                  shape = RoundedCornerShape(100.dp),
                ) {
                  Text(
                    text = record.tradeMarketBoard,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
              if (record.shareCategory.isNotBlank()) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = RoundedCornerShape(100.dp),
                  modifier = Modifier.testTag("ledger_record_category_${record.id}"),
                ) {
                  Text(
                    text = "Cat ${record.shareCategory}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
            }
          }

          Text(
            text =
              if (accountLabel.isNotBlank())
                "${FormatUtils.formatDateTime(record.tradeTimestampMillis)} • $accountLabel"
              else FormatUtils.formatDateTime(record.tradeTimestampMillis),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (type == RecordType.BUY || type == RecordType.SELL) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text(
                text = "Qty × Price",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text =
                  "${FormatUtils.formatQuantity(record.quantity)} × ${
                    FormatUtils.formatCurrency(record.pricePerShare, currencySymbol)
                  }",
                style = MaterialTheme.typography.bodyMedium.tabularMono(),
                fontWeight = FontWeight.SemiBold,
              )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = "Share Total",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = FormatUtils.formatCurrency(record.grossTotal, currencySymbol),
                style = MaterialTheme.typography.bodyMedium.tabularMono(),
                fontWeight = FontWeight.SemiBold,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text =
                  if (record.feePercent > 0.0)
                    "Fee (${FormatUtils.formatQuantity(record.feePercent)}%)"
                  else "Fee",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = FormatUtils.formatCurrency(record.fee, currencySymbol),
                style = MaterialTheme.typography.bodyMedium.tabularMono(),
                color = financial.feeAccent,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }

      if (record.note.isNotBlank()) {
        Text(
          text = record.note,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onEdit,
          modifier = Modifier.size(48.dp).testTag("edit_record_${record.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = "Edit record",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.size(48.dp).testTag("delete_record_${record.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = "Delete record",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LedgerHoldingPnLCard(
  holding: HoldingPosition,
  currencySymbol: String,
  onUpdatePrice: () -> Unit,
  onSell: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val financial = StockFolioThemeTokens.financial
  val pnlColor =
    when {
      holding.isInProfit -> financial.gain
      holding.isInLoss -> financial.loss
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  val statusLabel =
    when {
      holding.isInProfit -> "PROFIT"
      holding.isInLoss -> "LOSS"
      else -> "EVEN"
    }
  val statusBg =
    when {
      holding.isInProfit -> financial.gainContainer
      holding.isInLoss -> financial.lossContainer
      else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
  val statusFg =
    when {
      holding.isInProfit -> financial.onGainContainer
      holding.isInLoss -> financial.onLossContainer
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(22.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .animateContentSize()
        .clip(RoundedCornerShape(22.dp))
        .clickable(onClick = onUpdatePrice)
        .testTag("ledger_holding_card_${holding.symbol}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.size(44.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = holding.symbol.take(4),
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Text(
              text = holding.symbol,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f).padding(end = 8.dp),
            )

            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = FormatUtils.formatCurrency(holding.marketValue, currencySymbol),
                style = MaterialTheme.typography.titleMedium.tabularMono(),
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  "${
                    FormatUtils.formatCurrency(holding.unrealizedPnL, currencySymbol, showSign = true)
                  } (${FormatUtils.formatPercent(holding.unrealizedPnLPct)})",
                style = MaterialTheme.typography.labelMedium.tabularMono(),
                fontWeight = FontWeight.Bold,
                color = pnlColor,
              )
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (holding.marketType.isNotBlank()) {
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(100.dp),
              ) {
                Text(
                  text = holding.marketType,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
            if (holding.shareCategory.isNotBlank()) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(100.dp),
              ) {
                Text(
                  text = "Cat ${holding.shareCategory}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
            Surface(color = statusBg, shape = RoundedCornerShape(100.dp)) {
              Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = statusFg,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
        }
      }

      Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Qty & Cost",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text =
                  "${FormatUtils.formatQuantity(holding.sharesHeld)} sh • ${
                    FormatUtils.formatCurrency(holding.totalCostBasis, currencySymbol)
                  }",
                style = MaterialTheme.typography.bodyMedium.tabularMono(),
                fontWeight = FontWeight.SemiBold,
              )
            }
            Column(
              modifier = Modifier.weight(1f),
              horizontalAlignment = Alignment.End,
            ) {
              Text(
                text = "Buy Price",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = FormatUtils.formatCurrency(holding.avgBuyPrice, currencySymbol),
                style = MaterialTheme.typography.bodyMedium.tabularMono(),
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (holding.manualCurrentPrice != null) "Custom Price" else "Latest Price",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = FormatUtils.formatCurrency(holding.effectivePrice, currencySymbol),
                style = MaterialTheme.typography.bodyMedium.tabularMono(),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Column(
              modifier = Modifier.weight(1f).testTag("ledger_holding_unrealized_${holding.symbol}"),
              horizontalAlignment = Alignment.End,
            ) {
              Text(
                text = "Unrealized P/L",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text =
                  "${
                    FormatUtils.formatCurrency(holding.unrealizedPnL, currencySymbol, showSign = true)
                  } (${FormatUtils.formatPercent(holding.unrealizedPnLPct)})",
                style = MaterialTheme.typography.bodyMedium.tabularMono(),
                fontWeight = FontWeight.Bold,
                color = pnlColor,
              )
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextButton(
          onClick = onUpdatePrice,
          modifier = Modifier.testTag("ledger_edit_price_${holding.symbol}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = "Update ${holding.symbol} price",
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.size(6.dp))
          Text("Edit Price", style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
          onClick = onSell,
          shape = RoundedCornerShape(100.dp),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
          modifier = Modifier.height(38.dp).testTag("ledger_sell_holding_${holding.symbol}"),
        ) {
          Text("Sell", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}
