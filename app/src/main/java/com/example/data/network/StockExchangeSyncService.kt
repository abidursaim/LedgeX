package com.example.data.network

import com.example.data.local.CompanyEntity
import com.example.data.local.HistoricalPriceEntity
import com.example.data.local.LatestQuoteEntity
import com.example.data.local.SecurityEntity
import com.example.data.local.StockCatalogEntity
import com.example.model.ExchangeSourceType
import com.example.model.SecurityType
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.net.Socket
import java.net.URLEncoder
import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.CertPathValidatorException
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLEngine
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509ExtendedTrustManager
import javax.net.ssl.X509TrustManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

data class NormalizedExchangeSyncResult(
  val exchangeCode: String,
  val companies: List<CompanyEntity>,
  val securities: List<SecurityEntity>,
  val quotes: List<LatestQuoteEntity>,
  val historicalSnapshots: List<HistoricalPriceEntity>,
  val legacyCatalog: List<StockCatalogEntity>,
  val sourceNotes: String = "",
)

data class OnDemandSecurityDetailResult(
  val exchangeCode: String,
  val symbol: String,
  val company: CompanyEntity?,
  val security: SecurityEntity?,
  val latestQuote: LatestQuoteEntity?,
  val historicalBars: List<HistoricalPriceEntity>,
  val sourceNotes: String = "",
)

internal data class ParsedMarketRecord(
  val exchangeCode: String,
  val symbol: String,
  val companyName: String? = null,
  val sector: String? = null,
  val marketCategory: String = "",
  val board: String? = null,
  val securityType: SecurityType? = null,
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
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  fun effectiveDisplayPrice(): Double? =
    ltp?.takeIf { it > 0.0 }
      ?: closePrice?.takeIf { it > 0.0 }
      ?: ycp?.takeIf { it > 0.0 }
}

class StockExchangeSyncService(
  private val diagnosticLogger: (String) -> Unit = {},
) {

  private val aiaHelperClient: OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()

  private val client: OkHttpClient = buildHttpClientWithAiaSupport(aiaHelperClient)

  private fun logDiag(message: String) {
    runCatching { diagnosticLogger(message) }
  }

  suspend fun fetchNormalizedExchange(
    exchangeCode: String,
    sourceType: ExchangeSourceType,
    sourceUrl: String,
    proxyBaseUrl: String = "",
  ): Result<NormalizedExchangeSyncResult> =
    withContext(Dispatchers.IO) {
      try {
        val now = System.currentTimeMillis()
        val cleanCode = exchangeCode.trim().uppercase(Locale.US)
        val parsedRows =
          when (sourceType) {
            ExchangeSourceType.DSE_WEB -> fetchDseRecords(cleanCode, sourceUrl, proxyBaseUrl, now)
            ExchangeSourceType.CSE_WEB -> fetchCseRecords(cleanCode, sourceUrl, proxyBaseUrl, now)
            ExchangeSourceType.NASDAQ_TXT ->
              fetchNasdaqPipeRecords(cleanCode, sourceUrl, isOther = false, proxyBaseUrl, now)
            ExchangeSourceType.US_OTHER_TXT ->
              fetchNasdaqPipeRecords(cleanCode, sourceUrl, isOther = true, proxyBaseUrl, now)
            ExchangeSourceType.CUSTOM_URL -> fetchCustomUrlRecords(cleanCode, sourceUrl, proxyBaseUrl, now)
            ExchangeSourceType.LOCAL_FILE ->
              throw IllegalStateException(
                "Local database is updated by importing a file or adding stocks."
              )
          }

        val normalized = buildNormalizedBundle(cleanCode, parsedRows, now)
        if (normalized.securities.isEmpty()) {
          Result.failure(
            IllegalStateException("No stock records could be parsed from $cleanCode source.")
          )
        } else {
          Result.success(normalized)
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun fetchExchangeCatalog(
    exchangeCode: String,
    sourceType: ExchangeSourceType,
    sourceUrl: String,
    proxyBaseUrl: String = "",
  ): Result<List<StockCatalogEntity>> =
    fetchNormalizedExchange(exchangeCode, sourceType, sourceUrl, proxyBaseUrl).map { it.legacyCatalog }

  suspend fun fetchSecurityDetailsAndHistory(
    exchangeCode: String,
    symbol: String,
    proxyBaseUrl: String = "",
  ): Result<OnDemandSecurityDetailResult> =
    withContext(Dispatchers.IO) {
      val cleanCode = exchangeCode.trim().uppercase(Locale.US)
      val cleanSym = symbol.trim().uppercase(Locale.US)
      val now = System.currentTimeMillis()
      try {
        when (cleanCode) {
          "DSE" -> Result.success(fetchDseSecurityDetailAndHistory(cleanSym, proxyBaseUrl, now))
          "CSE" -> Result.success(fetchCseSecurityDetailAndHistory(cleanSym, proxyBaseUrl, now))
          else ->
            Result.failure(
              IllegalStateException("On-demand historical archive lookup is currently supported for DSE and CSE.")
            )
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  fun parseFromInputStream(
    exchangeCode: String,
    inputStream: InputStream,
    fileNameHint: String = "",
  ): List<StockCatalogEntity> {
    val now = System.currentTimeMillis()
    val cleanCode = exchangeCode.trim().uppercase(Locale.US)
    val text = BufferedReader(InputStreamReader(inputStream)).use { it.readText() }
    val parsed = parseRawRecords(cleanCode, text, fileNameHint, now)
    return buildNormalizedBundle(cleanCode, parsed, now).legacyCatalog
  }

  internal fun parseNormalizedFromInputStream(
    exchangeCode: String,
    inputStream: InputStream,
    fileNameHint: String = "",
  ): NormalizedExchangeSyncResult {
    val now = System.currentTimeMillis()
    val cleanCode = exchangeCode.trim().uppercase(Locale.US)
    val text = BufferedReader(InputStreamReader(inputStream)).use { it.readText() }
    val parsed = parseRawRecords(cleanCode, text, fileNameHint, now)
    return buildNormalizedBundle(cleanCode, parsed, now)
  }

  internal fun autoParsePayload(
    exchangeCode: String,
    rawPayload: String,
    hint: String = "",
    now: Long = System.currentTimeMillis(),
  ): List<StockCatalogEntity> =
    buildNormalizedBundle(
      exchangeCode = exchangeCode.trim().uppercase(Locale.US),
      rawRecords = parseRawRecords(exchangeCode.trim().uppercase(Locale.US), rawPayload, hint, now),
      now = now,
    ).legacyCatalog

  internal fun arrangeCatalogItems(items: List<StockCatalogEntity>): List<StockCatalogEntity> {
    if (items.isEmpty()) return emptyList()
    val deduped = LinkedHashMap<String, StockCatalogEntity>(items.size)
    for (item in items) {
      val cleanSym = item.symbol.trim().uppercase(Locale.US).take(20)
      if (cleanSym.isBlank()) continue
      val cleanCode = item.exchangeCode.trim().uppercase(Locale.US).take(20)
      val id = "${cleanCode}__$cleanSym"
      val normalized =
        item.copy(
          catalogId = id,
          exchangeCode = cleanCode,
          symbol = cleanSym,
          companyName = item.companyName.trim().ifBlank { cleanSym }.take(120),
          shareCategory = item.shareCategory.trim().uppercase(Locale.US).take(20),
          lastPrice = item.lastPrice.coerceAtLeast(0.0),
        )
      val existing = deduped[id]
      if (existing == null) {
        deduped[id] = normalized
      } else {
        val mergedName =
          when {
            existing.companyName.equals(cleanSym, true) &&
              !normalized.companyName.equals(cleanSym, true) -> normalized.companyName
            normalized.companyName.length > existing.companyName.length &&
              !normalized.companyName.equals(cleanSym, true) -> normalized.companyName
            else -> existing.companyName
          }
        val mergedPrice =
          if (normalized.lastPrice > 0.0) normalized.lastPrice else existing.lastPrice
        val mergedChange =
          if (normalized.changePct != 0.0) normalized.changePct else existing.changePct
        val mergedCategory = existing.shareCategory.ifBlank { normalized.shareCategory }
        deduped[id] =
          existing.copy(
            companyName = mergedName,
            shareCategory = mergedCategory,
            lastPrice = mergedPrice,
            changePct = mergedChange,
            updatedAtMillis = maxOf(existing.updatedAtMillis, normalized.updatedAtMillis),
          )
      }
    }
    return deduped.values.sortedWith(
      compareByDescending<StockCatalogEntity> { it.lastPrice > 0.0 }
        .thenBy { it.symbol }
    )
  }

  internal fun buildNormalizedBundle(
    exchangeCode: String,
    rawRecords: List<ParsedMarketRecord>,
    now: Long = System.currentTimeMillis(),
    notes: String = "",
  ): NormalizedExchangeSyncResult {
    if (rawRecords.isEmpty()) {
      return NormalizedExchangeSyncResult(
        exchangeCode = exchangeCode,
        companies = emptyList(),
        securities = emptyList(),
        quotes = emptyList(),
        historicalSnapshots = emptyList(),
        legacyCatalog = emptyList(),
        sourceNotes = notes,
      )
    }

    val mergedBySymbol = LinkedHashMap<String, ParsedMarketRecord>(rawRecords.size)
    for (rec in rawRecords) {
      val cleanSym = rec.symbol.trim().uppercase(Locale.US).take(20)
      if (!isValidSecuritySymbol(cleanSym)) continue
      val cleanCode = rec.exchangeCode.trim().uppercase(Locale.US).ifBlank { exchangeCode }.take(20)
      val cleanCat = sanitizeMarketCategory(rec.marketCategory)
      val cleanName = sanitizeCompanyName(rec.companyName, cleanSym)
      val cleanSector = sanitizeSectorOrBoard(rec.sector)
      val cleanBoard = sanitizeSectorOrBoard(rec.board)
      val sanitizedRec =
        rec.copy(
          exchangeCode = cleanCode,
          symbol = cleanSym,
          companyName = cleanName,
          sector = cleanSector,
          marketCategory = cleanCat,
          board = cleanBoard,
        )
      val existing = mergedBySymbol[cleanSym]
      if (existing == null) {
        mergedBySymbol[cleanSym] = sanitizedRec
      } else {
        mergedBySymbol[cleanSym] = mergeMarketRecords(existing, sanitizedRec)
      }
    }

    val companiesByKey = LinkedHashMap<String, CompanyEntity>(mergedBySymbol.size)
    val securities = ArrayList<SecurityEntity>(mergedBySymbol.size)
    val quotes = ArrayList<LatestQuoteEntity>(mergedBySymbol.size)
    val snapshots = ArrayList<HistoricalPriceEntity>(mergedBySymbol.size)
    val legacyCatalog = ArrayList<StockCatalogEntity>(mergedBySymbol.size)

    val tradeDateIso = formatDhakaIsoDate(now)

    for (rec in mergedBySymbol.values.sortedWith(
      compareByDescending<ParsedMarketRecord> { (it.effectiveDisplayPrice() ?: 0.0) > 0.0 }
        .thenBy { it.symbol }
    )) {
      val sym = rec.symbol
      val securityId = "${rec.exchangeCode}__$sym"
      val resolvedName =
        rec.companyName?.trim()?.takeIf { it.isNotBlank() } ?: sym
      val resolvedType =
        rec.securityType ?: SecurityType.classify(
          symbol = sym,
          companyName = resolvedName,
          category = rec.marketCategory,
          sector = rec.sector.orEmpty(),
          board = rec.board.orEmpty(),
        )

      val cleanDisplayName = resolvedName.take(120)
      val companyKeyName = normalizeCompanyKey(cleanDisplayName)
      val nameHash = cleanDisplayName.uppercase(Locale.US).hashCode().toUInt().toString(16)
      val companyId = "${rec.exchangeCode}__CO_${companyKeyName}_$nameHash"
      val existingCompany = companiesByKey[companyId]
      companiesByKey[companyId] =
        CompanyEntity(
          companyId = companyId,
          exchangeCode = rec.exchangeCode,
          name = cleanDisplayName,
          sector = rec.sector?.takeIf { it.isNotBlank() } ?: existingCompany?.sector,
          industry = existingCompany?.industry,
          website = existingCompany?.website,
          updatedAtMillis = maxOf(rec.updatedAtMillis, existingCompany?.updatedAtMillis ?: 0L),
        )

      securities +=
        SecurityEntity(
          securityId = securityId,
          exchangeCode = rec.exchangeCode,
          companyId = companyId,
          symbol = sym,
          securityName = resolvedName.take(120),
          securityType = resolvedType.name,
          marketCategory = rec.marketCategory.trim().uppercase(Locale.US).take(20),
          board = rec.board?.trim()?.takeIf { it.isNotBlank() },
          sector = rec.sector?.trim()?.takeIf { it.isNotBlank() },
          isActive = true,
          updatedAtMillis = rec.updatedAtMillis,
        )

      val hasQuoteMetrics =
        rec.ltp != null ||
          rec.ycp != null ||
          rec.openPrice != null ||
          rec.highPrice != null ||
          rec.lowPrice != null ||
          rec.closePrice != null ||
          rec.volume != null ||
          rec.turnover != null ||
          rec.tradeCount != null

      if (hasQuoteMetrics) {
        quotes +=
          LatestQuoteEntity(
            securityId = securityId,
            exchangeCode = rec.exchangeCode,
            symbol = sym,
            ltp = rec.ltp,
            ycp = rec.ycp,
            openPrice = rec.openPrice,
            highPrice = rec.highPrice,
            lowPrice = rec.lowPrice,
            closePrice = rec.closePrice,
            volume = rec.volume,
            turnover = rec.turnover,
            tradeCount = rec.tradeCount,
            changePct = rec.changePct,
            quoteTimestampMillis = rec.quoteTimestampMillis ?: rec.updatedAtMillis,
            sourceEndpoint = rec.sourceEndpoint.ifBlank { rec.exchangeCode },
            fetchedAtMillis = rec.updatedAtMillis,
          )

        val dateIso =
          rec.quoteTimestampMillis?.let { formatDhakaIsoDate(it) } ?: tradeDateIso
        if (rec.ltp != null || rec.closePrice != null || rec.ycp != null) {
          snapshots +=
            HistoricalPriceEntity(
              historyId = "${securityId}__$dateIso",
              securityId = securityId,
              exchangeCode = rec.exchangeCode,
              symbol = sym,
              tradeDateIso = dateIso,
              openPrice = rec.openPrice,
              highPrice = rec.highPrice,
              lowPrice = rec.lowPrice,
              closePrice = rec.closePrice ?: rec.ltp,
              ltp = rec.ltp,
              ycp = rec.ycp,
              volume = rec.volume,
              turnover = rec.turnover,
              tradeCount = rec.tradeCount,
              sourceType = "DAILY_SNAPSHOT",
              recordedAtMillis = rec.updatedAtMillis,
            )
        }
      }

      legacyCatalog +=
        StockCatalogEntity(
          catalogId = securityId,
          exchangeCode = rec.exchangeCode,
          symbol = sym,
          companyName = resolvedName.take(120),
          shareCategory = rec.marketCategory.trim().uppercase(Locale.US).take(20),
          lastPrice = rec.effectiveDisplayPrice() ?: 0.0,
          changePct = rec.changePct ?: 0.0,
          updatedAtMillis = rec.updatedAtMillis,
        )
    }

    return NormalizedExchangeSyncResult(
      exchangeCode = exchangeCode,
      companies = companiesByKey.values.toList(),
      securities = securities,
      quotes = quotes,
      historicalSnapshots = snapshots,
      legacyCatalog = legacyCatalog,
      sourceNotes = notes,
    )
  }

  private fun mergeMarketRecords(a: ParsedMarketRecord, b: ParsedMarketRecord): ParsedMarketRecord {
    val cleanSym = a.symbol
    val chosenName =
      when {
        !a.companyName.isNullOrBlank() && !a.companyName.equals(cleanSym, true) &&
          (b.companyName.isNullOrBlank() || b.companyName.equals(cleanSym, true)) -> a.companyName
        !b.companyName.isNullOrBlank() && !b.companyName.equals(cleanSym, true) &&
          (a.companyName.isNullOrBlank() || a.companyName.equals(cleanSym, true)) -> b.companyName
        !b.companyName.isNullOrBlank() && b.companyName.length > (a.companyName?.length ?: 0) -> b.companyName
        else -> a.companyName ?: b.companyName
      }
    return ParsedMarketRecord(
      exchangeCode = a.exchangeCode,
      symbol = cleanSym,
      companyName = chosenName,
      sector = b.sector?.takeIf { it.isNotBlank() } ?: a.sector,
      marketCategory = a.marketCategory.ifBlank { b.marketCategory },
      board = b.board?.takeIf { it.isNotBlank() } ?: a.board,
      securityType =
        when {
          b.securityType != null && b.securityType != SecurityType.EQUITY -> b.securityType
          a.securityType != null -> a.securityType
          else -> b.securityType
        },
      ltp = preferRichDouble(a.ltp, b.ltp),
      ycp = preferRichDouble(a.ycp, b.ycp),
      openPrice = preferRichDouble(a.openPrice, b.openPrice),
      highPrice = preferRichDouble(a.highPrice, b.highPrice),
      lowPrice = preferRichDouble(a.lowPrice, b.lowPrice),
      closePrice = preferRichDouble(a.closePrice, b.closePrice),
      volume = preferRichLong(a.volume, b.volume),
      turnover = preferRichDouble(a.turnover, b.turnover),
      tradeCount = preferRichInt(a.tradeCount, b.tradeCount),
      changePct = b.changePct ?: a.changePct,
      quoteTimestampMillis = b.quoteTimestampMillis ?: a.quoteTimestampMillis,
      sourceEndpoint = b.sourceEndpoint.ifBlank { a.sourceEndpoint },
      updatedAtMillis = maxOf(a.updatedAtMillis, b.updatedAtMillis),
    )
  }

  private fun preferRichDouble(prev: Double?, incoming: Double?): Double? =
    when {
      incoming != null && incoming > 0.0 -> incoming
      prev != null && prev > 0.0 -> prev
      else -> incoming ?: prev
    }

  private fun preferRichLong(prev: Long?, incoming: Long?): Long? =
    when {
      incoming != null && incoming > 0L -> incoming
      prev != null && prev > 0L -> prev
      else -> incoming ?: prev
    }

  private fun preferRichInt(prev: Int?, incoming: Int?): Int? =
    when {
      incoming != null && incoming > 0 -> incoming
      prev != null && prev > 0 -> prev
      else -> incoming ?: prev
    }

  suspend fun fetchLatestQuotePrice(symbol: String, marketType: String): Double? =
    withContext(Dispatchers.IO) {
      val cleanSym = symbol.trim().uppercase(Locale.US)
      val cleanMkt = marketType.trim().uppercase(Locale.US)
      if (cleanSym.isEmpty()) return@withContext null

      val yahooSymbol =
        when (cleanMkt) {
          "DSE" -> "$cleanSym.DH"
          "LSE" -> "$cleanSym.L"
          "NSE" -> "$cleanSym.NS"
          "BSE" -> "$cleanSym.BO"
          "TSX" -> "$cleanSym.TO"
          else -> cleanSym
        }
      fetchYahooQuote(yahooSymbol)
        ?: if (cleanMkt in listOf("NYSE", "NASDAQ", "AMEX", "ARCA", "US", "NYSE_US", "")) {
          fetchStooqQuote("$cleanSym.us")
        } else {
          null
        }
    }

  private fun fetchYahooQuote(yahooTicker: String): Double? {
    return try {
      val url = "https://query1.finance.yahoo.com/v8/finance/chart/$yahooTicker?interval=1d&range=1d"
      val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return null
        val body = resp.body?.string() ?: return null
        val root = parseJsonSafely(body) as? JsonNode.Obj ?: return null
        val meta =
          (root.obj("chart")
            ?.arr("result")
            ?.items
            ?.firstOrNull() as? JsonNode.Obj)
            ?.obj("meta")
            ?: return null
        val price =
          when (val p = meta.entries["regularMarketPrice"]) {
            is JsonNode.Num -> p.value
            is JsonNode.Str -> parseNullableDouble(p.value) ?: Double.NaN
            else -> Double.NaN
          }
        if (!price.isNaN() && price > 0.0) price else null
      }
    } catch (_: Exception) {
      null
    }
  }

  private fun fetchStooqQuote(stooqTicker: String): Double? {
    return try {
      val url =
        "https://stooq.com/q/l/?s=${stooqTicker.lowercase(Locale.US)}&f=sd2t2ohlcv&h&e=csv"
      val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return null
        val lines = resp.body?.string()?.lines()?.filter { it.isNotBlank() } ?: return null
        if (lines.size < 2) return null
        val parts = lines[1].split(",")
        val close = parts.getOrNull(6)?.trim()?.toDoubleOrNull()
        if (close != null && close > 0.0) close else null
      }
    } catch (_: Exception) {
      null
    }
  }

  // ==================== DSE EXTRACTION ====================

  private suspend fun fetchDseRecords(
    exchangeCode: String,
    primaryUrl: String,
    proxyBaseUrl: String,
    now: Long,
  ): List<ParsedMarketRecord> {
    val retiredPrimary =
      primaryUrl.contains("www.dsebd.org", ignoreCase = true) ||
        primaryUrl.contains("dsebd.org/latest_share_price_scroll_l.php", ignoreCase = true)
    val upgradedPrimary =
      if (retiredPrimary) primaryUrl.replace("www.dsebd.org", "old.dsebd.org", ignoreCase = true)
      else primaryUrl

    val priceUrls =
      listOfNotNull(
          upgradedPrimary.takeIf { it.isNotBlank() },
          "https://old.dsebd.org/latest_share_price_all.php",
          "https://www.dse.com.bd/latest_share_price_all.php",
          "https://www.dse.com.bd/latest_share_price_scroll.php",
          "https://old.dsebd.org/latest_share_price_all_by_ltp.php",
          "https://old.dsebd.org/latest_share_price_scroll_l.php",
          "https://www.dse.com.bd/companies.php",
          "https://www.dse.com.bd/markets/latest-share-price?sort=ltp",
          primaryUrl.takeIf { it.isNotBlank() && it != upgradedPrimary },
        )
        .distinct()

    var lastException: Exception? = null
    var quoteRecords: List<ParsedMarketRecord> = emptyList()
    for (url in priceUrls) {
      try {
        val payload = executeGetWithRetry(url, proxyBaseUrl)
        val parsed = parseRawRecords(exchangeCode, payload, url, now)
        if (parsed.size >= 5 || (parsed.isNotEmpty() && quoteRecords.isEmpty())) {
          quoteRecords = parsed
          if (parsed.any { (it.effectiveDisplayPrice() ?: 0.0) > 0.0 }) break
        }
      } catch (e: Exception) {
        lastException = e
      }
    }

    // Pull DSE company directory + sector mappings so company names, sectors & categories are complete
    val dirRecords = fetchDseCompanyDirectoryAndSectors(exchangeCode, proxyBaseUrl, now)

    if (quoteRecords.isEmpty() && dirRecords.isEmpty()) {
      if (lastException != null) throw lastException
      return emptyList()
    }
    return quoteRecords + dirRecords
  }

  private suspend fun fetchDseCompanyDirectoryAndSectors(
    exchangeCode: String,
    proxyBaseUrl: String,
    now: Long,
  ): List<ParsedMarketRecord> {
    val out = ArrayList<ParsedMarketRecord>(600)
    val directoryUrls =
      listOf(
        "https://old.dsebd.org/company_listing.php",
        "https://www.dse.com.bd/companies.php",
        "https://www.dse.com.bd/companies",
        "https://www.dsebd.org/company_listing.php",
      )
    for (url in directoryUrls) {
      val payload = runCatching { executeGetWithRetry(url, proxyBaseUrl, maxAttempts = 2) }.getOrNull().orEmpty()
      if (payload.isBlank()) continue
      val parsed = parseDseCompanyDirectoryPayload(exchangeCode, payload, url, now)
      if (parsed.isNotEmpty()) {
        out += parsed
        if (parsed.size >= 50) break
      }
    }

    // Best-effort sector enrichment from by_industry_sector.php (links sector -> companies)
    val sectorUrls =
      listOf(
        "https://old.dsebd.org/by_industry_sector.php",
        "https://www.dse.com.bd/by_industry_sector.php",
        "https://www.dsebd.org/by_industry_sector.php",
      )
    for (sectorUrl in sectorUrls) {
      val sectorHtml =
        runCatching { executeGetWithRetry(sectorUrl, proxyBaseUrl, maxAttempts = 2) }.getOrNull().orEmpty()
      if (sectorHtml.isBlank()) continue
      val sectorRows = parseDseSectorDirectoryHtml(exchangeCode, sectorHtml, now)
      if (sectorRows.isNotEmpty()) {
        out += sectorRows
        break
      }
    }

    return out
  }

  internal fun parseDseCompanyDirectoryPayload(
    exchangeCode: String,
    payload: String,
    sourceUrl: String = "https://www.dsebd.org/company_listing.php",
    now: Long = System.currentTimeMillis(),
  ): List<ParsedMarketRecord> {
    val trimmed = payload.trim()
    if (trimmed.isBlank()) return emptyList()
    if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
      return runCatching { parseJsonRecords(exchangeCode, trimmed, sourceUrl, now) }.getOrDefault(emptyList())
    }

    val results = LinkedHashMap<String, ParsedMarketRecord>(500)
    // Strip scripts/styles/comments and decode &nbsp; before scanning displayCompany.php anchors so "&nbsp;(Company Name)" matches cleanly
    val cleanedHtml =
      stripNonContentHtml(trimmed)
        .replace("&nbsp;", " ", ignoreCase = true)
        .replace("&amp;", "&", ignoreCase = true)
        .replace("&#39;", "'")
        .replace("&quot;", "\"")

    // Also try embedded JSON or structured header tables if present (e.g., modern dse.com.bd/companies)
    val embedded = extractRecordsFromEmbeddedScripts(exchangeCode, cleanedHtml, sourceUrl, now)
    for (item in embedded) {
      if (isValidSecuritySymbol(item.symbol)) results[item.symbol] = item
    }

    val tagRegex = Regex("<[^>]+>")
    val anchorPattern =
      Regex(
        "<a[^>]*href=[\"'][^\"']*displayCompany\\.php\\?name=([A-Za-z0-9.\\-_&]+)[\"'][^>]*>(.*?)</a>(?:\\s|<br\\s*/?>|</?span[^>]*>|</?small>|</?font[^>]*>)*(?:\\(([^)<]{2,120})\\))?",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
      )

    for (m in anchorPattern.findAll(cleanedHtml)) {
      val sym = m.groupValues[1].trim().uppercase(Locale.US).take(20)
      if (!isValidSecuritySymbol(sym)) continue
      val inner = m.groupValues[2].replace(tagRegex, " ").replace(Regex("\\s+"), " ").trim()
      val parenName = m.groupValues[3].replace(tagRegex, " ").replace(Regex("\\s+"), " ").trim()
      val fullName =
        sanitizeCompanyName(
          when {
            parenName.length > 2 -> parenName
            inner.length > sym.length && !inner.equals(sym, true) -> inner
            else -> null
          },
          sym,
        )
      val candidate =
        ParsedMarketRecord(
          exchangeCode = exchangeCode,
          symbol = sym,
          companyName = fullName,
          securityType = SecurityType.classify(sym, fullName.orEmpty()),
          sourceEndpoint = sourceUrl,
          updatedAtMillis = now,
        )
      val existing = results[sym]
      results[sym] = if (existing == null) candidate else mergeMarketRecords(existing, candidate)
    }

    // Parse header-backed HTML tables only (no headerless fallback on directory layout tables)
    for (tableHtml in extractLeafHtmlTables(cleanedHtml)) {
      val rows =
        parseSingleHtmlTable(
          exchangeCode = exchangeCode,
          tableHtml = tableHtml,
          sourceUrl = sourceUrl,
          quoteTs = now,
          now = now,
          allowHeaderlessFallback = false,
        )
      for (item in rows) {
        val existing = results[item.symbol]
        results[item.symbol] = if (existing == null) item else mergeMarketRecords(existing, item)
      }
    }

    return results.values.toList()
  }

  internal fun parseDseSectorDirectoryHtml(
    exchangeCode: String,
    html: String,
    now: Long = System.currentTimeMillis(),
  ): List<ParsedMarketRecord> {
    if (html.isBlank()) return emptyList()
    val results = ArrayList<ParsedMarketRecord>(400)
    val cleanedHtml = stripNonContentHtml(html)
    val rowRegex = Regex("<tr[^>]*>(.*?)</tr>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val anchorPattern =
      Regex(
        "<a[^>]*href=[\"'][^\"']*displayCompany\\.php\\?name=([A-Za-z0-9.\\-_&]+)[\"'][^>]*>(.*?)</a>",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
      )
    val tagRegex = Regex("<[^>]+>")
    var currentSector: String? = null
    for (rowMatch in rowRegex.findAll(cleanedHtml)) {
      val rowHtml = rowMatch.groupValues[1]
      val anchors = anchorPattern.findAll(rowHtml).toList()
      val cleanText =
        rowHtml.replace(tagRegex, " ").replace("&nbsp;", " ").replace("&amp;", "&")
          .replace(Regex("\\s+"), " ").trim()
      if (anchors.isEmpty() && cleanText.length in 3..60 &&
          !cleanText.contains("SL", ignoreCase = true) &&
          !cleanText.contains("Total", ignoreCase = true)
      ) {
        currentSector = sanitizeSectorOrBoard(cleanText)
      } else {
        for (m in anchors) {
          val sym = m.groupValues[1].trim().uppercase(Locale.US).take(20)
          if (!isValidSecuritySymbol(sym)) continue
          val label = m.groupValues[2].replace(tagRegex, " ").replace("&amp;", "&").replace(Regex("\\s+"), " ").trim()
          val cleanName = sanitizeCompanyName(label, sym)
          results +=
            ParsedMarketRecord(
              exchangeCode = exchangeCode,
              symbol = sym,
              companyName = cleanName,
              sector = currentSector,
              securityType =
                SecurityType.classify(sym, cleanName.orEmpty(), sector = currentSector.orEmpty()),
              sourceEndpoint = "https://www.dsebd.org/by_industry_sector.php",
              updatedAtMillis = now,
            )
        }
      }
    }
    return results
  }

  private suspend fun fetchDseSecurityDetailAndHistory(
    symbol: String,
    proxyBaseUrl: String,
    now: Long,
  ): OnDemandSecurityDetailResult {
    val encodedSym = URLEncoder.encode(symbol, "UTF-8")
    val detailUrls =
      listOf(
        "https://old.dsebd.org/displayCompany.php?name=$encodedSym",
        "https://www.dse.com.bd/displayCompany.php?name=$encodedSym",
        "https://www.dsebd.org/displayCompany.php?name=$encodedSym",
      )
    var parsedDetail: ParsedMarketRecord? = null
    val noteParts = mutableListOf<String>()
    var lastDetailError: String? = null

    for (detailUrl in detailUrls) {
      runCatching {
        val detailHtml = executeGetWithRetry(detailUrl, proxyBaseUrl, maxAttempts = 2)
        val candidate = parseDseCompanyDetailPage("DSE", symbol, detailHtml, detailUrl, now)
        if (candidate != null &&
            (candidate.ltp != null ||
              candidate.closePrice != null ||
              candidate.ycp != null ||
              !candidate.companyName.isNullOrBlank())
        ) {
          parsedDetail = candidate
        }
      }.onFailure {
        lastDetailError = it.localizedMessage
      }
      if (parsedDetail != null) break
    }
    if (parsedDetail == null && !lastDetailError.isNullOrBlank()) {
      noteParts += "Detail page unavailable: $lastDetailError"
    }

    val endDate = formatDhakaIsoDate(now)
    val startDate = formatDhakaIsoDate(now - 90L * 24L * 3_600_000L)
    val archiveUrls =
      listOf(
        "https://old.dsebd.org/day_end_archive.php?startDate=$startDate&endDate=$endDate&inst=$encodedSym&archive=data",
        "https://www.dse.com.bd/day_end_archive.php?startDate=$startDate&endDate=$endDate&inst=$encodedSym&archive=data",
        "https://www.dsebd.org/day_end_archive.php?startDate=$startDate&endDate=$endDate&inst=$encodedSym&archive=data",
      )
    var bars = emptyList<HistoricalPriceEntity>()
    var lastArchiveError: String? = null
    for (archiveUrl in archiveUrls) {
      runCatching {
        val archiveHtml = executeGetWithRetry(archiveUrl, proxyBaseUrl, maxAttempts = 2)
        val parsedBars = parseDseDayEndArchiveHtml("DSE", symbol, archiveHtml, now)
        if (parsedBars.isNotEmpty()) {
          bars = parsedBars
        }
      }.onFailure {
        lastArchiveError = it.localizedMessage
      }
      if (bars.isNotEmpty()) break
    }
    if (bars.isEmpty() && !lastArchiveError.isNullOrBlank()) {
      noteParts += "Historical archive unavailable: $lastArchiveError"
    }

    val bundle =
      if (parsedDetail != null) buildNormalizedBundle("DSE", listOf(parsedDetail!!), now)
      else null

    if (bundle == null && bars.isEmpty()) {
      throw IllegalStateException(
        noteParts.joinToString("; ").ifBlank { "Unable to fetch $symbol details from DSE." }
      )
    }

    return OnDemandSecurityDetailResult(
      exchangeCode = "DSE",
      symbol = symbol,
      company = bundle?.companies?.firstOrNull(),
      security = bundle?.securities?.firstOrNull(),
      latestQuote = bundle?.quotes?.firstOrNull(),
      historicalBars = bars,
      sourceNotes = noteParts.joinToString("; "),
    )
  }

  internal fun parseDseCompanyDetailPage(
    exchangeCode: String,
    symbol: String,
    html: String,
    sourceUrl: String = "https://www.dsebd.org/displayCompany.php",
    now: Long = System.currentTimeMillis(),
  ): ParsedMarketRecord? {
    if (html.isBlank()) return null
    val kv = extractKeyValueCellsFromHtml(html)
    val titleName =
      Regex("<h2[^>]*class=[\"'][^\"']*BodyHead[^\"']*[\"'][^>]*>(.*?)</h2>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        .find(html)?.groupValues?.getOrNull(1)
        ?.replace(Regex("<[^>]+>"), " ")
        ?.replace(Regex("Company Name\\s*:", RegexOption.IGNORE_CASE), "")
        ?.replace(Regex("\\s+"), " ")
        ?.trim()
        ?.takeIf { it.length > 2 && !it.equals(symbol, true) }

    val companyName =
      firstKvValue(kv, "Company Name", "Security Name") ?: titleName
    val sector = firstKvValue(kv, "Sector", "Industry Sector")
    val category = firstKvValue(kv, "Market Category", "Category").orEmpty()
    val ltp = parseNullableDouble(firstKvValue(kv, "Last Trading Price", "LTP", "Last Trade Price"))
    val open = parseNullableDouble(firstKvValue(kv, "Opening Price", "Open Price", "Open"))
    val ycp = parseNullableDouble(firstKvValue(kv, "Yesterday's Closing Price", "YCP", "Closing Price"))
    val close = parseNullableDouble(firstKvValue(kv, "Closing Price", "CloseP", "Close Price"))
    val dayRange = firstKvValue(kv, "Day's Range", "Days Range")
    var high = parseNullableDouble(firstKvValue(kv, "High", "Day's High"))
    var low = parseNullableDouble(firstKvValue(kv, "Low", "Day's Low"))
    if ((high == null || low == null) && !dayRange.isNullOrBlank() && dayRange.contains("-")) {
      val parts = dayRange.split("-")
      if (parts.size >= 2) {
        if (low == null) low = parseNullableDouble(parts[0])
        if (high == null) high = parseNullableDouble(parts[1])
      }
    }
    val volume = parseNullableLong(firstKvValue(kv, "Day's Volume (Nos.)", "Volume", "Total Volume"))
    val turnover = parseNullableDouble(firstKvValue(kv, "Day's Value (mn)", "Turnover", "Value (mn)"))
    val trades = parseNullableInt(firstKvValue(kv, "Day's Trade (Nos.)", "No. of Trades", "Trade"))
    val changePctRaw = parseNullableSignedDouble(firstKvValue(kv, "Change (%)", "% Change", "Price Change %"))
    val computedChange =
      changePctRaw ?: computeChangePctIfAvailable(ltp ?: close, ycp)

    return ParsedMarketRecord(
      exchangeCode = exchangeCode,
      symbol = symbol,
      companyName = companyName,
      sector = sector,
      marketCategory = category,
      securityType =
        SecurityType.classify(symbol, companyName.orEmpty(), category, sector.orEmpty()),
      ltp = ltp,
      ycp = ycp,
      openPrice = open,
      highPrice = high,
      lowPrice = low,
      closePrice = close,
      volume = volume,
      turnover = turnover,
      tradeCount = trades,
      changePct = computedChange,
      quoteTimestampMillis = now,
      sourceEndpoint = sourceUrl,
      updatedAtMillis = now,
    )
  }

  internal fun parseDseDayEndArchiveHtml(
    exchangeCode: String,
    symbol: String,
    html: String,
    now: Long = System.currentTimeMillis(),
  ): List<HistoricalPriceEntity> {
    if (html.isBlank()) return emptyList()
    val securityId = "${exchangeCode}__$symbol"
    val bars = LinkedHashMap<String, HistoricalPriceEntity>()
    val tableRegex = Regex("<table[^>]*>(.*?)</table>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val rowRegex = Regex("<tr[^>]*>(.*?)</tr>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val cellRegex = Regex("<t[dh][^>]*>(.*?)</t[dh]>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val tagRegex = Regex("<[^>]+>")

    for (tMatch in tableRegex.findAll(html)) {
      val rows = rowRegex.findAll(tMatch.groupValues[1]).toList()
      var dateIdx = -1
      var symIdx = -1
      var ltpIdx = -1
      var highIdx = -1
      var lowIdx = -1
      var openIdx = -1
      var closeIdx = -1
      var ycpIdx = -1
      var tradeIdx = -1
      var valueIdx = -1
      var volIdx = -1
      var detected = false

      for (r in rows) {
        val cells =
          cellRegex.findAll(r.groupValues[1]).map {
            it.groupValues[1].replace(tagRegex, " ").replace("&nbsp;", " ").replace(Regex("\\s+"), " ").trim()
          }.toList()
        if (cells.size < 4) continue
        val upper = cells.map { it.uppercase(Locale.US) }
        if (!detected && upper.any { it.contains("DATE") } &&
            upper.any { it.contains("LTP") || it.contains("CLOSE") || it.contains("HIGH") }
        ) {
          detected = true
          dateIdx = upper.indexOfFirst { it.contains("DATE") }
          symIdx = upper.indexOfFirst { it.contains("TRADING CODE") || it == "CODE" || it == "SYMBOL" }
          ltpIdx = upper.indexOfFirst { it.contains("LTP") }
          highIdx = upper.indexOfFirst { it == "HIGH" || it.contains("HIGH PRICE") }
          lowIdx = upper.indexOfFirst { it == "LOW" || it.contains("LOW PRICE") }
          openIdx = upper.indexOfFirst { it.contains("OPEN") }
          closeIdx = upper.indexOfFirst { it.contains("CLOSEP") || it == "CLOSE" || it == "CLOSE PRICE" }
          ycpIdx = upper.indexOfFirst { it.contains("YCP") || it.contains("PREV") }
          tradeIdx = upper.indexOfFirst { it == "TRADE" || it.contains("TRADES") }
          valueIdx = upper.indexOfFirst { it.contains("VALUE") || it.contains("TURNOVER") }
          volIdx = upper.indexOfFirst { it.contains("VOLUME") }
          continue
        }
        if (!detected || dateIdx < 0) continue

        val rawDate = cells.getOrNull(dateIdx) ?: continue
        val isoDate = normalizeIsoDate(rawDate) ?: continue
        val rowSym = if (symIdx >= 0) cells.getOrNull(symIdx)?.uppercase(Locale.US)?.trim().orEmpty() else symbol
        if (rowSym.isNotBlank() && !rowSym.equals(symbol, ignoreCase = true)) continue

        bars[isoDate] =
          HistoricalPriceEntity(
            historyId = "${securityId}__$isoDate",
            securityId = securityId,
            exchangeCode = exchangeCode,
            symbol = symbol,
            tradeDateIso = isoDate,
            openPrice = if (openIdx >= 0) parseNullableDouble(cells.getOrNull(openIdx)) else null,
            highPrice = if (highIdx >= 0) parseNullableDouble(cells.getOrNull(highIdx)) else null,
            lowPrice = if (lowIdx >= 0) parseNullableDouble(cells.getOrNull(lowIdx)) else null,
            closePrice = if (closeIdx >= 0) parseNullableDouble(cells.getOrNull(closeIdx)) else null,
            ltp = if (ltpIdx >= 0) parseNullableDouble(cells.getOrNull(ltpIdx)) else null,
            ycp = if (ycpIdx >= 0) parseNullableDouble(cells.getOrNull(ycpIdx)) else null,
            volume = if (volIdx >= 0) parseNullableLong(cells.getOrNull(volIdx)) else null,
            turnover = if (valueIdx >= 0) parseNullableDouble(cells.getOrNull(valueIdx)) else null,
            tradeCount = if (tradeIdx >= 0) parseNullableInt(cells.getOrNull(tradeIdx)) else null,
            sourceType = "ARCHIVE_FETCH",
            recordedAtMillis = now,
          )
      }
    }
    return bars.values.sortedByDescending { it.tradeDateIso }
  }

  // ==================== CSE EXTRACTION ====================

  private suspend fun fetchCseRecords(
    exchangeCode: String,
    primaryUrl: String,
    proxyBaseUrl: String,
    now: Long,
  ): List<ParsedMarketRecord> {
    val marketUrls =
      listOfNotNull(
          primaryUrl.takeIf { it.isNotBlank() && it.contains("market", ignoreCase = true) },
          "https://www.cse.com.bd/market/marketprice",
          "https://www.cse.com.bd/market/current_price",
          "https://www.cse.com.bd/market/market_price_sme",
          "https://www.cse.com.bd/market/market_price_atb",
          "https://www.cse.com.bd/market/todays_market_summary",
          "https://cse.com.bd/market/marketprice",
          "https://cse.com.bd/market/current_price",
        )
        .distinct()
    val directoryUrls =
      listOfNotNull(
          primaryUrl.takeIf { it.isNotBlank() && it.contains("company", ignoreCase = true) },
          "https://www.cse.com.bd/company/listedcompanies",
          "https://www.cse.com.bd/company/listedcompanies_sme",
          "https://cse.com.bd/company/listedcompanies",
        )
        .distinct()

    var lastException: Exception? = null
    val merged = ArrayList<ParsedMarketRecord>(900)
    var fetchedPrimaryMarketPrice = false
    var fetchedPrimaryCurrentPrice = false
    var fetchedDirectory = false
    val discoveredAjaxUrls = LinkedHashSet<String>()
    val discoveredDirectoryPages = LinkedHashSet<String>()

    for (url in marketUrls) {
      val isWwwMirrorRedundant =
        (url.startsWith("https://cse.com.bd/market/marketprice", true) && fetchedPrimaryMarketPrice) ||
          (url.startsWith("https://cse.com.bd/market/current_price", true) && fetchedPrimaryCurrentPrice)
      if (isWwwMirrorRedundant) continue

      try {
        val payload =
          executeGetWithRetry(
            targetUrl = url,
            proxyBaseUrl = proxyBaseUrl,
            preferDesktopUa = true,
            refererUrl = "https://www.cse.com.bd/",
          )
        extractCseAjaxEndpoints(payload, url).forEach { discoveredAjaxUrls += it }
        val parsed = parseCsePayload(exchangeCode, payload, url, now)
        logDiag("CSE fetch $url -> parsed=${parsed.size} records")
        if (parsed.isNotEmpty()) {
          merged += parsed
          if (parsed.any { it.ltp != null || it.closePrice != null || it.ycp != null }) {
            if (url.contains("marketprice", true)) fetchedPrimaryMarketPrice = true
            if (url.contains("current_price", true)) fetchedPrimaryCurrentPrice = true
          }
        }
      } catch (e: Exception) {
        logDiag("CSE market fetch failed ($url): ${e.message}")
        lastException = e
      }
    }

    for (dirUrl in directoryUrls) {
      if (dirUrl.startsWith("https://cse.com.bd/company/listedcompanies", true) && fetchedDirectory) {
        continue
      }
      try {
        val payload =
          executeGetWithRetry(
            targetUrl = dirUrl,
            proxyBaseUrl = proxyBaseUrl,
            preferDesktopUa = true,
            refererUrl = "https://www.cse.com.bd/",
          )
        extractCseAjaxEndpoints(payload, dirUrl).forEach { discoveredAjaxUrls += it }
        extractCseDirectoryPaginationUrls(payload, dirUrl).forEach { discoveredDirectoryPages += it }
        val parsed = parseCsePayload(exchangeCode, payload, dirUrl, now)
        logDiag("CSE directory $dirUrl -> parsed=${parsed.size}, extraPages=${discoveredDirectoryPages.size}")
        if (parsed.isNotEmpty()) {
          merged += parsed
          if (dirUrl.contains("listedcompanies", true)) fetchedDirectory = true
        }
      } catch (e: Exception) {
        logDiag("CSE directory fetch failed ($dirUrl): ${e.message}")
        lastException = e
      }
    }

    // Follow pagination / alphabetical tabs (?letter=A..Z, ?page=N) for full listed companies coverage
    if (discoveredDirectoryPages.isNotEmpty()) {
      for (pageUrl in discoveredDirectoryPages.take(28)) {
        runCatching {
          delay(120L)
          val pagePayload =
            executeGetWithRetry(
              targetUrl = pageUrl,
              proxyBaseUrl = proxyBaseUrl,
              preferDesktopUa = true,
              refererUrl = "https://www.cse.com.bd/company/listedcompanies",
            )
          val parsed = parseCsePayload(exchangeCode, pagePayload, pageUrl, now)
          logDiag("CSE paginated directory $pageUrl -> parsed=${parsed.size}")
          if (parsed.isNotEmpty()) merged += parsed
        }.onFailure { err ->
          logDiag("CSE paginated directory error ($pageUrl): ${err.message}")
        }
      }
    }

    // Follow any DataTables / XHR data endpoints discovered inside CSE scripts
    if (discoveredAjaxUrls.isNotEmpty()) {
      for (ajaxUrl in discoveredAjaxUrls.take(8)) {
        runCatching {
          delay(120L)
          val ajaxPayload =
            executeGetWithRetry(
              targetUrl = ajaxUrl,
              proxyBaseUrl = proxyBaseUrl,
              preferDesktopUa = true,
              refererUrl = "https://www.cse.com.bd/market/marketprice",
              acceptHeader = "application/json, text/javascript, */*; q=0.01",
            )
          val parsed = parseCsePayload(exchangeCode, ajaxPayload, ajaxUrl, now)
          logDiag("CSE AJAX $ajaxUrl -> parsed=${parsed.size}")
          if (parsed.isNotEmpty()) {
            merged += parsed
          }
        }.onFailure { err ->
          logDiag("CSE AJAX fetch error ($ajaxUrl): ${err.message}")
          if (err is Exception) lastException = err
        }
      }
    }

    if (merged.isEmpty() && lastException != null) throw lastException
    return merged
  }

  internal fun parseCsePayload(
    exchangeCode: String,
    payload: String,
    sourceUrl: String = "https://www.cse.com.bd/market/marketprice",
    now: Long = System.currentTimeMillis(),
  ): List<ParsedMarketRecord> {
    if (payload.isBlank()) return emptyList()
    val rawParsed = parseRawRecords(exchangeCode, payload, sourceUrl, now)
    val anchorRecords = parseCseDirectoryAndAnchors(exchangeCode, payload, sourceUrl, now)
    if (anchorRecords.isEmpty()) return rawParsed
    if (rawParsed.isEmpty()) return anchorRecords
    val bySym = LinkedHashMap<String, ParsedMarketRecord>(rawParsed.size + anchorRecords.size)
    rawParsed.forEach { rec ->
      val existing = bySym[rec.symbol]
      bySym[rec.symbol] = if (existing == null) rec else mergeMarketRecords(existing, rec)
    }
    anchorRecords.forEach { rec ->
      val existing = bySym[rec.symbol]
      bySym[rec.symbol] = if (existing == null) rec else mergeMarketRecords(existing, rec)
    }
    return bySym.values.toList()
  }

  internal fun extractCseDirectoryPaginationUrls(html: String, baseUrl: String): List<String> {
    if (html.isBlank()) return emptyList()
    val schemeHost =
      Regex("^(https?://[^/]+)").find(baseUrl)?.groupValues?.getOrNull(1)
        ?: "https://www.cse.com.bd"
    val urls = LinkedHashSet<String>()
    val hrefRegex =
      Regex(
        """href=["']([^"']*listedcompanies[^"']*(?:letter=|page=|/letter/)[^"']*)["']""",
        RegexOption.IGNORE_CASE,
      )
    for (m in hrefRegex.findAll(html)) {
      val raw = m.groupValues[1].trim().replace("&amp;", "&")
      if (raw.isBlank()) continue
      val resolved =
        when {
          raw.startsWith("http://", true) || raw.startsWith("https://", true) -> raw
          raw.startsWith("/") -> "$schemeHost$raw"
          else -> "$schemeHost/${raw.trimStart('/')}"
        }
      if (!resolved.equals(baseUrl, ignoreCase = true)) {
        urls += resolved
      }
    }
    return urls.toList()
  }

  internal fun parseCseDirectoryAndAnchors(
    exchangeCode: String,
    payload: String,
    sourceUrl: String = "https://www.cse.com.bd/company/listedcompanies",
    now: Long = System.currentTimeMillis(),
  ): List<ParsedMarketRecord> {
    val trimmed = payload.trim()
    if (trimmed.isBlank() || trimmed.startsWith("[") || trimmed.startsWith("{")) return emptyList()

    val cleanedHtml =
      stripNonContentHtml(trimmed)
        .replace("&nbsp;", " ", ignoreCase = true)
        .replace("&amp;", "&", ignoreCase = true)
        .replace("&#39;", "'")
        .replace("&quot;", "\"")

    val tagRegex = Regex("<[^>]+>")
    val results = LinkedHashMap<String, ParsedMarketRecord>(512)

    val anchorRegex =
      Regex(
        "<a[^>]*href=[\"'][^\"']*companydetails(?:/|\\?[^\"']*symbol=)([A-Za-z0-9.\\-_&]+)[^\"']*[\"'][^>]*>(.*?)</a>(?:\\s|<br\\s*/?>|</?span[^>]*>|</?small>|</?font[^>]*>)*(?:\\(([^)<]{2,120})\\))?",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
      )

    for (m in anchorRegex.findAll(cleanedHtml)) {
      val sym = normalizeRawSymbolCandidate(m.groupValues[1])
      if (!isValidSecuritySymbol(sym)) continue
      val inner = m.groupValues[2].replace(tagRegex, " ").replace(Regex("\\s+"), " ").trim()
      val paren = m.groupValues[3].replace(tagRegex, " ").replace(Regex("\\s+"), " ").trim()
      val innerParenName =
        Regex("^${Regex.escape(sym)}\\s*[-:(]\\s*(.+?)\\)?$", RegexOption.IGNORE_CASE)
          .find(inner)
          ?.groupValues
          ?.getOrNull(1)
          ?.trim()
      val fullName =
        sanitizeCompanyName(
          when {
            paren.length > 2 -> paren
            !innerParenName.isNullOrBlank() && innerParenName.length > 2 -> innerParenName
            inner.length > 2 && !inner.equals(sym, true) -> inner
            else -> null
          },
          sym,
        )
      val rec =
        ParsedMarketRecord(
          exchangeCode = exchangeCode,
          symbol = sym,
          companyName = fullName,
          securityType = SecurityType.classify(sym, fullName.orEmpty()),
          sourceEndpoint = sourceUrl,
          updatedAtMillis = now,
        )
      val existing = results[sym]
      results[sym] = if (existing == null) rec else mergeMarketRecords(existing, rec)
    }

    return results.values.toList()
  }

  internal fun extractCseAjaxEndpoints(html: String, baseUrl: String): List<String> {
    if (html.isBlank()) return emptyList()
    val schemeHost =
      Regex("^(https?://[^/]+)").find(baseUrl)?.groupValues?.getOrNull(1)
        ?: "https://www.cse.com.bd"
    val endpoints = LinkedHashSet<String>()
    val urlPattern =
      Regex(
        """(?:ajax|url|dataSrc)\s*[:=]\s*["']([^"']*(?:market|current_price|marketprice|company|stock|data|listed)[^"']*)["']""",
        RegexOption.IGNORE_CASE,
      )
    for (m in urlPattern.findAll(html)) {
      val raw = m.groupValues[1].trim()
      if (raw.isBlank() || raw.endsWith(".js", true) || raw.endsWith(".css", true) || raw.endsWith(".png", true)) {
        continue
      }
      val resolved =
        when {
          raw.startsWith("http://", true) || raw.startsWith("https://", true) -> raw
          raw.startsWith("/") -> "$schemeHost$raw"
          else -> "$schemeHost/${raw.trimStart('/')}"
        }
      if (!resolved.equals(baseUrl, ignoreCase = true)) {
        endpoints += resolved
      }
    }
    return endpoints.toList()
  }

  private suspend fun fetchCseSecurityDetailAndHistory(
    symbol: String,
    proxyBaseUrl: String,
    now: Long,
  ): OnDemandSecurityDetailResult {
    val encodedSym = URLEncoder.encode(symbol, "UTF-8")
    val detailCandidates =
      listOf(
        "https://www.cse.com.bd/company/companydetails/$encodedSym",
        "https://www.cse.com.bd/company/companydetails?symbol=$encodedSym",
      )
    var parsedDetail: ParsedMarketRecord? = null
    for (url in detailCandidates) {
      val html =
        runCatching { executeGetWithRetry(url, proxyBaseUrl, maxAttempts = 2, preferDesktopUa = true) }
          .onFailure { logDiag("CSE detail fetch failed ($url): ${it.message}") }
          .getOrNull()
          .orEmpty()
      if (html.isNotBlank()) {
        val candidate = parseCseCompanyDetailPage("CSE", symbol, html, url, now)
        if (candidate != null && (candidate.ltp != null || candidate.closePrice != null || candidate.companyName != null || candidate.ycp != null)) {
          parsedDetail = candidate
          break
        }
      }
    }

    val bars = mutableListOf<HistoricalPriceEntity>()
    var sawMarketWideOnlyHistory = false
    val histCandidates =
      listOf(
        "https://www.cse.com.bd/market/historicaldata?symbol=$encodedSym",
        "https://www.cse.com.bd/market/historicaldata",
      )
    for (histUrl in histCandidates) {
      val histHtml =
        runCatching { executeGetWithRetry(histUrl, proxyBaseUrl, maxAttempts = 2, preferDesktopUa = true) }
          .onFailure { logDiag("CSE historical fetch failed ($histUrl): ${it.message}") }
          .getOrNull()
          .orEmpty()
      if (histHtml.isNotBlank()) {
        val histParsed = parseCseHistoricalDataHtml("CSE", symbol, histHtml, now)
        histParsed.bars.forEach { bar ->
          if (bars.none { it.tradeDateIso == bar.tradeDateIso }) bars += bar
        }
        if (histParsed.sawMarketWideIndexTable) {
          sawMarketWideOnlyHistory = true
        }
        if (bars.isNotEmpty()) break
      }
    }

    val detail = parsedDetail
    val bundle = detail?.let { buildNormalizedBundle("CSE", listOf(it), now) }
    bundle?.historicalSnapshots?.forEach { snap ->
      if (bars.none { it.tradeDateIso == snap.tradeDateIso }) bars += snap
    }

    if (bundle == null && bars.isEmpty()) {
      throw IllegalStateException("Unable to fetch $symbol details from CSE right now.")
    }

    val note =
      buildString {
        if (detail == null) {
          append("CSE company detail endpoint unavailable. ")
        }
        if (bars.size <= 1 && sawMarketWideOnlyHistory) {
          append(
            "cse.com.bd/market/historicaldata publishes market-wide index & turnover summaries (CASPI/CSCX/CSE30) rather than per-stock OHLCV history; per-stock CSE bars accumulate via daily sync snapshots."
          )
        } else {
          append("Loaded ${bars.size} CSE historical bar(s) & latest company fundamentals.")
        }
      }

    return OnDemandSecurityDetailResult(
      exchangeCode = "CSE",
      symbol = symbol,
      company = bundle?.companies?.firstOrNull(),
      security = bundle?.securities?.firstOrNull(),
      latestQuote = bundle?.quotes?.firstOrNull(),
      historicalBars = bars.sortedByDescending { it.tradeDateIso },
      sourceNotes = note,
    )
  }

  internal data class CseHistoricalParseResult(
    val bars: List<HistoricalPriceEntity>,
    val sawMarketWideIndexTable: Boolean,
  )

  internal fun parseCseHistoricalDataHtml(
    exchangeCode: String,
    symbol: String,
    html: String,
    now: Long = System.currentTimeMillis(),
  ): CseHistoricalParseResult {
    if (html.isBlank()) return CseHistoricalParseResult(emptyList(), false)
    val securityId = "${exchangeCode}__$symbol"
    val bars = LinkedHashMap<String, HistoricalPriceEntity>()
    var sawMarketWide = false
    val cleaned = stripNonContentHtml(html)
    val tables = extractLeafHtmlTables(cleaned).ifEmpty { listOf(cleaned) }
    val rowRegex = Regex("<tr[^>]*>(.*?)</tr>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val cellRegex = Regex("<t[dh][^>]*>(.*?)</t[dh]>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val tagRegex = Regex("<[^>]+>")

    for (table in tables) {
      var dateIdx = -1
      var symIdx = -1
      var ltpIdx = -1
      var highIdx = -1
      var lowIdx = -1
      var openIdx = -1
      var closeIdx = -1
      var ycpIdx = -1
      var tradeIdx = -1
      var valueIdx = -1
      var volIdx = -1
      var detected = false
      var tableIsMarketWide = false

      for (rm in rowRegex.findAll(table)) {
        val cells =
          cellRegex
            .findAll(rm.groupValues[1])
            .map {
              it.groupValues[1]
                .replace(tagRegex, " ")
                .replace("&nbsp;", " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            }
            .toList()
        if (cells.size < 3) continue
        val upper = cells.map { it.uppercase(Locale.US) }
        if (upper.any { it == "DATE" || it.contains("TRADE DATE") || it.contains("TRADING DATE") }) {
          detected = true
          dateIdx = upper.indexOfFirst { it == "DATE" || it.contains("TRADE DATE") || it.contains("TRADING DATE") }
          symIdx =
            upper.indexOfFirst {
              it.contains("TRADING CODE") || it.contains("COMPANY CODE") || it.contains("STOCK CODE") || it == "SYMBOL" || it == "CODE"
            }
          tableIsMarketWide =
            symIdx < 0 &&
              upper.any { it.contains("CASPI") || it.contains("CSCX") || it.contains("CSE30") || it.contains("MARKET CAP") }
          if (tableIsMarketWide) {
            sawMarketWide = true
            break
          }
          ltpIdx = upper.indexOfFirst { it.contains("LTP") || it.contains("LAST TRADE") }
          highIdx = upper.indexOfFirst { it == "HIGH" || it.contains("HIGH PRICE") }
          lowIdx = upper.indexOfFirst { it == "LOW" || it.contains("LOW PRICE") }
          openIdx = upper.indexOfFirst { it == "OPEN" || it.contains("OPENP") || it.contains("OPEN PRICE") }
          closeIdx = upper.indexOfFirst { it.contains("CLOSEP") || it == "CLOSE" || it == "CLOSE PRICE" }
          ycpIdx = upper.indexOfFirst { it.contains("YCP") || it.contains("PREV") }
          tradeIdx = upper.indexOfFirst { it == "TRADE" || it.contains("TRADES") }
          valueIdx = upper.indexOfFirst { it.contains("VALUE") || it.contains("TURNOVER") }
          volIdx = upper.indexOfFirst { it.contains("VOLUME") }
          continue
        }
        if (!detected || tableIsMarketWide || dateIdx < 0) continue

        val rawDate = cells.getOrNull(dateIdx) ?: continue
        val isoDate = normalizeIsoDate(rawDate) ?: continue
        val rowSym = if (symIdx >= 0) normalizeRawSymbolCandidate(cells.getOrNull(symIdx).orEmpty()) else ""
        if (rowSym.isNotBlank() && !rowSym.equals(symbol, ignoreCase = true)) continue
        if (symIdx < 0 && closeIdx < 0 && ltpIdx < 0) continue

        bars[isoDate] =
          HistoricalPriceEntity(
            historyId = "${securityId}__$isoDate",
            securityId = securityId,
            exchangeCode = exchangeCode,
            symbol = symbol,
            tradeDateIso = isoDate,
            openPrice = if (openIdx >= 0) parseNullableDouble(cells.getOrNull(openIdx)) else null,
            highPrice = if (highIdx >= 0) parseNullableDouble(cells.getOrNull(highIdx)) else null,
            lowPrice = if (lowIdx >= 0) parseNullableDouble(cells.getOrNull(lowIdx)) else null,
            closePrice = if (closeIdx >= 0) parseNullableDouble(cells.getOrNull(closeIdx)) else null,
            ltp = if (ltpIdx >= 0) parseNullableDouble(cells.getOrNull(ltpIdx)) else null,
            ycp = if (ycpIdx >= 0) parseNullableDouble(cells.getOrNull(ycpIdx)) else null,
            volume = if (volIdx >= 0) parseNullableLong(cells.getOrNull(volIdx)) else null,
            turnover = if (valueIdx >= 0) parseNullableDouble(cells.getOrNull(valueIdx)) else null,
            tradeCount = if (tradeIdx >= 0) parseNullableInt(cells.getOrNull(tradeIdx)) else null,
            sourceType = "CSE_ARCHIVE",
            recordedAtMillis = now,
          )
      }
    }
    return CseHistoricalParseResult(
      bars = bars.values.sortedByDescending { it.tradeDateIso },
      sawMarketWideIndexTable = sawMarketWide,
    )
  }

  internal fun parseCseCompanyDetailPage(
    exchangeCode: String,
    symbol: String,
    html: String,
    sourceUrl: String = "https://www.cse.com.bd/company/companydetails",
    now: Long = System.currentTimeMillis(),
  ): ParsedMarketRecord? {
    if (html.isBlank()) return null
    val kv = extractKeyValueCellsFromHtml(html)
    val companyName =
      sanitizeCompanyName(
        firstKvValue(kv, "Company Name", "Name", "Full Name", "Company"),
        symbol,
      )
    val sector = sanitizeSectorOrBoard(firstKvValue(kv, "Sector", "Industry", "Sector Name"))
    val category =
      sanitizeMarketCategory(
        firstKvValue(kv, "Market Category", "Category", "Group", "Listing Category")
      )
    val board = sanitizeSectorOrBoard(firstKvValue(kv, "Board", "Market Board", "Listing Status"))
    val ltp = parseNullableDouble(firstKvValue(kv, "Last Trade Price", "LTP", "Last Traded Price"))
    val open = parseNullableDouble(firstKvValue(kv, "Open Price", "Open"))
    val close = parseNullableDouble(firstKvValue(kv, "Close Price", "Close", "Closing Price"))
    val ycp = parseNullableDouble(firstKvValue(kv, "Previous Close Price", "YCP", "Previous Close"))
    val high = parseNullableDouble(firstKvValue(kv, "Day's High", "High", "High Price"))
    val low = parseNullableDouble(firstKvValue(kv, "Day's Low", "Low", "Low Price"))
    val volume = parseNullableLong(firstKvValue(kv, "Total Volume", "Volume"))
    val turnover = parseNullableDouble(firstKvValue(kv, "Total Turnover", "Turnover", "Value (mn)"))
    val trades = parseNullableInt(firstKvValue(kv, "Total Trades", "Trades", "Trade"))
    val changePct =
      parseNullableSignedDouble(firstKvValue(kv, "Change (%)", "% Change"))
        ?: computeChangePctIfAvailable(ltp ?: close, ycp)

    return ParsedMarketRecord(
      exchangeCode = exchangeCode,
      symbol = symbol,
      companyName = companyName,
      sector = sector,
      marketCategory = category,
      board = board,
      securityType =
        SecurityType.classify(symbol, companyName.orEmpty(), category, sector.orEmpty(), board.orEmpty()),
      ltp = ltp,
      ycp = ycp,
      openPrice = open,
      highPrice = high,
      lowPrice = low,
      closePrice = close,
      volume = volume,
      turnover = turnover,
      tradeCount = trades,
      changePct = changePct,
      quoteTimestampMillis = now,
      sourceEndpoint = sourceUrl,
      updatedAtMillis = now,
    )
  }

  // ==================== GENERIC / US EXCHANGES ====================

  private suspend fun fetchCustomUrlRecords(
    exchangeCode: String,
    url: String,
    proxyBaseUrl: String,
    now: Long,
  ): List<ParsedMarketRecord> {
    val trimmedUrl = url.trim()
    var primaryError: Exception? = null
    var primaryList: List<ParsedMarketRecord> = emptyList()
    try {
      val body = executeGetWithRetry(trimmedUrl, proxyBaseUrl)
      primaryList = parseRawRecords(exchangeCode, body, trimmedUrl, now)
      if (primaryList.isNotEmpty() && primaryList.any { (it.effectiveDisplayPrice() ?: 0.0) > 0.0 }) {
        if ((trimmedUrl.contains("dse.com.bd", true) || trimmedUrl.contains("dsebd.org", true)) &&
            primaryList.count { !it.companyName.isNullOrBlank() && !it.companyName.equals(it.symbol, true) } <
              primaryList.size / 2
        ) {
          val dir = fetchDseCompanyDirectoryAndSectors(exchangeCode, proxyBaseUrl, now)
          if (dir.isNotEmpty()) return primaryList + dir
        }
        return primaryList
      }
    } catch (e: Exception) {
      primaryError = e
    }

    if (trimmedUrl.contains("dse.com.bd", ignoreCase = true) ||
        trimmedUrl.contains("dsebd.org", ignoreCase = true)
    ) {
      return fetchDseRecords(
        exchangeCode,
        "https://old.dsebd.org/latest_share_price_all.php",
        proxyBaseUrl,
        now,
      )
    } else if (trimmedUrl.contains("cse.com.bd", ignoreCase = true)) {
      return fetchCseRecords(
        exchangeCode,
        "https://www.cse.com.bd/market/current_price",
        proxyBaseUrl,
        now,
      )
    }

    if (primaryList.isNotEmpty()) return primaryList
    if (primaryError != null) throw primaryError
    return emptyList()
  }

  private suspend fun fetchNasdaqPipeRecords(
    exchangeCode: String,
    url: String,
    isOther: Boolean,
    proxyBaseUrl: String,
    now: Long,
  ): List<ParsedMarketRecord> {
    val results = LinkedHashMap<String, ParsedMarketRecord>(4096)

    runCatching {
      val target = buildTargetUrl(url, proxyBaseUrl)
      val req = Request.Builder().url(target).header("User-Agent", USER_AGENT).build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) {
          throw IllegalStateException("HTTP ${resp.code} from exchange directory")
        }
        val stream = resp.body?.byteStream() ?: return@use
        BufferedReader(InputStreamReader(stream)).use { reader ->
          reader.readLine()
          while (true) {
            val line = reader.readLine() ?: break
            if (line.startsWith("File Creation Time", ignoreCase = true)) break
            val parts = line.split("|")
            if (parts.size < 4) continue
            val sym = parts[0].trim().uppercase(Locale.US)
            val name = parts[1].trim()
            val catOrEx = parts[2].trim()
            val testIssue = if (!isOther) parts[3].trim() else parts.getOrNull(6)?.trim().orEmpty()
            if (sym.isBlank() || testIssue.equals("Y", true) || sym.length > 16) continue
            val displayEx =
              if (!isOther) catOrEx.take(10)
              else when (catOrEx) {
                "N" -> "NYSE"
                "A" -> "AMEX"
                "P" -> "ARCA"
                "Z" -> "BATS"
                else -> catOrEx
              }.take(10)
            results[sym] =
              ParsedMarketRecord(
                exchangeCode = exchangeCode,
                symbol = sym,
                companyName = (if (!isOther) name else "$name ($displayEx)").take(120),
                marketCategory = displayEx,
                securityType = SecurityType.classify(sym, name, displayEx),
                sourceEndpoint = url,
                updatedAtMillis = now,
              )
          }
        }
      }
    }

    val screenerUrl =
      "https://api.nasdaq.com/api/screener/stocks?tableonly=true&limit=10000&offset=0&download=true"
    val screenerRows =
      runCatching {
          val req =
            Request.Builder()
              .url(buildTargetUrl(screenerUrl, proxyBaseUrl))
              .header("User-Agent", USER_AGENT)
              .header("Accept", "application/json, text/plain, */*")
              .header("Origin", "https://www.nasdaq.com")
              .header("Referer", "https://www.nasdaq.com/")
              .build()
          client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) emptyList()
            else parseJsonRecords(exchangeCode, resp.body?.string().orEmpty(), screenerUrl, now)
          }
        }
        .getOrDefault(emptyList())

    screenerRows.forEach { priced ->
      val existing = results[priced.symbol]
      results[priced.symbol] =
        if (existing == null) priced else mergeMarketRecords(existing, priced)
    }

    if (results.isEmpty()) {
      throw IllegalStateException("Unable to pull $exchangeCode stock directory")
    }
    return results.values.toList()
  }

  // ==================== UNIVERSAL PAYLOAD PARSERS ====================

  internal fun parseRawRecords(
    exchangeCode: String,
    rawPayload: String,
    hint: String = "",
    now: Long = System.currentTimeMillis(),
  ): List<ParsedMarketRecord> {
    val trimmed = rawPayload.trim()
    if (trimmed.isEmpty()) return emptyList()

    if (trimmed.startsWith("[") || trimmed.startsWith("{") || hint.endsWith(".json", true)) {
      val jsonParsed = parseJsonRecords(exchangeCode, trimmed, hint, now)
      if (jsonParsed.isNotEmpty()) return jsonParsed
    }

    val looksHtml =
      trimmed.startsWith("<") ||
        trimmed.contains("<!doctype", ignoreCase = true) ||
        trimmed.contains("<html", ignoreCase = true) ||
        trimmed.contains("<tr", ignoreCase = true) ||
        trimmed.contains("<table", ignoreCase = true) ||
        trimmed.contains("<div", ignoreCase = true)

    if (looksHtml) {
      val embedded = extractRecordsFromEmbeddedScripts(exchangeCode, trimmed, hint, now)
      if (embedded.isNotEmpty()) return embedded

      return parseHtmlPriceTables(exchangeCode, trimmed, hint, now)
    }

    return parseCsvRecords(exchangeCode, trimmed, hint, now)
  }

  private fun extractRecordsFromEmbeddedScripts(
    exchangeCode: String,
    html: String,
    sourceUrl: String,
    now: Long,
  ): List<ParsedMarketRecord> {
    var bestList: List<ParsedMarketRecord> = emptyList()
    for (candidate in extractEmbeddedScriptJsonCandidates(html)) {
      val parsed = runCatching { parseJsonRecords(exchangeCode, candidate, sourceUrl, now) }.getOrNull()
      if (!parsed.isNullOrEmpty() && parsed.size > bestList.size) {
        bestList = parsed
      }
    }
    return bestList
  }

  internal fun extractEmbeddedScriptJsonCandidates(html: String): List<String> {
    val out = ArrayList<String>()
    val nextDataRegex =
      Regex(
        "<script[^>]*id=[\"']__NEXT_DATA__[\"'][^>]*>(.*?)</script>",
        setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
      )
    nextDataRegex.find(html)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }?.let {
      out += it
    }

    val scriptRegex =
      Regex("<script[^>]*>(.*?)</script>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    for (match in scriptRegex.findAll(html)) {
      val rawBody = match.groupValues[1]
      val scriptBody =
        if (rawBody.contains("\\\"") && !rawBody.contains("[{\"")) {
          rawBody.replace("\\\"", "\"")
        } else {
          rawBody
        }
      if (!scriptBody.contains("trading", ignoreCase = true) &&
          !scriptBody.contains("symbol", ignoreCase = true) &&
          !scriptBody.contains("ticker", ignoreCase = true) &&
          !scriptBody.contains("ltp", ignoreCase = true)
      ) {
        continue
      }
      var searchIdx = 0
      while (searchIdx < scriptBody.length) {
        val arrStart = scriptBody.indexOf("[{", startIndex = searchIdx)
        if (arrStart < 0) break
        val arrEnd = findMatchingJsonBracketEnd(scriptBody, arrStart)
        if (arrEnd > arrStart) {
          out += scriptBody.substring(arrStart, arrEnd + 1)
          searchIdx = arrEnd + 1
        } else {
          searchIdx = arrStart + 2
        }
      }
    }
    return out
  }

  private fun findMatchingJsonBracketEnd(text: String, openBracketIdx: Int): Int {
    var depth = 0
    var inString = false
    var escaped = false
    for (i in openBracketIdx until text.length) {
      val ch = text[i]
      if (escaped) {
        escaped = false
        continue
      }
      if (ch == '\\') {
        if (inString) escaped = true
        continue
      }
      if (ch == '"') {
        inString = !inString
        continue
      }
      if (!inString) {
        if (ch == '[') {
          depth++
        } else if (ch == ']') {
          depth--
          if (depth == 0) return i
        }
      }
    }
    return -1
  }

  private fun stripNonContentHtml(html: String): String =
    html
      .replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), " ")
      .replace(
        Regex("<script[^>]*>.*?</script>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)),
        " ",
      )
      .replace(
        Regex("<style[^>]*>.*?</style>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)),
        " ",
      )

  internal fun extractLeafHtmlTables(html: String): List<String> {
    val tokenRegex = Regex("<table\\b[^>]*>|</table>", RegexOption.IGNORE_CASE)
    val stack = ArrayList<Pair<Int, Boolean>>() // contentStartIdx to hasChildTable
    val leafTables = ArrayList<String>()
    for (match in tokenRegex.findAll(html)) {
      val token = match.value.lowercase(Locale.US)
      if (token.startsWith("<table")) {
        if (stack.isNotEmpty()) {
          val lastIdx = stack.lastIndex
          stack[lastIdx] = stack[lastIdx].first to true
        }
        stack += (match.range.last + 1) to false
      } else {
        if (stack.isNotEmpty()) {
          val (contentStart, hasChild) = stack.removeAt(stack.lastIndex)
          if (!hasChild && match.range.first >= contentStart) {
            leafTables += html.substring(contentStart, match.range.first)
          }
        }
      }
    }
    return leafTables
  }

  private fun parseHtmlPriceTables(
    exchangeCode: String,
    html: String,
    sourceUrl: String,
    now: Long,
  ): List<ParsedMarketRecord> {
    val quoteTs = extractPageTimestampMillis(html) ?: now
    val cleanedHtml = stripNonContentHtml(html)
    val extractedLeaves = extractLeafHtmlTables(cleanedHtml)
    val tableBlocks =
      if (extractedLeaves.isNotEmpty()) extractedLeaves
      else if (cleanedHtml.contains("<tr", ignoreCase = true)) listOf(cleanedHtml)
      else emptyList()

    val isDirectoryPage =
      sourceUrl.contains("company_listing", ignoreCase = true) ||
        sourceUrl.endsWith("/companies", ignoreCase = true)

    val merged = LinkedHashMap<String, ParsedMarketRecord>(512)
    for (tableHtml in tableBlocks) {
      val tableItems =
        parseSingleHtmlTable(
          exchangeCode = exchangeCode,
          tableHtml = tableHtml,
          sourceUrl = sourceUrl,
          quoteTs = quoteTs,
          now = now,
          allowHeaderlessFallback = !isDirectoryPage,
        )
      for (item in tableItems) {
        val existing = merged[item.symbol]
        merged[item.symbol] = if (existing == null) item else mergeMarketRecords(existing, item)
      }
    }
    return merged.values.toList()
  }

  private fun parseSingleHtmlTable(
    exchangeCode: String,
    tableHtml: String,
    sourceUrl: String,
    quoteTs: Long,
    now: Long,
    allowHeaderlessFallback: Boolean = true,
  ): List<ParsedMarketRecord> {
    val rowRegex =
      Regex("<tr[^>]*>(.*?)</tr>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val cellRegex =
      Regex("<t[dh][^>]*>(.*?)</t[dh]>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val tagStripRegex = Regex("<[^>]+>")
    val titleAttrRegex = Regex("title=[\"']([^\"']{2,110})[\"']", RegexOption.IGNORE_CASE)

    var symbolIdx = 1
    var ltpIdx = 2
    var openIdx = -1
    var highIdx = -1
    var lowIdx = -1
    var closeIdx = -1
    var ycpIdx = -1
    var changeIdx = -1
    var isChangePercentColumn = false
    var tradeIdx = -1
    var turnoverIdx = -1
    var volumeIdx = -1
    var categoryIdx = -1
    var sectorIdx = -1
    var boardIdx = -1
    var typeIdx = -1
    var nameIdx = -1
    var headerDetected = false

    val results = LinkedHashMap<String, ParsedMarketRecord>(256)

    for (rowMatch in rowRegex.findAll(tableHtml)) {
      val rowContent = rowMatch.groupValues[1]
      val rawCellHtmlList = cellRegex.findAll(rowContent).map { it.groupValues[1] }.toList()
      if (rawCellHtmlList.size < 2) continue

      val cells =
        rawCellHtmlList.map { cellHtml ->
          cellHtml
            .replace(tagStripRegex, " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&#39;", "'")
            .replace("&quot;", "\"")
            .replace(Regex("\\s+"), " ")
            .trim()
        }

      val upperCells = cells.map { it.uppercase(Locale.US) }
      val hasPriceOrMarketCols =
        upperCells.any {
          it.contains("LTP") ||
            it.contains("LAST TRADE") ||
            it == "HIGH" ||
            it == "LOW" ||
            it.contains("YCP") ||
            it.contains("PREV") ||
            it == "OPEN" ||
            it.contains("CLOSE") ||
            it.contains("VOLUME")
        }
      val looksLikeHeader =
        upperCells.all { it.length <= 42 } &&
          upperCells.any {
            it.contains("TRADING CODE") ||
              it.contains("TRADING_CODE") ||
              it.contains("COMPANY CODE") ||
              it.contains("SECURITY CODE") ||
              it.contains("STOCK CODE") ||
              it.contains("SCRIP") ||
              it.contains("INSTRUMENT") ||
              it == "CODE" ||
              it == "SYMBOL" ||
              it == "TICKER" ||
              (hasPriceOrMarketCols && (it == "COMPANY" || it == "COMPANY NAME" || it == "NAME"))
          }

      if (looksLikeHeader) {
        headerDetected = true
        symbolIdx =
          upperCells
            .indexOfFirst {
              it.contains("TRADING CODE") ||
                it.contains("TRADING_CODE") ||
                it.contains("COMPANY CODE") ||
                it.contains("SECURITY CODE") ||
                it.contains("STOCK CODE") ||
                it.contains("SCRIP") ||
                it.contains("INSTRUMENT") ||
                it == "CODE" ||
                it == "SYMBOL" ||
                it == "TICKER"
            }
            .takeIf { it >= 0 }
            ?: upperCells
              .indexOfFirst { it == "COMPANY" || it == "COMPANY NAME" || it == "NAME" }
              .takeIf { it >= 0 }
            ?: 1
        ltpIdx =
          upperCells
            .indexOfFirst {
              it == "LTP*" ||
                it == "LTP" ||
                it.contains("LAST TRADED") ||
                it.contains("LAST TRADE") ||
                it == "LAST" ||
                it == "PRICE" ||
                it.contains("LAST PRICE") ||
                it.contains("CURRENT PRICE")
            }
            .takeIf { it >= 0 }
            ?: upperCells.indexOfFirst { it.contains("LTP") }.takeIf { it >= 0 }
            ?: -1
        openIdx =
          upperCells
            .indexOfFirst { it == "OPEN" || it == "OPENP" || it == "OPENP*" || it.contains("OPEN PRICE") }
            .takeIf { it >= 0 } ?: -1
        highIdx =
          upperCells
            .indexOfFirst { it == "HIGH" || it.contains("HIGH PRICE") || it.contains("DAY'S HIGH") }
            .takeIf { it >= 0 } ?: -1
        lowIdx =
          upperCells
            .indexOfFirst { it == "LOW" || it.contains("LOW PRICE") || it.contains("DAY'S LOW") }
            .takeIf { it >= 0 } ?: -1
        closeIdx =
          upperCells
            .indexOfFirst {
              it.contains("CLOSEP") || it == "CLOSE" || it == "CP" || it == "CLOSE PRICE"
            }
            .takeIf { it >= 0 } ?: -1
        ycpIdx =
          upperCells
            .indexOfFirst {
              it == "YCP*" || it == "YCP" || it.contains("PREV") || it.contains("YESTERDAY")
            }
            .takeIf { it >= 0 } ?: -1
        changeIdx =
          upperCells
            .indexOfFirst { it.contains("%") || it.contains("PCT") }
            .takeIf { it >= 0 }
            ?: upperCells.indexOfFirst { it.contains("CHANGE") }.takeIf { it >= 0 } ?: -1
        isChangePercentColumn =
          changeIdx >= 0 && (upperCells[changeIdx].contains("%") || upperCells[changeIdx].contains("PCT"))
        tradeIdx =
          upperCells
            .indexOfFirst { it == "TRADE" || it == "TRADES" || it.contains("NO. OF TRADE") || it.contains("TRADE NO") || it.contains("TOTAL TRADE") }
            .takeIf { it >= 0 } ?: -1
        turnoverIdx =
          upperCells
            .indexOfFirst { it.contains("VALUE") || it.contains("TURNOVER") }
            .takeIf { it >= 0 } ?: -1
        volumeIdx =
          upperCells
            .indexOfFirst { it == "VOLUME" || it.contains("TOTAL VOLUME") }
            .takeIf { it >= 0 } ?: -1
        sectorIdx =
          upperCells
            .indexOfFirst { it == "SECTOR" || it.contains("INDUSTRY") }
            .takeIf { it >= 0 && it != symbolIdx } ?: -1
        boardIdx =
          upperCells
            .indexOfFirst { it == "BOARD" || it.contains("MARKET BOARD") }
            .takeIf { it >= 0 && it != symbolIdx } ?: -1
        typeIdx =
          upperCells
            .indexOfFirst { it.contains("SECURITY TYPE") || it == "TYPE" || it == "INSTRUMENT TYPE" }
            .takeIf { it >= 0 && it != symbolIdx } ?: -1
        categoryIdx =
          upperCells
            .indexOfFirst {
              it == "CAT" ||
                it == "CAT." ||
                it == "CATEGORY" ||
                it == "GROUP" ||
                it == "MKT CAT" ||
                it == "MKT. CAT" ||
                it.contains("CATEGORY")
            }
            .takeIf { it >= 0 && it != symbolIdx && it != sectorIdx } ?: -1
        nameIdx =
          upperCells
            .indexOfFirst {
              (it.contains("COMPANY") || it.contains("SECURITY NAME") || it == "NAME" || it.contains("FULL NAME")) &&
                it != upperCells[symbolIdx]
            }
            .takeIf { it >= 0 } ?: -1
        continue
      }

      if (!headerDetected) {
        if (!allowHeaderlessFallback || cells.size < 4) continue
        val firstLooksNumeric = cells[0].toIntOrNull()?.let { it in 1..9999 } == true
        symbolIdx = if (firstLooksNumeric) 1 else 0
        if (symbolIdx + 2 > cells.lastIndex) continue
        ltpIdx = symbolIdx + 1
        highIdx = if (ltpIdx + 1 <= cells.lastIndex) ltpIdx + 1 else -1
        lowIdx = if (ltpIdx + 2 <= cells.lastIndex) ltpIdx + 2 else -1
        closeIdx = if (ltpIdx + 3 <= cells.lastIndex) ltpIdx + 3 else -1
        openIdx = -1
        ycpIdx = -1
        changeIdx = -1
        tradeIdx = -1
        turnoverIdx = -1
        volumeIdx = -1
        categoryIdx = -1
        sectorIdx = -1
        boardIdx = -1
        typeIdx = -1
        nameIdx = -1
      }

      val rawCellHtml = rawCellHtmlList.getOrNull(symbolIdx).orEmpty()
      val rawSymCell = cells.getOrNull(symbolIdx) ?: continue
      val hrefSymbol = extractSymbolFromHrefHtml(rawCellHtml)
      val cellSymCandidate = normalizeRawSymbolCandidate(rawSymCell.substringBefore(" "))
      val rawSym =
        when {
          !hrefSymbol.isNullOrBlank() && isValidSecuritySymbol(hrefSymbol) -> hrefSymbol
          isValidSecuritySymbol(cellSymCandidate) -> cellSymCandidate
          else -> normalizeRawSymbolCandidate(rawSymCell)
        }
      if (!isValidSecuritySymbol(rawSym)) continue

      val ltp = if (ltpIdx >= 0) parseNullableDouble(cells.getOrNull(ltpIdx)) else null
      val open = if (openIdx >= 0) parseNullableDouble(cells.getOrNull(openIdx)) else null
      val high = if (highIdx >= 0) parseNullableDouble(cells.getOrNull(highIdx)) else null
      val low = if (lowIdx >= 0) parseNullableDouble(cells.getOrNull(lowIdx)) else null
      val close = if (closeIdx >= 0) parseNullableDouble(cells.getOrNull(closeIdx)) else null
      val ycp = if (ycpIdx >= 0) parseNullableDouble(cells.getOrNull(ycpIdx)) else null
      val volume = if (volumeIdx >= 0) parseNullableLong(cells.getOrNull(volumeIdx)) else null
      val turnover = if (turnoverIdx >= 0) parseNullableDouble(cells.getOrNull(turnoverIdx)) else null
      val tradeCount = if (tradeIdx >= 0) parseNullableInt(cells.getOrNull(tradeIdx)) else null

      // When no table header was found, only accept rows with at least two valid non-negative price numbers
      if (!headerDetected) {
        val priceCount = listOfNotNull(ltp, high, low, close).count { it > 0.0 }
        if (priceCount < 2) continue
      }

      val rawChange = if (changeIdx >= 0) parseNullableSignedDouble(cells.getOrNull(changeIdx)) else null
      val effective = ltp?.takeIf { it > 0.0 } ?: close?.takeIf { it > 0.0 } ?: ycp?.takeIf { it > 0.0 }
      val changePct =
        when {
          isChangePercentColumn && rawChange != null -> rawChange
          ycp != null && ycp > 0.0 && effective != null -> ((effective - ycp) / ycp) * 100.0
          else -> null
        }

      val cat =
        if (categoryIdx >= 0) sanitizeMarketCategory(cells.getOrNull(categoryIdx)) else ""
      val sector =
        if (sectorIdx >= 0) sanitizeSectorOrBoard(cells.getOrNull(sectorIdx)) else null
      val board =
        if (boardIdx >= 0) sanitizeSectorOrBoard(cells.getOrNull(boardIdx)) else null
      val explicitTypeStr =
        if (typeIdx >= 0) cells.getOrNull(typeIdx)?.trim().orEmpty() else ""

      val titleAttrName =
        titleAttrRegex
          .find(rawCellHtmlList.getOrNull(symbolIdx).orEmpty())
          ?.groupValues
          ?.getOrNull(1)
          ?.trim()
          .orEmpty()
      val companyName =
        when {
          nameIdx >= 0 -> sanitizeCompanyName(cells.getOrNull(nameIdx), rawSym)
          !hrefSymbol.isNullOrBlank() && !rawSymCell.equals(rawSym, ignoreCase = true) ->
            sanitizeCompanyName(rawSymCell, rawSym)
          titleAttrName.isNotBlank() -> sanitizeCompanyName(titleAttrName, rawSym)
          else -> null
        }

      val secType =
        SecurityType.classify(
          symbol = rawSym,
          companyName = companyName.orEmpty(),
          category = cat,
          sector = "${sector.orEmpty()} $explicitTypeStr",
          board = board.orEmpty(),
        )

      results[rawSym] =
        ParsedMarketRecord(
          exchangeCode = exchangeCode,
          symbol = rawSym,
          companyName = companyName,
          sector = sector,
          marketCategory = cat,
          board = board,
          securityType = secType,
          ltp = ltp,
          ycp = ycp,
          openPrice = open,
          highPrice = high,
          lowPrice = low,
          closePrice = close,
          volume = volume,
          turnover = turnover,
          tradeCount = tradeCount,
          changePct = changePct,
          quoteTimestampMillis = quoteTs,
          sourceEndpoint = sourceUrl,
          updatedAtMillis = now,
        )
    }

    return results.values.toList()
  }

  private fun parseJsonRecords(
    exchangeCode: String,
    jsonText: String,
    sourceUrl: String,
    now: Long,
  ): List<ParsedMarketRecord> {
    val trimmed = jsonText.trim()
    val parsed = parseJsonSafely(trimmed) ?: return emptyList()
    val array: JsonNode.Arr =
      when (parsed) {
        is JsonNode.Arr -> parsed
        is JsonNode.Obj -> {
          val dtArray = parsed.arr("data")
          if (dtArray != null && dtArray.items.firstOrNull() is JsonNode.Arr) {
            return parseDataTablesMatrixJson(exchangeCode, dtArray, sourceUrl, now)
          }
          findBestStockJsonArray(parsed) ?: JsonNode.Arr(emptyList())
        }
        else -> return emptyList()
      }

    if (array.items.firstOrNull() is JsonNode.Arr) {
      return parseDataTablesMatrixJson(exchangeCode, array, sourceUrl, now)
    }

    val results = ArrayList<ParsedMarketRecord>(array.items.size)
    for (itemNode in array.items) {
      val item = itemNode as? JsonNode.Obj ?: continue
      val sym =
        firstNonBlankString(
            item,
            "symbol",
            "ticker",
            "tradingCode",
            "trading_code",
            "stockCode",
            "scrip",
            "instrCode",
            "code",
          )
          .uppercase(Locale.US)
          .take(20)
      if (!isValidSecuritySymbol(sym)) continue
      val name =
        sanitizeCompanyName(
          firstNonBlankString(
            item,
            "companyName",
            "company_name",
            "securityName",
            "name",
            "company",
            "fullName",
          ),
          sym,
        )
      val ltp =
        firstNullableDouble(
          item,
          "ltp",
          "lastTradedPrice",
          "last_traded_price",
          "lastsale",
          "lastSale",
          "currentPrice",
          "price",
          "lastPrice",
        )
      val close = firstNullableDouble(item, "close", "closep", "closePrice", "close_price")
      val ycp = firstNullableDouble(item, "ycp", "prevClose", "previousClose", "previous_close")
      val open = firstNullableDouble(item, "open", "openPrice", "open_price", "openp")
      val high = firstNullableDouble(item, "high", "highPrice", "high_price")
      val low = firstNullableDouble(item, "low", "lowPrice", "low_price")
      val volume = firstNullableLong(item, "volume", "totalVolume", "total_volume")
      val turnover = firstNullableDouble(item, "turnover", "value", "totalValue", "valueMn")
      val tradeCount = firstNullableInt(item, "trades", "trade", "tradeCount", "noOfTrades")
      val cat =
        sanitizeMarketCategory(
          firstNonBlankString(item, "shareCategory", "category", "cat", "marketCategory", "group")
        )
      val sector =
        sanitizeSectorOrBoard(firstNonBlankString(item, "sector", "industry", "industryName"))
      val board =
        sanitizeSectorOrBoard(firstNonBlankString(item, "board", "marketBoard"))
      val explicitType =
        firstNonBlankString(item, "securityType", "security_type", "instrumentType")
      val change =
        firstNullableDouble(
          item,
          "changePct",
          "change_pct",
          "pctchange",
          "changePercent",
          "pctChange",
          "netchange",
          "change",
        ) ?: computeChangePctIfAvailable(ltp ?: close, ycp)

      val secType =
        if (explicitType.isNotBlank()) SecurityType.fromRaw(explicitType)
        else SecurityType.classify(sym, name.orEmpty(), cat, sector.orEmpty(), board.orEmpty())

      results +=
        ParsedMarketRecord(
          exchangeCode = exchangeCode,
          symbol = sym,
          companyName = name,
          sector = sector,
          marketCategory = cat,
          board = board,
          securityType = secType,
          ltp = ltp,
          ycp = ycp,
          openPrice = open,
          highPrice = high,
          lowPrice = low,
          closePrice = close,
          volume = volume,
          turnover = turnover,
          tradeCount = tradeCount,
          changePct = change,
          quoteTimestampMillis = now,
          sourceEndpoint = sourceUrl,
          updatedAtMillis = now,
        )
    }
    return results
  }

  private fun parseCsvRecords(
    exchangeCode: String,
    csvText: String,
    sourceUrl: String,
    now: Long,
  ): List<ParsedMarketRecord> {
    val lines = csvText.lines().filter { it.isNotBlank() }
    if (lines.isEmpty()) return emptyList()

    val firstLine = lines.first()
    val delimiter =
      when {
        firstLine.contains("|") -> '|'
        firstLine.contains("\t") -> '\t'
        firstLine.contains(";") -> ';'
        else -> ','
      }

    val firstParts = splitCsvRow(firstLine, delimiter).map { it.trim().lowercase(Locale.US) }
    val hasHeader =
      firstParts.any {
        it == "symbol" ||
          it == "ticker" ||
          it == "code" ||
          it == "scrip" ||
          it == "ltp" ||
          it.contains("trading code") ||
          it.contains("trading_code") ||
          it.contains("stock code")
      }

    var symIdx = 0
    var nameIdx = 1
    var ltpIdx = 2
    var catIdx = 3
    var sectorIdx = -1
    var openIdx = -1
    var highIdx = -1
    var lowIdx = -1
    var closeIdx = -1
    var ycpIdx = -1
    var volIdx = -1
    var turnoverIdx = -1
    var tradeIdx = -1
    var changeIdx = -1

    val startLine =
      if (hasHeader) {
        symIdx =
          firstParts
            .indexOfFirst {
              it == "symbol" ||
                it == "ticker" ||
                it == "code" ||
                it == "scrip" ||
                it.contains("trading code") ||
                it.contains("trading_code") ||
                it.contains("stock code")
            }
            .coerceAtLeast(0)
        nameIdx =
          firstParts.indexOfFirst {
            it.contains("name") || it.contains("company") || it.contains("security")
          }
        ltpIdx =
          firstParts.indexOfFirst {
            it.contains("price") ||
              it.contains("ltp") ||
              it.contains("lastsale") ||
              it.contains("last sale")
          }
        openIdx = firstParts.indexOfFirst { it == "open" || it.contains("open price") }
        highIdx = firstParts.indexOfFirst { it == "high" || it.contains("high price") }
        lowIdx = firstParts.indexOfFirst { it == "low" || it.contains("low price") }
        closeIdx = firstParts.indexOfFirst { it == "close" || it.contains("closep") }
        ycpIdx = firstParts.indexOfFirst { it == "ycp" || it.contains("prev") }
        volIdx = firstParts.indexOfFirst { it.contains("volume") }
        turnoverIdx = firstParts.indexOfFirst { it.contains("turnover") || it.contains("value") }
        tradeIdx = firstParts.indexOfFirst { it == "trade" || it.contains("trades") }
        sectorIdx = firstParts.indexOfFirst { it.contains("sector") || it.contains("industry") }
        catIdx =
          firstParts.indexOfFirst {
            it == "cat" || it == "group" || it.contains("category")
          }
        changeIdx = firstParts.indexOfFirst { it.contains("%") || it.contains("change") }
        1
      } else {
        0
      }

    val results = ArrayList<ParsedMarketRecord>(lines.size)
    for (i in startLine until lines.size) {
      val line = lines[i]
      if (line.contains('<') && line.contains('>')) continue
      val cols = splitCsvRow(line, delimiter).map { it.trim().trim('"') }
      val sym = cols.getOrNull(symIdx)?.uppercase(Locale.US)?.take(20) ?: continue
      if (!isValidSecuritySymbol(sym)) continue
      val name =
        if (nameIdx >= 0) sanitizeCompanyName(cols.getOrNull(nameIdx), sym) else null
      val ltp = if (ltpIdx >= 0) parseNullableDouble(cols.getOrNull(ltpIdx)) else null
      val open = if (openIdx >= 0) parseNullableDouble(cols.getOrNull(openIdx)) else null
      val high = if (highIdx >= 0) parseNullableDouble(cols.getOrNull(highIdx)) else null
      val low = if (lowIdx >= 0) parseNullableDouble(cols.getOrNull(lowIdx)) else null
      val close = if (closeIdx >= 0) parseNullableDouble(cols.getOrNull(closeIdx)) else null
      val ycp = if (ycpIdx >= 0) parseNullableDouble(cols.getOrNull(ycpIdx)) else null
      val volume = if (volIdx >= 0) parseNullableLong(cols.getOrNull(volIdx)) else null
      val turnover = if (turnoverIdx >= 0) parseNullableDouble(cols.getOrNull(turnoverIdx)) else null
      val trades = if (tradeIdx >= 0) parseNullableInt(cols.getOrNull(tradeIdx)) else null
      if (!hasHeader && ltp == null && close == null && ycp == null) continue
      val cat = if (catIdx >= 0) sanitizeMarketCategory(cols.getOrNull(catIdx)) else ""
      val sector = if (sectorIdx >= 0) sanitizeSectorOrBoard(cols.getOrNull(sectorIdx)) else null
      val change =
        if (changeIdx >= 0) parseNullableSignedDouble(cols.getOrNull(changeIdx))
        else computeChangePctIfAvailable(ltp ?: close, ycp)
      results +=
        ParsedMarketRecord(
          exchangeCode = exchangeCode,
          symbol = sym,
          companyName = name,
          sector = sector,
          marketCategory = cat,
          securityType = SecurityType.classify(sym, name.orEmpty(), cat, sector.orEmpty()),
          ltp = ltp,
          ycp = ycp,
          openPrice = open,
          highPrice = high,
          lowPrice = low,
          closePrice = close,
          volume = volume,
          turnover = turnover,
          tradeCount = trades,
          changePct = change,
          quoteTimestampMillis = now,
          sourceEndpoint = sourceUrl,
          updatedAtMillis = now,
        )
    }
    return results
  }

  private fun findBestStockJsonArray(obj: JsonNode.Obj, depth: Int = 0): JsonNode.Arr? {
    if (depth > 5) return null
    val directKeys = listOf("stocks", "data", "items", "rows", "results", "latestSharePrice", "list")
    for (key in directKeys) {
      val candidate = obj.arr(key)
      if (candidate != null && candidate.items.isNotEmpty() && looksLikeStockArray(candidate)) {
        return candidate
      }
    }
    var best: JsonNode.Arr? = null
    for ((_, child) in obj.entries) {
      when (child) {
        is JsonNode.Arr -> {
          if (child.items.isNotEmpty() && looksLikeStockArray(child)) {
            if (best == null || child.items.size > best.items.size) {
              best = child
            }
          }
        }
        is JsonNode.Obj -> {
          val nested = findBestStockJsonArray(child, depth + 1)
          if (nested != null && (best == null || nested.items.size > best.items.size)) {
            best = nested
          }
        }
        else -> Unit
      }
    }
    return best
  }

  private fun looksLikeStockArray(arr: JsonNode.Arr): Boolean {
    val first = arr.items.firstOrNull() as? JsonNode.Obj ?: return false
    return firstNonBlankString(
        first,
        "symbol",
        "ticker",
        "tradingCode",
        "trading_code",
        "stockCode",
        "scrip",
        "instrCode",
        "code",
      )
      .isNotBlank()
  }

  private fun firstNonBlankString(obj: JsonNode.Obj, vararg keys: String): String {
    for (k in keys) {
      val v =
        when (val node = obj.entries[k]) {
          is JsonNode.Str -> node.value.trim()
          is JsonNode.Num -> node.asPlainString()
          is JsonNode.Bool -> node.value.toString()
          else -> ""
        }
      if (v.isNotEmpty() && !v.equals("null", ignoreCase = true) && v != "--") return v
    }
    return ""
  }

  private fun firstNullableDouble(obj: JsonNode.Obj, vararg keys: String): Double? {
    for (k in keys) {
      val parsed =
        when (val raw = obj.entries[k]) {
          is JsonNode.Num -> raw.value.takeIf { !it.isNaN() }
          is JsonNode.Str -> parseNullableSignedDouble(raw.value)
          else -> null
        }
      if (parsed != null) return parsed
    }
    return null
  }

  private fun firstNullableLong(obj: JsonNode.Obj, vararg keys: String): Long? {
    for (k in keys) {
      val parsed =
        when (val raw = obj.entries[k]) {
          is JsonNode.Num -> raw.value.toLong()
          is JsonNode.Str -> parseNullableLong(raw.value)
          else -> null
        }
      if (parsed != null) return parsed
    }
    return null
  }

  private fun firstNullableInt(obj: JsonNode.Obj, vararg keys: String): Int? {
    for (k in keys) {
      val parsed =
        when (val raw = obj.entries[k]) {
          is JsonNode.Num -> raw.value.toInt()
          is JsonNode.Str -> parseNullableInt(raw.value)
          else -> null
        }
      if (parsed != null) return parsed
    }
    return null
  }

  private fun splitCsvRow(line: String, delimiter: Char): List<String> {
    if (delimiter != ',' || !line.contains('"')) return line.split(delimiter)
    val result = ArrayList<String>()
    val current = StringBuilder()
    var inQuotes = false
    for (ch in line) {
      when {
        ch == '"' -> inQuotes = !inQuotes
        ch == delimiter && !inQuotes -> {
          result += current.toString()
          current.clear()
        }
        else -> current.append(ch)
      }
    }
    result += current.toString()
    return result
  }

  internal fun buildTargetUrl(targetUrl: String, proxyBaseUrl: String): String {
    val cleanProxy = proxyBaseUrl.trim()
    if (cleanProxy.isBlank()) return targetUrl
    val encoded = URLEncoder.encode(targetUrl, "UTF-8")
    return when {
      cleanProxy.contains("{url}") -> cleanProxy.replace("{url}", encoded)
      cleanProxy.endsWith("=") -> "$cleanProxy$encoded"
      cleanProxy.contains("?") -> "$cleanProxy&url=$encoded"
      else -> "${cleanProxy.trimEnd('/')}/?url=$encoded"
    }
  }

  private suspend fun executeGetWithRetry(
    targetUrl: String,
    proxyBaseUrl: String = "",
    maxAttempts: Int = 3,
    preferDesktopUa: Boolean = false,
    refererUrl: String? = null,
    acceptHeader: String = "text/html,application/xhtml+xml,application/json,text/plain,*/*",
  ): String {
    val finalUrl = buildTargetUrl(targetUrl, proxyBaseUrl)
    var lastError: Exception? = null
    for (attempt in 1..maxAttempts) {
      try {
        val ua =
          if (preferDesktopUa || attempt > 1) DESKTOP_USER_AGENT
          else USER_AGENT
        val reqBuilder =
          Request.Builder()
            .url(finalUrl)
            .header("User-Agent", ua)
            .header("Accept", acceptHeader)
            .header("Accept-Language", "en-US,en;q=0.9")
        if (!refererUrl.isNullOrBlank()) {
          reqBuilder.header("Referer", refererUrl)
        }
        client.newCall(reqBuilder.build()).execute().use { resp ->
          if (resp.isSuccessful) {
            return resp.body?.string() ?: ""
          }
          val code = resp.code
          val err = IllegalStateException("Server returned HTTP $code from $targetUrl")
          if (code in setOf(403, 406, 429, 500, 502, 503, 504) && attempt < maxAttempts) {
            lastError = err
          } else {
            throw err
          }
        }
      } catch (e: IOException) {
        lastError = e
        if (attempt >= maxAttempts) throw e
      }
      delay(400L * attempt)
    }
    throw lastError ?: IllegalStateException("Unable to fetch $targetUrl")
  }

  private fun parseDataTablesMatrixJson(
    exchangeCode: String,
    matrix: JsonNode.Arr,
    sourceUrl: String,
    now: Long,
  ): List<ParsedMarketRecord> {
    val htmlRows = StringBuilder("<table>")
    for (rowNode in matrix.items) {
      val row = rowNode as? JsonNode.Arr ?: continue
      htmlRows.append("<tr>")
      for (cellNode in row.items) {
        val cell =
          when (cellNode) {
            is JsonNode.Str -> cellNode.value.trim()
            is JsonNode.Num -> cellNode.asPlainString()
            is JsonNode.Bool -> cellNode.value.toString()
            else -> ""
          }
        htmlRows.append("<td>").append(cell).append("</td>")
      }
      htmlRows.append("</tr>")
    }
    htmlRows.append("</table>")
    val tableRecords =
      parseSingleHtmlTable(
        exchangeCode = exchangeCode,
        tableHtml = htmlRows.toString(),
        sourceUrl = sourceUrl,
        quoteTs = now,
        now = now,
        allowHeaderlessFallback = true,
      )
    if (tableRecords.isNotEmpty()) return tableRecords
    // Fallback check: extract anchor symbols if table cells had irregular columns
    return parseCseDirectoryAndAnchors(exchangeCode, htmlRows.toString(), sourceUrl, now)
  }

  private fun buildHttpClientWithAiaSupport(aiaFetchClient: OkHttpClient): OkHttpClient {
    val baseBuilder =
      OkHttpClient.Builder()
        .connectTimeout(18, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
    val tmf =
      runCatching {
        TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply {
          init(null as KeyStore?)
        }
      }.getOrNull()
    val systemTrustManager =
      tmf?.trustManagers?.filterIsInstance<X509TrustManager>()?.firstOrNull()
        ?: return baseBuilder.build()

    val aiaTrustManager = AiaResolvingTrustManager(systemTrustManager, aiaFetchClient)
    val sslContext =
      runCatching {
        SSLContext.getInstance("TLS").apply {
          init(null, arrayOf(aiaTrustManager), SecureRandom())
        }
      }.getOrNull() ?: return baseBuilder.build()

    return baseBuilder.sslSocketFactory(sslContext.socketFactory, aiaTrustManager).build()
  }

  private class AiaResolvingTrustManager(
    private val delegate: X509TrustManager,
    private val aiaFetchClient: OkHttpClient,
  ) : X509ExtendedTrustManager() {
    private val extendedDelegate: X509ExtendedTrustManager? = delegate as? X509ExtendedTrustManager
    private val intermediateCache = ConcurrentHashMap<String, List<X509Certificate>>()

    override fun getAcceptedIssuers(): Array<X509Certificate> = delegate.acceptedIssuers

    override fun checkClientTrusted(chain: Array<out X509Certificate>, authType: String) {
      delegate.checkClientTrusted(chain, authType)
    }

    override fun checkClientTrusted(
      chain: Array<out X509Certificate>,
      authType: String,
      socket: Socket,
    ) {
      extendedDelegate?.checkClientTrusted(chain, authType, socket)
        ?: delegate.checkClientTrusted(chain, authType)
    }

    override fun checkClientTrusted(
      chain: Array<out X509Certificate>,
      authType: String,
      engine: SSLEngine,
    ) {
      extendedDelegate?.checkClientTrusted(chain, authType, engine)
        ?: delegate.checkClientTrusted(chain, authType)
    }

    override fun checkServerTrusted(chain: Array<out X509Certificate>, authType: String) {
      verifyWithAiaFallback(chain) { candidate ->
        delegate.checkServerTrusted(candidate, authType)
      }
    }

    override fun checkServerTrusted(
      chain: Array<out X509Certificate>,
      authType: String,
      socket: Socket,
    ) {
      verifyWithAiaFallback(chain) { candidate ->
        extendedDelegate?.checkServerTrusted(candidate, authType, socket)
          ?: delegate.checkServerTrusted(candidate, authType)
      }
    }

    override fun checkServerTrusted(
      chain: Array<out X509Certificate>,
      authType: String,
      engine: SSLEngine,
    ) {
      verifyWithAiaFallback(chain) { candidate ->
        extendedDelegate?.checkServerTrusted(candidate, authType, engine)
          ?: delegate.checkServerTrusted(candidate, authType)
      }
    }

    private inline fun verifyWithAiaFallback(
      chain: Array<out X509Certificate>,
      validator: (Array<X509Certificate>) -> Unit,
    ) {
      val initialChain = chain.toList().toTypedArray()
      try {
        validator(initialChain)
        return
      } catch (initialError: CertificateException) {
        if (!isMissingTrustAnchorOrPathError(initialError) || initialChain.isEmpty()) {
          throw initialError
        }
        val augmented = initialChain.toMutableList()
        val visitedUrls = HashSet<String>()
        for (hop in 0 until 4) {
          val tail = augmented.lastOrNull() ?: break
          val extBytes = tail.getExtensionValue(OID_AUTHORITY_INFO_ACCESS) ?: break
          val caUrls = extractAiaCaIssuerUrlsFromExtension(extBytes).filter { visitedUrls.add(it) }
          if (caUrls.isEmpty()) break

          var addedCert = false
          for (aiaUrl in caUrls) {
            val fetched = fetchIntermediateCertificates(aiaUrl)
            for (issuerCert in fetched) {
              val alreadyPresent = augmented.any { existing ->
                existing.subjectX500Principal == issuerCert.subjectX500Principal &&
                  existing.serialNumber == issuerCert.serialNumber
              }
              if (!alreadyPresent && tail.issuerX500Principal == issuerCert.subjectX500Principal) {
                augmented += issuerCert
                addedCert = true
              }
            }
          }
          if (!addedCert) break
          try {
            validator(augmented.toTypedArray())
            return
          } catch (nextError: CertificateException) {
            if (!isMissingTrustAnchorOrPathError(nextError)) throw nextError
          }
        }
        throw initialError
      }
    }

    private fun isMissingTrustAnchorOrPathError(err: Throwable): Boolean {
      var cur: Throwable? = err
      var depth = 0
      while (cur != null && depth < 8) {
        if (cur is CertPathValidatorException) return true
        val msg = cur.message?.lowercase(Locale.US).orEmpty()
        if (msg.contains("trust anchor") ||
            msg.contains("certification path") ||
            msg.contains("certpath")
        ) {
          return true
        }
        cur = cur.cause
        depth++
      }
      return false
    }

    private fun fetchIntermediateCertificates(rawUrl: String): List<X509Certificate> {
      intermediateCache[rawUrl]?.let { return it }
      val candidateUrls =
        if (rawUrl.startsWith("http://", ignoreCase = true)) {
          listOf("https://" + rawUrl.substring(7), rawUrl)
        } else {
          listOf(rawUrl)
        }
      for (url in candidateUrls) {
        val certs =
          runCatching {
            val req = Request.Builder().url(url).header("User-Agent", DESKTOP_USER_AGENT).build()
            aiaFetchClient.newCall(req).execute().use { resp ->
              if (!resp.isSuccessful) return@use emptyList()
              val bytes = resp.body?.bytes() ?: return@use emptyList()
              if (bytes.isEmpty() || bytes.size > 128 * 1024) return@use emptyList()
              val factory = CertificateFactory.getInstance("X.509")
              factory.generateCertificates(ByteArrayInputStream(bytes))
                .filterIsInstance<X509Certificate>()
            }
          }.getOrDefault(emptyList())
        if (certs.isNotEmpty()) {
          intermediateCache[rawUrl] = certs
          return certs
        }
      }
      return emptyList()
    }
  }

  private sealed interface JsonNode {
    data class Obj(val entries: Map<String, JsonNode>) : JsonNode {
      fun obj(key: String): Obj? = entries[key] as? Obj
      fun arr(key: String): Arr? = entries[key] as? Arr
    }
    data class Arr(val items: List<JsonNode>) : JsonNode
    data class Str(val value: String) : JsonNode
    data class Num(val value: Double) : JsonNode {
      fun asPlainString(): String =
        if (value % 1.0 == 0.0 && value >= Long.MIN_VALUE.toDouble() && value <= Long.MAX_VALUE.toDouble()) {
          value.toLong().toString()
        } else {
          value.toString()
        }
    }
    data class Bool(val value: Boolean) : JsonNode
    data object Null : JsonNode
  }

  private fun parseJsonSafely(text: String): JsonNode? =
    runCatching { PureJsonParser(text).parseRoot() }.getOrNull()

  private class PureJsonParser(private val s: String) {
    private var idx = 0

    fun parseRoot(): JsonNode {
      skipWs()
      val value = parseValue()
      skipWs()
      return value
    }

    private fun parseValue(): JsonNode {
      skipWs()
      if (idx >= s.length) throw IllegalArgumentException("Unexpected EOF")
      return when (val c = s[idx]) {
        '{' -> parseObject()
        '[' -> parseArray()
        '"' -> JsonNode.Str(parseString())
        't', 'f' -> parseBoolean()
        'n' -> parseNull()
        '-', in '0'..'9' -> parseNumber()
        else -> throw IllegalArgumentException("Unexpected char '$c' at $idx")
      }
    }

    private fun parseObject(): JsonNode.Obj {
      idx++ // '{'
      val map = LinkedHashMap<String, JsonNode>()
      skipWs()
      if (idx < s.length && s[idx] == '}') {
        idx++
        return JsonNode.Obj(map)
      }
      while (idx < s.length) {
        skipWs()
        if (idx >= s.length || s[idx] != '"') throw IllegalArgumentException("Expected key at $idx")
        val key = parseString()
        skipWs()
        if (idx >= s.length || s[idx] != ':') throw IllegalArgumentException("Expected ':' at $idx")
        idx++
        val value = parseValue()
        map[key] = value
        skipWs()
        if (idx < s.length && s[idx] == ',') {
          idx++
        } else if (idx < s.length && s[idx] == '}') {
          idx++
          return JsonNode.Obj(map)
        } else {
          throw IllegalArgumentException("Expected ',' or '}' at $idx")
        }
      }
      throw IllegalArgumentException("Unterminated object")
    }

    private fun parseArray(): JsonNode.Arr {
      idx++ // '['
      val list = ArrayList<JsonNode>()
      skipWs()
      if (idx < s.length && s[idx] == ']') {
        idx++
        return JsonNode.Arr(list)
      }
      while (idx < s.length) {
        list += parseValue()
        skipWs()
        if (idx < s.length && s[idx] == ',') {
          idx++
        } else if (idx < s.length && s[idx] == ']') {
          idx++
          return JsonNode.Arr(list)
        } else {
          throw IllegalArgumentException("Expected ',' or ']' at $idx")
        }
      }
      throw IllegalArgumentException("Unterminated array")
    }

    private fun parseString(): String {
      idx++ // '"'
      val sb = StringBuilder()
      while (idx < s.length) {
        val ch = s[idx++]
        when (ch) {
          '"' -> return sb.toString()
          '\\' -> {
            if (idx >= s.length) throw IllegalArgumentException("Unterminated escape")
            when (val esc = s[idx++]) {
              '"' -> sb.append('"')
              '\\' -> sb.append('\\')
              '/' -> sb.append('/')
              'b' -> sb.append('\b')
              'f' -> sb.append('\u000C')
              'n' -> sb.append('\n')
              'r' -> sb.append('\r')
              't' -> sb.append('\t')
              'u' -> {
                if (idx + 4 > s.length) throw IllegalArgumentException("Bad unicode escape")
                val code = s.substring(idx, idx + 4).toInt(16)
                idx += 4
                sb.append(code.toChar())
              }
              else -> sb.append(esc)
            }
          }
          else -> sb.append(ch)
        }
      }
      throw IllegalArgumentException("Unterminated string")
    }

    private fun parseBoolean(): JsonNode.Bool {
      return if (s.startsWith("true", idx)) {
        idx += 4
        JsonNode.Bool(true)
      } else if (s.startsWith("false", idx)) {
        idx += 5
        JsonNode.Bool(false)
      } else {
        throw IllegalArgumentException("Invalid boolean at $idx")
      }
    }

    private fun parseNull(): JsonNode.Null {
      if (s.startsWith("null", idx)) {
        idx += 4
        return JsonNode.Null
      }
      throw IllegalArgumentException("Invalid null at $idx")
    }

    private fun parseNumber(): JsonNode.Num {
      val start = idx
      if (s[idx] == '-') idx++
      while (idx < s.length && s[idx] in '0'..'9') idx++
      if (idx < s.length && s[idx] == '.') {
        idx++
        while (idx < s.length && s[idx] in '0'..'9') idx++
      }
      if (idx < s.length && (s[idx] == 'e' || s[idx] == 'E')) {
        idx++
        if (idx < s.length && (s[idx] == '+' || s[idx] == '-')) idx++
        while (idx < s.length && s[idx] in '0'..'9') idx++
      }
      val num = s.substring(start, idx).toDouble()
      return JsonNode.Num(num)
    }

    private fun skipWs() {
      while (idx < s.length && s[idx].isWhitespace()) idx++
    }
  }

  private fun extractSymbolFromHrefHtml(cellHtml: String): String? {
    if (cellHtml.isBlank()) return null
    val patterns =
      listOf(
        Regex("""companydetails(?:/|\?[^"']*symbol=)([A-Za-z0-9.\-_&*]+)""", RegexOption.IGNORE_CASE),
        Regex("""displayCompany\.php\?name=([A-Za-z0-9.\-_&*]+)""", RegexOption.IGNORE_CASE),
      )
    for (p in patterns) {
      val raw = p.find(cellHtml)?.groupValues?.getOrNull(1) ?: continue
      val cleaned = normalizeRawSymbolCandidate(raw)
      if (isValidSecuritySymbol(cleaned)) return cleaned
    }
    return null
  }

  private fun normalizeRawSymbolCandidate(raw: String): String =
    raw.trim().trimEnd('*', '+', ',').uppercase(Locale.US).take(20)

  private fun extractKeyValueCellsFromHtml(html: String): Map<String, String> {
    val map = LinkedHashMap<String, String>()
    val rowRegex = Regex("<tr[^>]*>(.*?)</tr>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val cellRegex = Regex("<t[dh][^>]*>(.*?)</t[dh]>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val tagRegex = Regex("<[^>]+>")
    for (rowMatch in rowRegex.findAll(html)) {
      val cells =
        cellRegex.findAll(rowMatch.groupValues[1]).map {
          it.groupValues[1]
            .replace(tagRegex, " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace(Regex("\\s+"), " ")
            .trim()
        }.toList()
      var i = 0
      while (i + 1 < cells.size) {
        val k = cells[i].trimEnd(':').lowercase(Locale.US)
        val v = cells[i + 1]
        if (k.isNotBlank() && v.isNotBlank() && k.length <= 50) {
          map[k] = v
        }
        i += 2
      }
    }
    return map
  }

  private fun firstKvValue(map: Map<String, String>, vararg keys: String): String? {
    for (k in keys) {
      val match =
        map.entries.firstOrNull { (mk, _) ->
          mk == k.lowercase(Locale.US) || mk.contains(k.lowercase(Locale.US))
        }
      val v = match?.value?.trim()
      if (!v.isNullOrBlank() && v != "--" && !v.equals("N/A", true) && v != "-") {
        return v
      }
    }
    return null
  }

  private fun computeChangePctIfAvailable(current: Double?, ycp: Double?): Double? {
    if (current == null || ycp == null || ycp <= 0.0 || current <= 0.0) return null
    return ((current - ycp) / ycp) * 100.0
  }

  internal fun parseNullableDouble(raw: String?): Double? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
    if (trimmed in UNAVAILABLE_TOKENS || trimmed.equals("N/A", true) || trimmed.equals("NA", true)) {
      return null
    }
    val cleaned =
      trimmed
        .replace(",", "")
        .replace("%", "")
        .replace("*", "")
        .replace("৳", "")
        .replace("$", "")
        .replace("BDT", "", ignoreCase = true)
        .trim()
    if (cleaned.isBlank() || cleaned in UNAVAILABLE_TOKENS) return null
    return cleaned.toDoubleOrNull()?.takeIf { !it.isNaN() && it >= 0.0 }
  }

  internal fun parseNullableSignedDouble(raw: String?): Double? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
    if (trimmed in UNAVAILABLE_TOKENS || trimmed.equals("N/A", true) || trimmed.equals("NA", true)) {
      return null
    }
    var cleaned =
      trimmed
        .replace(",", "")
        .replace("%", "")
        .replace("*", "")
        .replace("৳", "")
        .replace("$", "")
        .replace("+", "")
        .replace("BDT", "", ignoreCase = true)
        .trim()
    if (cleaned.startsWith("(") && cleaned.endsWith(")")) {
      cleaned = "-" + cleaned.removeSurrounding("(", ")")
    }
    if (cleaned.isBlank() || cleaned in UNAVAILABLE_TOKENS) return null
    return cleaned.toDoubleOrNull()?.takeIf { !it.isNaN() }
  }

  internal fun parseNullableLong(raw: String?): Long? {
    val d = parseNullableDouble(raw) ?: return null
    return d.toLong().takeIf { it >= 0L }
  }

  internal fun parseNullableInt(raw: String?): Int? {
    val d = parseNullableDouble(raw) ?: return null
    return d.toInt().takeIf { it >= 0 }
  }

  private fun normalizeCompanyKey(name: String): String {
    val cleaned =
      name.uppercase(Locale.US)
        .replace(Regex("[^A-Z0-9]+"), "_")
        .trim('_')
        .take(40)
    return cleaned.ifBlank { "UNKNOWN" }
  }

  private fun normalizeIsoDate(raw: String): String? {
    val t = raw.trim()
    if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(t)) return t
    val formats = listOf("dd-MM-yyyy", "dd/MM/yyyy", "MM/dd/yyyy", "dd MMM yyyy", "MMM dd, yyyy")
    for (pattern in formats) {
      val parsed =
        runCatching {
          SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(t)
        }.getOrNull()
      if (parsed != null) return formatDhakaIsoDate(parsed.time)
    }
    return null
  }

  private fun extractPageTimestampMillis(html: String): Long? {
    val match =
      Regex("(Last update on|Updated on)\\s+([A-Za-z]+\\s+\\d{1,2},\\s+\\d{4}(?:\\s+at\\s+\\d{1,2}:\\d{2}\\s*[AP]M)?)", RegexOption.IGNORE_CASE)
        .find(html)?.groupValues?.getOrNull(2)?.trim()
        ?: return null
    val patterns = listOf("MMM d, yyyy 'at' h:mm a", "MMMM d, yyyy 'at' h:mm a", "MMM d, yyyy")
    for (p in patterns) {
      val parsed =
        runCatching {
          SimpleDateFormat(p, Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Dhaka")
          }.parse(match)
        }.getOrNull()
      if (parsed != null) return parsed.time
    }
    return null
  }

  internal fun isValidSecuritySymbol(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return false
    val sym = raw.trim().uppercase(Locale.US)
    if (sym.length !in 1..20) return false
    if (!sym.matches(Regex("^[A-Z0-9][A-Z0-9.\\-_&]{0,19}$"))) return false
    if (!sym.any { it in 'A'..'Z' }) return false
    if (sym in NON_STOCK_KEYWORDS) return false
    if (sym.endsWith(".CSS") || sym.endsWith(".JS") || sym.endsWith(".PNG") || sym.endsWith(".JPG")) {
      return false
    }
    return true
  }

  internal fun sanitizeMarketCategory(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    var cleaned =
      raw
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ", ignoreCase = true)
        .replace(Regex("\\s+"), " ")
        .trim()
        .uppercase(Locale.US)
    if (cleaned.isBlank() || cleaned in UNAVAILABLE_TOKENS || cleaned in NON_STOCK_KEYWORDS) {
      return ""
    }
    val catPrefixMatch =
      Regex("^(?:CAT(?:EGORY)?|GROUP|MKT\\.?\\s*CAT(?:EGORY)?)\\s*[-:]?\\s*([A-Z0-9+\\-]{1,6})$")
        .find(cleaned)
    if (catPrefixMatch != null) {
      cleaned = catPrefixMatch.groupValues[1]
    }
    if (cleaned.length > 6) return ""
    if (!cleaned.matches(Regex("^[A-Z0-9+\\-]{1,6}$"))) return ""
    if (!cleaned.any { it in 'A'..'Z' }) return ""
    if (cleaned.toDoubleOrNull() != null || cleaned in NON_STOCK_KEYWORDS) return ""
    return cleaned
  }

  internal fun sanitizeCompanyName(raw: String?, symbol: String): String? {
    if (raw.isNullOrBlank()) return null
    val cleaned =
      raw
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ", ignoreCase = true)
        .replace("&amp;", "&", ignoreCase = true)
        .replace("&#39;", "'")
        .replace("&quot;", "\"")
        .replace(Regex("\\s+"), " ")
        .trim()
    if (cleaned.length < 2) return null
    if (cleaned.equals(symbol, ignoreCase = true)) return null
    if (cleaned in UNAVAILABLE_TOKENS || cleaned.toDoubleOrNull() != null) return null
    val lower = cleaned.lowercase(Locale.US)
    if (cleaned.any { it in charArrayOf('<', '>', '{', '}', ';') } ||
        lower.contains("http://") ||
        lower.contains("https://") ||
        lower.contains("function(") ||
        lower.contains("margin:") ||
        lower.contains("padding:")
    ) {
      return null
    }
    return cleaned.take(120)
  }

  internal fun sanitizeSectorOrBoard(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val cleaned =
      raw
        .replace(Regex("<[^>]+>"), " ")
        .replace("&nbsp;", " ", ignoreCase = true)
        .replace("&amp;", "&", ignoreCase = true)
        .replace(Regex("\\s+"), " ")
        .trim()
    if (cleaned.length < 2 || cleaned.length > 60) return null
    if (cleaned in UNAVAILABLE_TOKENS || cleaned.toDoubleOrNull() != null) return null
    if (cleaned.any { it in charArrayOf('<', '>', '{', '}', ';', '=') }) return null
    return cleaned
  }

  private fun formatDhakaIsoDate(millis: Long): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone("Asia/Dhaka")
    return fmt.format(Date(millis))
  }

  companion object {
    val UNAVAILABLE_TOKENS = setOf("-", "--", "---", "n/a", "na", "null", "none", "nil")
    val NON_STOCK_KEYWORDS =
      setOf(
        "SYMBOL",
        "TRADING",
        "CODE",
        "SCRIP",
        "INSTRUMENT",
        "TOTAL",
        "INDEX",
        "DSEX",
        "DSES",
        "DS30",
        "CASPI",
        "CSCX",
        "CSE30",
        "CSE50",
        "ALL",
        "DATE",
        "TIME",
        "NULL",
        "NONE",
        "NA",
        "N/A",
        "UNDEFINED",
        "TRUE",
        "FALSE",
        "FUNCTION",
        "WINDOW",
        "DOCUMENT",
        "SCRIPT",
        "STYLE",
        "CLASS",
        "HREF",
        "SRC",
        "HTTP",
        "HTTPS",
        "WIDTH",
        "HEIGHT",
        "COLOR",
        "MARGIN",
        "PADDING",
        "BORDER",
        "FONT",
        "DIV",
        "SPAN",
        "HTML",
        "BODY",
        "HEAD",
        "META",
        "LINK",
        "TABLE",
        "THEAD",
        "TBODY",
        "VAR",
        "CONST",
        "LET",
        "RETURN",
        "SELECT",
        "OPTION",
        "INPUT",
        "BUTTON",
        "HOME",
        "ABOUT",
        "LOGIN",
        "LOGOUT",
        "MENU",
        "SEARCH",
        "NEWS",
        "MORE",
        "NEXT",
        "PREV",
        "CLOSE",
        "OPEN",
        "HIGH",
        "LOW",
        "LTP",
        "YCP",
        "VOLUME",
        "TRADE",
        "TRADES",
        "VALUE",
        "SECTOR",
        "CATEGORY",
        "BOARD",
        "GROUP",
        "SL",
        "NO",
      )
    private const val OID_AUTHORITY_INFO_ACCESS = "1.3.6.1.5.5.7.1.1"
    private val ID_AD_CA_ISSUERS_DER_OID =
      byteArrayOf(0x06, 0x08, 0x2B, 0x06, 0x01, 0x05, 0x05, 0x07, 0x30, 0x02)

    internal fun extractAiaCaIssuerUrlsFromExtension(extValue: ByteArray): List<String> {
      if (extValue.size <= ID_AD_CA_ISSUERS_DER_OID.size + 2) return emptyList()
      val urls = LinkedHashSet<String>()
      var i = 0
      while (i <= extValue.size - ID_AD_CA_ISSUERS_DER_OID.size - 2) {
        var matched = true
        for (j in ID_AD_CA_ISSUERS_DER_OID.indices) {
          if (extValue[i + j] != ID_AD_CA_ISSUERS_DER_OID[j]) {
            matched = false
            break
          }
        }
        if (matched) {
          var cursor = i + ID_AD_CA_ISSUERS_DER_OID.size
          if (cursor < extValue.size && extValue[cursor] == 0x86.toByte()) {
            cursor++
            if (cursor < extValue.size) {
              val firstLen = extValue[cursor++].toInt() and 0xFF
              val urlLen =
                if ((firstLen and 0x80) == 0) {
                  firstLen
                } else {
                  val numBytes = firstLen and 0x7F
                  if (numBytes in 1..2 && cursor + numBytes <= extValue.size) {
                    var acc = 0
                    repeat(numBytes) { acc = (acc shl 8) or (extValue[cursor++].toInt() and 0xFF) }
                    acc
                  } else {
                    -1
                  }
                }
              if (urlLen in 8..1024 && cursor + urlLen <= extValue.size) {
                val candidate =
                  String(extValue, cursor, urlLen, Charsets.US_ASCII).trim()
                if (candidate.startsWith("http://", ignoreCase = true) ||
                    candidate.startsWith("https://", ignoreCase = true)
                ) {
                  urls += candidate
                }
                i = cursor + urlLen
                continue
              }
            }
          }
        }
        i++
      }
      return urls.toList()
    }

    private const val USER_AGENT =
      "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"
    private const val DESKTOP_USER_AGENT =
      "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
  }
}
