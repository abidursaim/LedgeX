package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.input.KeyboardCapitalization
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.model.AppThemeStyle
import com.example.model.HistoricalPriceBar
import com.example.model.HoldingPnLFilter
import com.example.model.HoldingPosition
import com.example.model.LedgerRecord
import com.example.model.RecordType
import com.example.model.StockCatalogItem
import com.example.ui.FormatUtils
import com.example.ui.PortfolioDashboardState
import com.example.ui.components.AppAssistChip
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilledTonalButton
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppHorizontalDivider
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTextButton
import com.example.ui.components.BrokerageAccountFilterStrip
import com.example.ui.components.EquityCurveChart
import com.example.ui.components.StockDetailInspectDialog
import com.example.ui.components.adaptiveClickable
import com.example.ui.components.adaptiveFluentRimBrush
import com.example.ui.components.adaptivePillShape
import com.example.ui.components.adaptiveShape
import com.example.ui.components.komiHardShadow
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.LedgexThemeTokens
import com.example.ui.theme.tabularMono

@Composable
fun OverviewScreen(
  state: PortfolioDashboardState,
  isRefreshingQuotes: Boolean,
  homeLookupQuery: String = "",
  homeLookupResults: List<StockCatalogItem> = emptyList(),
  homeLookupExchange: String = "",
  inspectedHistory: List<HistoricalPriceBar> = emptyList(),
  isLoadingSecurityDetail: Boolean = false,
  securityDetailNote: String? = null,
  onSelectAccount: (String) -> Unit = {},
  onHomeLookupQueryChange: (String) -> Unit = {},
  onHomeLookupExchangeChange: (String) -> Unit = {},
  onInspectSecurity: (exchangeCode: String, symbol: String, fetchRemote: Boolean) -> Unit = { _, _, _ -> },
  onSelectCatalogStockForBuy: (StockCatalogItem) -> Unit = {},
  onQuickAction: (RecordType) -> Unit,
  onSellHolding: (HoldingPosition) -> Unit,
  onUpdateHoldingPrice: (HoldingPosition) -> Unit,
  onViewAllLedger: () -> Unit,
  onOpenAnalytics: () -> Unit,
  onOpenMarketsDb: () -> Unit,
  onOpenMarketTerms: () -> Unit = {},
  onOpenAiAdvisor: () -> Unit = {},
  onRefreshHeldQuotes: () -> Unit,
  onEditRecord: (LedgerRecord) -> Unit,
  isFloatingNavbar: Boolean = false,
  onScrolledChanged: (Boolean) -> Unit = {},
  onBarVisibilityChange: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val analytics = state.analytics
  val currency = state.settings.currencySymbol
  val financial = LedgexThemeTokens.financial
  val recentRecords = state.records.take(4)
  val activeAccountName =
    state.accounts.firstOrNull { it.id == state.selectedAccountId }?.name
  var inspectedStock by remember { mutableStateOf<StockCatalogItem?>(null) }
  var holdingFilter by remember { mutableStateOf(HoldingPnLFilter.ALL) }
  val listState = rememberLazyListState()
  val isScrolled by remember {
    derivedStateOf {
      listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
    }
  }
  LaunchedEffect(isScrolled) { onScrolledChanged(isScrolled) }

  LaunchedEffect(listState) {
    var prevIndex = listState.firstVisibleItemIndex
    var prevOffset = listState.firstVisibleItemScrollOffset
    var accumulatedDelta = 0
    snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
      .distinctUntilChanged()
      .collect { (index, offset) ->
        if (index == 0 && offset < 24) {
          accumulatedDelta = 0
          onBarVisibilityChange(true)
        } else {
          val rawDelta =
            when {
              index > prevIndex -> 36
              index < prevIndex -> -36
              else -> offset - prevOffset
            }
          accumulatedDelta =
            if ((accumulatedDelta > 0 && rawDelta < 0) || (accumulatedDelta < 0 && rawDelta > 0)) {
              rawDelta
            } else {
              accumulatedDelta + rawDelta
            }
          if (accumulatedDelta > 28) {
            onBarVisibilityChange(false)
            accumulatedDelta = 0
          } else if (accumulatedDelta < -28) {
            onBarVisibilityChange(true)
            accumulatedDelta = 0
          }
        }
        prevIndex = index
        prevOffset = offset
      }
  }

  val profitHoldingsCount = remember(analytics.holdings) { analytics.holdings.count { it.isInProfit } }
  val lossHoldingsCount = remember(analytics.holdings) { analytics.holdings.count { it.isInLoss } }
  val filteredHoldings =
    remember(analytics.holdings, holdingFilter) {
      when (holdingFilter) {
        HoldingPnLFilter.ALL -> analytics.holdings
        HoldingPnLFilter.PROFIT -> analytics.holdings.filter { it.isInProfit }
        HoldingPnLFilter.LOSS -> analytics.holdings.filter { it.isInLoss }
      }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      state = listState,
      modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
      contentPadding =
        PaddingValues(
          start = 16.dp,
          end = 16.dp,
          top = 12.dp,
          bottom = if (isFloatingNavbar) 136.dp else 104.dp,
        ),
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

      // Hero Equity Card (Wealthfolio-inspired)
      item {
        val tokens = LocalDesignTokens.current
        val heroShape =
          adaptiveShape(materialCorner = 28.dp, fluentCorner = 8.dp)
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .let { base ->
                if (tokens.style == AppThemeStyle.KOMI) {
                  base.komiHardShadow(offsetDp = tokens.hardShadowOffsetDp, cornerRadius = 2.dp)
                } else base
              }
              .clip(heroShape)
              .let { base ->
                when (tokens.style) {
                  AppThemeStyle.FLUENT -> base.border(BorderStroke(1.dp, adaptiveFluentRimBrush()), heroShape)
                  AppThemeStyle.KOMI -> base.border(BorderStroke(1.5.dp, tokens.solidBorderColor), heroShape)
                  else -> base
                }
              }
              .background(Brush.linearGradient(listOf(financial.heroStart, financial.heroEnd)))
              .adaptiveClickable { onOpenAnalytics() }
              .padding(22.dp)
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Top,
            ) {
              Column {
                Text(
                  text =
                    if (activeAccountName != null) "${activeAccountName.uppercase()} • EQUITY"
                    else "TOTAL EQUITY",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.72f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = FormatUtils.formatCurrency(analytics.totalEquity, currency),
                  style = MaterialTheme.typography.displayMedium.tabularMono(),
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
              }

              val isPositive = analytics.totalNetPnL >= 0.0
              val pillShape = adaptivePillShape()
              Surface(
                color =
                  if (isPositive) Color(0xFF5CE0A8).copy(alpha = 0.18f)
                  else Color(0xFFFF7D7D).copy(alpha = 0.20f),
                shape = pillShape,
                modifier =
                  Modifier.clip(pillShape).adaptiveClickable { onOpenAnalytics() }.testTag("hero_pnl_pill"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector =
                      if (isPositive) Icons.AutoMirrored.Rounded.TrendingUp
                      else Icons.AutoMirrored.Rounded.TrendingDown,
                    contentDescription = null,
                    tint = if (isPositive) Color(0xFF5CE0A8) else Color(0xFFFF9696),
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text =
                      "${
                        FormatUtils.formatCurrency(analytics.totalNetPnL, currency, showSign = true)
                      } (${FormatUtils.formatPercent(analytics.netReturnPct)})",
                    style = MaterialTheme.typography.labelMedium.tabularMono(),
                    color = if (isPositive) Color(0xFFA7F3D0) else Color(0xFFFFCCCC),
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }

            EquityCurveChart(
              points = analytics.equityCurve,
              currencySymbol = currency,
              lineColor = Color(0xFF5CE0A8),
              baselineColor = Color(0xFFF6BE5B),
              labelColor = Color.White,
              showBaseline = true,
            )
          }
        }
      }

      // Offline / Markets / Terms Quick Status Strip
      item {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          AppAssistChip(
            onClick = onOpenAiAdvisor,
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
            },
            label = {
              Text(
                text = "AI Advisor",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
              )
            },
            modifier = Modifier.testTag("overview_ai_advisor_chip"),
          )

          AppAssistChip(
            onClick = onOpenMarketsDb,
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Storage,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            label = {
              Text(
                text =
                  if (state.totalCatalogCount > 0) "Offline DB: ${state.totalCatalogCount}"
                  else "Pull Stock DBs",
                style = MaterialTheme.typography.labelMedium,
              )
            },
            modifier = Modifier.testTag("overview_markets_db_chip"),
          )

          AppAssistChip(
            onClick = onOpenMarketTerms,
            leadingIcon = {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            label = {
              Text(
                text = "Market Terms",
                style = MaterialTheme.typography.labelMedium,
              )
            },
            modifier = Modifier.testTag("overview_market_terms_chip"),
          )

          if (state.exchanges.isNotEmpty() || analytics.holdings.isNotEmpty()) {
            AppAssistChip(
              onClick = onRefreshHeldQuotes,
              enabled = !isRefreshingQuotes,
              leadingIcon = {
                if (isRefreshingQuotes) {
                  CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                } else {
                  Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              },
              label = {
                Text(
                  text = if (isRefreshingQuotes) "Syncing DBs..." else "Refresh DBs",
                  style = MaterialTheme.typography.labelMedium,
                )
              },
              modifier = Modifier.testTag("overview_refresh_quotes_chip"),
            )
          }
        }
      }

      // Expressive Quick Action Dock
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          QuickActionPill(
            label = "Deposit",
            icon = Icons.Rounded.ArrowDownward,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            onClick = { onQuickAction(RecordType.DEPOSIT) },
            modifier = Modifier.weight(1f).testTag("quick_deposit_button"),
          )
          QuickActionPill(
            label = "Withdraw",
            icon = Icons.Rounded.ArrowUpward,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            onClick = { onQuickAction(RecordType.WITHDRAWAL) },
            modifier = Modifier.weight(1f).testTag("quick_withdraw_button"),
          )
          QuickActionPill(
            label = "Buy",
            icon = Icons.Rounded.ShoppingBag,
            containerColor = financial.gainContainer,
            contentColor = financial.onGainContainer,
            onClick = { onQuickAction(RecordType.BUY) },
            modifier = Modifier.weight(1f).testTag("quick_buy_button"),
          )
          QuickActionPill(
            label = "Sell",
            icon = Icons.Rounded.Sell,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            onClick = { onQuickAction(RecordType.SELL) },
            modifier = Modifier.weight(1f).testTag("quick_sell_button"),
          )
        }
      }

      // Quick Stock Lookup Card (Home Tab)
      item {
        HomeQuickLookupCard(
          totalCatalogCount = state.totalCatalogCount,
          exchanges = state.exchanges.map { it.code },
          currencySymbol = currency,
          query = homeLookupQuery,
          selectedExchange = homeLookupExchange,
          results = homeLookupResults,
          onQueryChange = onHomeLookupQueryChange,
          onExchangeChange = onHomeLookupExchangeChange,
          onOpenMarketsDb = onOpenMarketsDb,
          onInspectStock = { item, fetchRemote ->
            inspectedStock = item
            onInspectSecurity(item.exchangeCode, item.symbol, fetchRemote)
          },
          onBuyStock = onSelectCatalogStockForBuy,
        )
      }

      // 2x2 Key Metrics Bento Grid
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            MetricTile(
              title = "Cash Balance",
              value = FormatUtils.formatCurrency(analytics.cashBalance, currency),
              subtitle = "Net deposits ${FormatUtils.formatCompactCurrency(analytics.netDeposits, currency)}",
              accentColor = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            MetricTile(
              title = "Buying Power",
              value = FormatUtils.formatCurrency(analytics.buyingPower, currency),
              subtitle = "Available to deploy",
              accentColor = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.weight(1f),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            MetricTile(
              title = "Holdings Value",
              value = FormatUtils.formatCurrency(analytics.currentHoldingsValue, currency),
              subtitle = "Cost ${FormatUtils.formatCompactCurrency(analytics.investedCostBasis, currency)}",
              accentColor = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.weight(1f),
            )
            val pnlColor = if (analytics.totalNetPnL >= 0.0) financial.gain else financial.loss
            MetricTile(
              title = "Total P/L",
              value = FormatUtils.formatCurrency(analytics.totalNetPnL, currency, showSign = true),
              subtitle = "Fees ${FormatUtils.formatCompactCurrency(analytics.totalFees, currency)}",
              accentColor = pnlColor,
              valueColor = pnlColor,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Empty state onboarding card if no records yet
      if (state.records.isEmpty()) {
        item {
          AppCard(
            materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            materialShape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(56.dp)
                    .clip(adaptiveShape(50.dp, fluentCorner = 8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.AccountBalanceWallet,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(28.dp),
                )
              }
              Text(
                text = "Start Your Stock Ledger",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  "Record a cash deposit first, then log stock buys and sells with custom market types, categories (A, B, C, N, Z), and fees.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              AppOutlinedButton(
                onClick = { onQuickAction(RecordType.DEPOSIT) },
                modifier = Modifier.testTag("empty_add_deposit_button"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("Add First Deposit")
              }
            }
          }
        }
      }

      // Active Holdings Section
      if (analytics.holdings.isNotEmpty()) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Active Holdings (${analytics.holdings.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              AppTextButton(
                onClick = onOpenAnalytics,
                modifier = Modifier.testTag("overview_analytics_link"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Insights,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text("Analyze")
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AppFilterChip(
                selected = holdingFilter == HoldingPnLFilter.ALL,
                onClick = { holdingFilter = HoldingPnLFilter.ALL },
                label = { Text("All (${analytics.holdings.size})") },
                modifier = Modifier.testTag("overview_holding_filter_all"),
              )
              AppFilterChip(
                selected = holdingFilter == HoldingPnLFilter.PROFIT,
                onClick = {
                  holdingFilter =
                    if (holdingFilter == HoldingPnLFilter.PROFIT) HoldingPnLFilter.ALL
                    else HoldingPnLFilter.PROFIT
                },
                label = { Text("Profit ($profitHoldingsCount)") },
                modifier = Modifier.testTag("overview_holding_filter_profit"),
              )
              AppFilterChip(
                selected = holdingFilter == HoldingPnLFilter.LOSS,
                onClick = {
                  holdingFilter =
                    if (holdingFilter == HoldingPnLFilter.LOSS) HoldingPnLFilter.ALL
                    else HoldingPnLFilter.LOSS
                },
                label = { Text("Loss ($lossHoldingsCount)") },
                modifier = Modifier.testTag("overview_holding_filter_loss"),
              )
            }
          }
        }

        if (filteredHoldings.isEmpty()) {
          item {
            AppCard(
              materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              materialShape = RoundedCornerShape(20.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text =
                  when (holdingFilter) {
                    HoldingPnLFilter.PROFIT -> "No active holdings currently in profit."
                    HoldingPnLFilter.LOSS -> "No active holdings currently in loss."
                    HoldingPnLFilter.ALL -> "No active holdings."
                  },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
              )
            }
          }
        } else {
          items(filteredHoldings, key = { it.key }) { holding ->
            HoldingCard(
              holding = holding,
              currencySymbol = currency,
              onUpdatePrice = { onUpdateHoldingPrice(holding) },
              onSell = { onSellHolding(holding) },
            )
          }
        }
      }

      // Recent Records Preview
      if (recentRecords.isNotEmpty()) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Recent Ledger",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            AppTextButton(
              onClick = onViewAllLedger,
              modifier = Modifier.testTag("view_all_ledger_button"),
            ) {
              Text("View All")
              Spacer(modifier = Modifier.size(4.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }

        items(recentRecords, key = { it.id }) { record ->
          LedgerSummaryRow(
            record = record,
            currencySymbol = currency,
            onClick = { onEditRecord(record) },
          )
        }
      }
    }
  }

  inspectedStock?.let { initialItem ->
    val liveItem =
      homeLookupResults.firstOrNull {
        it.exchangeCode == initialItem.exchangeCode && it.symbol == initialItem.symbol
      } ?: initialItem
    StockDetailInspectDialog(
      item = liveItem,
      currencySymbol = currency,
      inspectedHistory = inspectedHistory,
      isLoadingSecurityDetail = isLoadingSecurityDetail,
      securityDetailNote = securityDetailNote,
      onFetchDetailsAndHistory = { onInspectSecurity(liveItem.exchangeCode, liveItem.symbol, true) },
      onBuy = { chosen ->
        inspectedStock = null
        onSelectCatalogStockForBuy(chosen)
      },
      onDismiss = { inspectedStock = null },
    )
  }
}

@Composable
private fun HomeQuickLookupCard(
  totalCatalogCount: Int,
  exchanges: List<String>,
  currencySymbol: String,
  query: String,
  selectedExchange: String,
  results: List<StockCatalogItem>,
  onQueryChange: (String) -> Unit,
  onExchangeChange: (String) -> Unit,
  onOpenMarketsDb: () -> Unit,
  onInspectStock: (StockCatalogItem, fetchRemote: Boolean) -> Unit,
  onBuyStock: (StockCatalogItem) -> Unit,
) {
  val financial = LedgexThemeTokens.financial
  val filteredResults =
    remember(results, selectedExchange) {
      val list =
        if (selectedExchange.isBlank()) results
        else results.filter { it.exchangeCode.equals(selectedExchange, ignoreCase = true) }
      list.take(6)
    }
  val cleanQuery = query.trim().uppercase()

  AppCard(
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    materialShape = RoundedCornerShape(24.dp),
    modifier = Modifier.fillMaxWidth().animateContentSize().testTag("home_quick_lookup_card"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "Quick Stock Lookup",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        AppTextButton(
          onClick = onOpenMarketsDb,
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
          modifier = Modifier.testTag("home_lookup_open_db_button"),
        ) {
          Text(
            text = if (totalCatalogCount > 0) "Browse ($totalCatalogCount)" else "Pull DB",
            style = MaterialTheme.typography.labelMedium,
          )
          Spacer(modifier = Modifier.size(4.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
          )
        }
      }

      OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("Search symbol or company (e.g. BEXIMCO, GP)...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(
              onClick = { onQueryChange("") },
              modifier = Modifier.testTag("home_quick_lookup_clear"),
            ) {
              Icon(Icons.Rounded.Close, contentDescription = "Clear lookup")
            }
          }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        shape = adaptivePillShape(),
        modifier = Modifier.fillMaxWidth().testTag("home_quick_lookup_input"),
      )

      if (query.isNotBlank()) {
        if (exchanges.size > 1) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            AppFilterChip(
              selected = selectedExchange.isBlank(),
              onClick = { onExchangeChange("") },
              label = { Text("All") },
            )
            exchanges.forEach { ex ->
              AppFilterChip(
                selected = selectedExchange.equals(ex, ignoreCase = true),
                onClick = {
                  onExchangeChange(if (selectedExchange.equals(ex, ignoreCase = true)) "" else ex)
                },
                label = { Text(ex) },
              )
            }
          }
        }

        if (filteredResults.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            filteredResults.forEachIndexed { index, item ->
              if (index > 0) {
                AppHorizontalDivider(
                  materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
              }
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(adaptiveShape(12.dp, fluentCorner = 6.dp))
                    .adaptiveClickable { onInspectStock(item, false) }
                    .padding(horizontal = 4.dp, vertical = 10.dp)
                    .testTag("home_lookup_result_${item.exchangeCode}_${item.symbol}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = adaptiveShape(10.dp, fluentCorner = 4.dp),
                  modifier = Modifier.size(38.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = item.symbol.take(4),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                  }
                }

                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text(
                      text = item.symbol,
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    Surface(
                      color = MaterialTheme.colorScheme.secondaryContainer,
                      shape = adaptivePillShape(),
                    ) {
                      Text(
                        text =
                          if (item.shareCategory.isNotBlank())
                            "${item.exchangeCode} • ${item.shareCategory}"
                          else item.exchangeCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                      )
                    }
                  }
                  Text(
                    text =
                      buildString {
                        append(item.companyName)
                        if (!item.sector.isNullOrBlank()) {
                          append(" • ")
                          append(item.sector)
                        }
                      },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                Column(horizontalAlignment = Alignment.End) {
                  val price = item.resolvedPrice
                  Text(
                    text =
                      if (price != null) FormatUtils.formatCurrency(price, currencySymbol)
                      else "--",
                    style = MaterialTheme.typography.titleSmall.tabularMono(),
                    fontWeight = FontWeight.Bold,
                  )
                  val chg = item.changePctNullable ?: item.changePct.takeIf { it != 0.0 }
                  if (chg != null) {
                    Text(
                      text = FormatUtils.formatPercent(chg),
                      style = MaterialTheme.typography.labelSmall.tabularMono(),
                      color = if (chg >= 0.0) financial.gain else financial.loss,
                    )
                  }
                }

                AppFilledTonalButton(
                  onClick = { onBuyStock(item) },
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  modifier = Modifier.minimumInteractiveComponentSize().height(34.dp),
                ) {
                  Text("Buy", style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
        } else {
          val targetEx = selectedExchange.ifBlank { "DSE" }
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = adaptiveShape(14.dp, fluentCorner = 6.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text =
                    if (totalCatalogCount == 0) "Offline stock DB not pulled yet"
                    else "No offline match for \"$cleanQuery\"",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text =
                    if (totalCatalogCount == 0) "Pull DSE/CSE once or fetch \"$cleanQuery\" live."
                    else "Try another symbol or fetch \"$cleanQuery\" directly from $targetEx.",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(modifier = Modifier.size(8.dp))
              if (cleanQuery.length in 2..15 && cleanQuery.none { it.isWhitespace() }) {
                AppFilledTonalButton(
                  onClick = {
                    val draft =
                      StockCatalogItem(
                        catalogId = "${targetEx}_$cleanQuery",
                        exchangeCode = targetEx,
                        symbol = cleanQuery,
                        companyName = cleanQuery,
                        shareCategory = "",
                        lastPrice = 0.0,
                        changePct = 0.0,
                        updatedAtMillis = System.currentTimeMillis(),
                        ltp = null,
                      )
                    onInspectStock(draft, true)
                  },
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  modifier = Modifier.testTag("home_lookup_fetch_live_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.CloudDownload,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(modifier = Modifier.size(4.dp))
                  Text("Fetch", style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickActionPill(
  label: String,
  icon: ImageVector,
  containerColor: Color,
  contentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AppCard(
    onClick = onClick,
    materialContainerColor = containerColor,
    materialContentColor = contentColor,
    materialShape = RoundedCornerShape(20.dp),
    tintColor = containerColor,
    fluentCornerRadius = 8.dp,
    modifier = modifier.height(68.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(20.dp))
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun MetricTile(
  title: String,
  value: String,
  subtitle: String,
  accentColor: Color,
  modifier: Modifier = Modifier,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
  AppCard(
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    materialShape = RoundedCornerShape(22.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accentColor))
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge.tabularMono(),
        fontWeight = FontWeight.Bold,
        color = valueColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun HoldingCard(
  holding: HoldingPosition,
  currencySymbol: String,
  onUpdatePrice: () -> Unit,
  onSell: () -> Unit,
) {
  val financial = LedgexThemeTokens.financial
  val isGain = holding.unrealizedPnL >= 0.0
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

  AppCard(
    onClick = onUpdatePrice,
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    materialShape = RoundedCornerShape(22.dp),
    modifier = Modifier.fillMaxWidth().animateContentSize(),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = adaptiveShape(14.dp, fluentCorner = 4.dp),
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
          Column {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = holding.symbol,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = adaptivePillShape(),
              ) {
                Text(
                  text = "${holding.marketType} • ${holding.shareCategory}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
              Surface(
                color = statusBg,
                shape = adaptivePillShape(),
              ) {
                Text(
                  text = statusLabel,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = statusFg,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
            Text(
              text =
                "${FormatUtils.formatQuantity(holding.sharesHeld)} sh • Cost ${
                  FormatUtils.formatCurrency(holding.totalCostBasis, currencySymbol)
                }",
              style = MaterialTheme.typography.bodySmall.tabularMono(),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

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
            color = pnlColor,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            "Avg ${FormatUtils.formatCurrency(holding.avgBuyPrice, currencySymbol)} → Mkt ${
              FormatUtils.formatCurrency(holding.effectivePrice, currencySymbol)
            }${if (holding.manualCurrentPrice != null) " (Custom)" else ""}",
          style = MaterialTheme.typography.labelSmall.tabularMono(),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          IconButton(
            onClick = onUpdatePrice,
            modifier = Modifier.testTag("edit_price_${holding.symbol}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = "Update ${holding.symbol} price",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
          AppOutlinedButton(
            onClick = onSell,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            modifier =
              Modifier.minimumInteractiveComponentSize()
                .height(36.dp)
                .testTag("sell_holding_${holding.symbol}"),
          ) {
            Text("Sell", style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    }
  }
}

@Composable
fun LedgerSummaryRow(
  record: LedgerRecord,
  currencySymbol: String,
  onClick: () -> Unit,
) {
  val financial = LedgexThemeTokens.financial
  val type = record.recordType
  val impact = record.netCashImpact
  val impactColor = if (impact >= 0.0) financial.gain else financial.loss

  val title =
    when (type) {
      RecordType.DEPOSIT -> "Cash Deposit"
      RecordType.WITHDRAWAL -> "Cash Withdrawal"
      RecordType.BUY -> "Buy ${record.symbol}"
      RecordType.SELL -> "Sell ${record.symbol}"
    }
  val subtitle =
    when (type) {
      RecordType.DEPOSIT, RecordType.WITHDRAWAL ->
        record.note.ifBlank { FormatUtils.formatDate(record.tradeTimestampMillis) }
      RecordType.BUY, RecordType.SELL ->
        "${FormatUtils.formatQuantity(record.quantity)} × ${
          FormatUtils.formatCurrency(record.pricePerShare, currencySymbol)
        } • ${record.marketType} (${record.shareCategory})"
    }

  AppCard(
    onClick = onClick,
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    materialShape = RoundedCornerShape(18.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      val badgeColor =
        when (type) {
          RecordType.DEPOSIT -> MaterialTheme.colorScheme.primaryContainer
          RecordType.WITHDRAWAL -> MaterialTheme.colorScheme.secondaryContainer
          RecordType.BUY -> financial.gainContainer
          RecordType.SELL -> MaterialTheme.colorScheme.tertiaryContainer
        }
      val iconTint =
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

      Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).background(badgeColor),
        contentAlignment = Alignment.Center,
      ) {
        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = FormatUtils.formatCurrency(impact, currencySymbol, showSign = true),
          style = MaterialTheme.typography.titleSmall.tabularMono(),
          fontWeight = FontWeight.Bold,
          color = impactColor,
        )
        if (record.fee > 0.0) {
          Text(
            text = "Fee ${FormatUtils.formatCurrency(record.fee, currencySymbol)}",
            style = MaterialTheme.typography.labelSmall.tabularMono(),
            color = financial.feeAccent,
          )
        }
      }
    }
  }
}
