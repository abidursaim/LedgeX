package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeStyle
import com.example.model.HoldingPnLFilter
import com.example.model.HoldingPosition
import com.example.model.LedgerRecord
import com.example.model.NavbarStyle
import com.example.model.RecordPnL
import com.example.model.RecordType
import com.example.ui.FormatUtils
import com.example.ui.PortfolioDashboardState
import com.example.ui.components.AppAlertDialog
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppHorizontalDivider
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppTextButton
import com.example.ui.components.BrokerageAccountFilterStrip
import com.example.ui.components.adaptiveClickable
import com.example.ui.components.adaptiveContainerBorder
import com.example.ui.components.adaptiveFluentRimBrush
import com.example.ui.components.adaptivePillShape
import com.example.ui.components.adaptiveShape
import com.example.ui.components.komiHardShadow
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.StockFolioThemeTokens
import com.example.ui.theme.tabularMono
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private enum class LedgerSubTab(val label: String) {
  ACTIVITY("Activity"),
  HOLDINGS("Holdings"),
}

private enum class ActivitySortOption(val label: String) {
  NEWEST_FIRST("Newest First"),
  OLDEST_FIRST("Oldest First"),
  HIGHEST_VALUE("Highest Value"),
  LOWEST_VALUE("Lowest Value"),
  HIGHEST_PROFIT("Highest Profit"),
  BIGGEST_LOSS("Biggest Loss"),
  SYMBOL_AZ("Symbol (A–Z)"),
  HIGHEST_FEE("Highest Fee"),
}

private enum class ActivityStatusFilter(val label: String) {
  ALL("All"),
  IN_PROFIT("In Profit"),
  IN_LOSS("In Loss"),
  OPENED("Opened (Buy)"),
  CLOSED("Closed (Sell)"),
}

private enum class HoldingsSortOption(val label: String) {
  HIGHEST_VALUE("Market Value"),
  HIGHEST_PROFIT("Highest Profit"),
  HIGHEST_RETURN_PCT("Best Return %"),
  BIGGEST_LOSS("Biggest Loss"),
  HIGHEST_COST("Highest Cost"),
  MOST_SHARES("Most Shares"),
  SYMBOL_AZ("Symbol (A–Z)"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LedgerScreen(
  state: PortfolioDashboardState,
  isRefreshingQuotes: Boolean = false,
  initialSubTabIndex: Int = 0,
  onSelectAccount: (String) -> Unit = {},
  onEditRecord: (LedgerRecord) -> Unit,
  onDeleteRecord: (LedgerRecord) -> Unit,
  onUpdateHoldingPrice: (HoldingPosition) -> Unit = {},
  onSellHolding: (HoldingPosition) -> Unit = {},
  onRefreshHeldQuotes: () -> Unit = {},
  isFloatingNavbar: Boolean = false,
  navbarStyle: NavbarStyle = NavbarStyle.NORMAL,
  fabBottomOffset: Dp = 0.dp,
  onBarVisibilityChange: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val pagerState =
    rememberPagerState(
      initialPage = initialSubTabIndex.coerceIn(0, LedgerSubTab.entries.lastIndex),
      pageCount = { LedgerSubTab.entries.size },
    )
  val selectedSubTab = LedgerSubTab.entries[pagerState.currentPage]
  var searchQuery by remember { mutableStateOf("") }

  LaunchedEffect(initialSubTabIndex) {
    val target = initialSubTabIndex.coerceIn(0, LedgerSubTab.entries.lastIndex)
    if (pagerState.currentPage != target) {
      pagerState.scrollToPage(target)
    }
  }

  // Activity filter & sort state
  var selectedTypeFilter by remember { mutableStateOf<RecordType?>(null) }
  var selectedActivityStatusFilter by remember { mutableStateOf(ActivityStatusFilter.ALL) }
  var activitySortOption by remember { mutableStateOf(ActivitySortOption.NEWEST_FIRST) }

  // Holdings filter & sort state
  var selectedHoldingPnLFilter by remember { mutableStateOf(HoldingPnLFilter.ALL) }
  var holdingsSortOption by remember { mutableStateOf(HoldingsSortOption.HIGHEST_VALUE) }

  // Shared Market & Category filters
  var selectedMarketFilter by remember { mutableStateOf<String?>(null) }
  var selectedCategoryFilter by remember { mutableStateOf<String?>(null) }

  // Dialog & scroll-collapse UI state
  var showFilterDialog by remember { mutableStateOf(false) }
  var forceSearchExpanded by remember { mutableStateOf(false) }
  var pendingDelete by remember { mutableStateOf<LedgerRecord?>(null) }

  val activityListState = rememberLazyListState()
  val holdingsListState = rememberLazyListState()
  val scope = rememberCoroutineScope()
  val searchFocusRequester = remember { FocusRequester() }

  val isScrolled by remember {
    derivedStateOf {
      val listState =
        if (selectedSubTab == LedgerSubTab.ACTIVITY) activityListState else holdingsListState
      listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36
    }
  }

  LaunchedEffect(pagerState.currentPage) {
    onBarVisibilityChange(true)
    val activeListState =
      if (pagerState.currentPage == 0) activityListState else holdingsListState
    var prevIndex = activeListState.firstVisibleItemIndex
    var prevOffset = activeListState.firstVisibleItemScrollOffset
    snapshotFlow { activeListState.firstVisibleItemIndex to activeListState.firstVisibleItemScrollOffset }
      .distinctUntilChanged()
      .collect { (idx, off) ->
        if (idx == 0 && off < 24) {
          onBarVisibilityChange(true)
        } else if (idx > prevIndex || (idx == prevIndex && off - prevOffset > 28)) {
          onBarVisibilityChange(false)
        } else if (idx < prevIndex || (idx == prevIndex && prevOffset - off > 28)) {
          onBarVisibilityChange(true)
        }
        prevIndex = idx
        prevOffset = off
      }
  }

  LaunchedEffect(isScrolled) {
    if (!isScrolled) {
      forceSearchExpanded = false
    }
  }

  LaunchedEffect(forceSearchExpanded) {
    if (forceSearchExpanded) {
      runCatching { searchFocusRequester.requestFocus() }
    }
  }

  val showTopSearchBar = !isScrolled || forceSearchExpanded || searchQuery.isNotBlank()
  val showFloatingSearchPill = isScrolled && !forceSearchExpanded && searchQuery.isBlank()

  val currency = state.settings.currencySymbol
  val analytics = state.analytics
  val financial = StockFolioThemeTokens.financial

  val accountNamesById =
    remember(state.accounts) { state.accounts.associate { it.id to it.name } }

  val closedKeys =
    remember(analytics.closedPositions) { analytics.closedPositions.map { it.key }.toSet() }

  val usedMarkets =
    remember(state.records, analytics.holdings) {
      (state.records.mapNotNull { it.marketType.takeIf(String::isNotBlank) } +
          analytics.holdings.mapNotNull { it.marketType.takeIf(String::isNotBlank) })
        .distinct()
        .sorted()
    }

  val usedCategories =
    remember(state.settings.categories, state.records, analytics.holdings) {
      (state.settings.categories +
          state.records.mapNotNull { it.shareCategory.takeIf(String::isNotBlank) } +
          analytics.holdings.mapNotNull { it.shareCategory.takeIf(String::isNotBlank) })
        .distinct()
    }

  val filteredRecords =
    remember(
      state.records,
      analytics.recordPnLById,
      searchQuery,
      selectedTypeFilter,
      selectedActivityStatusFilter,
      selectedMarketFilter,
      selectedCategoryFilter,
      activitySortOption,
    ) {
      val q = searchQuery.trim().lowercase()
      val filtered =
        state.records.filter { rec ->
          val pnl = analytics.recordPnLById[rec.id]
          val matchesType = selectedTypeFilter == null || rec.recordType == selectedTypeFilter
          val matchesStatus =
            when (selectedActivityStatusFilter) {
              ActivityStatusFilter.ALL -> true
              ActivityStatusFilter.IN_PROFIT -> pnl != null && pnl.amount > 0.005
              ActivityStatusFilter.IN_LOSS -> pnl != null && pnl.amount < -0.005
              ActivityStatusFilter.OPENED -> rec.recordType == RecordType.BUY
              ActivityStatusFilter.CLOSED -> rec.recordType == RecordType.SELL
            }
          val matchesMarket =
            selectedMarketFilter == null ||
              rec.marketType.equals(selectedMarketFilter, ignoreCase = true)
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
          matchesType && matchesStatus && matchesMarket && matchesCat && matchesQuery
        }

      when (activitySortOption) {
        ActivitySortOption.NEWEST_FIRST ->
          filtered.sortedByDescending { it.tradeTimestampMillis }
        ActivitySortOption.OLDEST_FIRST ->
          filtered.sortedBy { it.tradeTimestampMillis }
        ActivitySortOption.HIGHEST_VALUE ->
          filtered.sortedByDescending { kotlin.math.abs(it.netCashImpact) }
        ActivitySortOption.LOWEST_VALUE ->
          filtered.sortedBy { kotlin.math.abs(it.netCashImpact) }
        ActivitySortOption.HIGHEST_PROFIT ->
          filtered.sortedByDescending {
            analytics.recordPnLById[it.id]?.amount ?: Double.NEGATIVE_INFINITY
          }
        ActivitySortOption.BIGGEST_LOSS ->
          filtered.sortedBy {
            analytics.recordPnLById[it.id]?.amount ?: Double.POSITIVE_INFINITY
          }
        ActivitySortOption.SYMBOL_AZ ->
          filtered.sortedWith(
            compareBy<LedgerRecord>(
              { it.symbol.ifBlank { "ZZZZ" } },
              { -it.tradeTimestampMillis },
            )
          )
        ActivitySortOption.HIGHEST_FEE ->
          filtered.sortedByDescending { it.fee }
      }
    }

  val filteredHoldings =
    remember(
      analytics.holdings,
      searchQuery,
      selectedHoldingPnLFilter,
      selectedMarketFilter,
      selectedCategoryFilter,
      holdingsSortOption,
    ) {
      val q = searchQuery.trim().lowercase()
      val filtered =
        analytics.holdings.filter { holding ->
          val matchesPnL =
            when (selectedHoldingPnLFilter) {
              HoldingPnLFilter.ALL -> true
              HoldingPnLFilter.PROFIT -> holding.isInProfit
              HoldingPnLFilter.LOSS -> holding.isInLoss
            }
          val matchesMarket =
            selectedMarketFilter == null ||
              holding.marketType.equals(selectedMarketFilter, ignoreCase = true)
          val matchesCat =
            selectedCategoryFilter == null ||
              holding.shareCategory.equals(selectedCategoryFilter, ignoreCase = true)
          val matchesQuery =
            q.isEmpty() ||
              holding.symbol.lowercase().contains(q) ||
              holding.marketType.lowercase().contains(q) ||
              holding.shareCategory.lowercase().contains(q)
          matchesPnL && matchesMarket && matchesCat && matchesQuery
        }

      when (holdingsSortOption) {
        HoldingsSortOption.HIGHEST_VALUE -> filtered.sortedByDescending { it.marketValue }
        HoldingsSortOption.HIGHEST_PROFIT -> filtered.sortedByDescending { it.unrealizedPnL }
        HoldingsSortOption.HIGHEST_RETURN_PCT ->
          filtered.sortedByDescending { it.unrealizedPnLPct }
        HoldingsSortOption.BIGGEST_LOSS -> filtered.sortedBy { it.unrealizedPnL }
        HoldingsSortOption.HIGHEST_COST -> filtered.sortedByDescending { it.totalCostBasis }
        HoldingsSortOption.MOST_SHARES -> filtered.sortedByDescending { it.sharesHeld }
        HoldingsSortOption.SYMBOL_AZ -> filtered.sortedBy { it.symbol }
      }
    }

  val activeFilterCount =
    remember(
      selectedSubTab,
      selectedTypeFilter,
      selectedActivityStatusFilter,
      activitySortOption,
      selectedHoldingPnLFilter,
      holdingsSortOption,
      selectedMarketFilter,
      selectedCategoryFilter,
    ) {
      var count = 0
      if (selectedMarketFilter != null) count++
      if (selectedCategoryFilter != null) count++
      if (selectedSubTab == LedgerSubTab.ACTIVITY) {
        if (selectedTypeFilter != null) count++
        if (selectedActivityStatusFilter != ActivityStatusFilter.ALL) count++
        if (activitySortOption != ActivitySortOption.NEWEST_FIRST) count++
      } else {
        if (selectedHoldingPnLFilter != HoldingPnLFilter.ALL) count++
        if (holdingsSortOption != HoldingsSortOption.HIGHEST_VALUE) count++
      }
      count
    }

  val profitHoldingsCount =
    remember(analytics.holdings) { analytics.holdings.count { it.isInProfit } }
  val lossHoldingsCount =
    remember(analytics.holdings) { analytics.holdings.count { it.isInLoss } }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
      // Narrow, uncluttered header
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (state.accounts.size > 1) {
          BrokerageAccountFilterStrip(
            accounts = state.accounts,
            selectedAccountId = state.selectedAccountId,
            onSelectAccount = onSelectAccount,
          )
        }

        // Narrower sub-tab pill switcher: Activity vs Holdings
        val subTabOuterShape =
          adaptivePillShape(materialCorner = 100.dp, fluentCorner = 6.dp)
        val subTabInnerShape =
          adaptivePillShape(materialCorner = 100.dp, fluentCorner = 4.dp)
        val tokens = LocalDesignTokens.current
        val isFluentTabs = tokens.style == AppThemeStyle.FLUENT
        Surface(
          color =
            when (tokens.style) {
              AppThemeStyle.MATERIAL -> MaterialTheme.colorScheme.surfaceContainerHigh
              AppThemeStyle.FLUENT -> if (tokens.isDark) Color(0xFF282828) else Color(0xFFEAEAEA)
              AppThemeStyle.KOMI -> MaterialTheme.colorScheme.surfaceVariant
            },
          shape = subTabOuterShape,
          border =
            when (tokens.style) {
              AppThemeStyle.FLUENT ->
                BorderStroke(1.dp, if (tokens.isDark) Color(0xFF3A3A3A) else Color(0xFFDCDCDC))
              AppThemeStyle.KOMI -> BorderStroke(1.5.dp, tokens.solidBorderColor)
              AppThemeStyle.MATERIAL -> null
            },
          modifier = Modifier.fillMaxWidth().height(if (isFluentTabs) 40.dp else 36.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            LedgerSubTab.entries.forEachIndexed { tabIndex, tab ->
              val selected = selectedSubTab == tab
              val count =
                if (tab == LedgerSubTab.ACTIVITY) filteredRecords.size else filteredHoldings.size
              val pillBg by
                animateColorAsState(
                  targetValue =
                    if (selected) {
                      when (tokens.style) {
                        AppThemeStyle.MATERIAL -> MaterialTheme.colorScheme.primaryContainer
                        AppThemeStyle.FLUENT ->
                          if (tokens.isDark) Color(0xFF383838) else Color(0xFFFFFFFF)
                        AppThemeStyle.KOMI -> MaterialTheme.colorScheme.surface
                      }
                    } else Color.Transparent,
                  label = "ledgerTabBg",
                )
              val pillFg by
                animateColorAsState(
                  targetValue =
                    if (selected) {
                      if (tokens.style == AppThemeStyle.MATERIAL)
                        MaterialTheme.colorScheme.onPrimaryContainer
                      else MaterialTheme.colorScheme.onSurface
                    } else MaterialTheme.colorScheme.onSurfaceVariant,
                  label = "ledgerTabFg",
                )
              Box(
                modifier =
                  Modifier.weight(1f)
                    .fillMaxSize()
                    .let { base ->
                      if (isFluentTabs && selected) {
                        base.shadow(
                          elevation = 2.dp,
                          shape = subTabInnerShape,
                          clip = false,
                          ambientColor = Color.Black.copy(alpha = 0.04f),
                          spotColor = Color.Black.copy(alpha = 0.06f),
                        )
                      } else base
                    }
                    .clip(subTabInnerShape)
                    .background(pillBg)
                    .adaptiveClickable { scope.launch { pagerState.animateScrollToPage(tabIndex) } }
                    .testTag("ledger_tab_${tab.name.lowercase()}"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "${tab.label} ($count)",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight =
                    if (selected) (if (isFluentTabs) FontWeight.SemiBold else FontWeight.Bold)
                    else FontWeight.Medium,
                  color = pillFg,
                  maxLines = 1,
                )
                if (isFluentTabs && selected) {
                  Box(
                    modifier =
                      Modifier.align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                        .width(24.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                  )
                }
              }
            }
          }
        }

        // Compact Search + Filter header (Identical unified UI for Activity and Holdings)
        AnimatedVisibility(
          visible = showTopSearchBar,
          enter =
            expandVertically(
              animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(),
          exit =
            shrinkVertically(
              animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            ) + fadeOut(),
        ) {
          val filterActive = activeFilterCount > 0
          val placeholder =
            if (selectedSubTab == LedgerSubTab.HOLDINGS) "Search holdings..."
            else "Search symbol, note..."
          val tag =
            if (selectedSubTab == LedgerSubTab.HOLDINGS) "holdings_search_controls"
            else "activity_search_controls"

          Row(
            modifier = Modifier.fillMaxWidth().testTag(tag),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            LedgerSearchPillSurface(
              searchQuery = searchQuery,
              placeholder = placeholder,
              isScrolled = isScrolled,
              forceSearchExpanded = forceSearchExpanded,
              searchFocusRequester = searchFocusRequester,
              onQueryChange = {
                searchQuery = it
              },
              onCollapse = { forceSearchExpanded = false },
              modifier = Modifier.weight(1f).height(42.dp),
            )
            LedgerSortFilterPillSurface(
              filterActive = filterActive,
              activeFilterCount = activeFilterCount,
              subtitle = null,
              onClick = { showFilterDialog = true },
              modifier = Modifier.height(42.dp),
            )
          }
        }
      }

      HorizontalPager(
        state = pagerState,
        modifier = Modifier.weight(1f).fillMaxWidth().testTag("ledger_horizontal_pager"),
      ) { pageIndex ->
        if (LedgerSubTab.entries[pageIndex] == LedgerSubTab.ACTIVITY) {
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
                    else "Try adjusting your search or sort & filter options.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (activeFilterCount > 0 || searchQuery.isNotBlank()) {
                  AppTextButton(
                    onClick = {
                      searchQuery = ""
                      selectedTypeFilter = null
                      selectedActivityStatusFilter = ActivityStatusFilter.ALL
                      selectedMarketFilter = null
                      selectedCategoryFilter = null
                      activitySortOption = ActivitySortOption.NEWEST_FIRST
                    }
                  ) {
                    Text("Clear Filters")
                  }
                }
              }
            }
          } else {
            LazyColumn(
              state = activityListState,
              modifier = Modifier.fillMaxSize(),
              contentPadding =
                PaddingValues(
                  start = 16.dp,
                  end = 16.dp,
                  top = 4.dp,
                  bottom = if (isFloatingNavbar) 172.dp else 148.dp,
                ),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(filteredRecords, key = { it.id }) { record ->
                val recKey = com.example.domain.PortfolioCalculator.holdingKey(record.marketType, record.symbol)
                LedgerDetailCard(
                  record = record,
                  recordPnL = analytics.recordPnLById[record.id],
                  isBuyPositionClosed =
                    record.recordType == RecordType.BUY && closedKeys.contains(recKey),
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
                    else "Try adjusting your search or filter options.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (activeFilterCount > 0 || searchQuery.isNotBlank()) {
                  AppTextButton(
                    onClick = {
                      searchQuery = ""
                      selectedHoldingPnLFilter = HoldingPnLFilter.ALL
                      selectedMarketFilter = null
                      selectedCategoryFilter = null
                      holdingsSortOption = HoldingsSortOption.HIGHEST_VALUE
                    }
                  ) {
                    Text("Clear Filters")
                  }
                }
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
              state = holdingsListState,
              modifier = Modifier.fillMaxSize(),
              contentPadding =
                PaddingValues(
                  start = 16.dp,
                  end = 16.dp,
                  top = 4.dp,
                  bottom = if (isFloatingNavbar) 172.dp else 148.dp,
                ),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              item(key = "ledger_holdings_summary") {
                AppCard(
                  materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                  materialShape = RoundedCornerShape(20.dp),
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
                      AppOutlinedButton(
                        onClick = onRefreshHeldQuotes,
                        enabled = !isRefreshingQuotes,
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
                        Text(
                          text = if (isRefreshingQuotes) "Syncing DB..." else "Refresh DB",
                          style = MaterialTheme.typography.labelMedium,
                        )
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

    // Bottom-right floating search & filter pill when scrolled down (positioned cleanly above Add Record FAB)
    AnimatedVisibility(
      visible = showFloatingSearchPill,
      enter =
        scaleIn(initialScale = 0.85f, animationSpec = spring(stiffness = Spring.StiffnessMedium)) +
          slideInVertically { it / 2 } +
          fadeIn(),
      exit = scaleOut(targetScale = 0.85f) + slideOutVertically { it / 2 } + fadeOut(),
      modifier =
        if (isFloatingNavbar) {
          Modifier.align(Alignment.BottomEnd)
            .navigationBarsPadding()
            .padding(end = 16.dp, bottom = 84.dp + fabBottomOffset)
        } else {
          Modifier.align(Alignment.BottomEnd)
            .padding(end = 16.dp, bottom = 84.dp)
        },
    ) {
      val tokens = LocalDesignTokens.current
      val floatingShape =
        adaptivePillShape(materialCorner = 100.dp, fluentCorner = 6.dp)
      val floatingInnerShape =
        when (tokens.style) {
          AppThemeStyle.MATERIAL -> CircleShape
          AppThemeStyle.FLUENT -> RoundedCornerShape(4.dp)
          AppThemeStyle.KOMI -> RoundedCornerShape(2.dp)
        }
      Surface(
        color =
          when (tokens.style) {
            AppThemeStyle.MATERIAL -> MaterialTheme.colorScheme.secondaryContainer
            AppThemeStyle.FLUENT ->
              (if (tokens.isDark) Color(0xFF2C2C2C) else Color(0xFFF9F9F9)).copy(alpha = 0.96f)
            AppThemeStyle.KOMI -> MaterialTheme.colorScheme.surface
          },
        contentColor =
          if (tokens.style == AppThemeStyle.MATERIAL) MaterialTheme.colorScheme.onSecondaryContainer
          else MaterialTheme.colorScheme.onSurface,
        shape = floatingShape,
        tonalElevation = if (tokens.style == AppThemeStyle.MATERIAL) 4.dp else 0.dp,
        shadowElevation = if (tokens.style == AppThemeStyle.MATERIAL) 6.dp else 0.dp,
        border =
          when (tokens.style) {
            AppThemeStyle.MATERIAL ->
              BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            AppThemeStyle.FLUENT ->
              BorderStroke(1.dp, if (tokens.isDark) Color(0xFF454545) else Color(0xFFD6D6D6))
            AppThemeStyle.KOMI -> BorderStroke(1.5.dp, tokens.solidBorderColor)
          },
        modifier =
          Modifier.width(46.dp)
            .let { base ->
              when (tokens.style) {
                AppThemeStyle.FLUENT ->
                  base.shadow(
                    elevation = 12.dp,
                    shape = floatingShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.06f),
                    spotColor = Color.Black.copy(alpha = 0.14f),
                  )
                AppThemeStyle.KOMI ->
                  base.komiHardShadow(offsetDp = tokens.hardShadowOffsetDp, cornerRadius = 2.dp)
                AppThemeStyle.MATERIAL -> base
              }
            }
            .testTag("ledger_floating_search_pill"),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
          modifier = Modifier.padding(vertical = 4.dp),
        ) {
          // Top Icon: Search
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(40.dp)
                .clip(floatingInnerShape)
                .adaptiveClickable {
                  forceSearchExpanded = true
                  scope.launch {
                    val listState =
                      if (selectedSubTab == LedgerSubTab.ACTIVITY) activityListState
                      else holdingsListState
                    if (listState.firstVisibleItemIndex <= 1) {
                      listState.animateScrollToItem(0)
                    }
                  }
                }
                .testTag("ledger_floating_search_icon_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Search,
              contentDescription = "Expand search",
              modifier = Modifier.size(20.dp),
            )
          }

          AppHorizontalDivider(
            modifier = Modifier.width(22.dp).padding(vertical = 2.dp),
            materialColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.25f),
          )

          // Bottom Icon: Filter and Sort
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(40.dp)
                .clip(floatingInnerShape)
                .adaptiveClickable { showFilterDialog = true }
                .testTag("ledger_floating_filter_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = "Open filter and sort",
              modifier = Modifier.size(20.dp),
            )
            if (activeFilterCount > 0) {
              Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
                modifier = Modifier.size(15.dp).align(Alignment.TopEnd),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = activeFilterCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = androidx.compose.ui.unit.TextUnit(9f, androidx.compose.ui.unit.TextUnitType.Sp)),
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  // Modal Filter & Sort Popup Dialog
  if (showFilterDialog) {
    AppAlertDialog(
      onDismissRequest = { showFilterDialog = false },
      title = {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text =
              if (selectedSubTab == LedgerSubTab.ACTIVITY) "Sort & Filter Activity"
              else "Sort & Filter Holdings",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          if (activeFilterCount > 0) {
            AppTextButton(
              onClick = {
                selectedMarketFilter = null
                selectedCategoryFilter = null
                if (selectedSubTab == LedgerSubTab.ACTIVITY) {
                  selectedTypeFilter = null
                  selectedActivityStatusFilter = ActivityStatusFilter.ALL
                  activitySortOption = ActivitySortOption.NEWEST_FIRST
                } else {
                  selectedHoldingPnLFilter = HoldingPnLFilter.ALL
                  holdingsSortOption = HoldingsSortOption.HIGHEST_VALUE
                }
              }
            ) {
              Text("Reset")
            }
          }
        }
      },
      text = {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(max = 460.dp)
              .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Text(
            text = "Sort By",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )

          if (selectedSubTab == LedgerSubTab.ACTIVITY) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              ActivitySortOption.entries.forEach { option ->
                val picked = activitySortOption == option
                AppFilterChip(
                  selected = picked,
                  onClick = { activitySortOption = option },
                  leadingIcon =
                    if (picked) {
                      { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                  label = { Text(option.label) },
                  modifier = Modifier.testTag("sort_activity_${option.name.lowercase()}"),
                )
              }
            }

            AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Text(
              text = "Transaction Type",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              AppFilterChip(
                selected = selectedTypeFilter == null,
                onClick = { selectedTypeFilter = null },
                label = { Text("All (${state.records.size})") },
              )
              RecordType.entries.forEach { type ->
                AppFilterChip(
                  selected = selectedTypeFilter == type,
                  onClick = {
                    selectedTypeFilter = if (selectedTypeFilter == type) null else type
                  },
                  label = { Text(type.label) },
                )
              }
            }

            Text(
              text = "Activity Profit & Status",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              ActivityStatusFilter.entries.forEach { status ->
                AppFilterChip(
                  selected = selectedActivityStatusFilter == status,
                  onClick = {
                    selectedActivityStatusFilter =
                      if (selectedActivityStatusFilter == status && status != ActivityStatusFilter.ALL)
                        ActivityStatusFilter.ALL
                      else status
                  },
                  label = { Text(status.label) },
                )
              }
            }
          } else {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              HoldingsSortOption.entries.forEach { option ->
                val picked = holdingsSortOption == option
                AppFilterChip(
                  selected = picked,
                  onClick = { holdingsSortOption = option },
                  leadingIcon =
                    if (picked) {
                      { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                  label = { Text(option.label) },
                  modifier = Modifier.testTag("sort_holdings_${option.name.lowercase()}"),
                )
              }
            }

            AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Text(
              text = "Performance Filter",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              AppFilterChip(
                selected = selectedHoldingPnLFilter == HoldingPnLFilter.ALL,
                onClick = { selectedHoldingPnLFilter = HoldingPnLFilter.ALL },
                label = { Text("All (${analytics.holdings.size})") },
                modifier = Modifier.testTag("ledger_holding_filter_all"),
              )
              AppFilterChip(
                selected = selectedHoldingPnLFilter == HoldingPnLFilter.PROFIT,
                onClick = {
                  selectedHoldingPnLFilter =
                    if (selectedHoldingPnLFilter == HoldingPnLFilter.PROFIT) HoldingPnLFilter.ALL
                    else HoldingPnLFilter.PROFIT
                },
                label = { Text("In Profit ($profitHoldingsCount)") },
                modifier = Modifier.testTag("ledger_holding_filter_profit"),
              )
              AppFilterChip(
                selected = selectedHoldingPnLFilter == HoldingPnLFilter.LOSS,
                onClick = {
                  selectedHoldingPnLFilter =
                    if (selectedHoldingPnLFilter == HoldingPnLFilter.LOSS) HoldingPnLFilter.ALL
                    else HoldingPnLFilter.LOSS
                },
                label = { Text("In Loss ($lossHoldingsCount)") },
                modifier = Modifier.testTag("ledger_holding_filter_loss"),
              )
            }
          }

          if (usedMarkets.isNotEmpty()) {
            AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Text(
              text = "Market / Exchange",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              AppFilterChip(
                selected = selectedMarketFilter == null,
                onClick = { selectedMarketFilter = null },
                label = { Text("All Markets") },
              )
              usedMarkets.forEach { mkt ->
                AppFilterChip(
                  selected = selectedMarketFilter.equals(mkt, ignoreCase = true),
                  onClick = {
                    selectedMarketFilter =
                      if (selectedMarketFilter.equals(mkt, ignoreCase = true)) null else mkt
                  },
                  label = { Text(mkt) },
                )
              }
            }
          }

          if (usedCategories.isNotEmpty()) {
            AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Text(
              text = "Share Category",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              AppFilterChip(
                selected = selectedCategoryFilter == null,
                onClick = { selectedCategoryFilter = null },
                label = { Text("Any") },
              )
              usedCategories.forEach { cat ->
                AppFilterChip(
                  selected = selectedCategoryFilter == cat,
                  onClick = {
                    selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                  },
                  label = { Text("Cat $cat") },
                )
              }
            }
          }
        }
      },
      confirmButton = {
        AppButton(
          onClick = { showFilterDialog = false },
          modifier = Modifier.testTag("ledger_filter_apply_button"),
        ) {
          Text("Done")
        }
      },
    )
  }

  pendingDelete?.let { record ->
    AppAlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text("Delete Record?") },
      text = {
        Text(
          "This will remove the ${record.recordType.label} record${
            if (record.symbol.isNotBlank()) " for ${record.symbol}" else ""
          } and recalculate your portfolio balance and equity."
        )
      },
      confirmButton = {
        AppButton(
          onClick = {
            onDeleteRecord(record)
            pendingDelete = null
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        AppTextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LedgerDetailCard(
  record: LedgerRecord,
  recordPnL: RecordPnL? = null,
  isBuyPositionClosed: Boolean = false,
  accountLabel: String = "",
  currencySymbol: String,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val financial = StockFolioThemeTokens.financial
  val tokens = LocalDesignTokens.current
  val isFluent = tokens.style == AppThemeStyle.FLUENT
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
    if (isFluent) {
      when (type) {
        RecordType.DEPOSIT -> Icons.Outlined.ArrowDownward
        RecordType.WITHDRAWAL -> Icons.Outlined.ArrowUpward
        RecordType.BUY -> Icons.Outlined.ShoppingBag
        RecordType.SELL -> Icons.Outlined.Sell
      }
    } else {
      when (type) {
        RecordType.DEPOSIT -> Icons.Rounded.ArrowDownward
        RecordType.WITHDRAWAL -> Icons.Rounded.ArrowUpward
        RecordType.BUY -> Icons.Rounded.ShoppingBag
        RecordType.SELL -> Icons.Rounded.Sell
      }
    }

  AppCard(
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    materialShape = RoundedCornerShape(22.dp),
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
        if (isFluent) {
          val iconPlateBg = if (tokens.isDark) Color(0xFF363636) else Color(0xFFF5F5F5)
          val iconPlateBorder = if (tokens.isDark) Color(0xFF454545) else Color(0xFFE5E5E5)
          val iconTint = if (tokens.isDark) Color(0xFFE0E0E0) else Color(0xFF424242)
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(iconPlateBg)
                .border(1.dp, iconPlateBorder, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = type.label,
              tint = iconTint,
              modifier = Modifier.size(18.dp),
            )
          }
        } else {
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
                  shape = adaptivePillShape(),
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
                  shape = adaptivePillShape(),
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
                  color =
                    if (isFluent) {
                      if (tokens.isDark) Color(0xFF383838) else Color(0xFFF0F0F0)
                    } else MaterialTheme.colorScheme.primaryContainer,
                  shape = adaptivePillShape(),
                  modifier = Modifier.testTag("ledger_record_category_${record.id}"),
                ) {
                  Text(
                    text = "Cat ${record.shareCategory}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color =
                      if (isFluent) {
                        if (tokens.isDark) Color(0xFFE0E0E0) else Color(0xFF424242)
                      } else MaterialTheme.colorScheme.onPrimaryContainer,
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
        val tokens = LocalDesignTokens.current
        AppCard(
          materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
          materialShape = RoundedCornerShape(14.dp),
          tintColor = if (tokens.style == AppThemeStyle.FLUENT) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceContainer,
          fluentCornerRadius = 6.dp,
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

            if (recordPnL != null || isBuyPositionClosed) {
              AppHorizontalDivider(
                materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
              )
              if (recordPnL != null) {
                val pnlColor =
                  when {
                    recordPnL.amount > 0.005 -> financial.gain
                    recordPnL.amount < -0.005 -> financial.loss
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  }
                val labelText =
                  if (recordPnL.isRealized) {
                    "Closed • Realized P/L"
                  } else if (recordPnL.latestPrice != null) {
                    "Opened • Un. P/L (LTP ${FormatUtils.formatCurrency(recordPnL.latestPrice, currencySymbol)})"
                  } else {
                    "Opened • Unrealized P/L"
                  }
                Row(
                  modifier =
                    Modifier.fillMaxWidth().testTag("ledger_record_pnl_${record.id}"),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                  )
                  Text(
                    text =
                      "${
                        FormatUtils.formatCurrency(recordPnL.amount, currencySymbol, showSign = true)
                      } (${FormatUtils.formatPercent(recordPnL.pct)})",
                    style = MaterialTheme.typography.labelMedium.tabularMono(),
                    fontWeight = FontWeight.Bold,
                    color = pnlColor,
                  )
                }
              } else {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "Position Status",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = "Closed",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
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

      if (isFluent) {
        HorizontalDivider(
          thickness = 1.dp,
          color = if (tokens.isDark) Color(0xFF383838) else Color(0xFFEFEFEF),
        )
      } else {
        AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isFluent) Arrangement.spacedBy(4.dp, Alignment.End) else Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (isFluent) {
          val plateBg = if (tokens.isDark) Color(0xFF353535) else Color(0xFFF7F7F7)
          val plateBorder = if (tokens.isDark) Color(0xFF424242) else Color(0xFFE8E8E8)
          IconButton(
            onClick = onEdit,
            modifier = Modifier.size(48.dp).testTag("edit_record_${record.id}"),
          ) {
            Box(
              modifier =
                Modifier.size(32.dp)
                  .clip(RoundedCornerShape(4.dp))
                  .background(plateBg)
                  .border(1.dp, plateBorder, RoundedCornerShape(4.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Edit record",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.size(48.dp).testTag("delete_record_${record.id}"),
          ) {
            Box(
              modifier =
                Modifier.size(32.dp)
                  .clip(RoundedCornerShape(4.dp))
                  .background(plateBg)
                  .border(1.dp, plateBorder, RoundedCornerShape(4.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete record",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        } else {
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

  val tokens = LocalDesignTokens.current
  AppCard(
    onClick = onUpdatePrice,
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    materialShape = RoundedCornerShape(22.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .animateContentSize()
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
                text = "Market Value",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                shape = adaptivePillShape(),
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
              val isFluentBadge = tokens.style == AppThemeStyle.FLUENT
              Surface(
                color =
                  if (isFluentBadge) {
                    if (tokens.isDark) Color(0xFF383838) else Color(0xFFF0F0F0)
                  } else MaterialTheme.colorScheme.primaryContainer,
                shape = adaptivePillShape(),
              ) {
                Text(
                  text = "Cat ${holding.shareCategory}",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color =
                    if (isFluentBadge) {
                      if (tokens.isDark) Color(0xFFE0E0E0) else Color(0xFF424242)
                    } else MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
            Surface(color = statusBg, shape = adaptivePillShape()) {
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

      AppCard(
        materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        materialShape = RoundedCornerShape(14.dp),
        tintColor =
          if (tokens.style == AppThemeStyle.FLUENT) MaterialTheme.colorScheme.surfaceVariant
          else MaterialTheme.colorScheme.surfaceContainer,
        fluentCornerRadius = 6.dp,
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
                text = "Qty & Total Cost",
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          AppHorizontalDivider(
            materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Market Price",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = FormatUtils.formatCurrency(holding.effectivePrice, currencySymbol),
                style = MaterialTheme.typography.bodyMedium.tabularMono(),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            Column(
              modifier = Modifier.weight(1.35f),
              horizontalAlignment = Alignment.End,
            ) {
              Text(
                text = "Unrealized P/L",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector =
                    if (holding.unrealizedPnL >= 0.0) Icons.AutoMirrored.Rounded.TrendingUp
                    else Icons.AutoMirrored.Rounded.TrendingDown,
                  contentDescription = null,
                  tint = pnlColor,
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text =
                    "${
                      FormatUtils.formatCurrency(holding.unrealizedPnL, currencySymbol, showSign = true)
                    } (${FormatUtils.formatPercent(holding.unrealizedPnLPct)})",
                  style = MaterialTheme.typography.bodyMedium.tabularMono(),
                  fontWeight = FontWeight.Bold,
                  color = pnlColor,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AppTextButton(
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
        AppOutlinedButton(
          onClick = onSell,
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
          modifier = Modifier.height(38.dp).testTag("ledger_sell_holding_${holding.symbol}"),
        ) {
          Text("Sell", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
      }
    }
  }
}

@Composable
private fun LedgerSearchPillSurface(
  searchQuery: String,
  placeholder: String,
  isScrolled: Boolean,
  forceSearchExpanded: Boolean,
  searchFocusRequester: FocusRequester,
  onQueryChange: (String) -> Unit,
  onCollapse: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDesignTokens.current
  val isFluent = tokens.style == AppThemeStyle.FLUENT
  var isFocused by remember { mutableStateOf(false) }
  val pillShape = adaptivePillShape(materialCorner = 100.dp, fluentCorner = 4.dp)
  val fluentHairline = if (tokens.isDark) Color(0xFF3D3D3D) else Color(0xFFE5E5E5)
  val fluentBottomIdle = if (tokens.isDark) Color(0xFF9E9E9E) else Color(0xFF8A8A8A)
  val fluentBottomFocus = MaterialTheme.colorScheme.primary
  val border =
    when (tokens.style) {
      AppThemeStyle.MATERIAL ->
        BorderStroke(
          1.dp,
          if (searchQuery.isNotBlank()) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
          else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        )
      AppThemeStyle.FLUENT -> BorderStroke(1.dp, fluentHairline)
      AppThemeStyle.KOMI ->
        BorderStroke(
          1.5.dp,
          if (searchQuery.isNotBlank()) MaterialTheme.colorScheme.primary else tokens.solidBorderColor,
        )
    }
  Surface(
    color =
      when (tokens.style) {
        AppThemeStyle.MATERIAL -> MaterialTheme.colorScheme.surfaceContainerHigh
        AppThemeStyle.FLUENT -> if (tokens.isDark) Color(0xFF2C2C2C) else Color(0xFFFFFFFF)
        AppThemeStyle.KOMI -> MaterialTheme.colorScheme.surface
      },
    shape = pillShape,
    border = border,
    modifier = modifier.clip(pillShape),
  ) {
    Row(
      modifier =
        Modifier.fillMaxSize()
          .let { base ->
            if (isFluent) {
              val activeLine = isFocused || searchQuery.isNotBlank()
              val bottomStrokeColor = if (activeLine) fluentBottomFocus else fluentBottomIdle
              val bottomStrokeDp = if (activeLine) 2.dp else 1.dp
              base.drawBehind {
                val strokePx = bottomStrokeDp.toPx()
                val y = size.height - strokePx / 2f
                drawLine(
                  color = bottomStrokeColor,
                  start = Offset(0f, y),
                  end = Offset(size.width, y),
                  strokeWidth = strokePx,
                )
              }
            } else base
          }
          .padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Search,
        contentDescription = "Search",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
      Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.CenterStart,
      ) {
        if (searchQuery.isEmpty()) {
          Text(
            text = placeholder,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        BasicTextField(
          value = searchQuery,
          onValueChange = { onQueryChange(it.take(40)) },
          singleLine = true,
          textStyle =
            MaterialTheme.typography.bodyMedium.copy(
              color = MaterialTheme.colorScheme.onSurface
            ),
          cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
          modifier =
            Modifier.fillMaxWidth()
              .focusRequester(searchFocusRequester)
              .onFocusChanged { isFocused = it.isFocused }
              .testTag("ledger_search_input"),
        )
      }
      if (searchQuery.isNotEmpty()) {
        IconButton(
          onClick = { onQueryChange("") },
          modifier = Modifier.size(32.dp).testTag("ledger_search_clear"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Clear search",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
        }
      } else if (isScrolled && forceSearchExpanded) {
        IconButton(
          onClick = onCollapse,
          modifier = Modifier.size(32.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.KeyboardArrowUp,
            contentDescription = "Collapse search",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun LedgerSortFilterPillSurface(
  filterActive: Boolean,
  activeFilterCount: Int,
  subtitle: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDesignTokens.current
  val pillShape = adaptivePillShape(materialCorner = 100.dp, fluentCorner = 4.dp)
  val border =
    when (tokens.style) {
      AppThemeStyle.MATERIAL ->
        BorderStroke(
          1.dp,
          if (filterActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
          else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        )
      AppThemeStyle.FLUENT ->
        BorderStroke(
          1.dp,
          if (filterActive) MaterialTheme.colorScheme.primary
          else if (tokens.isDark) Color(0xFF3D3D3D) else Color(0xFFE5E5E5),
        )
      AppThemeStyle.KOMI ->
        BorderStroke(
          1.5.dp,
          if (filterActive) MaterialTheme.colorScheme.primary else tokens.solidBorderColor,
        )
    }
  Surface(
    color =
      if (filterActive) MaterialTheme.colorScheme.primaryContainer
      else when (tokens.style) {
        AppThemeStyle.MATERIAL -> MaterialTheme.colorScheme.surfaceContainerHigh
        AppThemeStyle.FLUENT -> if (tokens.isDark) Color(0xFF2C2C2C) else Color(0xFFFFFFFF)
        AppThemeStyle.KOMI -> MaterialTheme.colorScheme.surface
      },
    contentColor =
      if (filterActive) MaterialTheme.colorScheme.onPrimaryContainer
      else MaterialTheme.colorScheme.onSurfaceVariant,
    shape = pillShape,
    border = border,
    modifier =
      modifier
        .clip(pillShape)
        .adaptiveClickable(onClick = onClick)
        .testTag("ledger_filter_sort_button"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Tune,
        contentDescription = "Sort and filter",
        modifier = Modifier.size(18.dp),
      )
      Text(
        text =
          if (!subtitle.isNullOrBlank()) "Sort: $subtitle"
          else "Sort & Filter",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (activeFilterCount > 0) {
        Surface(
          color = MaterialTheme.colorScheme.primary,
          shape = CircleShape,
          modifier = Modifier.size(20.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = activeFilterCount.toString(),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

