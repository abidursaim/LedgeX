package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "portfolio_settings")
data class PortfolioSettingsEntity(
  @PrimaryKey val id: Int = 1,
  val currencySymbol: String = "৳",
  val themeMode: String = "SYSTEM",
  val colorTheme: String = "PURPLE",
  val fontPreset: String = "JAKARTA",
  val categoriesCsv: String = "A,B,C,N,Z",
  val marketsCsv: String = "DSE,CSE,NYSE,NASDAQ",
  val marketBoardsCsv: String = "Public,Spot,Block,SME,ATB,OTC",
  val tradeFeeMode: String = "FIXED",
  val defaultTradeFeePercent: Double = 0.0,
  val localAutoBackupUri: String = "",
  val localAutoBackupFolderName: String = "",
  val localAutoBackupFrequency: String = "OFF",
  val lastLocalBackupMillis: Long = 0L,
  val autoDriveSync: Boolean = false,
  val lastDriveSyncMillis: Long = 0L,
  val googleEmail: String? = null,
  val googleDisplayName: String? = null,
  val activeBackupProvider: String = "LOCAL_FILE",
  val remoteServerUrl: String = "",
  val remoteUsername: String = "",
  val remoteFolder: String = "LedgeX",
  val lastRemoteSyncMillis: Long = 0L,
  val autoRemoteSync: Boolean = false,
  val appLockEnabled: Boolean = false,
  val lockOnBackground: Boolean = true,
  val marketProxyUrl: String = "",
  val navbarStyle: String = "NORMAL",
  val updatedAtMillis: Long = System.currentTimeMillis(),
  val encryptedPayload: String = "",
)

@Entity(tableName = "brokerage_accounts")
data class BrokerageAccountEntity(
  @PrimaryKey val id: String,
  val name: String,
  val brokerName: String = "",
  val accountType: String = "Brokerage",
  val defaultFeePercent: Double = 0.0,
  val colorHex: Long = 0xFF7129E6,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val encryptedPayload: String = "",
)

@Entity(
  tableName = "ledger_records",
  indices = [
    Index(value = ["tradeTimestampMillis"]),
    Index(value = ["type"]),
    Index(value = ["symbol"]),
    Index(value = ["accountId"]),
  ],
)
data class LedgerRecordEntity(
  @PrimaryKey val id: String,
  val accountId: String = "default",
  val type: String,
  val amount: Double,
  val fee: Double,
  val feePercent: Double = 0.0,
  val marketType: String,
  val tradeMarketBoard: String = "Public",
  val shareCategory: String,
  val symbol: String,
  val quantity: Double,
  val pricePerShare: Double,
  val note: String,
  val tradeTimestampMillis: Long,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
  val encryptedPayload: String = "",
)

@Entity(tableName = "stock_quotes")
data class StockQuoteEntity(
  @PrimaryKey val holdingKey: String,
  val symbol: String,
  val marketType: String,
  val currentPrice: Double,
  val updatedAtMillis: Long,
  val encryptedPayload: String = "",
)

@Entity(tableName = "exchange_databases")
data class ExchangeDatabaseEntity(
  @PrimaryKey val code: String,
  val displayName: String,
  val sourceType: String,
  val sourceUrl: String,
  val stockCount: Int,
  val lastSyncedMillis: Long,
  val lastError: String = "",
)

@Entity(
  tableName = "stock_catalog",
  indices = [
    Index(value = ["exchangeCode"]),
    Index(value = ["symbol"]),
    Index(value = ["exchangeCode", "symbol"]),
  ],
)
data class StockCatalogEntity(
  @PrimaryKey val catalogId: String,
  val exchangeCode: String,
  val symbol: String,
  val companyName: String,
  val shareCategory: String,
  val lastPrice: Double,
  val changePct: Double,
  val updatedAtMillis: Long,
)

@Entity(
  tableName = "companies",
  indices = [
    Index(value = ["exchangeCode", "name"], unique = true),
    Index(value = ["exchangeCode"]),
  ],
)
data class CompanyEntity(
  @PrimaryKey val companyId: String,
  val exchangeCode: String,
  val name: String,
  val sector: String? = null,
  val industry: String? = null,
  val website: String? = null,
  val updatedAtMillis: Long = 0L,
)

@Entity(
  tableName = "securities",
  indices = [
    Index(value = ["exchangeCode", "symbol"], unique = true),
    Index(value = ["companyId"]),
    Index(value = ["securityType"]),
  ],
)
data class SecurityEntity(
  @PrimaryKey val securityId: String,
  val exchangeCode: String,
  val companyId: String,
  val symbol: String,
  val securityName: String,
  val securityType: String,
  val marketCategory: String = "",
  val board: String? = null,
  val sector: String? = null,
  val isActive: Boolean = true,
  val updatedAtMillis: Long = 0L,
)

@Entity(
  tableName = "latest_quotes",
  indices = [
    Index(value = ["exchangeCode", "symbol"], unique = true),
  ],
)
data class LatestQuoteEntity(
  @PrimaryKey val securityId: String,
  val exchangeCode: String,
  val symbol: String,
  val ltp: Double? = null,
  val ycp: Double? = null,
  val openPrice: Double? = null,
  val highPrice: Double? = null,
  val lowPrice: Double? = null,
  val closePrice: Double? = null,
  val volume: Long? = null,
  val turnover: Double? = null,
  val tradeCount: Int? = null,
  val changePct: Double? = null,
  val quoteTimestampMillis: Long? = null,
  val sourceEndpoint: String = "",
  val fetchedAtMillis: Long = 0L,
)

@Entity(
  tableName = "historical_prices",
  indices = [
    Index(value = ["securityId", "tradeDateIso"], unique = true),
    Index(value = ["exchangeCode", "symbol", "tradeDateIso"]),
  ],
)
data class HistoricalPriceEntity(
  @PrimaryKey val historyId: String,
  val securityId: String,
  val exchangeCode: String,
  val symbol: String,
  val tradeDateIso: String,
  val openPrice: Double? = null,
  val highPrice: Double? = null,
  val lowPrice: Double? = null,
  val closePrice: Double? = null,
  val ltp: Double? = null,
  val ycp: Double? = null,
  val volume: Long? = null,
  val turnover: Double? = null,
  val tradeCount: Int? = null,
  val sourceType: String = "DAILY_SNAPSHOT",
  val recordedAtMillis: Long = 0L,
)

data class SecurityCatalogTuple(
  val securityId: String,
  val exchangeCode: String,
  val companyId: String,
  val symbol: String,
  val securityName: String,
  val companyName: String?,
  val securityType: String,
  val marketCategory: String,
  val board: String?,
  val sector: String?,
  val ltp: Double?,
  val ycp: Double?,
  val openPrice: Double?,
  val highPrice: Double?,
  val lowPrice: Double?,
  val closePrice: Double?,
  val volume: Long?,
  val turnover: Double?,
  val tradeCount: Int?,
  val changePct: Double?,
  val quoteTimestampMillis: Long?,
  val sourceEndpoint: String?,
  val updatedAtMillis: Long,
)

@Dao
interface PortfolioDao {
  @Query("SELECT * FROM portfolio_settings WHERE id = 1")
  fun observeSettings(): Flow<PortfolioSettingsEntity?>

  @Query("SELECT * FROM portfolio_settings WHERE id = 1")
  suspend fun getSettingsOnce(): PortfolioSettingsEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSettings(settings: PortfolioSettingsEntity)

  @Query("SELECT * FROM brokerage_accounts ORDER BY CASE WHEN id = 'default' THEN 0 ELSE 1 END, createdAtMillis ASC")
  fun observeAccounts(): Flow<List<BrokerageAccountEntity>>

  @Query("SELECT * FROM brokerage_accounts ORDER BY CASE WHEN id = 'default' THEN 0 ELSE 1 END, createdAtMillis ASC")
  suspend fun getAccountsOnce(): List<BrokerageAccountEntity>

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAccountsIfAbsent(accounts: List<BrokerageAccountEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAccount(account: BrokerageAccountEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAccounts(accounts: List<BrokerageAccountEntity>)

  @Query("DELETE FROM brokerage_accounts WHERE id = :id")
  suspend fun deleteAccountById(id: String)

  @Query("DELETE FROM brokerage_accounts")
  suspend fun clearAccounts()

  @Query("UPDATE ledger_records SET accountId = :targetAccountId WHERE accountId = :sourceAccountId")
  suspend fun reassignRecordsAccount(sourceAccountId: String, targetAccountId: String)

  @Query("SELECT * FROM ledger_records ORDER BY tradeTimestampMillis DESC, createdAtMillis DESC")
  fun observeRecords(): Flow<List<LedgerRecordEntity>>

  @Query("SELECT * FROM ledger_records ORDER BY tradeTimestampMillis DESC, createdAtMillis DESC")
  suspend fun getRecordsOnce(): List<LedgerRecordEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecord(record: LedgerRecordEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecords(records: List<LedgerRecordEntity>)

  @Query("DELETE FROM ledger_records WHERE id = :id")
  suspend fun deleteRecordById(id: String)

  @Query("DELETE FROM ledger_records")
  suspend fun clearRecords()

  @Query("SELECT * FROM stock_quotes")
  fun observeQuotes(): Flow<List<StockQuoteEntity>>

  @Query("SELECT * FROM stock_quotes")
  suspend fun getQuotesOnce(): List<StockQuoteEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertQuote(quote: StockQuoteEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertQuotes(quotes: List<StockQuoteEntity>)

  @Query("DELETE FROM stock_quotes")
  suspend fun clearQuotes()

  @Transaction
  suspend fun replaceAllFromBackup(
    settings: PortfolioSettingsEntity,
    records: List<LedgerRecordEntity>,
    quotes: List<StockQuoteEntity>,
    accounts: List<BrokerageAccountEntity> = emptyList(),
  ) {
    upsertSettings(settings)
    if (accounts.isNotEmpty()) {
      clearAccounts()
      upsertAccounts(accounts)
    }
    clearRecords()
    if (records.isNotEmpty()) upsertRecords(records)
    clearQuotes()
    if (quotes.isNotEmpty()) upsertQuotes(quotes)
  }
}

@Dao
interface ExchangeCatalogDao {
  @Query("SELECT * FROM exchange_databases ORDER BY stockCount DESC, code ASC")
  fun observeExchanges(): Flow<List<ExchangeDatabaseEntity>>

  @Query("SELECT * FROM exchange_databases ORDER BY stockCount DESC, code ASC")
  suspend fun getExchangesOnce(): List<ExchangeDatabaseEntity>

  @Query("SELECT * FROM exchange_databases WHERE code = :code LIMIT 1")
  suspend fun getExchange(code: String): ExchangeDatabaseEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertExchange(exchange: ExchangeDatabaseEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertExchangesIfAbsent(exchanges: List<ExchangeDatabaseEntity>)

  @Query("DELETE FROM exchange_databases WHERE code = :code")
  suspend fun deleteExchange(code: String)

  @Query("DELETE FROM stock_catalog WHERE exchangeCode = :exchangeCode")
  suspend fun deleteStocksForExchange(exchangeCode: String)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertStocks(stocks: List<StockCatalogEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCompanies(companies: List<CompanyEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSecurities(securities: List<SecurityEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertLatestQuotes(quotes: List<LatestQuoteEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHistoricalPrices(bars: List<HistoricalPriceEntity>)

  @Query("SELECT * FROM companies WHERE exchangeCode = :exchangeCode")
  suspend fun getCompaniesForExchange(exchangeCode: String): List<CompanyEntity>

  @Query("SELECT * FROM securities WHERE exchangeCode = :exchangeCode")
  suspend fun getSecuritiesForExchange(exchangeCode: String): List<SecurityEntity>

  @Query("SELECT * FROM latest_quotes WHERE exchangeCode = :exchangeCode")
  suspend fun getLatestQuotesForExchange(exchangeCode: String): List<LatestQuoteEntity>

  @Query("SELECT * FROM latest_quotes WHERE COALESCE(ltp, closePrice, ycp, 0) > 0")
  fun observeAllLatestQuotes(): Flow<List<LatestQuoteEntity>>

  @Query("SELECT * FROM latest_quotes WHERE COALESCE(ltp, closePrice, ycp, 0) > 0")
  suspend fun getAllLatestQuotesOnce(): List<LatestQuoteEntity>

  @Query("DELETE FROM latest_quotes WHERE exchangeCode = :exchangeCode")
  suspend fun deleteLatestQuotesForExchange(exchangeCode: String)

  @Query("DELETE FROM securities WHERE exchangeCode = :exchangeCode")
  suspend fun deleteSecuritiesForExchange(exchangeCode: String)

  @Query("DELETE FROM companies WHERE exchangeCode = :exchangeCode")
  suspend fun deleteCompaniesForExchange(exchangeCode: String)

  @Query("DELETE FROM historical_prices WHERE exchangeCode = :exchangeCode")
  suspend fun deleteHistoricalPricesForExchange(exchangeCode: String)

  @Query(
    """
    SELECT
      s.securityId AS securityId,
      s.exchangeCode AS exchangeCode,
      s.companyId AS companyId,
      s.symbol AS symbol,
      s.securityName AS securityName,
      c.name AS companyName,
      s.securityType AS securityType,
      s.marketCategory AS marketCategory,
      s.board AS board,
      COALESCE(NULLIF(s.sector, ''), c.sector) AS sector,
      q.ltp AS ltp,
      q.ycp AS ycp,
      q.openPrice AS openPrice,
      q.highPrice AS highPrice,
      q.lowPrice AS lowPrice,
      q.closePrice AS closePrice,
      q.volume AS volume,
      q.turnover AS turnover,
      q.tradeCount AS tradeCount,
      q.changePct AS changePct,
      q.quoteTimestampMillis AS quoteTimestampMillis,
      q.sourceEndpoint AS sourceEndpoint,
      MAX(s.updatedAtMillis, COALESCE(q.fetchedAtMillis, 0)) AS updatedAtMillis
    FROM securities s
    LEFT JOIN companies c ON s.companyId = c.companyId
    LEFT JOIN latest_quotes q ON s.securityId = q.securityId
    WHERE (:exchangeCode = '' OR s.exchangeCode = :exchangeCode)
      AND (:securityType = '' OR :securityType = 'ALL' OR s.securityType = :securityType)
      AND (
        :query = ''
        OR s.symbol LIKE :query || '%' COLLATE NOCASE
        OR s.securityName LIKE '%' || :query || '%' COLLATE NOCASE
        OR c.name LIKE '%' || :query || '%' COLLATE NOCASE
      )
    ORDER BY
      CASE WHEN s.symbol LIKE :query || '%' COLLATE NOCASE THEN 0 ELSE 1 END,
      s.symbol ASC
    LIMIT :limit
    """
  )
  fun searchNormalizedSecurities(
    exchangeCode: String,
    securityType: String,
    query: String,
    limit: Int = 80,
  ): Flow<List<SecurityCatalogTuple>>

  @Query(
    """
    SELECT
      s.securityId AS securityId,
      s.exchangeCode AS exchangeCode,
      s.companyId AS companyId,
      s.symbol AS symbol,
      s.securityName AS securityName,
      c.name AS companyName,
      s.securityType AS securityType,
      s.marketCategory AS marketCategory,
      s.board AS board,
      COALESCE(NULLIF(s.sector, ''), c.sector) AS sector,
      q.ltp AS ltp,
      q.ycp AS ycp,
      q.openPrice AS openPrice,
      q.highPrice AS highPrice,
      q.lowPrice AS lowPrice,
      q.closePrice AS closePrice,
      q.volume AS volume,
      q.turnover AS turnover,
      q.tradeCount AS tradeCount,
      q.changePct AS changePct,
      q.quoteTimestampMillis AS quoteTimestampMillis,
      q.sourceEndpoint AS sourceEndpoint,
      MAX(s.updatedAtMillis, COALESCE(q.fetchedAtMillis, 0)) AS updatedAtMillis
    FROM securities s
    LEFT JOIN companies c ON s.companyId = c.companyId
    LEFT JOIN latest_quotes q ON s.securityId = q.securityId
    WHERE (:query = '' AND (:preferredExchange = '' OR s.exchangeCode = :preferredExchange))
       OR (
         :query != ''
         AND (
           s.symbol LIKE :query || '%' COLLATE NOCASE
           OR s.securityName LIKE '%' || :query || '%' COLLATE NOCASE
           OR c.name LIKE '%' || :query || '%' COLLATE NOCASE
         )
       )
    ORDER BY
      CASE WHEN UPPER(s.symbol) = UPPER(:query) THEN 0 ELSE 1 END,
      CASE WHEN :preferredExchange != '' AND UPPER(s.exchangeCode) = UPPER(:preferredExchange) THEN 0 ELSE 1 END,
      CASE WHEN s.symbol LIKE :query || '%' COLLATE NOCASE THEN 0 ELSE 1 END,
      CASE WHEN COALESCE(q.ltp, q.closePrice, q.ycp, 0) > 0 THEN 0 ELSE 1 END,
      s.symbol ASC
    LIMIT :limit
    """
  )
  fun searchSheetCatalog(
    query: String,
    preferredExchange: String,
    limit: Int = 30,
  ): Flow<List<SecurityCatalogTuple>>

  @Query(
    """
    SELECT * FROM historical_prices
    WHERE exchangeCode = :exchangeCode AND symbol = :symbol
    ORDER BY tradeDateIso DESC
    LIMIT :limit
    """
  )
  fun observeHistoricalPrices(
    exchangeCode: String,
    symbol: String,
    limit: Int = 90,
  ): Flow<List<HistoricalPriceEntity>>

  @Query(
    """
    SELECT * FROM historical_prices
    WHERE exchangeCode = :exchangeCode AND symbol = :symbol
    ORDER BY tradeDateIso DESC
    LIMIT :limit
    """
  )
  suspend fun getHistoricalPricesOnce(
    exchangeCode: String,
    symbol: String,
    limit: Int = 90,
  ): List<HistoricalPriceEntity>

  @Query(
    """
    SELECT
      s.securityId AS securityId,
      s.exchangeCode AS exchangeCode,
      s.companyId AS companyId,
      s.symbol AS symbol,
      s.securityName AS securityName,
      c.name AS companyName,
      s.securityType AS securityType,
      s.marketCategory AS marketCategory,
      s.board AS board,
      COALESCE(NULLIF(s.sector, ''), c.sector) AS sector,
      q.ltp AS ltp,
      q.ycp AS ycp,
      q.openPrice AS openPrice,
      q.highPrice AS highPrice,
      q.lowPrice AS lowPrice,
      q.closePrice AS closePrice,
      q.volume AS volume,
      q.turnover AS turnover,
      q.tradeCount AS tradeCount,
      q.changePct AS changePct,
      q.quoteTimestampMillis AS quoteTimestampMillis,
      q.sourceEndpoint AS sourceEndpoint,
      MAX(s.updatedAtMillis, COALESCE(q.fetchedAtMillis, 0)) AS updatedAtMillis
    FROM securities s
    LEFT JOIN companies c ON s.companyId = c.companyId
    LEFT JOIN latest_quotes q ON s.securityId = q.securityId
    WHERE s.exchangeCode = :exchangeCode AND s.symbol = :symbol
    LIMIT 1
    """
  )
  suspend fun findExactNormalizedSecurity(exchangeCode: String, symbol: String): SecurityCatalogTuple?

  @Query(
    """
    SELECT
      s.securityId AS securityId,
      s.exchangeCode AS exchangeCode,
      s.companyId AS companyId,
      s.symbol AS symbol,
      s.securityName AS securityName,
      c.name AS companyName,
      s.securityType AS securityType,
      s.marketCategory AS marketCategory,
      s.board AS board,
      COALESCE(NULLIF(s.sector, ''), c.sector) AS sector,
      q.ltp AS ltp,
      q.ycp AS ycp,
      q.openPrice AS openPrice,
      q.highPrice AS highPrice,
      q.lowPrice AS lowPrice,
      q.closePrice AS closePrice,
      q.volume AS volume,
      q.turnover AS turnover,
      q.tradeCount AS tradeCount,
      q.changePct AS changePct,
      q.quoteTimestampMillis AS quoteTimestampMillis,
      q.sourceEndpoint AS sourceEndpoint,
      MAX(s.updatedAtMillis, COALESCE(q.fetchedAtMillis, 0)) AS updatedAtMillis
    FROM securities s
    LEFT JOIN companies c ON s.companyId = c.companyId
    LEFT JOIN latest_quotes q ON s.securityId = q.securityId
    WHERE s.exchangeCode = :exchangeCode
    ORDER BY COALESCE(q.turnover, 0) DESC, COALESCE(q.volume, 0) DESC, s.symbol ASC
    LIMIT :limit
    """
  )
  suspend fun getNormalizedSecuritiesForExchangeOnce(
    exchangeCode: String,
    limit: Int = 500,
  ): List<SecurityCatalogTuple>

  @Query("SELECT COUNT(*) FROM securities")
  fun observeNormalizedSecuritiesCount(): Flow<Int>

  @Query(
    """
    SELECT * FROM stock_catalog
    WHERE (:exchangeCode = '' OR exchangeCode = :exchangeCode)
      AND (
        :query = ''
        OR symbol LIKE :query || '%' COLLATE NOCASE
        OR companyName LIKE '%' || :query || '%' COLLATE NOCASE
      )
    ORDER BY
      CASE WHEN symbol LIKE :query || '%' COLLATE NOCASE THEN 0 ELSE 1 END,
      symbol ASC
    LIMIT :limit
    """
  )
  fun searchStocks(
    exchangeCode: String,
    query: String,
    limit: Int = 40,
  ): Flow<List<StockCatalogEntity>>

  @Query(
    "SELECT * FROM stock_catalog WHERE exchangeCode = :exchangeCode AND symbol = :symbol LIMIT 1"
  )
  suspend fun findExactStock(exchangeCode: String, symbol: String): StockCatalogEntity?

  @Query(
    """
    SELECT * FROM stock_catalog
    WHERE exchangeCode = :exchangeCode
    ORDER BY symbol ASC
    LIMIT :limit
    """
  )
  suspend fun getLegacyStocksForExchangeOnce(
    exchangeCode: String,
    limit: Int = 500,
  ): List<StockCatalogEntity>

  @Query("SELECT COUNT(*) FROM stock_catalog")
  fun observeTotalCatalogCount(): Flow<Int>

  @Transaction
  suspend fun replaceExchangeStocks(
    exchange: ExchangeDatabaseEntity,
    stocks: List<StockCatalogEntity>,
  ) {
    upsertExchange(exchange)
    deleteStocksForExchange(exchange.code)
    stocks.chunked(500).forEach { batch ->
      upsertStocks(batch)
    }
  }

  @Transaction
  suspend fun replaceNormalizedExchangeData(
    exchange: ExchangeDatabaseEntity,
    companies: List<CompanyEntity>,
    securities: List<SecurityEntity>,
    quotes: List<LatestQuoteEntity>,
    historicalSnapshots: List<HistoricalPriceEntity>,
    legacyCatalog: List<StockCatalogEntity>,
  ) {
    upsertExchange(exchange)
    deleteLatestQuotesForExchange(exchange.code)
    deleteSecuritiesForExchange(exchange.code)
    deleteCompaniesForExchange(exchange.code)
    deleteStocksForExchange(exchange.code)
    companies.chunked(400).forEach { upsertCompanies(it) }
    securities.chunked(400).forEach { upsertSecurities(it) }
    quotes.chunked(400).forEach { upsertLatestQuotes(it) }
    historicalSnapshots.chunked(400).forEach { upsertHistoricalPrices(it) }
    legacyCatalog.chunked(500).forEach { upsertStocks(it) }
  }

  @Transaction
  suspend fun upsertNormalizedExchangeData(
    exchange: ExchangeDatabaseEntity,
    companies: List<CompanyEntity>,
    securities: List<SecurityEntity>,
    quotes: List<LatestQuoteEntity>,
    historicalSnapshots: List<HistoricalPriceEntity>,
    legacyCatalog: List<StockCatalogEntity>,
  ) {
    upsertExchange(exchange)
    companies.chunked(400).forEach { upsertCompanies(it) }
    securities.chunked(400).forEach { upsertSecurities(it) }
    quotes.chunked(400).forEach { upsertLatestQuotes(it) }
    historicalSnapshots.chunked(400).forEach { upsertHistoricalPrices(it) }
    legacyCatalog.chunked(500).forEach { upsertStocks(it) }
  }

  @Query("UPDATE companies SET exchangeCode = :newCode WHERE exchangeCode = :oldCode")
  suspend fun updateCompanyExchangeCode(oldCode: String, newCode: String)

  @Query("UPDATE securities SET exchangeCode = :newCode WHERE exchangeCode = :oldCode")
  suspend fun updateSecurityExchangeCode(oldCode: String, newCode: String)

  @Query("UPDATE latest_quotes SET exchangeCode = :newCode WHERE exchangeCode = :oldCode")
  suspend fun updateLatestQuotesExchangeCode(oldCode: String, newCode: String)

  @Query("UPDATE historical_prices SET exchangeCode = :newCode WHERE exchangeCode = :oldCode")
  suspend fun updateHistoricalPricesExchangeCode(oldCode: String, newCode: String)

  @Query("UPDATE stock_catalog SET exchangeCode = :newCode WHERE exchangeCode = :oldCode")
  suspend fun updateLegacyCatalogExchangeCode(oldCode: String, newCode: String)

  @Transaction
  suspend fun renameExchangeAndStocks(oldCode: String, updatedExchange: ExchangeDatabaseEntity) {
    if (!oldCode.equals(updatedExchange.code, ignoreCase = false)) {
      deleteExchange(oldCode)
      updateCompanyExchangeCode(oldCode, updatedExchange.code)
      updateSecurityExchangeCode(oldCode, updatedExchange.code)
      updateLatestQuotesExchangeCode(oldCode, updatedExchange.code)
      updateHistoricalPricesExchangeCode(oldCode, updatedExchange.code)
      updateLegacyCatalogExchangeCode(oldCode, updatedExchange.code)
    }
    upsertExchange(updatedExchange)
  }

  @Transaction
  suspend fun removeExchangeAndStocks(exchangeCode: String) {
    deleteHistoricalPricesForExchange(exchangeCode)
    deleteLatestQuotesForExchange(exchangeCode)
    deleteSecuritiesForExchange(exchangeCode)
    deleteCompaniesForExchange(exchangeCode)
    deleteStocksForExchange(exchangeCode)
    deleteExchange(exchangeCode)
  }
}
