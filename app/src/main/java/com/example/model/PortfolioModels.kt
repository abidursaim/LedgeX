package com.example.model

enum class RecordType(val label: String) {
  DEPOSIT("Deposit"),
  WITHDRAWAL("Withdraw"),
  BUY("Buy"),
  SELL("Sell");

  companion object {
    fun fromRaw(raw: String): RecordType =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEPOSIT
  }
}

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark");

  companion object {
    fun fromRaw(raw: String): ThemeMode =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
  }
}

enum class AppThemeStyle(val label: String, val subtitle: String) {
  MATERIAL("Material 3 (Default)", "Dynamic Material You & Expressive surfaces"),
  FLUENT("Windows 11 (Fluent)", "WinUI 3 Acrylic surfaces & crisp rim borders"),
  KOMI("Komi (Retro Store)", "Pixel typography, vintage paper & hard ink shadows");

  companion object {
    fun fromRaw(raw: String): AppThemeStyle =
      when {
        raw.equals("COMI", ignoreCase = true) -> KOMI
        raw.equals("IOS", ignoreCase = true) -> MATERIAL
        else -> entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MATERIAL
      }
  }
}

enum class ColorThemePreset(val label: String, val previewHex: Long) {
  DYNAMIC("Dynamic", 0xFF6750A4),
  EMERALD("Emerald", 0xFF0A6847),
  OCEAN("Ocean", 0xFF0284C7),
  INDIGO("Indigo", 0xFF4F46E5),
  AMBER("Amber", 0xFFB45309),
  CRIMSON("Crimson", 0xFFBE123C);

  companion object {
    fun fromRaw(raw: String): ColorThemePreset =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EMERALD
  }
}

enum class FontPreset(val label: String, val tagline: String) {
  JAKARTA("Jakarta", "Clean Fintech"),
  SYNE("Syne", "Bold Display"),
  SPACE("Space", "Geometric Tech"),
  PLAYFAIR("Editorial", "Classic Serif"),
  OUTFIT("Outfit", "Modern Rounded"),
  MONO("JetBrains", "Crisp Mono");

  companion object {
    fun fromRaw(raw: String): FontPreset =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: JAKARTA
  }
}

enum class BackupProviderType(val label: String, val subtitle: String) {
  LOCAL_FILE("Device / File", "Export or restore JSON via device or any cloud app"),
  GOOGLE_DRIVE("Google Drive", "Private App Folder sync"),
  NEXTCLOUD("Nextcloud", "Self-hosted Nextcloud WebDAV"),
  WEBDAV("WebDAV", "ownCloud, Synology, Koofr, NAS"),
  CUSTOM_HTTP("Custom URL", "REST / Webhook JSON endpoint");

  companion object {
    fun fromRaw(raw: String): BackupProviderType =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LOCAL_FILE
  }
}

enum class ExchangeSourceType(val label: String) {
  DSE_WEB("Dhaka Stock Exchange (DSE)"),
  CSE_WEB("Chittagong Stock Exchange (CSE)"),
  NASDAQ_TXT("NASDAQ Directory"),
  US_OTHER_TXT("NYSE & US Exchanges"),
  CUSTOM_URL("Custom CSV / JSON URL"),
  LOCAL_FILE("Local CSV / JSON / Manual");

  companion object {
    fun fromRaw(raw: String): ExchangeSourceType =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LOCAL_FILE
  }
}

enum class TradeFeeMode(val label: String) {
  FIXED("Fixed Amount"),
  PERCENTAGE("Percentage (%)");

  companion object {
    fun fromRaw(raw: String): TradeFeeMode =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FIXED
  }
}

enum class LocalBackupFrequency(val label: String, val intervalHours: Long) {
  OFF("Off", 0L),
  ON_CHANGE("Every Save", 0L),
  EVERY_12H("Every 12 Hours", 12L),
  DAILY("Daily", 24L),
  WEEKLY("Weekly", 168L);

  companion object {
    fun fromRaw(raw: String): LocalBackupFrequency =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OFF
  }
}

enum class SecurityType(val label: String) {
  ALL("All Types"),
  EQUITY("Ordinary Share"),
  MUTUAL_FUND("Mutual Fund"),
  BOND("Bond"),
  DEBENTURE("Debenture"),
  TREASURY("Treasury / G-Sec"),
  SME("SME / ATB"),
  OTHER("Other");

  companion object {
    fun fromRaw(raw: String): SecurityType =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EQUITY

    fun classify(
      symbol: String,
      companyName: String,
      category: String = "",
      sector: String = "",
      board: String = "",
    ): SecurityType {
      val s = symbol.trim().uppercase()
      val n = companyName.trim().uppercase()
      val c = category.trim().uppercase()
      val sec = sector.trim().uppercase()
      val b = board.trim().uppercase()
      return when {
        s.startsWith("TB") && (s.contains("Y") || s.contains("D")) -> TREASURY
        sec.contains("TREASURY") || n.contains("TREASURY BOND") || c == "G" || b.contains("G-SEC") ->
          TREASURY
        sec.contains("DEBENTURE") || n.contains("DEBENTURE") || s.endsWith("DEB") -> DEBENTURE
        sec.contains("BOND") || n.contains(" BOND") || s.endsWith("BOND") || s.contains("SUKUK") || n.contains("SUKUK") ->
          BOND
        sec.contains("MUTUAL FUND") || n.contains("MUTUAL FUND") || n.contains("UNIT FUND") ||
          (s.endsWith("MF") && s.length >= 4) || s.endsWith("1ST") || s == "GRAMEENS2" ||
          s == "SEMLLECMF" || s == "SEMLFBSLGF" || s == "SEMLIBBLSF" ->
          MUTUAL_FUND
        c == "SME" || b == "SME" || b == "ATB" || sec.contains("SME") -> SME
        else -> EQUITY
      }
    }
  }
}

enum class BackupFileFormat(
  val label: String,
  val extension: String,
  val mimeType: String,
) {
  JSON("JSON", ".json", "application/json"),
  CSV("CSV", ".csv", "text/csv"),
  TSV("TSV", ".tsv", "text/tab-separated-values"),
  ZIP("ZIP Bundle", ".zip", "application/zip");
}

val DEFAULT_SHARE_CATEGORIES = listOf("A", "B", "C", "N", "Z")
val DEFAULT_MARKETS = listOf("DSE", "CSE", "NYSE", "NASDAQ")
val DEFAULT_MARKET_BOARDS = listOf("Public", "Spot", "Block", "SME", "ATB", "OTC")
val DEFAULT_ACCOUNT_TYPES = listOf("Brokerage", "BO Account", "Margin", "IRA / Retirement", "Cash / Fund")
const val DEFAULT_ACCOUNT_ID = "default"

data class BrokerageAccount(
  val id: String = DEFAULT_ACCOUNT_ID,
  val name: String = "Main Brokerage",
  val brokerName: String = "",
  val accountType: String = "Brokerage",
  val defaultFeePercent: Double = 0.0,
  val colorHex: Long = 0xFF0A6847,
  val createdAtMillis: Long = 0L,
)

data class UserPortfolioSettings(
  val currencySymbol: String = "৳",
  val themeMode: String = ThemeMode.SYSTEM.name,
  val colorTheme: String = ColorThemePreset.EMERALD.name,
  val fontPreset: String = FontPreset.JAKARTA.name,
  val categories: List<String> = DEFAULT_SHARE_CATEGORIES,
  val markets: List<String> = DEFAULT_MARKETS,
  val marketBoards: List<String> = DEFAULT_MARKET_BOARDS,
  val tradeFeeMode: String = TradeFeeMode.FIXED.name,
  val defaultTradeFeePercent: Double = 0.0,
  val localAutoBackupUri: String = "",
  val localAutoBackupFolderName: String = "",
  val localAutoBackupFrequency: String = LocalBackupFrequency.OFF.name,
  val lastLocalBackupMillis: Long = 0L,
  val autoDriveSync: Boolean = false,
  val lastDriveSyncMillis: Long = 0L,
  val googleEmail: String? = null,
  val googleDisplayName: String? = null,
  val activeBackupProvider: String = BackupProviderType.GOOGLE_DRIVE.name,
  val remoteServerUrl: String = "",
  val remoteUsername: String = "",
  val remoteFolder: String = "LedgeX",
  val lastRemoteSyncMillis: Long = 0L,
  val autoRemoteSync: Boolean = false,
  val appLockEnabled: Boolean = false,
  val lockOnBackground: Boolean = true,
  val marketProxyUrl: String = "",
  val navbarStyle: String = "NORMAL",
) {
  val resolvedThemeMode: ThemeMode
    get() = ThemeMode.fromRaw(themeMode)

  val resolvedColorTheme: ColorThemePreset
    get() = ColorThemePreset.fromRaw(colorTheme)

  val resolvedFontPreset: FontPreset
    get() = FontPreset.fromRaw(fontPreset)

  val resolvedBackupProvider: BackupProviderType
    get() = BackupProviderType.fromRaw(activeBackupProvider)

  val resolvedTradeFeeMode: TradeFeeMode
    get() = TradeFeeMode.fromRaw(tradeFeeMode)

  val resolvedLocalBackupFrequency: LocalBackupFrequency
    get() = LocalBackupFrequency.fromRaw(localAutoBackupFrequency)

  val resolvedNavbarStyle: NavbarStyle
    get() = NavbarStyle.fromRaw(navbarStyle)

  val isGoogleConnected: Boolean
    get() = !googleEmail.isNullOrBlank()

  val isRemoteConfigured: Boolean
    get() = remoteServerUrl.isNotBlank()
}

enum class NavbarStyle(val label: String) {
  NORMAL("Normal"),
  FLOATING_PILL("Modern Floating Pill (Google Photos Style)");

  companion object {
    fun fromRaw(raw: String?): NavbarStyle {
      return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NORMAL
    }
  }
}

data class LedgerRecord(
  val id: String = "",
  val accountId: String = DEFAULT_ACCOUNT_ID,
  val type: String = RecordType.DEPOSIT.name,
  val amount: Double = 0.0,
  val fee: Double = 0.0,
  val feePercent: Double = 0.0,
  val marketType: String = "",
  val tradeMarketBoard: String = "Public",
  val shareCategory: String = "",
  val symbol: String = "",
  val quantity: Double = 0.0,
  val pricePerShare: Double = 0.0,
  val note: String = "",
  val tradeTimestampMillis: Long = 0L,
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
) {
  val recordType: RecordType
    get() = RecordType.fromRaw(type)

  val grossTotal: Double
    get() =
      when (recordType) {
        RecordType.BUY, RecordType.SELL ->
          if (quantity > 0.0 && pricePerShare > 0.0) quantity * pricePerShare else amount
        RecordType.DEPOSIT, RecordType.WITHDRAWAL -> amount
      }

  val netCashImpact: Double
    get() =
      when (recordType) {
        RecordType.DEPOSIT -> amount - fee
        RecordType.WITHDRAWAL -> -(amount + fee)
        RecordType.BUY -> -(grossTotal + fee)
        RecordType.SELL -> grossTotal - fee
      }
}

data class StockQuote(
  val id: String = "",
  val symbol: String = "",
  val marketType: String = "",
  val currentPrice: Double = 0.0,
  val updatedAtMillis: Long = 0L,
)

data class ExchangeDatabase(
  val code: String,
  val displayName: String,
  val sourceType: ExchangeSourceType,
  val sourceUrl: String,
  val stockCount: Int,
  val lastSyncedMillis: Long,
  val lastError: String = "",
)

data class StockCatalogItem(
  val catalogId: String,
  val exchangeCode: String,
  val symbol: String,
  val companyName: String,
  val shareCategory: String,
  val lastPrice: Double,
  val changePct: Double,
  val updatedAtMillis: Long,
  val securityType: SecurityType = SecurityType.EQUITY,
  val sector: String? = null,
  val board: String? = null,
  val ltp: Double? = lastPrice.takeIf { it > 0.0 },
  val ycp: Double? = null,
  val openPrice: Double? = null,
  val highPrice: Double? = null,
  val lowPrice: Double? = null,
  val closePrice: Double? = null,
  val volume: Long? = null,
  val turnover: Double? = null,
  val tradeCount: Int? = null,
  val changePctNullable: Double? = null,
  val quoteTimestampMillis: Long? = null,
  val sourceEndpoint: String? = null,
) {
  val resolvedPrice: Double?
    get() = ltp ?: closePrice ?: ycp ?: lastPrice.takeIf { it > 0.0 }
}

data class HistoricalPriceBar(
  val historyId: String,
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

data class HoldingPosition(
  val key: String,
  val symbol: String,
  val marketType: String,
  val shareCategory: String,
  val sharesHeld: Double,
  val avgBuyPrice: Double,
  val totalCostBasis: Double,
  val totalBuyFees: Double,
  val totalSellFees: Double,
  val latestTradePrice: Double,
  val manualCurrentPrice: Double?,
  val effectivePrice: Double,
  val marketValue: Double,
  val unrealizedPnL: Double,
  val unrealizedPnLPct: Double,
  val realizedPnL: Double,
) {
  val totalCombinedPnL: Double
    get() = realizedPnL + unrealizedPnL

  val isInProfit: Boolean
    get() = unrealizedPnL > 0.005

  val isInLoss: Boolean
    get() = unrealizedPnL < -0.005

  val totalCostWithFees: Double
    get() = totalCostBasis + totalBuyFees
}

enum class HoldingPnLFilter(val label: String) {
  ALL("All"),
  PROFIT("In Profit"),
  LOSS("In Loss"),
}

data class EquityPoint(
  val timestampMillis: Long,
  val equity: Double,
  val netDeposits: Double,
  val cashBalance: Double,
)

data class CategoryAllocation(
  val category: String,
  val marketValue: Double,
  val costBasis: Double,
  val percentage: Float,
  val holdingsCount: Int,
)

data class MarketAllocation(
  val marketType: String,
  val marketValue: Double,
  val percentage: Float,
  val holdingsCount: Int,
)

data class RecordPnL(
  val amount: Double,
  val pct: Double,
  val isRealized: Boolean,
  val latestPrice: Double? = null,
)

data class PortfolioAnalytics(
  val totalDeposits: Double = 0.0,
  val totalWithdrawals: Double = 0.0,
  val netDeposits: Double = 0.0,
  val cashBalance: Double = 0.0,
  val buyingPower: Double = 0.0,
  val investedCostBasis: Double = 0.0,
  val currentHoldingsValue: Double = 0.0,
  val totalEquity: Double = 0.0,
  val totalBuyFees: Double = 0.0,
  val totalSellFees: Double = 0.0,
  val totalFees: Double = 0.0,
  val totalBuyVolume: Double = 0.0,
  val totalSellVolume: Double = 0.0,
  val realizedPnL: Double = 0.0,
  val unrealizedPnL: Double = 0.0,
  val totalNetPnL: Double = 0.0,
  val netReturnPct: Double = 0.0,
  val winTradesCount: Int = 0,
  val totalSellTradesCount: Int = 0,
  val winRatePct: Double = 0.0,
  val holdings: List<HoldingPosition> = emptyList(),
  val closedPositions: List<HoldingPosition> = emptyList(),
  val equityCurve: List<EquityPoint> = emptyList(),
  val categoryAllocations: List<CategoryAllocation> = emptyList(),
  val marketAllocations: List<MarketAllocation> = emptyList(),
  val bestHolding: HoldingPosition? = null,
  val worstHolding: HoldingPosition? = null,
  val recordPnLById: Map<String, RecordPnL> = emptyMap(),
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>

  data class Success<T>(val data: T) : UiState<T>

  data class Error(val message: String) : UiState<Nothing>
}
