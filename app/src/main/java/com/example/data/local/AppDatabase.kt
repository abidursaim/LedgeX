package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    PortfolioSettingsEntity::class,
    BrokerageAccountEntity::class,
    LedgerRecordEntity::class,
    StockQuoteEntity::class,
    ExchangeDatabaseEntity::class,
    StockCatalogEntity::class,
    CompanyEntity::class,
    SecurityEntity::class,
    LatestQuoteEntity::class,
    HistoricalPriceEntity::class,
  ],
  version = 12,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun portfolioDao(): PortfolioDao

  abstract fun exchangeCatalogDao(): ExchangeCatalogDao

  companion object {
    @Volatile private var instance: AppDatabase? = null

    private val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN colorTheme TEXT NOT NULL DEFAULT 'EMERALD'"
          )
        }
      }

    private val MIGRATION_2_3 =
      object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN fontPreset TEXT NOT NULL DEFAULT 'JAKARTA'"
          )
        }
      }

    private val MIGRATION_3_4 =
      object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN activeBackupProvider TEXT NOT NULL DEFAULT 'GOOGLE_DRIVE'"
          )
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN remoteServerUrl TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN remoteUsername TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN remoteFolder TEXT NOT NULL DEFAULT 'LedgeX'"
          )
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN lastRemoteSyncMillis INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN autoRemoteSync INTEGER NOT NULL DEFAULT 0"
          )
        }
      }

    private val MIGRATION_4_5 =
      object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN marketBoardsCsv TEXT NOT NULL DEFAULT 'Public,Spot,Block,SME,ATB,OTC'"
          )
          db.execSQL(
            "ALTER TABLE ledger_records ADD COLUMN tradeMarketBoard TEXT NOT NULL DEFAULT 'Public'"
          )
        }
      }

    private val MIGRATION_5_6 =
      object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN appLockEnabled INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN lockOnBackground INTEGER NOT NULL DEFAULT 1"
          )
        }
      }

    private val MIGRATION_6_7 =
      object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN tradeFeeMode TEXT NOT NULL DEFAULT 'FIXED'"
          )
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN defaultTradeFeePercent REAL NOT NULL DEFAULT 0.0"
          )
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN localAutoBackupUri TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN localAutoBackupFolderName TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN localAutoBackupFrequency TEXT NOT NULL DEFAULT 'OFF'"
          )
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN lastLocalBackupMillis INTEGER NOT NULL DEFAULT 0"
          )
          db.execSQL(
            "ALTER TABLE ledger_records ADD COLUMN accountId TEXT NOT NULL DEFAULT 'default'"
          )
          db.execSQL(
            "ALTER TABLE ledger_records ADD COLUMN feePercent REAL NOT NULL DEFAULT 0.0"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_ledger_records_accountId ON ledger_records(accountId)"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS brokerage_accounts (
              id TEXT NOT NULL PRIMARY KEY,
              name TEXT NOT NULL,
              brokerName TEXT NOT NULL DEFAULT '',
              accountType TEXT NOT NULL DEFAULT 'Brokerage',
              defaultFeePercent REAL NOT NULL DEFAULT 0.0,
              colorHex INTEGER NOT NULL DEFAULT 4278872135,
              createdAtMillis INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
          )
          db.execSQL(
            """
            INSERT OR IGNORE INTO brokerage_accounts (id, name, brokerName, accountType, defaultFeePercent, colorHex, createdAtMillis)
            VALUES ('default', 'Main Brokerage', '', 'Brokerage', 0.0, 4278872135, 0)
            """.trimIndent()
          )
        }
      }

    internal val MIGRATION_7_8 =
      object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN marketProxyUrl TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS companies (
              companyId TEXT NOT NULL PRIMARY KEY,
              exchangeCode TEXT NOT NULL,
              name TEXT NOT NULL,
              sector TEXT,
              industry TEXT,
              website TEXT,
              updatedAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_companies_exchangeCode_name ON companies(exchangeCode, name)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_companies_exchangeCode ON companies(exchangeCode)"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS securities (
              securityId TEXT NOT NULL PRIMARY KEY,
              exchangeCode TEXT NOT NULL,
              companyId TEXT NOT NULL,
              symbol TEXT NOT NULL,
              securityName TEXT NOT NULL,
              securityType TEXT NOT NULL,
              marketCategory TEXT NOT NULL,
              board TEXT,
              sector TEXT,
              isActive INTEGER NOT NULL,
              updatedAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_securities_exchangeCode_symbol ON securities(exchangeCode, symbol)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_securities_companyId ON securities(companyId)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_securities_securityType ON securities(securityType)"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS latest_quotes (
              securityId TEXT NOT NULL PRIMARY KEY,
              exchangeCode TEXT NOT NULL,
              symbol TEXT NOT NULL,
              ltp REAL,
              ycp REAL,
              openPrice REAL,
              highPrice REAL,
              lowPrice REAL,
              closePrice REAL,
              volume INTEGER,
              turnover REAL,
              tradeCount INTEGER,
              changePct REAL,
              quoteTimestampMillis INTEGER,
              sourceEndpoint TEXT NOT NULL,
              fetchedAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_latest_quotes_exchangeCode_symbol ON latest_quotes(exchangeCode, symbol)"
          )
          db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS historical_prices (
              historyId TEXT NOT NULL PRIMARY KEY,
              securityId TEXT NOT NULL,
              exchangeCode TEXT NOT NULL,
              symbol TEXT NOT NULL,
              tradeDateIso TEXT NOT NULL,
              openPrice REAL,
              highPrice REAL,
              lowPrice REAL,
              closePrice REAL,
              ltp REAL,
              ycp REAL,
              volume INTEGER,
              turnover REAL,
              tradeCount INTEGER,
              sourceType TEXT NOT NULL,
              recordedAtMillis INTEGER NOT NULL
            )
            """.trimIndent()
          )
          db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS index_historical_prices_securityId_tradeDateIso ON historical_prices(securityId, tradeDateIso)"
          )
          db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_historical_prices_exchangeCode_symbol_tradeDateIso ON historical_prices(exchangeCode, symbol, tradeDateIso)"
          )
          // Backfill legacy stock_catalog rows into normalized tables while keeping missing prices NULL
          db.execSQL(
            """
            INSERT OR IGNORE INTO companies (companyId, exchangeCode, name, sector, industry, website, updatedAtMillis)
            SELECT exchangeCode || '__' || symbol, exchangeCode, companyName, NULL, NULL, NULL, updatedAtMillis
            FROM stock_catalog
            """.trimIndent()
          )
          db.execSQL(
            """
            INSERT OR IGNORE INTO securities (securityId, exchangeCode, companyId, symbol, securityName, securityType, marketCategory, board, sector, isActive, updatedAtMillis)
            SELECT catalogId, exchangeCode, exchangeCode || '__' || symbol, symbol, companyName, 'EQUITY', shareCategory, NULL, NULL, 1, updatedAtMillis
            FROM stock_catalog
            """.trimIndent()
          )
          db.execSQL(
            """
            INSERT OR IGNORE INTO latest_quotes (securityId, exchangeCode, symbol, ltp, ycp, openPrice, highPrice, lowPrice, closePrice, volume, turnover, tradeCount, changePct, quoteTimestampMillis, sourceEndpoint, fetchedAtMillis)
            SELECT
              catalogId,
              exchangeCode,
              symbol,
              CASE WHEN lastPrice > 0.0 THEN lastPrice ELSE NULL END,
              NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
              CASE WHEN changePct != 0.0 THEN changePct ELSE NULL END,
              CASE WHEN lastPrice > 0.0 THEN updatedAtMillis ELSE NULL END,
              'MIGRATION_V7',
              updatedAtMillis
            FROM stock_catalog
            """.trimIndent()
          )
        }
      }

    internal val MIGRATION_8_9 =
      object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
          val junkFilter =
            """
            symbol = ''
            OR length(symbol) > 20
            OR symbol LIKE '%<%'
            OR symbol LIKE '%>%'
            OR symbol LIKE '%;%'
            OR symbol LIKE '%:%'
            OR symbol LIKE '%(%'
            OR symbol LIKE '%)%'
            OR symbol LIKE '%{%'
            OR symbol LIKE '%}%'
            OR symbol LIKE '%/%'
            OR symbol LIKE '%=%'
            OR symbol LIKE '% %'
            OR UPPER(symbol) IN (
              'DSEX','DSES','DS30','CASPI','CSCX','CSE30','CSE50',
              'SYMBOL','TRADING','CODE','SCRIP','TOTAL','INDEX',
              'HTML','HEAD','BODY','META','LINK','SCRIPT','STYLE',
              'DIV','SPAN','TABLE','FUNCTION','VAR','CONST','LET',
              'TRUE','FALSE','NULL','NONE','UNDEFINED','HTTP','HTTPS'
            )
            """.trimIndent()
          db.execSQL("DELETE FROM latest_quotes WHERE $junkFilter")
          db.execSQL("DELETE FROM securities WHERE $junkFilter")
          db.execSQL("DELETE FROM stock_catalog WHERE $junkFilter")
          db.execSQL(
            """
            DELETE FROM companies
            WHERE companyId NOT IN (SELECT DISTINCT companyId FROM securities)
            """.trimIndent()
          )
          db.execSQL(
            """
            UPDATE securities
            SET marketCategory = ''
            WHERE length(marketCategory) > 6
               OR marketCategory LIKE '% %'
               OR marketCategory LIKE '%<%'
               OR marketCategory LIKE '%>%'
               OR marketCategory LIKE '%;%'
               OR marketCategory LIKE '%:%'
               OR marketCategory LIKE '%.%'
               OR marketCategory GLOB '[0-9]*'
            """.trimIndent()
          )
          db.execSQL(
            """
            UPDATE stock_catalog
            SET shareCategory = ''
            WHERE length(shareCategory) > 6
               OR shareCategory LIKE '% %'
               OR shareCategory LIKE '%<%'
               OR shareCategory LIKE '%>%'
               OR shareCategory LIKE '%;%'
               OR shareCategory LIKE '%:%'
               OR shareCategory LIKE '%.%'
               OR shareCategory GLOB '[0-9]*'
            """.trimIndent()
          )
          db.execSQL(
            """
            UPDATE exchange_databases
            SET stockCount = (
              SELECT COUNT(*) FROM securities WHERE securities.exchangeCode = exchange_databases.code
            )
            """.trimIndent()
          )
        }
      }

    internal val MIGRATION_9_10 =
      object : Migration(9, 10) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            """
            UPDATE exchange_databases
            SET sourceUrl = 'https://old.dsebd.org/latest_share_price_all.php',
                lastError = ''
            WHERE code = 'DSE'
              AND (sourceUrl = '' OR sourceUrl LIKE '%www.dsebd.org%')
            """.trimIndent()
          )
        }
      }

    internal val MIGRATION_10_11 =
      object : Migration(10, 11) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN navbarStyle TEXT NOT NULL DEFAULT 'NORMAL'"
          )
        }
      }

    internal val MIGRATION_11_12 =
      object : Migration(11, 12) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL(
            "ALTER TABLE portfolio_settings ADD COLUMN encryptedPayload TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            "ALTER TABLE brokerage_accounts ADD COLUMN encryptedPayload TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            "ALTER TABLE ledger_records ADD COLUMN encryptedPayload TEXT NOT NULL DEFAULT ''"
          )
          db.execSQL(
            "ALTER TABLE stock_quotes ADD COLUMN encryptedPayload TEXT NOT NULL DEFAULT ''"
          )
        }
      }

    fun getInstance(context: Context): AppDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "ledgex_offline.db",
              )
              .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
              )
              .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
              .build()
              .also { instance = it }
        }
    }
  }
}
