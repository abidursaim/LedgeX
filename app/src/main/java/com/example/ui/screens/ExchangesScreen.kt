package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import com.example.easteregg.EasterEggManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CountrySuggestionsCatalog
import com.example.domain.ExchangeSourceValidator
import com.example.domain.SuggestedExchangePreset
import com.example.model.ExchangeDatabase
import com.example.model.ExchangeSourceType
import com.example.model.HistoricalPriceBar
import com.example.model.SecurityType
import com.example.model.StockCatalogItem
import com.example.ui.FormatUtils
import com.example.ui.PortfolioDashboardState
import com.example.ui.components.StockDetailInspectDialog
import com.example.ui.theme.StockFolioThemeTokens
import com.example.ui.theme.tabularMono

@Composable
fun ExchangesScreen(
  state: PortfolioDashboardState,
  catalogResults: List<StockCatalogItem>,
  catalogSearchQuery: String,
  selectedExchangeFilter: String,
  selectedSecurityType: SecurityType = SecurityType.ALL,
  inspectedHistory: List<HistoricalPriceBar> = emptyList(),
  isLoadingSecurityDetail: Boolean = false,
  securityDetailNote: String? = null,
  syncingExchangeCode: String?,
  isRefreshingQuotes: Boolean,
  onSearchChange: (String) -> Unit,
  onExchangeFilterChange: (String) -> Unit,
  onSecurityTypeFilterChange: (SecurityType) -> Unit = {},
  onInspectSecurity: (exchangeCode: String, symbol: String, fetchRemote: Boolean) -> Unit = { _, _, _ -> },
  onSaveMarketProxyUrl: (String) -> Unit = {},
  onPullExchange: (ExchangeDatabase) -> Unit,
  onAddCustomExchange:
    (
      code: String,
      displayName: String,
      sourceType: ExchangeSourceType,
      sourceUrl: String,
      pullImmediately: Boolean,
    ) -> Unit,
  onUpdateExchangeSource:
    (
      oldCode: String,
      newCode: String,
      displayName: String,
      sourceType: ExchangeSourceType,
      sourceUrl: String,
      pullAfterSave: Boolean,
    ) -> Unit = { _, _, _, _, _, _ -> },
  onImportExchangeFile: (code: String, displayName: String, uri: Uri) -> Unit,
  onAddManualStock:
    (
      exchangeCode: String,
      symbol: String,
      companyName: String,
      shareCategory: String,
      lastPrice: Double,
    ) -> Unit,
  onRemoveExchange: (String) -> Unit,
  onRefreshHeldQuotes: () -> Unit,
  onSelectStockForBuy: (StockCatalogItem) -> Unit,
  onBeforeExternalPicker: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val currency = state.settings.currencySymbol

  var showAddExchangeDialog by remember { mutableStateOf(false) }
  var editingExchange by remember { mutableStateOf<ExchangeDatabase?>(null) }
  var showManualStockDialog by remember { mutableStateOf(false) }
  var showProxyDialog by remember { mutableStateOf(false) }
  var pendingImportTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
  var inspectedStock by remember { mutableStateOf<StockCatalogItem?>(null) }
  var sortByPriceDesc by remember { mutableStateOf(false) }
  var bellTapCount by remember { mutableIntStateOf(0) }
  var pendingDeleteExchange by remember { mutableStateOf<ExchangeDatabase?>(null) }
  var suggestionCountryCode by remember {
    mutableStateOf(CountrySuggestionsCatalog.detectBestRegion(context).countryCode)
  }
  val regionProfile =
    remember(suggestionCountryCode) {
      CountrySuggestionsCatalog.resolveProfile(suggestionCountryCode)
    }
  val supportedCountries = remember { CountrySuggestionsCatalog.supportedCountries() }
  val activeExchangeCodes = remember(state.exchanges) { state.exchanges.map { it.code }.toSet() }

  val displayedCatalogResults =
    remember(catalogResults, sortByPriceDesc) {
      if (sortByPriceDesc) {
        catalogResults.sortedWith(
          compareByDescending<StockCatalogItem> { it.resolvedPrice ?: -1.0 }.thenBy { it.symbol }
        )
      } else {
        catalogResults
      }
    }

  val filePickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
      val target = pendingImportTarget
      pendingImportTarget = null
      if (uri != null && target != null) {
        onImportExchangeFile(target.first, target.second, uri)
      }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Offline Catalog Summary & Actions Header
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(26.dp),
          modifier = Modifier.fillMaxWidth().testTag("exchanges_summary_card"),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                Box(
                  modifier =
                    Modifier.size(44.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primaryContainer)
                      .clickable {
                        bellTapCount++
                        if (bellTapCount >= 5) {
                          bellTapCount = 0
                          EasterEggManager.triggerTradingBell("DSE & CSE")
                        }
                      },
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Storage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }
                Column {
                  Text(
                    text = "Offline Stock Databases",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text =
                      "${state.totalCatalogCount} stocks cached locally across ${state.exchanges.size} markets",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            Text(
              text =
                "Pull DSE, CSE, US, or custom exchange lists once. Search and select stocks offline anytime, and refresh online whenever you want updated prices.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = onRefreshHeldQuotes,
                enabled = !isRefreshingQuotes && (state.exchanges.isNotEmpty() || state.analytics.holdings.isNotEmpty()),
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.testTag("refresh_held_quotes_button"),
              ) {
                if (isRefreshingQuotes) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                  Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.size(6.dp))
                Text(if (isRefreshingQuotes) "Syncing DBs..." else "Refresh All DBs")
              }

              OutlinedButton(
                onClick = { showAddExchangeDialog = true },
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.testTag("add_exchange_db_button"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("Add Exchange DB")
              }

              OutlinedButton(
                onClick = { showManualStockDialog = true },
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.testTag("add_manual_stock_button"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("Add Stock")
              }

              OutlinedButton(
                onClick = { showProxyDialog = true },
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.testTag("market_proxy_button"),
              ) {
                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text(if (state.settings.marketProxyUrl.isNotBlank()) "Proxy: On" else "Proxy URL")
              }
            }
          }
        }
      }

      // Country-Based Suggested Exchange Databases
      item {
        CountrySuggestedExchangesCard(
          selectedCountryCode = suggestionCountryCode,
          countryName = regionProfile.countryName,
          supportedCountryCodesAndNames = supportedCountries.map { it.countryCode to it.countryName },
          suggestedExchanges = regionProfile.suggestedExchanges,
          activeExchangeCodes = activeExchangeCodes,
          onSelectCountry = { code -> suggestionCountryCode = code },
          onAddSuggestedExchange = { preset ->
            onAddCustomExchange(
              preset.code,
              preset.displayName,
              preset.sourceType,
              preset.sourceUrl,
              preset.isLiveSyncReady,
            )
          },
        )
      }

      // Exchange Databases Section
      item {
        Text(
          text = "Exchange Sources",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      }

      if (state.exchanges.isEmpty()) {
        item {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "No exchange databases configured",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "Add any exchange from Regional Suggestions above or tap Add Exchange DB.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(state.exchanges, key = { it.code }) { exchange ->
          val isSuggested =
            remember(exchange.code, exchange.sourceType, exchange.sourceUrl) {
              CountrySuggestionsCatalog.isSuggestedExchange(
                code = exchange.code,
                sourceType = exchange.sourceType,
                sourceUrl = exchange.sourceUrl,
              )
            }
          ExchangeSourceCard(
            exchange = exchange,
            isSuggested = isSuggested,
            isSyncing = syncingExchangeCode == exchange.code,
            onPull = { onPullExchange(exchange) },
            onEdit = { editingExchange = exchange },
            onImportFile = {
              pendingImportTarget = exchange.code to exchange.displayName
              onBeforeExternalPicker()
              filePickerLauncher.launch(arrayOf("text/*", "application/json", "application/csv", "*/*"))
            },
            onRemove = { pendingDeleteExchange = exchange },
          )
        }
      }

      // Offline Stock Search & Catalog Browser
      item {
        Column(
          modifier = Modifier.padding(top = 4.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Offline Stock Catalog",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            FilterChip(
              selected = sortByPriceDesc,
              onClick = { sortByPriceDesc = !sortByPriceDesc },
              label = { Text(if (sortByPriceDesc) "Sort: Price ↓" else "Sort: A–Z") },
              shape = RoundedCornerShape(100.dp),
            )
          }

          OutlinedTextField(
            value = catalogSearchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search symbol or company offline...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
              if (catalogSearchQuery.isNotEmpty()) {
                IconButton(onClick = { onSearchChange("") }) {
                  Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(100.dp),
            modifier = Modifier.fillMaxWidth().testTag("catalog_search_input"),
          )

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = selectedExchangeFilter.isBlank(),
              onClick = { onExchangeFilterChange("") },
              label = { Text("All (${state.totalCatalogCount})") },
              shape = RoundedCornerShape(100.dp),
            )
            state.exchanges.forEach { ex ->
              FilterChip(
                selected = selectedExchangeFilter.equals(ex.code, ignoreCase = true),
                onClick = {
                  onExchangeFilterChange(
                    if (selectedExchangeFilter.equals(ex.code, ignoreCase = true)) "" else ex.code
                  )
                },
                label = { Text("${ex.code} (${ex.stockCount})") },
                shape = RoundedCornerShape(100.dp),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            SecurityType.entries.forEach { secType ->
              FilterChip(
                selected = selectedSecurityType == secType,
                onClick = { onSecurityTypeFilterChange(secType) },
                label = { Text(secType.label) },
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.testTag("security_type_${secType.name.lowercase()}"),
              )
            }
          }
        }
      }

      if (displayedCatalogResults.isEmpty()) {
        item {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CloudDownload,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp),
              )
              Text(
                text =
                  if (state.totalCatalogCount == 0) "No exchange stocks pulled yet"
                  else "No stocks match your filter",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text =
                  if (state.totalCatalogCount == 0)
                    "Tap Pull on DSE, CSE, NASDAQ, or NYSE_US above, paste any market URL, import CSV/JSON, or add stocks manually."
                  else "Try another symbol or clear the exchange filter.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(displayedCatalogResults, key = { it.catalogId }) { item ->
          CatalogStockRow(
            item = item,
            currencySymbol = currency,
            onInspect = {
              inspectedStock = item
              onInspectSecurity(item.exchangeCode, item.symbol, false)
            },
            onBuy = { onSelectStockForBuy(item) },
          )
        }
      }
    }
  }

  if (showAddExchangeDialog) {
    AddExchangeDialog(
      onAddUrlExchange = { code, name, url, pullNow ->
        onAddCustomExchange(code, name, ExchangeSourceType.CUSTOM_URL, url, pullNow)
        showAddExchangeDialog = false
      },
      onPickLocalFile = { code, name ->
        showAddExchangeDialog = false
        pendingImportTarget = code to name
        onBeforeExternalPicker()
        filePickerLauncher.launch(arrayOf("text/*", "application/json", "application/csv", "*/*"))
      },
      onDismiss = { showAddExchangeDialog = false },
    )
  }

  editingExchange?.let { targetExchange ->
    EditExchangeDialog(
      existing = targetExchange,
      onSave = { newCode, newName, srcType, newUrl, pullNow ->
        onUpdateExchangeSource(
          targetExchange.code,
          newCode,
          newName,
          srcType,
          newUrl,
          pullNow,
        )
        editingExchange = null
      },
      onDismiss = { editingExchange = null },
    )
  }

  if (showManualStockDialog) {
    AddManualStockDialog(
      existingExchanges = state.exchanges.map { it.code },
      categories = state.settings.categories,
      onSave = { exCode, sym, company, cat, price ->
        onAddManualStock(exCode, sym, company, cat, price)
        showManualStockDialog = false
      },
      onDismiss = { showManualStockDialog = false },
    )
  }

  if (showProxyDialog) {
    MarketProxyDialog(
      currentProxyUrl = state.settings.marketProxyUrl,
      onSave = { url ->
        onSaveMarketProxyUrl(url)
        showProxyDialog = false
      },
      onDismiss = { showProxyDialog = false },
    )
  }

  pendingDeleteExchange?.let { targetEx ->
    AlertDialog(
      onDismissRequest = { pendingDeleteExchange = null },
      shape = RoundedCornerShape(28.dp),
      title = {
        Text(
          text = "Remove ${targetEx.code} Database?",
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text =
            "This removes ${targetEx.displayName} (${targetEx.code}) and deletes its ${targetEx.stockCount} cached offline stock records. Your personal ledger transactions will remain untouched, and you can re-add ${targetEx.code} anytime from Regional Suggestions.",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val code = targetEx.code
            pendingDeleteExchange = null
            onRemoveExchange(code)
          },
          shape = RoundedCornerShape(100.dp),
          modifier = Modifier.testTag("confirm_remove_exchange_${targetEx.code}"),
        ) {
          Text("Remove")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteExchange = null }) { Text("Cancel") }
      },
    )
  }

  inspectedStock?.let { initialItem ->
    val liveItem =
      catalogResults.firstOrNull {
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
        onSelectStockForBuy(chosen)
      },
      onDismiss = { inspectedStock = null },
    )
  }
}

@Composable
private fun CountrySuggestedExchangesCard(
  selectedCountryCode: String,
  countryName: String,
  supportedCountryCodesAndNames: List<Pair<String, String>>,
  suggestedExchanges: List<SuggestedExchangePreset>,
  activeExchangeCodes: Set<String>,
  onSelectCountry: (String) -> Unit,
  onAddSuggestedExchange: (SuggestedExchangePreset) -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(24.dp),
    modifier = Modifier.fillMaxWidth().animateContentSize().testTag("country_suggested_exchanges_card"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Public,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Suggested for $countryName",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Pick your region to add local exchange databases in one tap",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        supportedCountryCodesAndNames.forEach { (code, name) ->
          FilterChip(
            selected = selectedCountryCode.equals(code, ignoreCase = true),
            onClick = { onSelectCountry(code) },
            label = { Text(name) },
            shape = RoundedCornerShape(100.dp),
            modifier = Modifier.testTag("exchanges_country_chip_${code.lowercase()}"),
          )
        }
      }

      suggestedExchanges.forEach { preset ->
        val alreadyAdded = preset.code in activeExchangeCodes
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainer,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = preset.code,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = preset.displayName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = preset.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (alreadyAdded) {
              Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(100.dp),
              ) {
                Text(
                  text = "Added",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            } else {
              FilledTonalButton(
                onClick = { onAddSuggestedExchange(preset) },
                shape = RoundedCornerShape(100.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.testTag("add_suggested_exchange_${preset.code}"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text(if (preset.isLiveSyncReady) "Add & Pull" else "Add")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MarketProxyDialog(
  currentProxyUrl: String,
  onSave: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var proxyText by remember(currentProxyUrl) { mutableStateOf(currentProxyUrl) }
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    title = { Text("Market Relay / Proxy URL", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text =
            "Optional HTTPS relay URL if your network rate-limits direct requests to DSE or CSE. Leave blank for direct Android fetch.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = proxyText,
          onValueChange = { proxyText = it.trim() },
          label = { Text("Proxy Base URL (optional)") },
          placeholder = { Text("https://your-relay.example.com/proxy?url={url}") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("market_proxy_url_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(proxyText.trim()) },
        shape = RoundedCornerShape(100.dp),
        modifier = Modifier.testTag("save_market_proxy_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (currentProxyUrl.isNotBlank()) {
          TextButton(onClick = { onSave("") }) { Text("Clear") }
        }
        TextButton(onClick = onDismiss) { Text("Cancel") }
      }
    },
  )
}

@Composable
private fun ExchangeSourceCard(
  exchange: ExchangeDatabase,
  isSuggested: Boolean,
  isSyncing: Boolean,
  onPull: () -> Unit,
  onEdit: () -> Unit,
  onImportFile: () -> Unit,
  onRemove: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(22.dp),
    modifier = Modifier.fillMaxWidth().animateContentSize().testTag("exchange_card_${exchange.code}"),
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
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(12.dp),
          ) {
            Text(
              text = exchange.code,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
          Column {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = exchange.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              Surface(
                color =
                  if (isSuggested) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(100.dp),
              ) {
                Text(
                  text = if (isSuggested) "Suggested" else "Manual",
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color =
                    if (isSuggested) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (exchange.stockCount > 0) {
                Icon(
                  imageVector = Icons.Rounded.OfflinePin,
                  contentDescription = "Available offline",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(14.dp),
                )
              }
              Text(
                text =
                  if (exchange.stockCount > 0)
                    "${exchange.stockCount} stocks • ${FormatUtils.formatDate(exchange.lastSyncedMillis)}"
                  else "Not pulled yet",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          IconButton(
            onClick = onEdit,
            enabled = !isSyncing,
            modifier = Modifier.size(48.dp).testTag("edit_exchange_${exchange.code}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = "Edit ${exchange.code} source",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }

          IconButton(
            onClick = onRemove,
            enabled = !isSyncing,
            modifier = Modifier.size(48.dp).testTag("remove_exchange_${exchange.code}"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "Remove ${exchange.code} database",
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
          }

          if (exchange.sourceType == ExchangeSourceType.LOCAL_FILE) {
            FilledTonalButton(
              onClick = onImportFile,
              enabled = !isSyncing,
              shape = RoundedCornerShape(100.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            ) {
              Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.size(4.dp))
              Text("Import")
            }
          } else {
            FilledTonalButton(
              onClick = onPull,
              enabled = !isSyncing,
              shape = RoundedCornerShape(100.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              modifier = Modifier.testTag("pull_exchange_${exchange.code}"),
            ) {
              if (isSyncing) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
              } else {
                Icon(
                  imageVector =
                    if (exchange.stockCount > 0) Icons.Rounded.Refresh
                    else Icons.Rounded.CloudDownload,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              }
              Spacer(modifier = Modifier.size(4.dp))
              Text(
                when {
                  isSyncing -> "Pulling..."
                  exchange.stockCount > 0 -> "Update"
                  else -> "Pull"
                }
              )
            }
          }
        }
      }

      if (exchange.lastError.isNotBlank()) {
        Text(
          text = exchange.lastError,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
        )
      }
    }
  }
}

@Composable
private fun CatalogStockRow(
  item: StockCatalogItem,
  currencySymbol: String,
  onInspect: () -> Unit,
  onBuy: () -> Unit,
) {
  val financial = StockFolioThemeTokens.financial
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(18.dp),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onInspect)
        .testTag("catalog_item_${item.exchangeCode}_${item.symbol}"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.size(42.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = item.symbol.take(4),
            style = MaterialTheme.typography.labelMedium,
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
            shape = RoundedCornerShape(100.dp),
          ) {
            Text(
              text =
                if (item.shareCategory.isNotBlank()) "${item.exchangeCode} • ${item.shareCategory}"
                else item.exchangeCode,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text =
            buildString {
              append(item.companyName)
              if (item.securityType != SecurityType.ALL && item.securityType != SecurityType.EQUITY) {
                append(" • ")
                append(item.securityType.label)
              }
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
        val displayPrice = item.resolvedPrice
        Text(
          text =
            if (displayPrice != null) FormatUtils.formatCurrency(displayPrice, currencySymbol)
            else "--",
          style = MaterialTheme.typography.titleSmall.tabularMono(),
          fontWeight = FontWeight.Bold,
          color =
            if (displayPrice != null) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val displayChange = item.changePctNullable ?: item.changePct.takeIf { it != 0.0 }
        if (displayChange != null) {
          Text(
            text = FormatUtils.formatPercent(displayChange),
            style = MaterialTheme.typography.labelSmall.tabularMono(),
            color = if (displayChange >= 0.0) financial.gain else financial.loss,
          )
        }
      }

      FilledTonalButton(
        onClick = onBuy,
        shape = RoundedCornerShape(100.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        modifier = Modifier.height(36.dp),
      ) {
        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.size(4.dp))
        Text("Buy", style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddExchangeDialog(
  onAddUrlExchange: (code: String, name: String, url: String, pullNow: Boolean) -> Unit,
  onPickLocalFile: (code: String, name: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var isUrlMode by remember { mutableStateOf(true) }
  var code by remember { mutableStateOf("") }
  var displayName by remember { mutableStateOf("") }
  var sourceUrl by remember { mutableStateOf("") }
  var pullNow by remember { mutableStateOf(true) }
  var validationError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    title = { Text("Add Market Database", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = isUrlMode,
            onClick = {
              isUrlMode = true
              validationError = null
            },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          ) {
            Text("Market URL", maxLines = 1)
          }
          SegmentedButton(
            selected = !isUrlMode,
            onClick = {
              isUrlMode = false
              validationError = null
            },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          ) {
            Text("Local File", maxLines = 1)
          }
        }

        if (isUrlMode) {
          OutlinedTextField(
            value = sourceUrl,
            onValueChange = { raw ->
              val cleaned = raw.trim()
              sourceUrl = cleaned
              validationError = null
              if (code.isBlank()) {
                val lower = cleaned.lowercase()
                when {
                  lower.contains("dse.com.bd") || lower.contains("dsebd") -> {
                    code = "DSE"
                    if (displayName.isBlank()) displayName = "Dhaka Stock Exchange"
                  }
                  lower.contains("cse.com.bd") -> {
                    code = "CSE"
                    if (displayName.isBlank()) displayName = "Chittagong Stock Exchange"
                  }
                  lower.contains("nasdaq") -> {
                    code = "NASDAQ"
                    if (displayName.isBlank()) displayName = "NASDAQ"
                  }
                }
              }
            },
            label = { Text("Market URL (HTML, JSON, or CSV)") },
            placeholder = { Text("https://www.dse.com.bd/markets/latest-share-price?sort=ltp") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("add_exchange_url_input"),
          )
        }

        OutlinedTextField(
          value = code,
          onValueChange = {
            code = it.uppercase().take(20)
            validationError = null
          },
          label = { Text("Exchange Code (e.g. DSE, LSE, TSX)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("add_exchange_code_input"),
        )

        OutlinedTextField(
          value = displayName,
          onValueChange = {
            displayName = it.take(40)
            validationError = null
          },
          label = { Text("Exchange Name (optional)") },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        validationError?.let { err ->
          Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        if (isUrlMode) {
          Text(
            text = "Validates URL & extracts symbols, prices, and categories offline.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Pull & arrange immediately", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = pullNow, onCheckedChange = { pullNow = it })
          }
        } else {
          Text(
            text = "Import a .csv or .json stock list from your device to query 100% offline.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val srcType = if (isUrlMode) ExchangeSourceType.CUSTOM_URL else ExchangeSourceType.LOCAL_FILE
          val result = ExchangeSourceValidator.validate(code, displayName, srcType, sourceUrl)
          if (!result.isValid) {
            validationError = result.errorMessage ?: "Invalid exchange configuration"
          } else if (isUrlMode) {
            onAddUrlExchange(result.normalizedCode, result.normalizedName, result.normalizedUrl, pullNow)
          } else {
            onPickLocalFile(result.normalizedCode, result.normalizedName)
          }
        },
        enabled = code.isNotBlank(),
        shape = RoundedCornerShape(100.dp),
        modifier = Modifier.testTag("confirm_add_exchange_button"),
      ) {
        Text(if (isUrlMode) "Validate & Save" else "Choose File")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun EditExchangeDialog(
  existing: ExchangeDatabase,
  onSave: (newCode: String, newName: String, sourceType: ExchangeSourceType, newUrl: String, pullNow: Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  var code by remember(existing) { mutableStateOf(existing.code) }
  var displayName by remember(existing) { mutableStateOf(existing.displayName) }
  var sourceUrl by remember(existing) { mutableStateOf(existing.sourceUrl) }
  var pullNow by remember { mutableStateOf(existing.sourceType != ExchangeSourceType.LOCAL_FILE) }
  var validationError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    title = { Text("Edit ${existing.code} Source", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = code,
          onValueChange = {
            code = it.uppercase().take(20)
            validationError = null
          },
          label = { Text("Exchange Code") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("edit_exchange_code_input"),
        )
        OutlinedTextField(
          value = displayName,
          onValueChange = {
            displayName = it.take(40)
            validationError = null
          },
          label = { Text("Display Name") },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("edit_exchange_name_input"),
        )
        if (existing.sourceType != ExchangeSourceType.LOCAL_FILE) {
          OutlinedTextField(
            value = sourceUrl,
            onValueChange = {
              sourceUrl = it.trim()
              validationError = null
            },
            label = { Text("Feed / Endpoint URL") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("edit_exchange_url_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Sync source after saving", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = pullNow, onCheckedChange = { pullNow = it })
          }
        }
        validationError?.let { err ->
          Text(
            text = err,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val result =
            ExchangeSourceValidator.validate(
              rawCode = code,
              rawName = displayName,
              sourceType = existing.sourceType,
              rawUrl = sourceUrl,
            )
          if (!result.isValid) {
            validationError = result.errorMessage ?: "Invalid exchange settings"
          } else {
            onSave(
              result.normalizedCode,
              result.normalizedName,
              existing.sourceType,
              result.normalizedUrl,
              pullNow,
            )
          }
        },
        shape = RoundedCornerShape(100.dp),
        modifier = Modifier.testTag("confirm_edit_exchange_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun AddManualStockDialog(
  existingExchanges: List<String>,
  categories: List<String>,
  onSave:
    (
      exchangeCode: String,
      symbol: String,
      companyName: String,
      shareCategory: String,
      lastPrice: Double,
    ) -> Unit,
  onDismiss: () -> Unit,
) {
  var exchangeCode by remember { mutableStateOf(existingExchanges.firstOrNull() ?: "DSE") }
  var symbol by remember { mutableStateOf("") }
  var companyName by remember { mutableStateOf("") }
  var shareCategory by remember { mutableStateOf(categories.firstOrNull() ?: "A") }
  var priceText by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    title = { Text("Add Offline Stock", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = exchangeCode,
          onValueChange = { exchangeCode = it.uppercase().take(16) },
          label = { Text("Exchange / Market (e.g. DSE, CSE)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = symbol,
          onValueChange = { symbol = it.uppercase().take(20) },
          label = { Text("Symbol (e.g. GP, AAPL)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = companyName,
          onValueChange = { companyName = it.take(80) },
          label = { Text("Company Name") },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = shareCategory,
            onValueChange = { shareCategory = it.take(16) },
            label = { Text("Category") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = priceText,
            onValueChange = { input ->
              if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                priceText = input
              }
            },
            label = { Text("Last Price") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            exchangeCode.trim().uppercase(),
            symbol.trim().uppercase(),
            companyName.trim().ifBlank { symbol.trim().uppercase() },
            shareCategory.trim(),
            priceText.toDoubleOrNull() ?: 0.0,
          )
        },
        enabled = exchangeCode.isNotBlank() && symbol.isNotBlank(),
        shape = RoundedCornerShape(100.dp),
      ) {
        Text("Save Offline")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
