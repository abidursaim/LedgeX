package com.example.domain

import android.content.Context
import android.telephony.TelephonyManager
import com.example.model.ExchangeSourceType
import java.util.Locale
import java.util.TimeZone

data class RegionDetectionResult(
  val countryCode: String,
  val sourceLabel: String,
)

data class SuggestedExchangePreset(
  val code: String,
  val displayName: String,
  val sourceType: ExchangeSourceType,
  val sourceUrl: String,
  val description: String,
  val isLiveSyncReady: Boolean = true,
)

data class SuggestedBrokerPreset(
  val name: String,
  val shortName: String,
  val accountType: String,
  val defaultFeePercent: Double,
  val colorHex: Long,
)

data class CountryMarketProfile(
  val countryCode: String,
  val countryName: String,
  val currencyCode: String,
  val currencySymbol: String,
  val suggestedExchanges: List<SuggestedExchangePreset>,
  val suggestedBrokers: List<SuggestedBrokerPreset>,
)

object CountrySuggestionsCatalog {

  private val profiles: List<CountryMarketProfile> =
    listOf(
      CountryMarketProfile(
        countryCode = "BD",
        countryName = "Bangladesh",
        currencyCode = "BDT",
        currencySymbol = "৳",
        suggestedExchanges =
          listOf(
            SuggestedExchangePreset(
              code = "DSE",
              displayName = "Dhaka Stock Exchange",
              sourceType = ExchangeSourceType.DSE_WEB,
              sourceUrl = "https://old.dsebd.org/latest_share_price_all.php",
              description = "Live & end-of-day quotes, company sectors & archive history",
              isLiveSyncReady = true,
            ),
            SuggestedExchangePreset(
              code = "CSE",
              displayName = "Chittagong Stock Exchange",
              sourceType = ExchangeSourceType.CSE_WEB,
              sourceUrl = "https://www.cse.com.bd/market/marketprice",
              description = "Official CSE listed companies, market price, SME & ATB boards",
              isLiveSyncReady = true,
            ),
          ),
        suggestedBrokers =
          listOf(
            SuggestedBrokerPreset("LankaBangla Securities", "LankaBangla BO", "BO Account", 0.40, 0xFF0A6847L),
            SuggestedBrokerPreset("IDLC Securities", "IDLC BO", "BO Account", 0.40, 0xFF0284C7L),
            SuggestedBrokerPreset("BRAC EPL Stock Brokerage", "BRAC EPL", "BO Account", 0.40, 0xFF4F46E5L),
            SuggestedBrokerPreset("Shanta Securities", "Shanta BO", "BO Account", 0.35, 0xFF0F766EL),
            SuggestedBrokerPreset("UCB Stock Brokerage", "UCB Stock", "BO Account", 0.40, 0xFFB45309L),
            SuggestedBrokerPreset("City Brokerage Ltd.", "City Brokerage", "BO Account", 0.40, 0xFFBE123CL),
            SuggestedBrokerPreset("EBL Securities", "EBLSL", "BO Account", 0.40, 0xFF0A6847L),
            SuggestedBrokerPreset("Royal Capital Ltd.", "Royal Capital", "BO Account", 0.40, 0xFF0284C7L),
          ),
      ),
      CountryMarketProfile(
        countryCode = "US",
        countryName = "United States",
        currencyCode = "USD",
        currencySymbol = "$",
        suggestedExchanges =
          listOf(
            SuggestedExchangePreset(
              code = "NASDAQ",
              displayName = "NASDAQ Exchange",
              sourceType = ExchangeSourceType.NASDAQ_TXT,
              sourceUrl = "https://www.nasdaqtrader.com/dynamic/SymDir/nasdaqlisted.txt",
              description = "Full NASDAQ listed equities & ETFs symbol directory",
              isLiveSyncReady = true,
            ),
            SuggestedExchangePreset(
              code = "NYSE_US",
              displayName = "NYSE & US Exchanges",
              sourceType = ExchangeSourceType.US_OTHER_TXT,
              sourceUrl = "https://www.nasdaqtrader.com/dynamic/SymDir/otherlisted.txt",
              description = "NYSE, NYSE American, Arca & regional US tickers",
              isLiveSyncReady = true,
            ),
          ),
        suggestedBrokers =
          listOf(
            SuggestedBrokerPreset("Fidelity Investments", "Fidelity", "Brokerage", 0.0, 0xFF0A6847L),
            SuggestedBrokerPreset("Charles Schwab", "Schwab", "Brokerage", 0.0, 0xFF0284C7L),
            SuggestedBrokerPreset("Interactive Brokers", "IBKR", "Margin", 0.05, 0xFFBE123CL),
            SuggestedBrokerPreset("Vanguard", "Vanguard IRA", "IRA / Retirement", 0.0, 0xFF4F46E5L),
            SuggestedBrokerPreset("Robinhood", "Robinhood", "Brokerage", 0.0, 0xFF0F766EL),
            SuggestedBrokerPreset("E*TRADE", "E*TRADE", "Brokerage", 0.0, 0xFFB45309L),
          ),
      ),
      CountryMarketProfile(
        countryCode = "IN",
        countryName = "India",
        currencyCode = "INR",
        currencySymbol = "₹",
        suggestedExchanges =
          listOf(
            SuggestedExchangePreset(
              code = "NSE",
              displayName = "National Stock Exchange (NSE)",
              sourceType = ExchangeSourceType.LOCAL_FILE,
              sourceUrl = "",
              description = "NSE India equities — import Bhavcopy CSV/JSON or add symbols",
              isLiveSyncReady = false,
            ),
            SuggestedExchangePreset(
              code = "BSE",
              displayName = "Bombay Stock Exchange (BSE)",
              sourceType = ExchangeSourceType.LOCAL_FILE,
              sourceUrl = "",
              description = "BSE Sensex & equity catalog via CSV/JSON import",
              isLiveSyncReady = false,
            ),
          ),
        suggestedBrokers =
          listOf(
            SuggestedBrokerPreset("Zerodha Kite", "Zerodha", "Brokerage", 0.03, 0xFF0284C7L),
            SuggestedBrokerPreset("Groww", "Groww", "Brokerage", 0.05, 0xFF0A6847L),
            SuggestedBrokerPreset("Angel One", "Angel One", "Brokerage", 0.05, 0xFF4F46E5L),
            SuggestedBrokerPreset("Upstox", "Upstox", "Brokerage", 0.05, 0xFFB45309L),
            SuggestedBrokerPreset("ICICI Direct", "ICICI Direct", "Brokerage", 0.25, 0xFFBE123CL),
          ),
      ),
      CountryMarketProfile(
        countryCode = "GB",
        countryName = "United Kingdom",
        currencyCode = "GBP",
        currencySymbol = "£",
        suggestedExchanges =
          listOf(
            SuggestedExchangePreset(
              code = "LSE",
              displayName = "London Stock Exchange",
              sourceType = ExchangeSourceType.LOCAL_FILE,
              sourceUrl = "",
              description = "FTSE & UK listed instruments via CSV/JSON or custom feed",
              isLiveSyncReady = false,
            ),
            SuggestedExchangePreset(
              code = "NASDAQ",
              displayName = "NASDAQ Exchange (Global US)",
              sourceType = ExchangeSourceType.NASDAQ_TXT,
              sourceUrl = "https://www.nasdaqtrader.com/dynamic/SymDir/nasdaqlisted.txt",
              description = "US tech & global ADRs with live directory sync",
              isLiveSyncReady = true,
            ),
          ),
        suggestedBrokers =
          listOf(
            SuggestedBrokerPreset("Hargreaves Lansdown", "HL ISA", "Brokerage", 0.25, 0xFF4F46E5L),
            SuggestedBrokerPreset("Trading 212", "Trading 212", "Brokerage", 0.0, 0xFF0284C7L),
            SuggestedBrokerPreset("Interactive Investor", "ii Stocks", "Brokerage", 0.15, 0xFF0A6847L),
            SuggestedBrokerPreset("AJ Bell", "AJ Bell", "Brokerage", 0.20, 0xFFB45309L),
            SuggestedBrokerPreset("Freetrade", "Freetrade", "Brokerage", 0.0, 0xFFBE123CL),
          ),
      ),
      CountryMarketProfile(
        countryCode = "CA",
        countryName = "Canada",
        currencyCode = "CAD",
        currencySymbol = "C$",
        suggestedExchanges =
          listOf(
            SuggestedExchangePreset(
              code = "TSX",
              displayName = "Toronto Stock Exchange",
              sourceType = ExchangeSourceType.LOCAL_FILE,
              sourceUrl = "",
              description = "Canadian TSX stocks — import CSV/JSON or track manual quotes",
              isLiveSyncReady = false,
            ),
            SuggestedExchangePreset(
              code = "NYSE_US",
              displayName = "NYSE & US Exchanges",
              sourceType = ExchangeSourceType.US_OTHER_TXT,
              sourceUrl = "https://www.nasdaqtrader.com/dynamic/SymDir/otherlisted.txt",
              description = "Cross-listed US & North American stocks",
              isLiveSyncReady = true,
            ),
          ),
        suggestedBrokers =
          listOf(
            SuggestedBrokerPreset("Wealthsimple Trade", "Wealthsimple", "Brokerage", 0.0, 0xFF0A6847L),
            SuggestedBrokerPreset("Questrade", "Questrade", "Brokerage", 0.10, 0xFF0284C7L),
            SuggestedBrokerPreset("TD Direct Investing", "TD Direct", "Brokerage", 0.15, 0xFF0F766EL),
            SuggestedBrokerPreset("RBC Direct Investing", "RBC Direct", "Brokerage", 0.15, 0xFF4F46E5L),
          ),
      ),
      CountryMarketProfile(
        countryCode = "AU",
        countryName = "Australia",
        currencyCode = "AUD",
        currencySymbol = "A$",
        suggestedExchanges =
          listOf(
            SuggestedExchangePreset(
              code = "ASX",
              displayName = "Australian Securities Exchange",
              sourceType = ExchangeSourceType.LOCAL_FILE,
              sourceUrl = "",
              description = "ASX listed companies via local CSV/JSON or custom URL",
              isLiveSyncReady = false,
            ),
          ),
        suggestedBrokers =
          listOf(
            SuggestedBrokerPreset("CommSec", "CommSec", "Brokerage", 0.12, 0xFFB45309L),
            SuggestedBrokerPreset("Stake", "Stake AUS", "Brokerage", 0.05, 0xFF0A6847L),
            SuggestedBrokerPreset("Selfwealth", "Selfwealth", "Brokerage", 0.10, 0xFF0284C7L),
          ),
      ),
      CountryMarketProfile(
        countryCode = "AE",
        countryName = "United Arab Emirates",
        currencyCode = "AED",
        currencySymbol = "AED",
        suggestedExchanges =
          listOf(
            SuggestedExchangePreset(
              code = "DFM",
              displayName = "Dubai Financial Market",
              sourceType = ExchangeSourceType.LOCAL_FILE,
              sourceUrl = "",
              description = "DFM equities via CSV/JSON or custom feed",
              isLiveSyncReady = false,
            ),
            SuggestedExchangePreset(
              code = "ADX",
              displayName = "Abu Dhabi Securities Exchange",
              sourceType = ExchangeSourceType.LOCAL_FILE,
              sourceUrl = "",
              description = "ADX listed securities via local import or URL",
              isLiveSyncReady = false,
            ),
          ),
        suggestedBrokers =
          listOf(
            SuggestedBrokerPreset("eToro", "eToro", "Brokerage", 0.0, 0xFF0A6847L),
            SuggestedBrokerPreset("Interactive Brokers", "IBKR", "Brokerage", 0.05, 0xFFBE123CL),
            SuggestedBrokerPreset("ADCB Securities", "ADCB Sec", "Brokerage", 0.15, 0xFF0284C7L),
          ),
      ),
    )

  private val globalFallbackExchanges: List<SuggestedExchangePreset> =
    listOf(
      SuggestedExchangePreset(
        code = "DSE",
        displayName = "Dhaka Stock Exchange",
        sourceType = ExchangeSourceType.DSE_WEB,
        sourceUrl = "https://old.dsebd.org/latest_share_price_all.php",
        description = "Official DSE market feed & archive prices",
        isLiveSyncReady = true,
      ),
      SuggestedExchangePreset(
        code = "CSE",
        displayName = "Chittagong Stock Exchange",
        sourceType = ExchangeSourceType.CSE_WEB,
        sourceUrl = "https://www.cse.com.bd/market/marketprice",
        description = "Official CSE listed companies & market prices",
        isLiveSyncReady = true,
      ),
      SuggestedExchangePreset(
        code = "NASDAQ",
        displayName = "NASDAQ Exchange",
        sourceType = ExchangeSourceType.NASDAQ_TXT,
        sourceUrl = "https://www.nasdaqtrader.com/dynamic/SymDir/nasdaqlisted.txt",
        description = "NASDAQ symbol directory",
        isLiveSyncReady = true,
      ),
      SuggestedExchangePreset(
        code = "NYSE_US",
        displayName = "NYSE & US Exchanges",
        sourceType = ExchangeSourceType.US_OTHER_TXT,
        sourceUrl = "https://www.nasdaqtrader.com/dynamic/SymDir/otherlisted.txt",
        description = "NYSE & US regional symbol directory",
        isLiveSyncReady = true,
      ),
    )

  private val timeZoneCountryMap: Map<String, String> =
    mapOf(
      "Asia/Dhaka" to "BD",
      "Asia/Dacca" to "BD",
      "Asia/Kolkata" to "IN",
      "Asia/Calcutta" to "IN",
      "Asia/Dubai" to "AE",
      "Asia/Muscat" to "AE",
      "Europe/London" to "GB",
      "Europe/Belfast" to "GB",
      "America/New_York" to "US",
      "America/Chicago" to "US",
      "America/Denver" to "US",
      "America/Los_Angeles" to "US",
      "America/Phoenix" to "US",
      "America/Anchorage" to "US",
      "America/Detroit" to "US",
      "Pacific/Honolulu" to "US",
      "America/Toronto" to "CA",
      "America/Vancouver" to "CA",
      "America/Montreal" to "CA",
      "America/Edmonton" to "CA",
      "America/Winnipeg" to "CA",
      "America/Halifax" to "CA",
      "Australia/Sydney" to "AU",
      "Australia/Melbourne" to "AU",
      "Australia/Brisbane" to "AU",
      "Australia/Perth" to "AU",
      "Australia/Adelaide" to "AU",
      "Australia/Hobart" to "AU",
      "Asia/Singapore" to "SG",
      "Asia/Tokyo" to "JP",
      "Asia/Karachi" to "PK",
      "Asia/Riyadh" to "SA",
      "Europe/Berlin" to "DE",
      "Europe/Paris" to "FR",
    )

  fun supportedCountries(): List<CountryMarketProfile> = profiles

  fun detectCountryCode(locale: Locale = Locale.getDefault()): String {
    val raw = locale.country.trim().uppercase(Locale.US)
    return if (raw.length == 2) raw else "BD"
  }

  /**
   * Zero-permission multi-signal region detection prioritized by physical accuracy:
   * 1. Cellular network country ISO (TelephonyManager.networkCountryIso)
   * 2. Active SIM card country ISO (TelephonyManager.simCountryIso)
   * 3. IANA TimeZone mapping (solves English-US phone language while in BD/IN/GB/etc.)
   * 4. Device configuration / default Locale country
   * 5. Fallback to BD
   */
  fun detectBestRegion(context: Context): RegionDetectionResult {
    val telephony =
      runCatching { context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager }
        .getOrNull()
    val networkIso = runCatching { telephony?.networkCountryIso }.getOrNull()
    val simIso = runCatching { telephony?.simCountryIso }.getOrNull()
    val tzId = runCatching { TimeZone.getDefault().id }.getOrNull()
    val configLocale =
      runCatching {
        val locales = context.resources.configuration.locales
        if (!locales.isEmpty) locales[0] else Locale.getDefault()
      }
        .getOrElse { Locale.getDefault() }

    return detectBestRegionFromSignals(
      networkCountryIso = networkIso,
      simCountryIso = simIso,
      timeZoneId = tzId,
      locale = configLocale,
    )
  }

  fun detectBestRegionFromSignals(
    networkCountryIso: String? = null,
    simCountryIso: String? = null,
    timeZoneId: String? = null,
    locale: Locale = Locale.getDefault(),
  ): RegionDetectionResult {
    normalizeIso2(networkCountryIso)?.let {
      return RegionDetectionResult(countryCode = it, sourceLabel = "Mobile Network")
    }
    normalizeIso2(simCountryIso)?.let {
      return RegionDetectionResult(countryCode = it, sourceLabel = "SIM Card")
    }
    val cleanTz = timeZoneId?.trim().orEmpty()
    timeZoneCountryMap[cleanTz]?.let { tzCountry ->
      return RegionDetectionResult(countryCode = tzCountry, sourceLabel = "Time Zone")
    }
    normalizeIso2(locale.country)?.let {
      return RegionDetectionResult(countryCode = it, sourceLabel = "Device Locale")
    }
    return RegionDetectionResult(countryCode = "BD", sourceLabel = "Default Region")
  }

  private fun normalizeIso2(raw: String?): String? {
    val clean = raw?.trim()?.uppercase(Locale.US).orEmpty()
    return clean.takeIf { it.length == 2 && it.all { ch -> ch in 'A'..'Z' } }
  }

  fun resolveProfile(
    countryCode: String? = null,
    locale: Locale = Locale.getDefault(),
  ): CountryMarketProfile {
    val cleanCode =
      countryCode?.trim()?.uppercase(Locale.US)?.takeIf { it.length == 2 }
        ?: detectCountryCode(locale)
    profiles.firstOrNull { it.countryCode.equals(cleanCode, ignoreCase = true) }?.let {
      return it
    }
    val regionLocale = runCatching { Locale.Builder().setRegion(cleanCode).build() }.getOrNull()
    val displayCountry =
      regionLocale
        ?.getDisplayCountry(locale)
        ?.takeIf { it.isNotBlank() && !it.equals(cleanCode, true) }
        ?: "International"
    val localeCurrency = CurrencyCatalog.resolveLocaleCurrency(regionLocale ?: locale)
    return CountryMarketProfile(
      countryCode = cleanCode,
      countryName = displayCountry,
      currencyCode = localeCurrency.code,
      currencySymbol = localeCurrency.symbol,
      suggestedExchanges = globalFallbackExchanges,
      suggestedBrokers =
        listOf(
          SuggestedBrokerPreset("Interactive Brokers", "IBKR", "Brokerage", 0.05, 0xFFBE123CL),
          SuggestedBrokerPreset("Saxo Bank", "Saxo", "Brokerage", 0.10, 0xFF0284C7L),
          SuggestedBrokerPreset("eToro", "eToro", "Brokerage", 0.0, 0xFF0A6847L),
        ),
    )
  }

  fun allGlobalSyncPresets(): List<SuggestedExchangePreset> = globalFallbackExchanges

  fun allSuggestedPresets(): List<SuggestedExchangePreset> =
    (profiles.flatMap { it.suggestedExchanges } + globalFallbackExchanges)
      .distinctBy { it.code.uppercase(Locale.US) }

  fun isSuggestedExchange(
    code: String,
    sourceType: ExchangeSourceType,
    sourceUrl: String,
  ): Boolean {
    val cleanCode = code.trim().uppercase(Locale.US)
    val preset = allSuggestedPresets().firstOrNull { it.code.equals(cleanCode, ignoreCase = true) }
      ?: return false
    if (preset.sourceType != sourceType) return false
    return if (preset.sourceUrl.isBlank()) sourceUrl.isBlank()
    else preset.sourceUrl.equals(sourceUrl.trim(), ignoreCase = true)
  }

  fun supportedShareCategories(
    countryCode: String? = null,
    activeExchangeCodes: List<String> = emptyList(),
  ): List<String> {
    val cleanCountry = countryCode?.trim()?.uppercase(Locale.US).orEmpty()
    val cleanExchanges = activeExchangeCodes.map { it.trim().uppercase(Locale.US) }.toSet()

    val regionalForCountry =
      when (cleanCountry) {
        "BD" -> listOf("A", "B", "C", "N", "Z")
        "US" -> listOf("Common", "ETF", "ADR", "REIT", "Preferred")
        "IN" -> listOf("EQ", "BE", "SME", "ETF", "Debt")
        "GB" -> listOf("Main", "AIM", "ETF", "Gilt")
        "CA" -> listOf("Common", "ETF", "REIT", "Preferred")
        "AU" -> listOf("Ordinary", "ETF", "REIT")
        "AE" -> listOf("Equity", "Sukuk", "ETF")
        else -> null
      }

    if (regionalForCountry != null) {
      return regionalForCountry
    }

    val exchangeCategories = buildList {
      if (cleanExchanges.contains("DSE") || cleanExchanges.contains("CSE")) {
        addAll(listOf("A", "B", "C", "N", "Z"))
      }
      if (cleanExchanges.contains("NASDAQ") || cleanExchanges.contains("NYSE_US") || cleanExchanges.contains("NYSE")) {
        addAll(listOf("Common", "ETF", "ADR", "REIT", "Preferred"))
      }
      if (cleanExchanges.contains("NSE") || cleanExchanges.contains("BSE")) {
        addAll(listOf("EQ", "BE", "SME", "ETF", "Debt"))
      }
      if (cleanExchanges.contains("LSE")) {
        addAll(listOf("Main", "AIM", "ETF", "Gilt"))
      }
      if (cleanExchanges.contains("TSX")) {
        addAll(listOf("Common", "ETF", "REIT", "Preferred"))
      }
      if (cleanExchanges.contains("ASX")) {
        addAll(listOf("Ordinary", "ETF", "REIT"))
      }
      if (cleanExchanges.contains("DFM") || cleanExchanges.contains("ADX")) {
        addAll(listOf("Equity", "Sukuk", "ETF"))
      }
    }.distinct()

    if (exchangeCategories.isNotEmpty()) {
      return exchangeCategories
    }

    return listOf("Common", "ETF", "Preferred")
  }
}
