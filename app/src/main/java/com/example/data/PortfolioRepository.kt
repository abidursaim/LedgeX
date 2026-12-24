package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.backup.DecodedBackupPayload
import com.example.data.backup.PortfolioBackupCodec
import com.example.data.local.AppDatabase
import com.example.data.local.BrokerageAccountEntity
import com.example.data.local.CompanyEntity
import com.example.data.local.ExchangeDatabaseEntity
import com.example.data.local.HistoricalPriceEntity
import com.example.data.local.LatestQuoteEntity
import com.example.data.local.LedgerRecordEntity
import com.example.data.local.PortfolioSettingsEntity
import com.example.data.local.SecurityCatalogTuple
import com.example.data.local.SecurityEntity
import com.example.data.local.StockCatalogEntity
import com.example.data.local.StockQuoteEntity
import com.example.data.network.OnDemandSecurityDetailResult
import com.example.data.network.StockExchangeSyncService
import com.example.domain.CountrySuggestionsCatalog
import com.example.domain.CurrencyCatalog
import com.example.domain.ExchangeSourceValidator
import com.example.domain.PortfolioCalculator
import com.example.model.BackupFileFormat
import com.example.model.BackupProviderType
import com.example.model.BrokerageAccount
import com.example.model.ColorThemePreset
import com.example.model.DEFAULT_ACCOUNT_ID
import com.example.model.DEFAULT_MARKETS
import com.example.model.DEFAULT_MARKET_BOARDS
import com.example.model.DEFAULT_SHARE_CATEGORIES
import com.example.model.ExchangeDatabase
import com.example.model.ExchangeSourceType
import com.example.model.FontPreset
import com.example.model.HistoricalPriceBar
import com.example.model.HoldingPosition
import com.example.model.LedgerRecord
import com.example.model.LocalBackupFrequency
import com.example.model.NavbarStyle
import com.example.model.PortfolioAnalytics
import com.example.model.RecordType
import com.example.model.SecurityType
import com.example.model.StockCatalogItem
import com.example.model.StockQuote
import com.example.model.ThemeMode
import com.example.model.TradeFeeMode
import com.example.model.UserPortfolioSettings
import com.example.security.VaultCryptoEngine
import com.example.security.VaultLockType
import com.example.security.VaultStorageManager
import com.example.widget.LedgexWidgetsUpdater
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class WholeDatabaseRefreshSummary(
  val syncedExchanges: Int,
  val failedExchanges: Int,
  val totalCatalogStocks: Int,
  val updatedHoldings: Int,
)

sealed interface BackupImportResult {
  data class Imported(val recordCount: Int) : BackupImportResult

  data class NeedsPassphrase(
    val envelopeJson: String,
    val lockType: VaultLockType,
  ) : BackupImportResult
}

class PortfolioRepository(
  private val db: AppDatabase,
  private val syncService: StockExchangeSyncService = StockExchangeSyncService { msg ->
    runCatching { android.util.Log.d("LedgexSync", msg) }
  },
  private val appContext: Context? = null,
) {
  constructor(context: Context) : this(
    db = AppDatabase.getInstance(context),
    appContext = context.applicationContext,
  )

  private val portfolioDao = db.portfolioDao()
  private val catalogDao = db.exchangeCatalogDao()
  private val settingsMutex = Mutex()

  private fun isVaultConfiguredAndLocked(): Boolean = false

  private fun shouldSealWithVault(): Boolean = false

  fun observeSettings(): Flow<UserPortfolioSettings> =
    portfolioDao.observeSettings().map { entity ->
      entity?.unseal()?.toDomain() ?: UserPortfolioSettings()
    }

  fun observeAccounts(): Flow<List<BrokerageAccount>> =
    portfolioDao.observeAccounts().map { list ->
      val unsealed = list.mapNotNull { it.unsealOrNull()?.toDomain() }
      if (unsealed.isEmpty()) listOf(BrokerageAccount()) else unsealed
    }

  suspend fun getSettingsSnapshot(): UserPortfolioSettings =
    withContext(Dispatchers.IO) {
      portfolioDao.getSettingsOnce()?.unseal()?.toDomain() ?: UserPortfolioSettings()
    }

  suspend fun computeCurrentAnalytics(): Pair<PortfolioAnalytics, UserPortfolioSettings> =
    withContext(Dispatchers.IO) {
      val settings = portfolioDao.getSettingsOnce()?.unseal()?.toDomain() ?: UserPortfolioSettings()
      val records = portfolioDao.getRecordsOnce().mapNotNull { it.unsealOrNull()?.toDomain() }
      val quotes = portfolioDao.getQuotesOnce().mapNotNull { it.unsealOrNull()?.toDomain() }
      val latestMarketQuotes =
        catalogDao.getAllLatestQuotesOnce().mapNotNull { q ->
          val resolved =
            q.ltp?.takeIf { it > 0.0 }
              ?: q.closePrice?.takeIf { it > 0.0 }
              ?: q.ycp?.takeIf { it > 0.0 }
              ?: return@mapNotNull null
          StockQuote(
            id = PortfolioCalculator.holdingKey(q.exchangeCode, q.symbol),
            symbol = q.symbol,
            marketType = q.exchangeCode,
            currentPrice = resolved,
            updatedAtMillis = q.fetchedAtMillis,
          )
        }
      val analytics = PortfolioCalculator.compute(records, quotes, latestMarketQuotes)
      analytics to settings
    }

  private fun notifyWidgetsChanged() {
    appContext?.let { ctx -> runCatching { LedgexWidgetsUpdater.refreshAllWidgets(ctx) } }
  }

  fun observeRecords(): Flow<List<LedgerRecord>> =
    portfolioDao.observeRecords().map { list ->
      list
        .mapNotNull { it.unsealOrNull()?.toDomain() }
        .sortedWith(
          compareByDescending<LedgerRecord> { it.tradeTimestampMillis }
            .thenByDescending { it.createdAtMillis }
        )
    }

  fun observeQuotes(): Flow<List<StockQuote>> =
    portfolioDao.observeQuotes().map { list ->
      list.mapNotNull { it.unsealOrNull()?.toDomain() }
    }

  fun observeLatestCatalogQuotes(): Flow<List<StockQuote>> =
    catalogDao.observeAllLatestQuotes().map { list ->
      list.mapNotNull { q ->
        val resolved =
          q.ltp?.takeIf { it > 0.0 }
            ?: q.closePrice?.takeIf { it > 0.0 }
            ?: q.ycp?.takeIf { it > 0.0 }
            ?: return@mapNotNull null
        StockQuote(
          id = PortfolioCalculator.holdingKey(q.exchangeCode, q.symbol),
          symbol = q.symbol,
          marketType = q.exchangeCode,
          currentPrice = resolved,
          updatedAtMillis = q.fetchedAtMillis,
        )
      }
    }

  fun observeExchanges(): Flow<List<ExchangeDatabase>> =
    catalogDao.observeExchanges().map { list -> list.map { it.toDomain() } }

  fun observeTotalCatalogCount(): Flow<Int> = catalogDao.observeNormalizedSecuritiesCount()

  fun searchCatalog(
    exchangeCode: String,
    query: String,
    securityType: SecurityType = SecurityType.ALL,
  ): Flow<List<StockCatalogItem>> =
    catalogDao.searchNormalizedSecurities(
      exchangeCode = exchangeCode.trim().uppercase(Locale.US),
      securityType = securityType.name,
      query = query.trim(),
      limit = 80,
    ).map { list -> list.map { it.toDomain() } }

  fun searchCatalogForSheet(
    query: String,
    preferredExchange: String = "",
    limit: Int = 30,
  ): Flow<List<StockCatalogItem>> =
    catalogDao.searchSheetCatalog(
      query = query.trim(),
      preferredExchange = preferredExchange.trim().uppercase(Locale.US),
      limit = limit,
    ).map { list -> list.map { it.toDomain() } }

  fun observeHistoricalPrices(exchangeCode: String, symbol: String): Flow<List<HistoricalPriceBar>> =
    catalogDao.observeHistoricalPrices(
      exchangeCode = exchangeCode.trim().uppercase(Locale.US),
      symbol = symbol.trim().uppercase(Locale.US),
      limit = 90,
    ).map { list -> list.map { it.toDomain() } }

  suspend fun getMarketSnapshotForAi(
    exchangeCode: String,
    limit: Int = 500,
  ): List<StockCatalogItem> =
    withContext(Dispatchers.IO) {
      val code = exchangeCode.trim().uppercase(Locale.US)
      if (code.isBlank()) return@withContext emptyList()
      val normalized =
        catalogDao
          .getNormalizedSecuritiesForExchangeOnce(
            exchangeCode = code,
            limit = limit,
          )
          .map { it.toDomain() }
      if (normalized.isNotEmpty()) {
        normalized
      } else {
        catalogDao
          .getLegacyStocksForExchangeOnce(
            exchangeCode = code,
            limit = limit,
          )
          .map { legacy ->
            StockCatalogItem(
              catalogId = legacy.catalogId,
              exchangeCode = legacy.exchangeCode,
              symbol = legacy.symbol,
              companyName = legacy.companyName,
              shareCategory = legacy.shareCategory,
              lastPrice = legacy.lastPrice,
              changePct = legacy.changePct,
              updatedAtMillis = legacy.updatedAtMillis,
            )
          }
      }
    }

  suspend fun getHistoricalPricesForAi(
    exchangeCode: String,
    symbol: String,
    limit: Int = 90,
  ): List<HistoricalPriceBar> =
    withContext(Dispatchers.IO) {
      catalogDao
        .getHistoricalPricesOnce(
          exchangeCode = exchangeCode.trim().uppercase(Locale.US),
          symbol = symbol.trim().uppercase(Locale.US),
          limit = limit,
        )
        .map { it.toDomain() }
    }

  suspend fun getRecordsSnapshot(): List<LedgerRecord> =
    withContext(Dispatchers.IO) {
      portfolioDao.getRecordsOnce().mapNotNull { it.unsealOrNull()?.toDomain() }
    }

  suspend fun getExchangesSnapshot(): List<ExchangeDatabase> =
    withContext(Dispatchers.IO) {
      catalogDao.getExchangesOnce().map { it.toDomain() }
    }

  suspend fun ensureInitialDefaults() =
    withContext(Dispatchers.IO) {
      migrateLegacyVaultDbToPlainIfPossible()
      val currentSettings = portfolioDao.getSettingsOnce()?.unseal()
      if (currentSettings == null) {
        val detectedCountry =
          appContext?.let { CountrySuggestionsCatalog.detectBestRegion(it).countryCode }
        val profile = CountrySuggestionsCatalog.resolveProfile(detectedCountry)
        val regionalCats = CountrySuggestionsCatalog.supportedShareCategories(profile.countryCode)
        portfolioDao.upsertSettings(
          PortfolioSettingsEntity(
            currencySymbol = profile.currencySymbol.ifBlank { CurrencyCatalog.resolveDefaultCurrencySymbol() },
            categoriesCsv = regionalCats.joinToString(","),
          ).seal()
        )
      } else {
        // Auto-clean any rubbish category tokens saved by earlier scraper runs
        val cleanedCats = sanitizeStoredCategoriesCsv(currentSettings.categoriesCsv)
        val joined = cleanedCats.joinToString(",")
        if (joined != currentSettings.categoriesCsv) {
          portfolioDao.upsertSettings(
            currentSettings.copy(categoriesCsv = joined, updatedAtMillis = System.currentTimeMillis()).seal()
          )
        }
      }
      if (portfolioDao.getAccountsOnce().isEmpty()) {
        portfolioDao.insertAccountsIfAbsent(
          listOf(
            BrokerageAccountEntity(
              id = DEFAULT_ACCOUNT_ID,
              name = "Main Brokerage",
              brokerName = "",
              accountType = "Brokerage",
              defaultFeePercent = 0.0,
              colorHex = 0xFF7129E6,
            ).seal()
          )
        )
      }
      // Do NOT auto-seed exchange sources without explicit user consent.
      val prefs = appContext?.getSharedPreferences("ledgex_prefs", Context.MODE_PRIVATE)
      if (prefs != null && !prefs.contains("initial_exchanges_seeded")) {
        prefs.edit().putBoolean("initial_exchanges_seeded", true).apply()
      }
    }

  suspend fun migrateLegacyVaultDbToPlainIfPossible() =
    withContext(Dispatchers.IO) {
      val ctx = appContext ?: return@withContext
      if (!VaultStorageManager.hasLegacyVaultDb(ctx)) return@withContext
      if (!VaultStorageManager.canUnsealLegacyRows()) {
        VaultStorageManager.tryAutoUnsealLegacyDb(ctx)
      }
      if (!VaultStorageManager.canUnsealLegacyRows()) return@withContext

      val settings = portfolioDao.getSettingsOnce()?.unseal()
      if (settings != null) {
        portfolioDao.upsertSettings(settings.copy(encryptedPayload = ""))
      }
      val accounts =
        portfolioDao.getAccountsOnce().mapNotNull { it.unsealOrNull() }.map { it.copy(encryptedPayload = "") }
      if (accounts.isNotEmpty()) {
        portfolioDao.upsertAccounts(accounts)
      }
      val records =
        portfolioDao.getRecordsOnce().mapNotNull { it.unsealOrNull() }.map { it.copy(encryptedPayload = "") }
      if (records.isNotEmpty()) {
        records.chunked(400).forEach { portfolioDao.upsertRecords(it) }
      }
      val quotes =
        portfolioDao.getQuotesOnce().mapNotNull { it.unsealOrNull() }.map { it.copy(encryptedPayload = "") }
      if (quotes.isNotEmpty()) {
        portfolioDao.upsertQuotes(quotes)
      }
      VaultStorageManager.clearLegacyVaultMetadata(ctx)
      notifyWidgetsChanged()
    }

  suspend fun encryptAllLocalDataIfNeeded() = migrateLegacyVaultDbToPlainIfPossible()

  suspend fun updateSettings(
    currencySymbol: String? = null,
    themeMode: ThemeMode? = null,
    colorTheme: ColorThemePreset? = null,
    fontPreset: FontPreset? = null,
    categories: List<String>? = null,
    markets: List<String>? = null,
    marketBoards: List<String>? = null,
    tradeFeeMode: TradeFeeMode? = null,
    defaultTradeFeePercent: Double? = null,
    localAutoBackupUri: String? = null,
    localAutoBackupFolderName: String? = null,
    localAutoBackupFrequency: LocalBackupFrequency? = null,
    lastLocalBackupMillis: Long? = null,
    clearLocalAutoBackupFolder: Boolean = false,
    activeBackupProvider: BackupProviderType? = null,
    remoteServerUrl: String? = null,
    remoteUsername: String? = null,
    remoteFolder: String? = null,
    lastRemoteSyncMillis: Long? = null,
    autoRemoteSync: Boolean? = null,
    clearRemoteConfig: Boolean = false,
    appLockEnabled: Boolean? = null,
    lockOnBackground: Boolean? = null,
    marketProxyUrl: String? = null,
    navbarStyle: NavbarStyle? = null,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val current = portfolioDao.getSettingsOnce()?.unseal() ?: PortfolioSettingsEntity()
        val updated =
          current.copy(
            currencySymbol = currencySymbol?.trim()?.take(6)?.ifEmpty { "৳" } ?: current.currencySymbol,
            themeMode = themeMode?.name ?: current.themeMode,
            colorTheme = colorTheme?.name ?: current.colorTheme,
            fontPreset = fontPreset?.name ?: current.fontPreset,
            categoriesCsv =
              categories
                ?.mapNotNull { cleanDisplayCategoryToken(it) }
                ?.distinct()
                ?.take(30)
                ?.joinToString(",")
                ?: current.categoriesCsv,
            marketsCsv =
              markets
                ?.map { it.trim().uppercase().take(40) }
                ?.filter { it.isNotEmpty() }
                ?.distinct()
                ?.take(30)
                ?.joinToString(",")
                ?: current.marketsCsv,
            marketBoardsCsv =
              marketBoards
                ?.map { it.trim().take(24) }
                ?.filter { it.isNotEmpty() }
                ?.distinct()
                ?.take(30)
                ?.joinToString(",")
                ?: current.marketBoardsCsv,
            tradeFeeMode = tradeFeeMode?.name ?: current.tradeFeeMode,
            defaultTradeFeePercent =
              defaultTradeFeePercent?.coerceIn(0.0, 25.0) ?: current.defaultTradeFeePercent,
            localAutoBackupUri =
              if (clearLocalAutoBackupFolder) ""
              else (localAutoBackupUri?.trim() ?: current.localAutoBackupUri),
            localAutoBackupFolderName =
              if (clearLocalAutoBackupFolder) ""
              else (localAutoBackupFolderName?.trim() ?: current.localAutoBackupFolderName),
            localAutoBackupFrequency =
              if (clearLocalAutoBackupFolder) LocalBackupFrequency.OFF.name
              else (localAutoBackupFrequency?.name ?: current.localAutoBackupFrequency),
            lastLocalBackupMillis =
              if (clearLocalAutoBackupFolder) 0L
              else (lastLocalBackupMillis ?: current.lastLocalBackupMillis),
            activeBackupProvider = activeBackupProvider?.name ?: current.activeBackupProvider,
            remoteServerUrl =
              if (clearRemoteConfig) "" else (remoteServerUrl?.trim() ?: current.remoteServerUrl),
            remoteUsername =
              if (clearRemoteConfig) "" else (remoteUsername?.trim() ?: current.remoteUsername),
            remoteFolder =
              if (clearRemoteConfig) "LedgeX"
              else (remoteFolder?.trim()?.ifBlank { "LedgeX" } ?: current.remoteFolder),
            lastRemoteSyncMillis =
              if (clearRemoteConfig) 0L else (lastRemoteSyncMillis ?: current.lastRemoteSyncMillis),
            autoRemoteSync =
              if (clearRemoteConfig) false else (autoRemoteSync ?: current.autoRemoteSync),
            appLockEnabled = appLockEnabled ?: current.appLockEnabled,
            lockOnBackground = lockOnBackground ?: current.lockOnBackground,
            marketProxyUrl = marketProxyUrl?.trim() ?: current.marketProxyUrl,
            navbarStyle = navbarStyle?.name ?: current.navbarStyle,
            updatedAtMillis = System.currentTimeMillis(),
          )
        portfolioDao.upsertSettings(updated.seal())
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun saveAccount(account: BrokerageAccount): Result<BrokerageAccount> =
    withContext(Dispatchers.IO) {
      try {
        val cleanName = account.name.trim().take(40)
        require(cleanName.isNotEmpty()) { "Account name is required." }
        val cleanId = account.id.trim().ifBlank { UUID.randomUUID().toString() }
        val now = System.currentTimeMillis()
        val entity =
          BrokerageAccountEntity(
            id = cleanId,
            name = cleanName,
            brokerName = account.brokerName.trim().take(48),
            accountType = account.accountType.trim().ifBlank { "Brokerage" }.take(28),
            defaultFeePercent = account.defaultFeePercent.coerceIn(0.0, 25.0),
            colorHex = account.colorHex,
            createdAtMillis = if (account.createdAtMillis > 0L) account.createdAtMillis else now,
          )
        portfolioDao.upsertAccount(entity.seal())
        Result.success(entity.toDomain())
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun deleteAccount(accountId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val accounts = portfolioDao.getAccountsOnce().mapNotNull { it.unsealOrNull() }
        require(accounts.size > 1) { "At least one brokerage account is required." }
        val fallbackId =
          accounts.firstOrNull { it.id != accountId }?.id ?: DEFAULT_ACCOUNT_ID
        val reassigned =
          portfolioDao
            .getRecordsOnce()
            .mapNotNull { it.unsealOrNull() }
            .filter { it.accountId == accountId }
            .map { it.copy(accountId = fallbackId, updatedAtMillis = System.currentTimeMillis()).seal() }
        if (reassigned.isNotEmpty()) {
          reassigned.chunked(400).forEach { portfolioDao.upsertRecords(it) }
        }
        portfolioDao.deleteAccountById(accountId)
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun saveRecord(record: LedgerRecord, isEdit: Boolean): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val now = System.currentTimeMillis()
        val normalized = normalizeRecord(record, isEdit, now)
        portfolioDao.upsertRecord(normalized.seal())
        notifyWidgetsChanged()
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun deleteRecord(recordId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        portfolioDao.deleteRecordById(recordId)
        notifyWidgetsChanged()
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun upsertQuote(symbol: String, marketType: String, currentPrice: Double): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val cleanSym = symbol.trim().uppercase().take(20)
        val cleanMkt = marketType.trim().uppercase().take(40)
        require(cleanSym.isNotEmpty() && cleanMkt.isNotEmpty() && currentPrice > 0.0) {
          "Valid symbol, market, and price required."
        }
        val key = PortfolioCalculator.holdingKey(cleanMkt, cleanSym)
        portfolioDao.upsertQuote(
          StockQuoteEntity(
            holdingKey = key,
            symbol = cleanSym,
            marketType = cleanMkt,
            currentPrice = currentPrice,
            updatedAtMillis = System.currentTimeMillis(),
          ).seal()
        )
        notifyWidgetsChanged()
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun pullExchangeDatabase(exchange: ExchangeDatabase): Result<Int> =
    withContext(Dispatchers.IO) {
      val settings = portfolioDao.getSettingsOnce()?.unseal() ?: PortfolioSettingsEntity()
      val fetchResult =
        syncService.fetchNormalizedExchange(
          exchangeCode = exchange.code,
          sourceType = exchange.sourceType,
          sourceUrl = exchange.sourceUrl,
          proxyBaseUrl = settings.marketProxyUrl,
        )
      fetchResult.fold(
        onSuccess = { bundle ->
          val now = System.currentTimeMillis()
          // Preserve existing sectors/names if new pull omitted them, without overwriting valid offline cache
          val existingSecurities =
            catalogDao.getSecuritiesForExchange(exchange.code).associateBy { it.securityId }
          val existingCompanies =
            catalogDao.getCompaniesForExchange(exchange.code).associateBy { it.companyId }

          val mergedCompanies =
            bundle.companies.map { comp ->
              val prev = existingCompanies[comp.companyId]
              if (prev != null && comp.sector.isNullOrBlank() && !prev.sector.isNullOrBlank()) {
                comp.copy(sector = prev.sector)
              } else comp
            }
          val mergedSecurities =
            bundle.securities.map { sec ->
              val prev = existingSecurities[sec.securityId]
              if (prev != null) {
                val betterName =
                  if (sec.securityName.equals(sec.symbol, true) && !prev.securityName.equals(prev.symbol, true))
                    prev.securityName
                  else sec.securityName
                val betterSector = sec.sector ?: prev.sector
                val betterCat = sec.marketCategory.ifBlank { prev.marketCategory }
                val betterBoard = sec.board ?: prev.board
                val betterType =
                  if (sec.securityType == SecurityType.EQUITY.name && prev.securityType != SecurityType.EQUITY.name)
                    prev.securityType
                  else sec.securityType
                sec.copy(
                  securityName = betterName,
                  sector = betterSector,
                  marketCategory = betterCat,
                  board = betterBoard,
                  securityType = betterType,
                )
              } else sec
            }

          catalogDao.replaceNormalizedExchangeData(
            exchange =
              ExchangeDatabaseEntity(
                code = exchange.code,
                displayName = exchange.displayName,
                sourceType = exchange.sourceType.name,
                sourceUrl = exchange.sourceUrl,
                stockCount = mergedSecurities.size,
                lastSyncedMillis = now,
                lastError = "",
              ),
            companies = mergedCompanies,
            securities = mergedSecurities,
            quotes = bundle.quotes,
            historicalSnapshots = bundle.historicalSnapshots,
            legacyCatalog = bundle.legacyCatalog,
          )

          if (!isVaultConfiguredAndLocked()) {
            settingsMutex.withLock {
              val latestSettings = portfolioDao.getSettingsOnce()?.unseal() ?: PortfolioSettingsEntity()
              val currentMarkets = latestSettings.toDomain().markets
              val currentCats = latestSettings.toDomain().categories
              val discoveredCats =
                mergedSecurities
                  .mapNotNull { sec ->
                    syncService.sanitizeMarketCategory(sec.marketCategory).takeIf { it.isNotBlank() }
                  }
                  .distinct()
              val mergedCats = (currentCats + discoveredCats).distinct().take(30)
              val mergedMarkets = (currentMarkets + exchange.code).distinct().take(30)
              portfolioDao.upsertSettings(
                latestSettings.copy(
                  marketsCsv = mergedMarkets.joinToString(","),
                  categoriesCsv = mergedCats.joinToString(","),
                  updatedAtMillis = now,
                ).seal()
              )
            }

            // Update active StockQuotes only when upstream provides a positive effective price
            val activeQuotes =
              portfolioDao.getQuotesOnce().mapNotNull { it.unsealOrNull() }.associateBy { it.holdingKey }
            val records = portfolioDao.getRecordsOnce().mapNotNull { it.unsealOrNull() }
            val heldKeys =
              records
                .filter { it.marketType.equals(exchange.code, ignoreCase = true) && it.symbol.isNotBlank() }
                .map { PortfolioCalculator.holdingKey(it.marketType, it.symbol) }
                .toSet()
            val quoteBySym = bundle.quotes.associateBy { it.symbol.uppercase(Locale.US) }
            heldKeys.forEach { key ->
              val sym = key.substringAfter("__")
              val latest = quoteBySym[sym]
              val effective =
                latest?.ltp?.takeIf { it > 0.0 }
                  ?: latest?.closePrice?.takeIf { it > 0.0 }
                  ?: latest?.ycp?.takeIf { it > 0.0 }
              if (effective != null) {
                val existing = activeQuotes[key]
                if (existing == null || existing.updatedAtMillis <= now) {
                  portfolioDao.upsertQuote(
                    StockQuoteEntity(
                      holdingKey = key,
                      symbol = sym,
                      marketType = exchange.code,
                      currentPrice = effective,
                      updatedAtMillis = now,
                    ).seal()
                  )
                }
              }
            }
          }
          notifyWidgetsChanged()
          Result.success(mergedSecurities.size)
        },
        onFailure = { error ->
          // Preserve cached companies, securities, quotes & history — record only error message
          catalogDao.upsertExchange(
            ExchangeDatabaseEntity(
              code = exchange.code,
              displayName = exchange.displayName,
              sourceType = exchange.sourceType.name,
              sourceUrl = exchange.sourceUrl,
              stockCount = exchange.stockCount,
              lastSyncedMillis = exchange.lastSyncedMillis,
              lastError = error.localizedMessage ?: "Failed to pull exchange data",
            )
          )
          Result.failure(error)
        },
      )
    }

  suspend fun fetchOnDemandSecurityDetail(
    exchangeCode: String,
    symbol: String,
  ): Result<OnDemandSecurityDetailResult> =
    withContext(Dispatchers.IO) {
      val settings = portfolioDao.getSettingsOnce()?.unseal() ?: PortfolioSettingsEntity()
      val res =
        syncService.fetchSecurityDetailsAndHistory(
          exchangeCode = exchangeCode,
          symbol = symbol,
          proxyBaseUrl = settings.marketProxyUrl,
        )
      res.onSuccess { detail ->
        detail.company?.let { catalogDao.upsertCompanies(listOf(it)) }
        detail.security?.let { incoming ->
          val existing =
            catalogDao.getSecuritiesForExchange(incoming.exchangeCode)
              .firstOrNull { it.securityId == incoming.securityId }
          val merged =
            if (existing != null) {
              incoming.copy(
                securityName =
                  if (incoming.securityName.equals(incoming.symbol, true) &&
                      !existing.securityName.equals(existing.symbol, true)
                  ) {
                    existing.securityName
                  } else incoming.securityName,
                sector = incoming.sector ?: existing.sector,
                marketCategory = incoming.marketCategory.ifBlank { existing.marketCategory },
                board = incoming.board ?: existing.board,
              )
            } else incoming
          catalogDao.upsertSecurities(listOf(merged))
        }
        detail.latestQuote?.let { catalogDao.upsertLatestQuotes(listOf(it)) }
        if (detail.historicalBars.isNotEmpty()) {
          detail.historicalBars.chunked(400).forEach { catalogDao.upsertHistoricalPrices(it) }
        }
      }
      res
    }

  suspend fun addCustomExchange(
    code: String,
    displayName: String,
    sourceType: ExchangeSourceType,
    sourceUrl: String,
  ): Result<ExchangeDatabase> =
    withContext(Dispatchers.IO) {
      try {
        val validation = ExchangeSourceValidator.validate(code, displayName, sourceType, sourceUrl)
        require(validation.isValid) {
          validation.errorMessage ?: "Invalid exchange source configuration."
        }
        val cleanCode = validation.normalizedCode
        val cleanName = validation.normalizedName
        val existing = catalogDao.getExchange(cleanCode)
        val entity =
          ExchangeDatabaseEntity(
            code = cleanCode,
            displayName = cleanName,
            sourceType = sourceType.name,
            sourceUrl = validation.normalizedUrl,
            stockCount = existing?.stockCount ?: 0,
            lastSyncedMillis = existing?.lastSyncedMillis ?: 0L,
            lastError = "",
          )
        catalogDao.upsertExchange(entity)
        if (!isVaultConfiguredAndLocked()) {
          val settings = portfolioDao.getSettingsOnce()?.unseal() ?: PortfolioSettingsEntity()
          val mergedMarkets = (settings.toDomain().markets + cleanCode).distinct().take(30)
          portfolioDao.upsertSettings(
            settings.copy(marketsCsv = mergedMarkets.joinToString(","), updatedAtMillis = System.currentTimeMillis()).seal()
          )
        }
        Result.success(entity.toDomain())
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun updateExchangeSource(
    oldCode: String,
    newCode: String,
    displayName: String,
    sourceType: ExchangeSourceType,
    sourceUrl: String,
  ): Result<ExchangeDatabase> =
    withContext(Dispatchers.IO) {
      try {
        val cleanOld = oldCode.trim().uppercase(Locale.US)
        val existing = catalogDao.getExchange(cleanOld)
          ?: return@withContext Result.failure(IllegalArgumentException("Exchange source '$cleanOld' no longer exists."))
        val validation = ExchangeSourceValidator.validate(newCode, displayName, sourceType, sourceUrl)
        require(validation.isValid) {
          validation.errorMessage ?: "Invalid exchange source configuration."
        }
        val targetCode = validation.normalizedCode
        if (!targetCode.equals(cleanOld, ignoreCase = false) && catalogDao.getExchange(targetCode) != null) {
          return@withContext Result.failure(
            IllegalArgumentException("An exchange source with code '$targetCode' already exists.")
          )
        }
        val updatedEntity =
          existing.copy(
            code = targetCode,
            displayName = validation.normalizedName,
            sourceType = sourceType.name,
            sourceUrl = validation.normalizedUrl,
            lastError = if (existing.sourceUrl != validation.normalizedUrl) "" else existing.lastError,
          )
        catalogDao.renameExchangeAndStocks(cleanOld, updatedEntity)
        Result.success(updatedEntity.toDomain())
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun importExchangeFromUri(
    context: Context,
    exchangeCode: String,
    displayName: String,
    uri: Uri,
  ): Result<Int> =
    withContext(Dispatchers.IO) {
      try {
        val cleanCode = exchangeCode.trim().uppercase().take(20)
        require(cleanCode.isNotEmpty()) { "Exchange code is required." }
        val stream =
          context.contentResolver.openInputStream(uri)
            ?: return@withContext Result.failure(IllegalStateException("Unable to open file."))
        val bundle = stream.use {
          syncService.parseNormalizedFromInputStream(cleanCode, it, uri.lastPathSegment.orEmpty())
        }
        if (bundle.securities.isEmpty()) {
          return@withContext Result.failure(
            IllegalStateException("No valid stock rows found in selected file.")
          )
        }
        val now = System.currentTimeMillis()
        catalogDao.upsertNormalizedExchangeData(
          exchange =
            ExchangeDatabaseEntity(
              code = cleanCode,
              displayName = displayName.trim().ifBlank { cleanCode },
              sourceType = ExchangeSourceType.LOCAL_FILE.name,
              sourceUrl = uri.lastPathSegment.orEmpty(),
              stockCount = bundle.securities.size,
              lastSyncedMillis = now,
              lastError = "",
            ),
          companies = bundle.companies,
          securities = bundle.securities,
          quotes = bundle.quotes,
          historicalSnapshots = bundle.historicalSnapshots,
          legacyCatalog = bundle.legacyCatalog,
        )
        Result.success(bundle.securities.size)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun addManualStockToCatalog(
    exchangeCode: String,
    symbol: String,
    companyName: String,
    shareCategory: String,
    lastPrice: Double,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val cleanCode = exchangeCode.trim().uppercase().take(20)
        val cleanSym = symbol.trim().uppercase().take(20)
        require(cleanCode.isNotEmpty() && cleanSym.isNotEmpty()) {
          "Exchange and symbol are required."
        }
        val now = System.currentTimeMillis()
        val resolvedName = companyName.trim().ifBlank { cleanSym }.take(120)
        val cleanCat = shareCategory.trim().take(20)
        val secType = SecurityType.classify(cleanSym, resolvedName, cleanCat)
        val securityId = "${cleanCode}__$cleanSym"
        val companyId = "${cleanCode}__CO_${resolvedName.uppercase(Locale.US).hashCode().toUInt().toString(16)}"

        val existingEx = catalogDao.getExchange(cleanCode)
        val updatedEx =
          if (existingEx == null) {
            ExchangeDatabaseEntity(
              code = cleanCode,
              displayName = cleanCode,
              sourceType = ExchangeSourceType.LOCAL_FILE.name,
              sourceUrl = "",
              stockCount = 1,
              lastSyncedMillis = now,
            )
          } else {
            existingEx.copy(stockCount = existingEx.stockCount + 1, lastSyncedMillis = now)
          }

        val priceNullable = lastPrice.takeIf { it > 0.0 }
        catalogDao.upsertNormalizedExchangeData(
          exchange = updatedEx,
          companies = listOf(
            CompanyEntity(
              companyId = companyId,
              exchangeCode = cleanCode,
              name = resolvedName,
              updatedAtMillis = now,
            )
          ),
          securities = listOf(
            SecurityEntity(
              securityId = securityId,
              exchangeCode = cleanCode,
              companyId = companyId,
              symbol = cleanSym,
              securityName = resolvedName,
              securityType = secType.name,
              marketCategory = cleanCat.uppercase(Locale.US),
              updatedAtMillis = now,
            )
          ),
          quotes =
            if (priceNullable != null) {
              listOf(
                LatestQuoteEntity(
                  securityId = securityId,
                  exchangeCode = cleanCode,
                  symbol = cleanSym,
                  ltp = priceNullable,
                  quoteTimestampMillis = now,
                  sourceEndpoint = "MANUAL",
                  fetchedAtMillis = now,
                )
              )
            } else emptyList(),
          historicalSnapshots = emptyList(),
          legacyCatalog = listOf(
            StockCatalogEntity(
              catalogId = securityId,
              exchangeCode = cleanCode,
              symbol = cleanSym,
              companyName = resolvedName,
              shareCategory = cleanCat,
              lastPrice = lastPrice.coerceAtLeast(0.0),
              changePct = 0.0,
              updatedAtMillis = now,
            )
          ),
        )
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun removeExchange(exchangeCode: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        catalogDao.removeExchangeAndStocks(exchangeCode)
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun refreshActiveHoldingsQuotes(
    holdings: List<HoldingPosition>
  ): Result<WholeDatabaseRefreshSummary> =
    withContext(Dispatchers.IO) {
      val remoteExchanges =
        catalogDao.getExchangesOnce().filter {
          it.sourceType != ExchangeSourceType.LOCAL_FILE.name
        }

      var syncedExchanges = 0
      var failedExchanges = 0
      var totalCatalogStocks = 0
      var lastPullError: Throwable? = null

      if (remoteExchanges.isNotEmpty()) {
        val pullResults =
          coroutineScope {
            remoteExchanges.map { ex ->
              async { pullExchangeDatabase(ex.toDomain()) }
            }.awaitAll()
          }
        for (res in pullResults) {
          res.fold(
            onSuccess = { stockCount ->
              syncedExchanges++
              totalCatalogStocks += stockCount
            },
            onFailure = { err ->
              failedExchanges++
              lastPullError = err
            },
          )
        }
      }

      var updatedCount = 0
      val now = System.currentTimeMillis()
      for (pos in holdings) {
        val normalizedPrice =
          catalogDao.findExactNormalizedSecurity(pos.marketType, pos.symbol)?.let { sec ->
            sec.ltp?.takeIf { it > 0.0 }
              ?: sec.closePrice?.takeIf { it > 0.0 }
              ?: sec.ycp?.takeIf { it > 0.0 }
          }
        val chosen = normalizedPrice ?: syncService.fetchLatestQuotePrice(pos.symbol, pos.marketType)
        if (chosen != null && chosen > 0.0 && !isVaultConfiguredAndLocked()) {
          portfolioDao.upsertQuote(
            StockQuoteEntity(
              holdingKey = pos.key,
              symbol = pos.symbol,
              marketType = pos.marketType,
              currentPrice = chosen,
              updatedAtMillis = now,
            ).seal()
          )
          updatedCount++
        }
      }

      if (remoteExchanges.isNotEmpty() && syncedExchanges == 0 && updatedCount == 0 && lastPullError != null) {
        Result.failure(lastPullError)
      } else {
        notifyWidgetsChanged()
        Result.success(
          WholeDatabaseRefreshSummary(
            syncedExchanges = syncedExchanges,
            failedExchanges = failedExchanges,
            totalCatalogStocks = totalCatalogStocks,
            updatedHoldings = updatedCount,
          )
        )
      }
    }

  suspend fun exportPortfolioBackupJson(): String =
    withContext(Dispatchers.IO) {
      val settings = portfolioDao.getSettingsOnce()?.unseal() ?: PortfolioSettingsEntity()
      val accounts = portfolioDao.getAccountsOnce().mapNotNull { it.unsealOrNull() }
      val records = portfolioDao.getRecordsOnce().mapNotNull { it.unsealOrNull() }
      val quotes = portfolioDao.getQuotesOnce().mapNotNull { it.unsealOrNull() }
      val plainJson = PortfolioBackupCodec.encodeJson(settings, accounts, records, quotes)
      val ctx = appContext
      if (ctx != null) VaultStorageManager.encryptBackupPayloadIfConfigured(ctx, plainJson, "JSON")
      else plainJson
    }

  suspend fun exportPortfolioBackupBytes(format: BackupFileFormat): ByteArray =
    withContext(Dispatchers.IO) {
      val settings = portfolioDao.getSettingsOnce()?.unseal() ?: PortfolioSettingsEntity()
      val accounts = portfolioDao.getAccountsOnce().mapNotNull { it.unsealOrNull() }
      val records = portfolioDao.getRecordsOnce().mapNotNull { it.unsealOrNull() }
      val quotes = portfolioDao.getQuotesOnce().mapNotNull { it.unsealOrNull() }
      val encryptedCtx =
        appContext?.takeIf { VaultStorageManager.isBackupKeyConfigured(it) }
      val encryptedOverride =
        if (encryptedCtx != null) {
          val (rawPayload, payloadFormat) =
            when (format) {
              BackupFileFormat.JSON, BackupFileFormat.ZIP ->
                PortfolioBackupCodec.encodeJson(settings, accounts, records, quotes) to "JSON"
              BackupFileFormat.CSV ->
                PortfolioBackupCodec.encodeLedgerDelimited(accounts, records, ',') to "CSV"
              BackupFileFormat.TSV ->
                PortfolioBackupCodec.encodeLedgerDelimited(accounts, records, '\t') to "TSV"
            }
          VaultStorageManager.encryptBackupPayloadIfConfigured(encryptedCtx, rawPayload, payloadFormat)
        } else null
      val lockType = encryptedCtx?.let { VaultStorageManager.getBackupLockType(it) }
      PortfolioBackupCodec.encodeBackupBytes(
        format = format,
        settings = settings,
        accounts = accounts,
        records = records,
        quotes = quotes,
        encryptedJsonOverride = encryptedOverride,
        encryptionNoteLockType = lockType,
      )
    }

  suspend fun importPortfolioBackupJson(backupJson: String): Result<Int> {
    return importPortfolioBackupJsonResult(backupJson).fold(
      onSuccess = { res ->
        when (res) {
          is BackupImportResult.Imported -> Result.success(res.recordCount)
          is BackupImportResult.NeedsPassphrase ->
            Result.failure(
              IllegalStateException("Backup is encrypted (${res.lockType.label}). Enter its decryption key.")
            )
        }
      },
      onFailure = { Result.failure(it) },
    )
  }

  suspend fun importPortfolioBackupJsonResult(backupJson: String): Result<BackupImportResult> =
    withContext(Dispatchers.IO) {
      try {
        if (VaultCryptoEngine.isEncryptedBackupEnvelope(backupJson)) {
          val lockType =
            VaultCryptoEngine.parseEnvelopeHeader(backupJson)?.lockType ?: VaultLockType.PASSCODE
          return@withContext Result.success(
            BackupImportResult.NeedsPassphrase(envelopeJson = backupJson, lockType = lockType)
          )
        }
        importPlainPortfolioBackupJson(backupJson).map { count -> BackupImportResult.Imported(count) }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun decryptAndImportBackupEnvelope(
    envelopeJson: String,
    credential: String,
    lockType: VaultLockType,
  ): Result<Int> =
    withContext(Dispatchers.IO) {
      val decryptedResult = VaultCryptoEngine.decryptBackupEnvelope(envelopeJson, credential, lockType)
      val plainText =
        decryptedResult.getOrElse { err ->
          return@withContext Result.failure(
            IllegalArgumentException(
              err.localizedMessage ?: "Incorrect ${lockType.label}. Unable to decrypt backup."
            )
          )
        }
      when (val decoded = PortfolioBackupCodec.decodeBackupBytes(plainText.toByteArray(Charsets.UTF_8))) {
        is DecodedBackupPayload.FullJsonSnapshot -> importPlainPortfolioBackupJson(decoded.json)
        is DecodedBackupPayload.TabularRecords -> importTabularRecords(decoded)
        is DecodedBackupPayload.EncryptedEnvelope ->
          Result.failure(IllegalArgumentException("Nested encrypted backup is not supported."))
      }
    }

  private suspend fun importPlainPortfolioBackupJson(backupJson: String): Result<Int> =
    withContext(Dispatchers.IO) {
      try {
        val root = JSONObject(backupJson)
        val currentSettings = portfolioDao.getSettingsOnce()?.unseal() ?: PortfolioSettingsEntity()
        val settingsObj = root.optJSONObject("settings")
        val nextSettings =
          currentSettings.copy(
            currencySymbol = settingsObj?.optString("currencySymbol", currentSettings.currencySymbol)
              ?: currentSettings.currencySymbol,
            themeMode = settingsObj?.optString("themeMode", currentSettings.themeMode)
              ?: currentSettings.themeMode,
            colorTheme = settingsObj?.optString("colorTheme", currentSettings.colorTheme)
              ?: currentSettings.colorTheme,
            fontPreset = settingsObj?.optString("fontPreset", currentSettings.fontPreset)
              ?: currentSettings.fontPreset,
            categoriesCsv = settingsObj?.optString("categoriesCsv", currentSettings.categoriesCsv)
              ?: currentSettings.categoriesCsv,
            marketsCsv = settingsObj?.optString("marketsCsv", currentSettings.marketsCsv)
              ?: currentSettings.marketsCsv,
            marketBoardsCsv =
              settingsObj?.optString("marketBoardsCsv", currentSettings.marketBoardsCsv)
                ?: currentSettings.marketBoardsCsv,
            tradeFeeMode =
              settingsObj?.optString("tradeFeeMode", currentSettings.tradeFeeMode)
                ?: currentSettings.tradeFeeMode,
            defaultTradeFeePercent =
              settingsObj?.optDouble("defaultTradeFeePercent", currentSettings.defaultTradeFeePercent)
                ?: currentSettings.defaultTradeFeePercent,
            marketProxyUrl =
              settingsObj?.optString("marketProxyUrl", currentSettings.marketProxyUrl)
                ?: currentSettings.marketProxyUrl,
            updatedAtMillis = System.currentTimeMillis(),
          )

        val accArr = root.optJSONArray("accounts")
        val accounts = ArrayList<BrokerageAccountEntity>()
        if (accArr != null) {
          for (i in 0 until accArr.length()) {
            val o = accArr.optJSONObject(i) ?: continue
            val id = o.optString("id").ifBlank { UUID.randomUUID().toString() }
            accounts +=
              BrokerageAccountEntity(
                id = id,
                name = o.optString("name", "Main Brokerage").ifBlank { "Main Brokerage" },
                brokerName = o.optString("brokerName", ""),
                accountType = o.optString("accountType", "Brokerage").ifBlank { "Brokerage" },
                defaultFeePercent = o.optDouble("defaultFeePercent", 0.0).coerceAtLeast(0.0),
                colorHex = o.optLong("colorHex", 0xFF7129E6),
                createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
              ).seal()
          }
        }

        val recArr = root.optJSONArray("records") ?: JSONArray()
        val records = ArrayList<LedgerRecordEntity>(recArr.length())
        for (i in 0 until recArr.length()) {
          val o = recArr.optJSONObject(i) ?: continue
          records +=
            LedgerRecordEntity(
              id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
              accountId = o.optString("accountId", DEFAULT_ACCOUNT_ID).ifBlank { DEFAULT_ACCOUNT_ID },
              type = o.optString("type", RecordType.DEPOSIT.name),
              amount = o.optDouble("amount", 0.0),
              fee = o.optDouble("fee", 0.0),
              feePercent = o.optDouble("feePercent", 0.0),
              marketType = o.optString("marketType", ""),
              tradeMarketBoard = o.optString("tradeMarketBoard", "Public").ifBlank { "Public" },
              shareCategory = o.optString("shareCategory", ""),
              symbol = o.optString("symbol", ""),
              quantity = o.optDouble("quantity", 0.0),
              pricePerShare = o.optDouble("pricePerShare", 0.0),
              note = o.optString("note", ""),
              tradeTimestampMillis = o.optLong("tradeTimestampMillis", System.currentTimeMillis()),
              createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
              updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()),
            ).seal()
        }

        val qArr = root.optJSONArray("quotes") ?: JSONArray()
        val quotes = ArrayList<StockQuoteEntity>(qArr.length())
        for (i in 0 until qArr.length()) {
          val o = qArr.optJSONObject(i) ?: continue
          quotes +=
            StockQuoteEntity(
              holdingKey = o.optString("holdingKey"),
              symbol = o.optString("symbol"),
              marketType = o.optString("marketType"),
              currentPrice = o.optDouble("currentPrice", 0.0),
              updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()),
            ).seal()
        }

        portfolioDao.replaceAllFromBackup(nextSettings.seal(), records, quotes, accounts)
        notifyWidgetsChanged()
        Result.success(records.size)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun exportBackupToUri(
    context: Context,
    uri: Uri,
    format: BackupFileFormat = BackupFileFormat.JSON,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      try {
        val bytes = exportPortfolioBackupBytes(format)
        val stream =
          context.contentResolver.openOutputStream(uri)
            ?: return@withContext Result.failure(IllegalStateException("Unable to write to file."))
        stream.use { it.write(bytes) }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun importBackupFromUri(context: Context, uri: Uri): Result<BackupImportResult> =
    withContext(Dispatchers.IO) {
      try {
        val stream =
          context.contentResolver.openInputStream(uri)
            ?: return@withContext Result.failure(IllegalStateException("Unable to open backup file."))
        val bytes = stream.use { it.readBytes() }
        when (val decoded = PortfolioBackupCodec.decodeBackupBytes(bytes)) {
          is DecodedBackupPayload.EncryptedEnvelope ->
            importPortfolioBackupJsonResult(decoded.envelopeJson)
          is DecodedBackupPayload.FullJsonSnapshot ->
            importPortfolioBackupJsonResult(decoded.json)
          is DecodedBackupPayload.TabularRecords ->
            importTabularRecords(decoded).map { count -> BackupImportResult.Imported(count) }
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  private suspend fun importTabularRecords(
    decoded: DecodedBackupPayload.TabularRecords,
  ): Result<Int> =
    withContext(Dispatchers.IO) {
      try {
        if (decoded.accountNamesById.isNotEmpty()) {
          val existingIds =
            portfolioDao.getAccountsOnce().mapNotNull { it.unsealOrNull()?.id }.toSet()
          val missingAccounts =
            decoded.accountNamesById
              .filterKeys { it !in existingIds }
              .map { (id, name) ->
                BrokerageAccountEntity(id = id, name = name.take(40))
              }
          if (missingAccounts.isNotEmpty()) {
            portfolioDao.insertAccountsIfAbsent(missingAccounts)
          }
        }
        decoded.records.chunked(400).forEach { portfolioDao.upsertRecords(it) }
        notifyWidgetsChanged()
        Result.success(decoded.records.size)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  private fun normalizeRecord(
    record: LedgerRecord,
    isEdit: Boolean,
    now: Long,
  ): LedgerRecordEntity {
    val type = record.recordType
    val cleanId =
      if (isEdit && record.id.isNotBlank()) record.id else UUID.randomUUID().toString()
    val cleanAccountId = record.accountId.trim().ifBlank { DEFAULT_ACCOUNT_ID }
    val created = if (isEdit && record.createdAtMillis > 0L) record.createdAtMillis else now
    val tradeTs = if (record.tradeTimestampMillis > 0L) record.tradeTimestampMillis else now
    val cleanFee = record.fee.coerceAtLeast(0.0)
    val cleanFeePercent = record.feePercent.coerceIn(0.0, 25.0)
    val cleanNote = record.note.trim().take(200)

    return when (type) {
      RecordType.DEPOSIT, RecordType.WITHDRAWAL -> {
        require(record.amount > 0.0) { "Amount must be greater than zero." }
        LedgerRecordEntity(
          id = cleanId,
          accountId = cleanAccountId,
          type = type.name,
          amount = record.amount,
          fee = cleanFee,
          feePercent = 0.0,
          marketType = "",
          tradeMarketBoard = "",
          shareCategory = "",
          symbol = "",
          quantity = 0.0,
          pricePerShare = 0.0,
          note = cleanNote,
          tradeTimestampMillis = tradeTs,
          createdAtMillis = created,
          updatedAtMillis = now,
        )
      }
      RecordType.BUY, RecordType.SELL -> {
        val cleanMkt = record.marketType.trim().uppercase().take(40)
        val cleanBoard = record.tradeMarketBoard.trim().ifBlank { "Public" }.take(24)
        val cleanCat = record.shareCategory.trim().take(20)
        val cleanSym = record.symbol.trim().uppercase().take(20)
        require(cleanMkt.isNotEmpty() && cleanCat.isNotEmpty() && cleanSym.isNotEmpty()) {
          "Symbol, market type, and share category are required."
        }
        require(record.quantity > 0.0 && record.pricePerShare > 0.0) {
          "Quantity and share price must be greater than zero."
        }
        val subtotal = record.quantity * record.pricePerShare
        val resolvedFee =
          if (cleanFeePercent > 0.0 && cleanFee <= 0.0) subtotal * (cleanFeePercent / 100.0)
          else cleanFee
        LedgerRecordEntity(
          id = cleanId,
          accountId = cleanAccountId,
          type = type.name,
          amount = subtotal,
          fee = resolvedFee,
          feePercent = cleanFeePercent,
          marketType = cleanMkt,
          tradeMarketBoard = cleanBoard,
          shareCategory = cleanCat,
          symbol = cleanSym,
          quantity = record.quantity,
          pricePerShare = record.pricePerShare,
          note = cleanNote,
          tradeTimestampMillis = tradeTs,
          createdAtMillis = created,
          updatedAtMillis = now,
        )
      }
    }
  }

  private fun cleanDisplayCategoryToken(raw: String): String? {
    val t = raw.replace(Regex("\\s+"), " ").trim()
    if (t.isEmpty() || t.length > 20) return null
    if (t.any { it in charArrayOf('<', '>', '{', '}', ';', ':', '=', '/', '\\', '"', '\'', '(', ')') }) {
      return null
    }
    if (t.toDoubleOrNull() != null) return null
    val upper = t.uppercase(Locale.US)
    if (upper in StockExchangeSyncService.NON_STOCK_KEYWORDS ||
        upper.lowercase(Locale.US) in StockExchangeSyncService.UNAVAILABLE_TOKENS
    ) {
      return null
    }
    if (!t.any { it.isLetter() }) return null
    return t
  }

  private fun sanitizeStoredCategoriesCsv(csv: String): List<String> {
    if (csv.isEmpty()) return emptyList()
    val cleaned =
      csv
        .split(",")
        .mapNotNull { cleanDisplayCategoryToken(it) }
        .distinct()
        .take(30)
    return cleaned.ifEmpty { DEFAULT_SHARE_CATEGORIES }
  }

  private fun PortfolioSettingsEntity.toDomain(): UserPortfolioSettings {
    val cats = sanitizeStoredCategoriesCsv(categoriesCsv)
    val mkts =
      marketsCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .ifEmpty { DEFAULT_MARKETS }
    val boards =
      marketBoardsCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .ifEmpty { DEFAULT_MARKET_BOARDS }
    return UserPortfolioSettings(
      currencySymbol = currencySymbol,
      themeMode = themeMode,
      colorTheme = colorTheme,
      fontPreset = fontPreset,
      categories = cats,
      markets = mkts,
      marketBoards = boards,
      tradeFeeMode = tradeFeeMode,
      defaultTradeFeePercent = defaultTradeFeePercent,
      localAutoBackupUri = localAutoBackupUri,
      localAutoBackupFolderName = localAutoBackupFolderName,
      localAutoBackupFrequency = localAutoBackupFrequency,
      lastLocalBackupMillis = lastLocalBackupMillis,
      activeBackupProvider = activeBackupProvider,
      remoteServerUrl = remoteServerUrl,
      remoteUsername = remoteUsername,
      remoteFolder = remoteFolder,
      lastRemoteSyncMillis = lastRemoteSyncMillis,
      autoRemoteSync = autoRemoteSync,
      appLockEnabled = appLockEnabled,
      lockOnBackground = lockOnBackground,
      marketProxyUrl = marketProxyUrl,
      navbarStyle = navbarStyle,
    )
  }

  private fun BrokerageAccountEntity.toDomain() =
    BrokerageAccount(
      id = id,
      name = name,
      brokerName = brokerName,
      accountType = accountType,
      defaultFeePercent = defaultFeePercent,
      colorHex = colorHex,
      createdAtMillis = createdAtMillis,
    )

  private fun LedgerRecordEntity.toDomain() =
    LedgerRecord(
      id = id,
      accountId = accountId,
      type = type,
      amount = amount,
      fee = fee,
      feePercent = feePercent,
      marketType = marketType,
      tradeMarketBoard = tradeMarketBoard,
      shareCategory = shareCategory,
      symbol = symbol,
      quantity = quantity,
      pricePerShare = pricePerShare,
      note = note,
      tradeTimestampMillis = tradeTimestampMillis,
      createdAtMillis = createdAtMillis,
      updatedAtMillis = updatedAtMillis,
    )

  private fun StockQuoteEntity.toDomain() =
    StockQuote(
      id = holdingKey,
      symbol = symbol,
      marketType = marketType,
      currentPrice = currentPrice,
      updatedAtMillis = updatedAtMillis,
    )

  private fun ExchangeDatabaseEntity.toDomain() =
    ExchangeDatabase(
      code = code,
      displayName = displayName,
      sourceType = ExchangeSourceType.fromRaw(sourceType),
      sourceUrl = sourceUrl,
      stockCount = stockCount,
      lastSyncedMillis = lastSyncedMillis,
      lastError = lastError,
    )

  private fun SecurityCatalogTuple.toDomain(): StockCatalogItem {
    val effective =
      ltp?.takeIf { it > 0.0 }
        ?: closePrice?.takeIf { it > 0.0 }
        ?: ycp?.takeIf { it > 0.0 }
        ?: 0.0
    val resolvedName =
      companyName?.takeIf { it.isNotBlank() && !it.equals(symbol, true) } ?: securityName
    return StockCatalogItem(
      catalogId = securityId,
      exchangeCode = exchangeCode,
      symbol = symbol,
      companyName = resolvedName,
      shareCategory = marketCategory,
      lastPrice = effective,
      changePct = changePct ?: 0.0,
      updatedAtMillis = updatedAtMillis,
      securityType = SecurityType.fromRaw(securityType),
      sector = sector,
      board = board,
      ltp = ltp,
      ycp = ycp,
      openPrice = openPrice,
      highPrice = highPrice,
      lowPrice = lowPrice,
      closePrice = closePrice,
      volume = volume,
      turnover = turnover,
      tradeCount = tradeCount,
      changePctNullable = changePct,
      quoteTimestampMillis = quoteTimestampMillis,
      sourceEndpoint = sourceEndpoint,
    )
  }

  private fun HistoricalPriceEntity.toDomain() =
    HistoricalPriceBar(
      historyId = historyId,
      securityId = securityId,
      exchangeCode = exchangeCode,
      symbol = symbol,
      tradeDateIso = tradeDateIso,
      openPrice = openPrice,
      highPrice = highPrice,
      lowPrice = lowPrice,
      closePrice = closePrice,
      ltp = ltp,
      ycp = ycp,
      volume = volume,
      turnover = turnover,
      tradeCount = tradeCount,
      sourceType = sourceType,
      recordedAtMillis = recordedAtMillis,
    )

  private fun PortfolioSettingsEntity.seal(): PortfolioSettingsEntity =
    this.copy(encryptedPayload = "")

  private fun PortfolioSettingsEntity.unseal(): PortfolioSettingsEntity {
    if (!encryptedPayload.startsWith(VaultCryptoEngine.FIELD_PREFIX_V1)) return this
    if (!VaultStorageManager.canUnsealLegacyRows()) return this
    return runCatching {
      val json = VaultStorageManager.unsealLegacyString(encryptedPayload)
      val obj = JSONObject(json)
      copy(
        currencySymbol = obj.optString("currencySymbol", currencySymbol),
        categoriesCsv = obj.optString("categoriesCsv", categoriesCsv),
        marketsCsv = obj.optString("marketsCsv", marketsCsv),
        marketBoardsCsv = obj.optString("marketBoardsCsv", marketBoardsCsv),
        tradeFeeMode = obj.optString("tradeFeeMode", tradeFeeMode),
        defaultTradeFeePercent = obj.optDouble("defaultTradeFeePercent", defaultTradeFeePercent),
        localAutoBackupUri = obj.optString("localAutoBackupUri", localAutoBackupUri),
        localAutoBackupFolderName = obj.optString("localAutoBackupFolderName", localAutoBackupFolderName),
        localAutoBackupFrequency = obj.optString("localAutoBackupFrequency", localAutoBackupFrequency),
        lastLocalBackupMillis = obj.optLong("lastLocalBackupMillis", lastLocalBackupMillis),
        activeBackupProvider = obj.optString("activeBackupProvider", activeBackupProvider),
        remoteServerUrl = obj.optString("remoteServerUrl", remoteServerUrl),
        remoteUsername = obj.optString("remoteUsername", remoteUsername),
        remoteFolder = obj.optString("remoteFolder", remoteFolder),
        lastRemoteSyncMillis = obj.optLong("lastRemoteSyncMillis", lastRemoteSyncMillis),
        autoRemoteSync = obj.optBoolean("autoRemoteSync", autoRemoteSync),
        marketProxyUrl = obj.optString("marketProxyUrl", marketProxyUrl),
      )
    }.getOrDefault(this)
  }

  private fun BrokerageAccountEntity.seal(): BrokerageAccountEntity =
    this.copy(encryptedPayload = "")

  private fun BrokerageAccountEntity.unsealOrNull(): BrokerageAccountEntity? {
    if (!encryptedPayload.startsWith(VaultCryptoEngine.FIELD_PREFIX_V1)) return this
    if (!VaultStorageManager.canUnsealLegacyRows()) return null
    return runCatching {
      val obj = JSONObject(VaultStorageManager.unsealLegacyString(encryptedPayload))
      copy(
        name = obj.optString("name", name),
        brokerName = obj.optString("brokerName", ""),
        accountType = obj.optString("accountType", "Brokerage"),
        defaultFeePercent = obj.optDouble("defaultFeePercent", 0.0),
        colorHex = obj.optLong("colorHex", colorHex),
        createdAtMillis = obj.optLong("createdAtMillis", createdAtMillis),
      )
    }.getOrNull()
  }

  private fun LedgerRecordEntity.seal(): LedgerRecordEntity =
    this.copy(encryptedPayload = "")

  private fun LedgerRecordEntity.unsealOrNull(): LedgerRecordEntity? {
    if (!encryptedPayload.startsWith(VaultCryptoEngine.FIELD_PREFIX_V1)) return this
    if (!VaultStorageManager.canUnsealLegacyRows()) return null
    return runCatching {
      val obj = JSONObject(VaultStorageManager.unsealLegacyString(encryptedPayload))
      copy(
        accountId = obj.optString("accountId", DEFAULT_ACCOUNT_ID),
        type = obj.optString("type", RecordType.DEPOSIT.name),
        amount = obj.optDouble("amount", 0.0),
        fee = obj.optDouble("fee", 0.0),
        feePercent = obj.optDouble("feePercent", 0.0),
        marketType = obj.optString("marketType", ""),
        tradeMarketBoard = obj.optString("tradeMarketBoard", "Public"),
        shareCategory = obj.optString("shareCategory", ""),
        symbol = obj.optString("symbol", ""),
        quantity = obj.optDouble("quantity", 0.0),
        pricePerShare = obj.optDouble("pricePerShare", 0.0),
        note = obj.optString("note", ""),
        tradeTimestampMillis = obj.optLong("tradeTimestampMillis", 0L),
        createdAtMillis = obj.optLong("createdAtMillis", 0L),
        updatedAtMillis = obj.optLong("updatedAtMillis", updatedAtMillis),
      )
    }.getOrNull()
  }

  private fun StockQuoteEntity.seal(): StockQuoteEntity =
    this.copy(encryptedPayload = "")

  private fun StockQuoteEntity.unsealOrNull(): StockQuoteEntity? {
    if (!encryptedPayload.startsWith(VaultCryptoEngine.FIELD_PREFIX_V1)) return this
    if (!VaultStorageManager.canUnsealLegacyRows()) return null
    return runCatching {
      val obj = JSONObject(VaultStorageManager.unsealLegacyString(encryptedPayload))
      copy(
        symbol = obj.optString("symbol", ""),
        marketType = obj.optString("marketType", ""),
        currentPrice = obj.optDouble("currentPrice", 0.0),
        updatedAtMillis = obj.optLong("updatedAtMillis", updatedAtMillis),
      )
    }.getOrNull()
  }
}
