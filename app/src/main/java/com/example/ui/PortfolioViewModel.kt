package com.example.ui

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PortfolioRepository
import com.example.data.backup.LocalAutoBackupManager
import com.example.data.backup.RemoteBackupSyncManager
import com.example.data.backup.SecureBackupCredentialStore
import com.example.data.drive.DriveTokenOutcome
import com.example.data.drive.GoogleDriveSyncManager
import com.example.domain.PortfolioCalculator
import com.example.model.BackupFileFormat
import com.example.model.BackupProviderType
import com.example.model.BrokerageAccount
import com.example.model.ColorThemePreset
import com.example.model.DEFAULT_MARKET_BOARDS
import com.example.model.DEFAULT_SHARE_CATEGORIES
import com.example.model.ExchangeDatabase
import com.example.model.ExchangeSourceType
import com.example.model.FontPreset
import com.example.model.HistoricalPriceBar
import com.example.model.HoldingPosition
import com.example.model.LedgerRecord
import com.example.model.LocalBackupFrequency
import com.example.model.PortfolioAnalytics
import com.example.model.NavbarStyle
import com.example.model.RecordType
import com.example.model.SecurityType
import com.example.model.StockCatalogItem
import com.example.model.StockQuote
import com.example.model.ThemeMode
import com.example.model.TradeFeeMode
import com.example.model.UiState
import com.example.model.UserPortfolioSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PortfolioDashboardState(
  val settings: UserPortfolioSettings,
  val accounts: List<BrokerageAccount> = listOf(BrokerageAccount()),
  val selectedAccountId: String = "",
  val records: List<LedgerRecord>,
  val allRecordsCount: Int = records.size,
  val quotes: List<StockQuote>,
  val exchanges: List<ExchangeDatabase>,
  val totalCatalogCount: Int,
  val analytics: PortfolioAnalytics,
)

private data class AccountScopedInputs(
  val settings: UserPortfolioSettings,
  val accounts: List<BrokerageAccount>,
  val allRecords: List<LedgerRecord>,
  val quotes: List<StockQuote>,
  val latestCatalogQuotes: List<StockQuote>,
  val selectedAccountId: String,
)

enum class PendingDriveOperation {
  BACKUP,
  RESTORE,
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class PortfolioViewModel(
  val repository: PortfolioRepository,
  private val driveSyncManager: GoogleDriveSyncManager = GoogleDriveSyncManager(),
  private val remoteSyncManager: RemoteBackupSyncManager = RemoteBackupSyncManager(),
) : ViewModel() {

  private val _bannerMessage = MutableStateFlow<String?>(null)
  val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

  private val _isSaving = MutableStateFlow(false)
  val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

  private val _syncingExchangeCode = MutableStateFlow<String?>(null)
  val syncingExchangeCode: StateFlow<String?> = _syncingExchangeCode.asStateFlow()

  private val _isRefreshingQuotes = MutableStateFlow(false)
  val isRefreshingQuotes: StateFlow<Boolean> = _isRefreshingQuotes.asStateFlow()

  private val _isDriveBusy = MutableStateFlow(false)
  val isDriveBusy: StateFlow<Boolean> = _isDriveBusy.asStateFlow()

  private val _isRemoteBusy = MutableStateFlow(false)
  val isRemoteBusy: StateFlow<Boolean> = _isRemoteBusy.asStateFlow()

  private val _pendingDriveConsent = MutableStateFlow<PendingIntent?>(null)
  val pendingDriveConsent: StateFlow<PendingIntent?> = _pendingDriveConsent.asStateFlow()

  private var pendingDriveOp: PendingDriveOperation? = null

  private val _catalogSearchQuery = MutableStateFlow("")
  val catalogSearchQuery: StateFlow<String> = _catalogSearchQuery.asStateFlow()

  private val _catalogExchangeFilter = MutableStateFlow("")
  val catalogExchangeFilter: StateFlow<String> = _catalogExchangeFilter.asStateFlow()

  private val _catalogSecurityTypeFilter = MutableStateFlow(SecurityType.ALL)
  val catalogSecurityTypeFilter: StateFlow<SecurityType> = _catalogSecurityTypeFilter.asStateFlow()

  private val _sheetCatalogQuery = MutableStateFlow("")
  private val _sheetPreferredMarket = MutableStateFlow("")

  private val _homeLookupQuery = MutableStateFlow("")
  val homeLookupQuery: StateFlow<String> = _homeLookupQuery.asStateFlow()

  private val _homeLookupExchange = MutableStateFlow("")
  val homeLookupExchange: StateFlow<String> = _homeLookupExchange.asStateFlow()

  private val _isEnrichingCatalogSecurity = MutableStateFlow(false)
  val isEnrichingCatalogSecurity: StateFlow<Boolean> = _isEnrichingCatalogSecurity.asStateFlow()

  private val _inspectedSecurityKey = MutableStateFlow<Pair<String, String>?>(null)

  private val _isLoadingSecurityDetail = MutableStateFlow(false)
  val isLoadingSecurityDetail: StateFlow<Boolean> = _isLoadingSecurityDetail.asStateFlow()

  private val _securityDetailNote = MutableStateFlow<String?>(null)
  val securityDetailNote: StateFlow<String?> = _securityDetailNote.asStateFlow()

  private val _selectedAccountId = MutableStateFlow("")
  val selectedAccountId: StateFlow<String> = _selectedAccountId.asStateFlow()

  init {
    viewModelScope.launch {
      repository.ensureInitialDefaults()
    }
  }

  private val quotesPairFlow =
    combine(
      repository.observeQuotes(),
      repository.observeLatestCatalogQuotes(),
    ) { quotes, catalogQuotes ->
      quotes to catalogQuotes
    }

  private val scopedInputsFlow =
    combine(
      repository.observeSettings(),
      repository.observeAccounts(),
      repository.observeRecords(),
      quotesPairFlow,
      _selectedAccountId,
    ) { settings, accounts, allRecords, (quotes, catalogQuotes), selectedAccId ->
      AccountScopedInputs(
        settings = settings,
        accounts = accounts,
        allRecords = allRecords,
        quotes = quotes,
        latestCatalogQuotes = catalogQuotes,
        selectedAccountId = selectedAccId,
      )
    }

  val uiState: StateFlow<UiState<PortfolioDashboardState>> =
    combine(
        scopedInputsFlow,
        repository.observeExchanges(),
        repository.observeTotalCatalogCount(),
      ) { scoped, exchanges, totalCatalogCount ->
        val validSelectedId =
          if (scoped.selectedAccountId.isNotBlank() &&
              scoped.accounts.any { it.id == scoped.selectedAccountId }
          ) {
            scoped.selectedAccountId
          } else {
            ""
          }
        val filteredRecords =
          if (validSelectedId.isBlank()) scoped.allRecords
          else scoped.allRecords.filter { it.accountId == validSelectedId }
        val analytics =
          PortfolioCalculator.compute(
            records = filteredRecords,
            quotes = scoped.quotes,
            latestMarketQuotes = scoped.latestCatalogQuotes,
          )
        UiState.Success(
          PortfolioDashboardState(
            settings = scoped.settings,
            accounts = scoped.accounts,
            selectedAccountId = validSelectedId,
            records = filteredRecords,
            allRecordsCount = scoped.allRecords.size,
            quotes = scoped.quotes,
            exchanges = exchanges,
            totalCatalogCount = totalCatalogCount,
            analytics = analytics,
          )
        ) as UiState<PortfolioDashboardState>
      }
      .flowOn(Dispatchers.Default)
      .catch { error ->
        emit(UiState.Error(error.localizedMessage ?: "Failed to load local portfolio database"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  val catalogSearchResults: StateFlow<List<StockCatalogItem>> =
    combine(
        _catalogExchangeFilter,
        _catalogSecurityTypeFilter,
        _catalogSearchQuery.debounce(150L).distinctUntilChanged(),
      ) { exchange, secType, query ->
        Triple(exchange, secType, query)
      }
      .flatMapLatest { (exchange, secType, query) ->
        repository.searchCatalog(exchangeCode = exchange, query = query, securityType = secType)
      }
      .flowOn(Dispatchers.IO)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
      )

  val sheetCatalogResults: StateFlow<List<StockCatalogItem>> =
    combine(
        _sheetCatalogQuery.debounce(80L).distinctUntilChanged(),
        _sheetPreferredMarket,
      ) { query, preferred ->
        query to preferred
      }
      .flatMapLatest { (query, preferred) ->
        repository.searchCatalogForSheet(
          query = query,
          preferredExchange = preferred,
          limit = 30,
        )
      }
      .flowOn(Dispatchers.IO)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
      )

  val homeLookupResults: StateFlow<List<StockCatalogItem>> =
    combine(
        _homeLookupQuery.debounce(100L).distinctUntilChanged(),
        _homeLookupExchange,
      ) { query, exchange ->
        query.trim() to exchange.trim()
      }
      .flatMapLatest { (query, exchange) ->
        if (query.isBlank()) {
          kotlinx.coroutines.flow.flowOf(emptyList())
        } else {
          repository.searchCatalogForSheet(
            query = query,
            preferredExchange = exchange,
            limit = 12,
          )
        }
      }
      .flowOn(Dispatchers.IO)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
      )

  val inspectedHistory: StateFlow<List<HistoricalPriceBar>> =
    _inspectedSecurityKey
      .flatMapLatest { pair ->
        if (pair == null) kotlinx.coroutines.flow.flowOf(emptyList())
        else repository.observeHistoricalPrices(pair.first, pair.second)
      }
      .flowOn(Dispatchers.IO)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
      )

  fun updateCatalogSearch(query: String, exchangeFilter: String? = null) {
    _catalogSearchQuery.value = query
    if (exchangeFilter != null) {
      _catalogExchangeFilter.value = exchangeFilter
    }
  }

  fun updateSheetCatalogSearch(query: String, preferredExchange: String = "") {
    _sheetCatalogQuery.value = query
    _sheetPreferredMarket.value = preferredExchange
  }

  fun updateHomeLookupQuery(query: String) {
    _homeLookupQuery.value = query
  }

  fun setHomeLookupExchange(exchangeCode: String) {
    _homeLookupExchange.value = exchangeCode
  }

  fun enrichCatalogSecurity(exchangeCode: String, symbol: String) {
    val cleanCode = exchangeCode.trim().uppercase().ifBlank { "DSE" }
    val cleanSym = symbol.trim().uppercase()
    if (cleanSym.isBlank()) return
    viewModelScope.launch {
      _isEnrichingCatalogSecurity.value = true
      repository
        .fetchOnDemandSecurityDetail(cleanCode, cleanSym)
        .onSuccess {
          _bannerMessage.value = "Updated $cleanSym details from $cleanCode"
        }
        .onFailure { err ->
          _bannerMessage.value =
            err.localizedMessage ?: "Could not fetch live details for $cleanSym"
        }
      _isEnrichingCatalogSecurity.value = false
    }
  }

  fun setCatalogExchangeFilter(exchangeCode: String) {
    _catalogExchangeFilter.value = exchangeCode
  }

  fun setCatalogSecurityTypeFilter(securityType: SecurityType) {
    _catalogSecurityTypeFilter.value = securityType
  }

  fun inspectSecurity(exchangeCode: String, symbol: String, fetchRemote: Boolean = false) {
    _inspectedSecurityKey.value = exchangeCode.trim().uppercase() to symbol.trim().uppercase()
    if (!fetchRemote) {
      _securityDetailNote.value = null
      return
    }
    viewModelScope.launch {
      _isLoadingSecurityDetail.value = true
      _securityDetailNote.value = null
      repository
        .fetchOnDemandSecurityDetail(exchangeCode, symbol)
        .onSuccess { res ->
          _securityDetailNote.value =
            res.sourceNotes.ifBlank {
              "Loaded ${res.historicalBars.size} historical bar(s) for $symbol"
            }
        }
        .onFailure { err ->
          _securityDetailNote.value =
            err.localizedMessage ?: "Could not fetch live archive; showing offline snapshot"
        }
      _isLoadingSecurityDetail.value = false
    }
  }

  fun setMarketProxyUrl(proxyUrl: String) {
    viewModelScope.launch {
      repository
        .updateSettings(marketProxyUrl = proxyUrl)
        .onSuccess {
          _bannerMessage.value =
            if (proxyUrl.isBlank()) "Cleared custom market proxy URL (direct fetch)"
            else "Saved market proxy URL"
        }
    }
  }

  fun saveRecord(
    record: LedgerRecord,
    currentSettings: UserPortfolioSettings,
    isEdit: Boolean,
    context: Context? = null,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.saveRecord(record, isEdit)
      result
        .onSuccess {
          if (record.recordType == RecordType.BUY || record.recordType == RecordType.SELL) {
            val cleanCat = record.shareCategory.trim()
            val cleanMkt = record.marketType.trim().uppercase()
            val cleanBoard = record.tradeMarketBoard.trim()
            val nextCats =
              if (cleanCat.isNotEmpty() && cleanCat !in currentSettings.categories) {
                currentSettings.categories + cleanCat
              } else null
            val nextMkts =
              if (cleanMkt.isNotEmpty() && cleanMkt !in currentSettings.markets) {
                currentSettings.markets + cleanMkt
              } else null
            val nextBoards =
              if (
                cleanBoard.isNotEmpty() &&
                  currentSettings.marketBoards.none { it.equals(cleanBoard, ignoreCase = true) }
              ) {
                currentSettings.marketBoards + cleanBoard
              } else null
            if (nextCats != null || nextMkts != null || nextBoards != null) {
              repository.updateSettings(
                categories = nextCats,
                markets = nextMkts,
                marketBoards = nextBoards,
              )
            }
          }
          _bannerMessage.value =
            if (isEdit) "Record updated" else "${record.recordType.label} saved offline"
          if (context != null) {
            triggerConfiguredAutoSync(context, currentSettings)
          }
          onSuccess()
        }
        .onFailure { e ->
          _bannerMessage.value = e.localizedMessage ?: "Failed to save record"
        }
      _isSaving.value = false
    }
  }

  fun deleteRecord(
    recordId: String,
    currentSettings: UserPortfolioSettings,
    context: Context? = null,
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      repository
        .deleteRecord(recordId)
        .onSuccess {
          _bannerMessage.value = "Record deleted"
          if (context != null) {
            triggerConfiguredAutoSync(context, currentSettings)
          }
        }
        .onFailure { e -> _bannerMessage.value = e.localizedMessage ?: "Failed to delete record" }
      _isSaving.value = false
    }
  }

  fun updateMarketPrice(symbol: String, marketType: String, newPrice: Double) {
    viewModelScope.launch {
      _isSaving.value = true
      repository
        .upsertQuote(symbol, marketType, newPrice)
        .onSuccess { _bannerMessage.value = "Updated price for $symbol" }
        .onFailure { e -> _bannerMessage.value = e.localizedMessage ?: "Failed to update price" }
      _isSaving.value = false
    }
  }

  fun refreshActiveHoldingsQuotes(holdings: List<HoldingPosition>) {
    viewModelScope.launch {
      _isRefreshingQuotes.value = true
      repository
        .refreshActiveHoldingsQuotes(holdings)
        .onSuccess { summary ->
          _bannerMessage.value =
            buildString {
              if (summary.syncedExchanges > 0) {
                append("Synced ${summary.syncedExchanges} market DB(s) (${summary.totalCatalogStocks} stocks)")
                if (summary.updatedHoldings > 0) {
                  append(" & updated ${summary.updatedHoldings} holding(s)")
                }
                if (summary.failedExchanges > 0) {
                  append(" • ${summary.failedExchanges} failed")
                }
              } else if (summary.updatedHoldings > 0) {
                append("Updated live prices for ${summary.updatedHoldings} holding(s)")
              } else {
                append("No online market updates available right now; local data preserved")
              }
            }
        }
        .onFailure { e ->
          _bannerMessage.value = e.localizedMessage ?: "Database refresh failed (offline?)"
        }
      _isRefreshingQuotes.value = false
    }
  }

  fun pullExchangeDatabase(exchange: ExchangeDatabase) {
    viewModelScope.launch {
      _syncingExchangeCode.value = exchange.code
      repository
        .pullExchangeDatabase(exchange)
        .onSuccess { count ->
          _bannerMessage.value = "Synced $count stocks for ${exchange.code} (available offline)"
        }
        .onFailure { e ->
          _bannerMessage.value =
            "Could not pull ${exchange.code}: ${e.localizedMessage ?: "check internet"}"
        }
      _syncingExchangeCode.value = null
    }
  }

  fun addCustomExchange(
    code: String,
    displayName: String,
    sourceType: ExchangeSourceType,
    sourceUrl: String,
    pullImmediately: Boolean,
  ) {
    viewModelScope.launch {
      repository
        .addCustomExchange(code, displayName, sourceType, sourceUrl)
        .onSuccess { ex ->
          _bannerMessage.value = "Added ${ex.code} database"
          if (pullImmediately && sourceType != ExchangeSourceType.LOCAL_FILE) {
            pullExchangeDatabase(ex)
          }
        }
        .onFailure { e ->
          _bannerMessage.value = e.localizedMessage ?: "Failed to add exchange database"
        }
    }
  }

  fun updateExchangeSource(
    oldCode: String,
    newCode: String,
    displayName: String,
    sourceType: ExchangeSourceType,
    sourceUrl: String,
    pullAfterSave: Boolean = false,
  ) {
    viewModelScope.launch {
      repository
        .updateExchangeSource(oldCode, newCode, displayName, sourceType, sourceUrl)
        .onSuccess { updated ->
          _bannerMessage.value = "Updated ${updated.code} exchange source"
          if (pullAfterSave && updated.sourceType != ExchangeSourceType.LOCAL_FILE) {
            pullExchangeDatabase(updated)
          }
        }
        .onFailure { e ->
          _bannerMessage.value = e.localizedMessage ?: "Failed to update exchange source"
        }
    }
  }

  fun pullSuggestedExchange(
    preset: com.example.domain.SuggestedExchangePreset,
    existingExchanges: List<ExchangeDatabase>,
  ) {
    viewModelScope.launch {
      pullSinglePresetInternal(preset, existingExchanges)
    }
  }

  fun pullSuggestedExchanges(
    presets: List<com.example.domain.SuggestedExchangePreset>,
    existingExchanges: List<ExchangeDatabase>,
  ) {
    val livePresets = presets.filter { it.isLiveSyncReady }
    if (livePresets.isEmpty()) return
    viewModelScope.launch {
      var syncedExchanges = 0
      var totalStocks = 0
      var lastErr: String? = null
      for (preset in livePresets) {
        val currentTarget =
          existingExchanges.firstOrNull { it.code.equals(preset.code, ignoreCase = true) }
            ?: repository
              .addCustomExchange(preset.code, preset.displayName, preset.sourceType, preset.sourceUrl)
              .getOrNull()
        if (currentTarget != null) {
          _syncingExchangeCode.value = currentTarget.code
          repository
            .pullExchangeDatabase(currentTarget)
            .onSuccess { count ->
              syncedExchanges++
              totalStocks += count
            }
            .onFailure { e ->
              lastErr = "${currentTarget.code}: ${e.localizedMessage ?: "failed"}"
            }
        }
      }
      _syncingExchangeCode.value = null
      _bannerMessage.value =
        when {
          syncedExchanges > 0 && lastErr == null ->
            "Pulled $syncedExchanges database(s) ($totalStocks stocks cached offline)"
          syncedExchanges > 0 ->
            "Pulled $syncedExchanges database(s) ($totalStocks stocks); issue on $lastErr"
          else -> "Could not pull databases (${lastErr ?: "check internet"})"
        }
    }
  }

  private suspend fun pullSinglePresetInternal(
    preset: com.example.domain.SuggestedExchangePreset,
    existingExchanges: List<ExchangeDatabase>,
  ) {
    val existing = existingExchanges.firstOrNull { it.code.equals(preset.code, ignoreCase = true) }
    val target =
      existing
        ?: repository
          .addCustomExchange(preset.code, preset.displayName, preset.sourceType, preset.sourceUrl)
          .onFailure { e ->
            _bannerMessage.value = e.localizedMessage ?: "Failed to add ${preset.code}"
          }
          .getOrNull()
        ?: return

    if (!preset.isLiveSyncReady || preset.sourceType == ExchangeSourceType.LOCAL_FILE) {
      _bannerMessage.value = "Added ${target.code} database (ready for CSV/JSON import)"
      return
    }
    _syncingExchangeCode.value = target.code
    repository
      .pullExchangeDatabase(target)
      .onSuccess { count ->
        _bannerMessage.value = "Synced $count stocks for ${target.code} (available offline)"
      }
      .onFailure { e ->
        _bannerMessage.value =
          "Could not pull ${target.code}: ${e.localizedMessage ?: "check internet"}"
      }
    _syncingExchangeCode.value = null
  }

  fun importExchangeFile(
    context: Context,
    exchangeCode: String,
    displayName: String,
    uri: Uri,
  ) {
    viewModelScope.launch {
      _syncingExchangeCode.value = exchangeCode
      repository
        .importExchangeFromUri(context, exchangeCode, displayName, uri)
        .onSuccess { count ->
          _bannerMessage.value = "Imported $count stocks into $exchangeCode offline database"
        }
        .onFailure { e ->
          _bannerMessage.value = e.localizedMessage ?: "Import failed"
        }
      _syncingExchangeCode.value = null
    }
  }

  fun addManualStockToCatalog(
    exchangeCode: String,
    symbol: String,
    companyName: String,
    shareCategory: String,
    lastPrice: Double,
  ) {
    viewModelScope.launch {
      repository
        .addManualStockToCatalog(exchangeCode, symbol, companyName, shareCategory, lastPrice)
        .onSuccess { _bannerMessage.value = "Added $symbol to $exchangeCode offline catalog" }
        .onFailure { e -> _bannerMessage.value = e.localizedMessage ?: "Failed to add stock" }
    }
  }

  fun removeExchange(exchangeCode: String) {
    viewModelScope.launch {
      repository
        .removeExchange(exchangeCode)
        .onSuccess { _bannerMessage.value = "Removed $exchangeCode database" }
    }
  }

  fun addCategory(category: String, currentSettings: UserPortfolioSettings) {
    val clean = category.trim().take(20)
    if (clean.isEmpty()) return
    if (currentSettings.categories.any { it.equals(clean, ignoreCase = true) }) {
      _bannerMessage.value = "Category '$clean' already exists"
      return
    }
    viewModelScope.launch {
      repository
        .updateSettings(categories = currentSettings.categories + clean)
        .onSuccess { _bannerMessage.value = "Added category $clean" }
    }
  }

  fun removeCategory(category: String, currentSettings: UserPortfolioSettings) {
    viewModelScope.launch {
      repository
        .updateSettings(categories = currentSettings.categories.filterNot { it == category })
        .onSuccess { _bannerMessage.value = "Removed category $category" }
    }
  }

  fun resetDefaultCategories(currentSettings: UserPortfolioSettings) {
    val merged = (DEFAULT_SHARE_CATEGORIES + currentSettings.categories).distinct()
    viewModelScope.launch {
      repository
        .updateSettings(categories = merged)
        .onSuccess { _bannerMessage.value = "Default categories restored" }
    }
  }

  fun restoreRegionalCategories(
    countryCode: String,
    activeExchangeCodes: List<String>,
  ) {
    val supported =
      com.example.domain.CountrySuggestionsCatalog.supportedShareCategories(
        countryCode = countryCode,
        activeExchangeCodes = activeExchangeCodes,
      )
    viewModelScope.launch {
      repository
        .updateSettings(categories = supported)
        .onSuccess { _bannerMessage.value = "Updated categories for selected region & exchanges" }
    }
  }

  fun applyRegionProfile(
    countryCode: String,
    activeExchangeCodes: List<String> = emptyList(),
  ) {
    val profile = com.example.domain.CountrySuggestionsCatalog.resolveProfile(countryCode)
    val supportedCategories =
      com.example.domain.CountrySuggestionsCatalog.supportedShareCategories(
        countryCode = profile.countryCode,
        activeExchangeCodes = activeExchangeCodes,
      )
    val regionalMarkets =
      (activeExchangeCodes + profile.suggestedExchanges.map { it.code })
        .map { it.trim().uppercase() }
        .filter { it.isNotEmpty() }
        .distinct()
    viewModelScope.launch {
      repository
        .updateSettings(
          currencySymbol = profile.currencySymbol,
          categories = supportedCategories,
          markets = regionalMarkets.ifEmpty { null },
        )
        .onSuccess {
          _bannerMessage.value =
            "Region set to ${profile.countryName} (${profile.currencySymbol} • ${supportedCategories.joinToString(", ")})"
        }
    }
  }

  fun addMarket(market: String, currentSettings: UserPortfolioSettings) {
    val clean = market.trim().uppercase().take(40)
    if (clean.isEmpty()) return
    viewModelScope.launch {
      repository
        .updateSettings(markets = currentSettings.markets + clean)
        .onSuccess { _bannerMessage.value = "Added market $clean" }
    }
  }

  fun removeMarket(market: String, currentSettings: UserPortfolioSettings) {
    viewModelScope.launch {
      repository
        .updateSettings(markets = currentSettings.markets.filterNot { it == market })
        .onSuccess { _bannerMessage.value = "Removed market $market" }
    }
  }

  fun addMarketBoard(board: String, currentSettings: UserPortfolioSettings) {
    val clean = board.trim().take(24)
    if (clean.isEmpty()) return
    if (currentSettings.marketBoards.any { it.equals(clean, ignoreCase = true) }) {
      _bannerMessage.value = "Market type '$clean' already exists"
      return
    }
    viewModelScope.launch {
      repository
        .updateSettings(marketBoards = currentSettings.marketBoards + clean)
        .onSuccess { _bannerMessage.value = "Added market type $clean" }
    }
  }

  fun removeMarketBoard(board: String, currentSettings: UserPortfolioSettings) {
    viewModelScope.launch {
      repository
        .updateSettings(marketBoards = currentSettings.marketBoards.filterNot { it == board })
        .onSuccess { _bannerMessage.value = "Removed market type $board" }
    }
  }

  fun resetDefaultMarketBoards(currentSettings: UserPortfolioSettings) {
    val merged = (DEFAULT_MARKET_BOARDS + currentSettings.marketBoards).distinct()
    viewModelScope.launch {
      repository
        .updateSettings(marketBoards = merged)
        .onSuccess { _bannerMessage.value = "Default market types restored" }
    }
  }

  fun selectBrokerageAccount(accountId: String) {
    _selectedAccountId.value = accountId
  }

  fun saveBrokerageAccount(account: BrokerageAccount) {
    viewModelScope.launch {
      val isEdit = account.id.isNotBlank()
      repository
        .saveAccount(account)
        .onSuccess { saved ->
          _bannerMessage.value =
            if (isEdit) "Updated account ${saved.name}" else "Added account ${saved.name}"
        }
        .onFailure { e ->
          _bannerMessage.value = e.localizedMessage ?: "Failed to save brokerage account"
        }
    }
  }

  fun deleteBrokerageAccount(accountId: String) {
    viewModelScope.launch {
      repository
        .deleteAccount(accountId)
        .onSuccess {
          if (_selectedAccountId.value == accountId) {
            _selectedAccountId.value = ""
          }
          _bannerMessage.value = "Account deleted; records reassigned"
        }
        .onFailure { e ->
          _bannerMessage.value = e.localizedMessage ?: "Could not delete brokerage account"
        }
    }
  }

  fun setTradeFeeSettings(mode: TradeFeeMode, defaultPercent: Double) {
    viewModelScope.launch {
      repository
        .updateSettings(tradeFeeMode = mode, defaultTradeFeePercent = defaultPercent)
        .onSuccess {
          _bannerMessage.value =
            if (mode == TradeFeeMode.PERCENTAGE)
              "Default fee set to ${String.format("%.2f", defaultPercent)}% on Buy & Sell"
            else "Default trade fee set to Fixed Amount"
        }
    }
  }

  fun configureLocalAutoBackupFolder(context: Context, treeUri: Uri) {
    viewModelScope.launch {
      _isRemoteBusy.value = true
      try {
        val folderName = LocalAutoBackupManager.persistFolderPermission(context, treeUri)
        val uriString = treeUri.toString()
        val currentSettings = repository.getSettingsSnapshot()
        val nextFreq =
          if (currentSettings.resolvedLocalBackupFrequency == LocalBackupFrequency.OFF)
            LocalBackupFrequency.DAILY
          else currentSettings.resolvedLocalBackupFrequency
        repository.updateSettings(
          localAutoBackupUri = uriString,
          localAutoBackupFolderName = folderName,
          localAutoBackupFrequency = nextFreq,
        )
        LocalAutoBackupManager.syncSchedule(context, nextFreq, uriString)
        val json = repository.exportPortfolioBackupJson()
        LocalAutoBackupManager.writeBackupToFolder(context, uriString, json)
          .onSuccess { ts ->
            repository.updateSettings(lastLocalBackupMillis = ts)
            _bannerMessage.value = "Auto local backup set to '$folderName' (${nextFreq.label})"
          }
          .onFailure { e ->
            _bannerMessage.value = e.localizedMessage ?: "Saved folder, initial write failed"
          }
      } finally {
        _isRemoteBusy.value = false
      }
    }
  }

  fun setLocalAutoBackupFrequency(context: Context, frequency: LocalBackupFrequency) {
    viewModelScope.launch {
      val settings = repository.getSettingsSnapshot()
      repository.updateSettings(localAutoBackupFrequency = frequency)
      LocalAutoBackupManager.syncSchedule(context, frequency, settings.localAutoBackupUri)
      _bannerMessage.value = "Local backup schedule: ${frequency.label}"
      if (frequency != LocalBackupFrequency.OFF && settings.localAutoBackupUri.isNotBlank()) {
        val json = repository.exportPortfolioBackupJson()
        LocalAutoBackupManager.writeBackupToFolder(context, settings.localAutoBackupUri, json)
          .onSuccess { ts -> repository.updateSettings(lastLocalBackupMillis = ts) }
      }
    }
  }

  fun clearLocalAutoBackupFolder(context: Context) {
    viewModelScope.launch {
      val settings = repository.getSettingsSnapshot()
      LocalAutoBackupManager.syncSchedule(context, LocalBackupFrequency.OFF, "")
      LocalAutoBackupManager.releaseFolderPermission(context, settings.localAutoBackupUri)
      repository.updateSettings(clearLocalAutoBackupFolder = true)
      _bannerMessage.value = "Cleared automatic local backup folder"
    }
  }

  fun runLocalAutoBackupNow(context: Context) {
    viewModelScope.launch {
      _isRemoteBusy.value = true
      try {
        val settings = repository.getSettingsSnapshot()
        if (settings.localAutoBackupUri.isBlank()) {
          _bannerMessage.value = "Select a local backup folder first"
        } else {
          val json = repository.exportPortfolioBackupJson()
          LocalAutoBackupManager.writeBackupToFolder(context, settings.localAutoBackupUri, json)
            .onSuccess { ts ->
              repository.updateSettings(lastLocalBackupMillis = ts)
              _bannerMessage.value =
                "Saved backup to ${settings.localAutoBackupFolderName.ifBlank { "selected folder" }}"
            }
            .onFailure { e ->
              _bannerMessage.value = e.localizedMessage ?: "Local folder backup failed"
            }
        }
      } finally {
        _isRemoteBusy.value = false
      }
    }
  }

  fun checkOverdueLocalAutoBackup(context: Context) {
    viewModelScope.launch {
      val settings = repository.getSettingsSnapshot()
      val freq = settings.resolvedLocalBackupFrequency
      if (settings.localAutoBackupUri.isNotBlank() && freq.intervalHours > 0L) {
        LocalAutoBackupManager.syncSchedule(context, freq, settings.localAutoBackupUri)
        if (
          LocalAutoBackupManager.isScheduledBackupOverdue(
            frequency = freq,
            folderUri = settings.localAutoBackupUri,
            lastBackupMillis = settings.lastLocalBackupMillis,
          )
        ) {
          val json = repository.exportPortfolioBackupJson()
          LocalAutoBackupManager.writeBackupToFolder(context, settings.localAutoBackupUri, json)
            .onSuccess { ts -> repository.updateSettings(lastLocalBackupMillis = ts) }
        }
      }
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repository.updateSettings(themeMode = mode) }
  }

  fun setAppLockEnabled(enabled: Boolean) {
    viewModelScope.launch {
      repository.updateSettings(appLockEnabled = enabled).onSuccess {
        _bannerMessage.value =
          if (enabled) "App Lock enabled (Face / Fingerprint)"
          else "App Lock turned off"
      }
    }
  }

  fun setLockOnBackground(enabled: Boolean) {
    viewModelScope.launch { repository.updateSettings(lockOnBackground = enabled) }
  }

  fun showMessage(message: String) {
    _bannerMessage.value = message
  }

  fun setColorTheme(preset: ColorThemePreset) {
    viewModelScope.launch { repository.updateSettings(colorTheme = preset) }
  }

  fun setFontPreset(preset: FontPreset) {
    viewModelScope.launch { repository.updateSettings(fontPreset = preset) }
  }

  fun setNavbarStyle(style: NavbarStyle) {
    viewModelScope.launch { repository.updateSettings(navbarStyle = style) }
  }

  fun setCurrencySymbol(symbol: String, silent: Boolean = false) {
    viewModelScope.launch {
      repository.updateSettings(currencySymbol = symbol).onSuccess {
        if (!silent) {
          _bannerMessage.value = "Currency updated to $symbol"
        }
      }
    }
  }

  fun setAutoDriveSync(enabled: Boolean) {
    viewModelScope.launch { repository.updateSettings(autoDriveSync = enabled) }
  }

  fun connectGoogleForDrive(context: Context) {
    viewModelScope.launch {
      _isDriveBusy.value = true
      driveSyncManager
        .signInWithGoogle(context)
        .onSuccess { profile ->
          repository.updateSettings(
            googleEmail = profile.email,
            googleDisplayName = profile.displayName,
          )
          _bannerMessage.value = "Signed in as ${profile.email}. Ready for Google Drive sync."
        }
        .onFailure { e ->
          _bannerMessage.value =
            e.localizedMessage ?: "Google Sign-In cancelled; staying in local offline mode."
        }
      _isDriveBusy.value = false
    }
  }

  fun disconnectGoogle(context: Context) {
    viewModelScope.launch {
      _isDriveBusy.value = true
      driveSyncManager.signOutGoogle(context)
      repository.updateSettings(autoDriveSync = false, clearGoogleAccount = true)
      _bannerMessage.value = "Disconnected Google account. Local offline data preserved."
      _isDriveBusy.value = false
    }
  }

  fun backupToGoogleDrive(context: Context) {
    runDriveOperation(context, PendingDriveOperation.BACKUP)
  }

  fun restoreFromGoogleDrive(context: Context) {
    runDriveOperation(context, PendingDriveOperation.RESTORE)
  }

  fun onDriveConsentResult(context: Context, data: Intent?) {
    _pendingDriveConsent.value = null
    val op = pendingDriveOp ?: return
    pendingDriveOp = null
    viewModelScope.launch {
      _isDriveBusy.value = true
      driveSyncManager
        .extractAccessTokenFromResult(context, data)
        .onSuccess { token -> executeDriveWithToken(token, op) }
        .onFailure { e ->
          _bannerMessage.value = e.localizedMessage ?: "Drive permission not granted"
        }
      _isDriveBusy.value = false
    }
  }

  fun dismissPendingDriveConsent() {
    _pendingDriveConsent.value = null
    pendingDriveOp = null
  }

  private fun runDriveOperation(context: Context, op: PendingDriveOperation) {
    viewModelScope.launch {
      _isDriveBusy.value = true
      when (val outcome = driveSyncManager.authorizeDriveAccess(context)) {
        is DriveTokenOutcome.Token -> executeDriveWithToken(outcome.accessToken, op)
        is DriveTokenOutcome.NeedsConsent -> {
          pendingDriveOp = op
          _pendingDriveConsent.value = outcome.pendingIntent
        }
        is DriveTokenOutcome.Failure -> _bannerMessage.value = outcome.message
      }
      _isDriveBusy.value = false
    }
  }

  private suspend fun executeDriveWithToken(token: String, op: PendingDriveOperation) {
    when (op) {
      PendingDriveOperation.BACKUP -> {
        val json = repository.exportPortfolioBackupJson()
        driveSyncManager
          .uploadBackup(token, json)
          .onSuccess { ts ->
            repository.updateSettings(lastDriveSyncMillis = ts)
            _bannerMessage.value = "Portfolio backed up to Google Drive"
          }
          .onFailure { e ->
            _bannerMessage.value = e.localizedMessage ?: "Google Drive backup failed"
          }
      }
      PendingDriveOperation.RESTORE -> {
        driveSyncManager
          .downloadBackup(token)
          .onSuccess { json ->
            if (json.isNullOrBlank()) {
              _bannerMessage.value = "No existing backup found in Google Drive"
            } else {
              repository
                .importPortfolioBackupJson(json)
                .onSuccess { count ->
                  repository.updateSettings(lastDriveSyncMillis = System.currentTimeMillis())
                  _bannerMessage.value = "Restored $count records from Google Drive"
                }
                .onFailure { e ->
                  _bannerMessage.value = e.localizedMessage ?: "Restore failed"
                }
            }
          }
          .onFailure { e ->
            _bannerMessage.value = e.localizedMessage ?: "Google Drive restore failed"
          }
      }
    }
  }

  fun setBackupProvider(provider: BackupProviderType) {
    viewModelScope.launch {
      repository.updateSettings(activeBackupProvider = provider)
    }
  }

  fun setAutoRemoteSync(enabled: Boolean) {
    viewModelScope.launch {
      repository.updateSettings(autoRemoteSync = enabled)
    }
  }

  fun saveAndTestRemoteBackup(
    context: Context,
    provider: BackupProviderType,
    serverUrl: String,
    username: String,
    passwordOrToken: String,
    folder: String,
  ) {
    viewModelScope.launch {
      _isRemoteBusy.value = true
      try {
        val secret = persistAndResolveSecret(context, passwordOrToken)
        repository.updateSettings(
          activeBackupProvider = provider,
          remoteServerUrl = serverUrl,
          remoteUsername = username,
          remoteFolder = folder,
        )
        remoteSyncManager
          .testConnection(provider, serverUrl, username, secret, folder)
          .onSuccess { msg -> _bannerMessage.value = msg }
          .onFailure { e ->
            _bannerMessage.value = e.localizedMessage ?: "Connection test failed"
          }
      } finally {
        _isRemoteBusy.value = false
      }
    }
  }

  fun backupToRemoteProvider(
    context: Context,
    provider: BackupProviderType,
    serverUrl: String,
    username: String,
    passwordOrToken: String,
    folder: String,
  ) {
    viewModelScope.launch {
      _isRemoteBusy.value = true
      try {
        val secret = persistAndResolveSecret(context, passwordOrToken)
        repository.updateSettings(
          activeBackupProvider = provider,
          remoteServerUrl = serverUrl,
          remoteUsername = username,
          remoteFolder = folder,
        )
        val json = repository.exportPortfolioBackupJson()
        remoteSyncManager
          .uploadBackup(provider, serverUrl, username, secret, folder, json)
          .onSuccess { ts ->
            repository.updateSettings(lastRemoteSyncMillis = ts)
            _bannerMessage.value = "Portfolio backed up to ${provider.label}"
          }
          .onFailure { e ->
            _bannerMessage.value = e.localizedMessage ?: "${provider.label} backup failed"
          }
      } finally {
        _isRemoteBusy.value = false
      }
    }
  }

  fun restoreFromRemoteProvider(
    context: Context,
    provider: BackupProviderType,
    serverUrl: String,
    username: String,
    passwordOrToken: String,
    folder: String,
  ) {
    viewModelScope.launch {
      _isRemoteBusy.value = true
      try {
        val secret = persistAndResolveSecret(context, passwordOrToken)
        repository.updateSettings(
          activeBackupProvider = provider,
          remoteServerUrl = serverUrl,
          remoteUsername = username,
          remoteFolder = folder,
        )
        remoteSyncManager
          .downloadBackup(provider, serverUrl, username, secret, folder)
          .onSuccess { json ->
            if (json.isNullOrBlank()) {
              _bannerMessage.value = "No existing backup file found on ${provider.label}"
            } else {
              repository
                .importPortfolioBackupJson(json)
                .onSuccess { count ->
                  repository.updateSettings(lastRemoteSyncMillis = System.currentTimeMillis())
                  _bannerMessage.value = "Restored $count records from ${provider.label}"
                }
                .onFailure { e ->
                  _bannerMessage.value = e.localizedMessage ?: "Failed to parse backup file"
                }
            }
          }
          .onFailure { e ->
            _bannerMessage.value = e.localizedMessage ?: "${provider.label} restore failed"
          }
      } finally {
        _isRemoteBusy.value = false
      }
    }
  }

  fun clearRemoteBackupConfig(context: Context) {
    viewModelScope.launch {
      _isRemoteBusy.value = true
      try {
        SecureBackupCredentialStore(context).clearSecret()
        repository.updateSettings(clearRemoteConfig = true)
        _bannerMessage.value = "Cleared remote backup configuration & stored credentials"
      } finally {
        _isRemoteBusy.value = false
      }
    }
  }

  fun exportBackupToFile(
    context: Context,
    uri: Uri,
    format: BackupFileFormat = BackupFileFormat.JSON,
  ) {
    viewModelScope.launch {
      _isRemoteBusy.value = true
      try {
        repository
          .exportBackupToUri(context, uri, format)
          .onSuccess { _bannerMessage.value = "Exported portfolio ${format.label} backup" }
          .onFailure { e -> _bannerMessage.value = e.localizedMessage ?: "Export failed" }
      } finally {
        _isRemoteBusy.value = false
      }
    }
  }

  fun importBackupFromFile(context: Context, uri: Uri) {
    viewModelScope.launch {
      _isRemoteBusy.value = true
      try {
        repository
          .importBackupFromUri(context, uri)
          .onSuccess { count ->
            _bannerMessage.value = "Imported $count records from backup file"
          }
          .onFailure { e -> _bannerMessage.value = e.localizedMessage ?: "Restore failed" }
      } finally {
        _isRemoteBusy.value = false
      }
    }
  }

  private fun persistAndResolveSecret(context: Context, passwordOrToken: String): String {
    val store = SecureBackupCredentialStore(context)
    return if (passwordOrToken.isNotBlank()) {
      store.saveSecret(passwordOrToken)
      passwordOrToken
    } else {
      store.readSecret()
    }
  }

  private fun triggerConfiguredAutoSync(context: Context, settings: UserPortfolioSettings) {
    if (
      settings.localAutoBackupUri.isNotBlank() &&
        settings.resolvedLocalBackupFrequency == LocalBackupFrequency.ON_CHANGE
    ) {
      trySilentLocalAutoBackup(context, settings.localAutoBackupUri)
    }
    if (settings.autoDriveSync && settings.isGoogleConnected) {
      trySilentAutoBackup(context)
    }
    val provider = settings.resolvedBackupProvider
    if (
      settings.autoRemoteSync &&
        settings.isRemoteConfigured &&
        (provider == BackupProviderType.NEXTCLOUD ||
          provider == BackupProviderType.WEBDAV ||
          provider == BackupProviderType.CUSTOM_HTTP)
    ) {
      trySilentRemoteAutoBackup(context, settings, provider)
    }
  }

  private fun trySilentLocalAutoBackup(context: Context, treeUriString: String) {
    viewModelScope.launch {
      val json = repository.exportPortfolioBackupJson()
      LocalAutoBackupManager.writeBackupToFolder(context, treeUriString, json)
        .onSuccess { ts -> repository.updateSettings(lastLocalBackupMillis = ts) }
    }
  }

  private fun trySilentRemoteAutoBackup(
    context: Context,
    settings: UserPortfolioSettings,
    provider: BackupProviderType,
  ) {
    viewModelScope.launch {
      val secret = SecureBackupCredentialStore(context).readSecret()
      val json = repository.exportPortfolioBackupJson()
      remoteSyncManager
        .uploadBackup(
          provider = provider,
          serverUrl = settings.remoteServerUrl,
          username = settings.remoteUsername,
          secret = secret,
          folder = settings.remoteFolder,
          backupJson = json,
        )
        .onSuccess { ts ->
          repository.updateSettings(lastRemoteSyncMillis = ts)
        }
    }
  }

  private fun trySilentAutoBackup(context: Context) {
    viewModelScope.launch {
      when (val outcome = driveSyncManager.authorizeDriveAccess(context)) {
        is DriveTokenOutcome.Token -> {
          val json = repository.exportPortfolioBackupJson()
          driveSyncManager.uploadBackup(outcome.accessToken, json).onSuccess { ts ->
            repository.updateSettings(lastDriveSyncMillis = ts)
          }
        }
        else -> Unit // Silently stay offline if not online or consent required
      }
    }
  }

  fun clearMessage() {
    _bannerMessage.value = null
  }
}
