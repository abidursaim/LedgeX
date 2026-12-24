package com.example.data.network

import android.content.Context
import com.example.ai.SimpleJson
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

enum class DseMarketSyncSource(val label: String) {
  DIRECT("Live (DSE)"),
  CUSTOM_PROXY("Live (Proxy)"),
  ALL_ORIGINS("Live (AllOrigins)"),
  CACHE("Cached / Offline"),
}

data class DseMarketQuote(
  val ticker: String,
  val ltp: Double,
  val changePct: Double,
  val tradeCount: Int,
  val volume: Long,
)

data class DseLiveMarketSnapshot(
  val quotes: List<DseMarketQuote>,
  val syncedAtMillis: Long,
  val source: DseMarketSyncSource,
  val isFromCache: Boolean,
  val errorNote: String = "",
)

data class DseMarketStatus(
  val isOpen: Boolean,
  val isClosingSession: Boolean,
  val statusLabel: String,
  val detail: String,
)

object DseLiveMarketDataService {

  const val DSE_LATEST_SHARE_PRICE_URL =
    "https://www.dse.com.bd/markets/latest-share-price?sort=ltp"
  const val ALL_ORIGINS_RAW_PREFIX = "https://api.allorigins.win/raw?url="

  private const val CACHE_PREFS_NAME = "ledgex_dse_live_cache"
  private const val KEY_QUOTES_JSON = "dse_quotes_json_v1"
  private const val KEY_SYNCED_AT_MILLIS = "dse_synced_at_millis_v1"

  private const val BROWSER_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

  private val DHAKA_TIME_ZONE: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(25, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  /**
   * Builds the CORS-safe AllOrigins raw URL for [targetUrl].
   */
  fun buildAllOriginsUrl(targetUrl: String = DSE_LATEST_SHARE_PRICE_URL): String {
    val encoded = URLEncoder.encode(targetUrl, "UTF-8")
    return "$ALL_ORIGINS_RAW_PREFIX$encoded"
  }

  /**
   * Checks whether the Dhaka Stock Exchange is currently open:
   * Sunday–Thursday, 10:00 AM – 2:30 PM BST (Asia/Dhaka, UTC+6).
   * Continuous trading: 10:00 AM – 2:20 PM; Closing session: 2:20 PM – 2:30 PM.
   */
  fun getDseMarketStatus(nowMillis: Long = System.currentTimeMillis()): DseMarketStatus {
    val cal = Calendar.getInstance(DHAKA_TIME_ZONE).apply { timeInMillis = nowMillis }
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val isTradingDay =
      dayOfWeek == Calendar.SUNDAY ||
        dayOfWeek == Calendar.MONDAY ||
        dayOfWeek == Calendar.TUESDAY ||
        dayOfWeek == Calendar.WEDNESDAY ||
        dayOfWeek == Calendar.THURSDAY

    val openMin = 10 * 60 // 10:00 AM
    val continuousEndMin = 14 * 60 + 20 // 2:20 PM
    val closeMin = 14 * 60 + 30 // 2:30 PM

    return when {
      isTradingDay && minuteOfDay in openMin until continuousEndMin ->
        DseMarketStatus(
          isOpen = true,
          isClosingSession = false,
          statusLabel = "DSE Open",
          detail = "Continuous session (10:00 AM – 2:20 PM BST)",
        )
      isTradingDay && minuteOfDay in continuousEndMin until closeMin ->
        DseMarketStatus(
          isOpen = true,
          isClosingSession = true,
          statusLabel = "Closing Session",
          detail = "2:20 PM – 2:30 PM BST • Settlement T+2 (T+3 for Z-cat)",
        )
      else ->
        DseMarketStatus(
          isOpen = false,
          isClosingSession = false,
          statusLabel = "DSE Market Closed",
          detail = "Trading hours: Sun–Thu, 10:00 AM – 2:30 PM BST",
        )
    }
  }

  fun formatSyncTimestamp(syncedAtMillis: Long): String {
    if (syncedAtMillis <= 0L) return "Not synced yet"
    val fmt = SimpleDateFormat("dd MMM, hh:mm a 'BST'", Locale.US).apply {
      timeZone = DHAKA_TIME_ZONE
    }
    return fmt.format(Date(syncedAtMillis))
  }

  /**
   * Fetches live DSE share prices via a resilient fallback chain:
   * 1. Direct HTTPS fetch (native Android, no CORS restrictions).
   * 2. User-configured proxy URL (if present).
   * 3. CORS-safe AllOrigins raw proxy (`https://api.allorigins.win/raw?url=...`).
   * 4. Locally cached DSE quotes stored with last-synced timestamp.
   */
  suspend fun fetchLiveDseQuotes(
    context: Context,
    customProxyUrl: String = "",
    nowMillis: Long = System.currentTimeMillis(),
  ): DseLiveMarketSnapshot =
    withContext(Dispatchers.IO) {
      val cached = loadCachedSnapshot(context)
      val snapshot =
        fetchWithFallbackChain(
          targetUrl = DSE_LATEST_SHARE_PRICE_URL,
          customProxyUrl = customProxyUrl,
          cachedFallback = cached,
          nowMillis = nowMillis,
          httpGet = { url -> executeHttpGet(url) },
        )
      if (!snapshot.isFromCache && snapshot.quotes.isNotEmpty()) {
        saveCachedSnapshot(context, snapshot.quotes, snapshot.syncedAtMillis)
      }
      snapshot
    }

  internal fun fetchWithFallbackChain(
    targetUrl: String = DSE_LATEST_SHARE_PRICE_URL,
    customProxyUrl: String = "",
    cachedFallback: DseLiveMarketSnapshot? = null,
    nowMillis: Long = System.currentTimeMillis(),
    httpGet: (String) -> Result<String>,
  ): DseLiveMarketSnapshot {
    val attempts = mutableListOf<Pair<DseMarketSyncSource, String>>()
    attempts.add(DseMarketSyncSource.DIRECT to targetUrl)
    val cleanProxy = customProxyUrl.trim()
    if (cleanProxy.isNotEmpty()) {
      val encoded = URLEncoder.encode(targetUrl, "UTF-8")
      val proxied =
        when {
          cleanProxy.contains("{url}") -> cleanProxy.replace("{url}", encoded)
          cleanProxy.endsWith("=") -> "$cleanProxy$encoded"
          cleanProxy.contains("?") -> "$cleanProxy&url=$encoded"
          else -> "${cleanProxy.trimEnd('/')}/?url=$encoded"
        }
      attempts.add(DseMarketSyncSource.CUSTOM_PROXY to proxied)
    }
    attempts.add(DseMarketSyncSource.ALL_ORIGINS to buildAllOriginsUrl(targetUrl))

    val errors = mutableListOf<String>()
    for ((source, url) in attempts) {
      val bodyResult = httpGet(url)
      val html = bodyResult.getOrElse { err ->
        errors.add("${source.label}: ${err.localizedMessage ?: "fetch failed"}")
        continue
      }
      val parsed = parseDseLatestSharePriceHtml(html)
      if (parsed.isNotEmpty()) {
        return DseLiveMarketSnapshot(
          quotes = parsed,
          syncedAtMillis = nowMillis,
          source = source,
          isFromCache = false,
          errorNote = "",
        )
      } else {
        errors.add("${source.label}: no stock rows parsed")
      }
    }

    val errorSummary = errors.joinToString(" | ").take(240)
    return if (cachedFallback != null && cachedFallback.quotes.isNotEmpty()) {
      cachedFallback.copy(
        source = DseMarketSyncSource.CACHE,
        isFromCache = true,
        errorNote = errorSummary,
      )
    } else {
      DseLiveMarketSnapshot(
        quotes = emptyList(),
        syncedAtMillis = 0L,
        source = DseMarketSyncSource.CACHE,
        isFromCache = true,
        errorNote = errorSummary.ifBlank { "Unable to fetch live DSE prices and no cached data exists." },
      )
    }
  }

  private fun executeHttpGet(url: String): Result<String> {
    return try {
      val req =
        Request.Builder()
          .url(url)
          .get()
          .header("User-Agent", BROWSER_USER_AGENT)
          .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
          .header("Accept-Language", "en-US,en;q=0.9")
          .build()
      httpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) {
          return Result.failure(IllegalStateException("HTTP ${resp.code}"))
        }
        val body = resp.body?.string().orEmpty()
        if (body.isBlank()) {
          Result.failure(IllegalStateException("Empty HTML body"))
        } else {
          Result.success(body)
        }
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  /**
   * Parses DSE latest-share-price HTML table rows (or embedded JSON payload if present)
   * to extract Ticker, LTP, % Change, Total Trade Count, and Total Volume.
   */
  fun parseDseLatestSharePriceHtml(html: String): List<DseMarketQuote> {
    if (html.isBlank()) return emptyList()

    val trimmed = html.trim()
    // Strip scripts/styles so regex scanning only inspects visible table markup safely
    val sanitized =
      trimmed
        .replace(Regex("<script[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("<style[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("<!--[\\s\\S]*?-->"), " ")

    val parsedFromTables = parseHtmlTables(sanitized)
    if (parsedFromTables.isNotEmpty()) return parsedFromTables

    // Fallback: handle JSON array/object if an endpoint or cached payload returns JSON
    if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
      return parseJsonQuotes(trimmed)
    }
    return emptyList()
  }

  private fun parseHtmlTables(html: String): List<DseMarketQuote> {
    val rowRegex =
      Regex("<tr[^>]*>(.*?)</tr>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val cellRegex =
      Regex("<t[dh][^>]*>(.*?)</t[dh]>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val tagRegex = Regex("<[^>]+>")

    val byTicker = LinkedHashMap<String, DseMarketQuote>(450)

    var tickerIdx = -1
    var ltpIdx = -1
    var ycpIdx = -1
    var changeIdx = -1
    var isChangePercent = false
    var tradeIdx = -1
    var volumeIdx = -1
    var headerFound = false

    val tableRegex =
      Regex("<table[^>]*>(.*?)</table>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    val blocks =
      tableRegex.findAll(html).map { it.groupValues[1] }.toList()
        .ifEmpty { if (html.contains("<tr", ignoreCase = true)) listOf(html) else emptyList() }

    for (block in blocks) {
      headerFound = false
      tickerIdx = -1
      ltpIdx = -1
      ycpIdx = -1
      changeIdx = -1
      isChangePercent = false
      tradeIdx = -1
      volumeIdx = -1

      for (rowMatch in rowRegex.findAll(block)) {
        val rawCells = cellRegex.findAll(rowMatch.groupValues[1]).map { it.groupValues[1] }.toList()
        if (rawCells.size < 4) continue

        val cells = rawCells.map { cleanHtmlText(it, tagRegex) }
        val upper = cells.map { it.uppercase(Locale.US) }

        val looksHeader =
          upper.all { it.length <= 45 } &&
            upper.any {
              it.contains("TRADING CODE") ||
                it.contains("TRADING_CODE") ||
                it == "TICKER" ||
                it == "SYMBOL" ||
                it == "CODE" ||
                it.contains("SECURITY CODE") ||
                it.contains("INSTRUMENT")
            } &&
            upper.any {
              it.contains("LTP") ||
                it.contains("LAST TRADED") ||
                it.contains("VOLUME") ||
                it.contains("TRADE")
            }

        if (looksHeader) {
          headerFound = true
          tickerIdx =
            upper.indexOfFirst {
              it.contains("TRADING CODE") ||
                it.contains("TRADING_CODE") ||
                it == "TICKER" ||
                it == "SYMBOL" ||
                it == "CODE" ||
                it.contains("SECURITY CODE") ||
                it.contains("INSTRUMENT")
            }
          ltpIdx =
            upper.indexOfFirst {
              it == "LTP*" || it == "LTP" || it.contains("LAST TRADED") || it.contains("LAST TRADE")
            }.takeIf { it >= 0 } ?: upper.indexOfFirst { it.contains("LTP") }
          ycpIdx =
            upper.indexOfFirst {
              it == "YCP*" || it == "YCP" || it.contains("YESTERDAY") || it.contains("PREV")
            }
          changeIdx =
            upper.indexOfFirst { it.contains("%") || it.contains("PCT") }
              .takeIf { it >= 0 }
              ?: upper.indexOfFirst { it.contains("CHANGE") || it.contains("CHG") }
          isChangePercent =
            changeIdx >= 0 && (upper[changeIdx].contains("%") || upper[changeIdx].contains("PCT"))
          tradeIdx =
            upper.indexOfFirst {
              it == "TRADE" || it == "TRADES" || it.contains("TOTAL TRADE") || it.contains("NO. OF TRADE")
            }
          volumeIdx =
            upper.indexOfFirst { it == "VOLUME" || it.contains("TOTAL VOLUME") }
          continue
        }

        if (!headerFound) {
          // Standard DSE table layout fallback:
          // [0=#, 1=Trading Code, 2=LTP, 3=High, 4=Low, 5=CloseP, 6=YCP, 7=Trade, 8=Value, 9=Volume]
          val startsWithSerial = cells[0].toIntOrNull()?.let { it in 1..2000 } == true
          if (startsWithSerial && cells.size >= 10) {
            tickerIdx = 1
            ltpIdx = 2
            ycpIdx = 6
            changeIdx = -1
            isChangePercent = false
            tradeIdx = 7
            volumeIdx = 9
          } else if (startsWithSerial && cells.size >= 6) {
            tickerIdx = 1
            ltpIdx = 2
            changeIdx = 3
            isChangePercent = cells[3].contains("%")
            tradeIdx = 4
            volumeIdx = 5
          } else {
            continue
          }
        }

        if (tickerIdx !in cells.indices || ltpIdx !in cells.indices) continue
        val ticker = extractTicker(cells[tickerIdx]) ?: continue
        val ltp = parseNumber(cells.getOrNull(ltpIdx)) ?: 0.0
        val ycp = if (ycpIdx in cells.indices) parseNumber(cells.getOrNull(ycpIdx)) else null
        val rawChange = if (changeIdx in cells.indices) parseSignedNumber(cells.getOrNull(changeIdx)) else null
        val changePct =
          when {
            isChangePercent && rawChange != null -> rawChange
            rawChange != null && cells.getOrNull(changeIdx)?.contains("%") == true -> rawChange
            ycp != null && ycp > 0.0 && ltp > 0.0 -> ((ltp - ycp) / ycp) * 100.0
            else -> rawChange ?: 0.0
          }
        val tradeCount =
          if (tradeIdx in cells.indices) parseInteger(cells.getOrNull(tradeIdx)) ?: 0 else 0
        val volume =
          if (volumeIdx in cells.indices) parseLong(cells.getOrNull(volumeIdx)) ?: 0L else 0L

        val quote =
          DseMarketQuote(
            ticker = ticker,
            ltp = ltp.coerceAtLeast(0.0),
            changePct = roundTwoDecimals(changePct),
            tradeCount = tradeCount.coerceAtLeast(0),
            volume = volume.coerceAtLeast(0L),
          )
        val prev = byTicker[ticker]
        if (prev == null || (quote.ltp > 0.0 && prev.ltp <= 0.0) || quote.volume > prev.volume) {
          byTicker[ticker] = quote
        }
      }
    }

    return byTicker.values.toList()
  }

  private fun parseJsonQuotes(raw: String): List<DseMarketQuote> {
    val parsed = SimpleJson.parseTopLevel(raw) ?: return emptyList()
    val arr: List<*> =
      when (parsed) {
        is List<*> -> parsed
        is Map<*, *> -> (parsed["quotes"] ?: parsed["data"]) as? List<*> ?: return emptyList()
        else -> return emptyList()
      }
    return arr.mapNotNull { entry ->
      val m = entry as? Map<*, *> ?: return@mapNotNull null
      val ticker =
        ((m["ticker"] ?: m["symbol"] ?: m["tradingCode"] ?: m["trading_code"]) as? String)
          ?.let { extractTicker(it) }
          ?: return@mapNotNull null
      val ltp = toDouble(m["ltp"] ?: m["lastPrice"]) ?: 0.0
      val changePct = toDouble(m["changePct"] ?: m["change_pct"] ?: m["pctChange"]) ?: 0.0
      val tradeCount = (toDouble(m["tradeCount"] ?: m["trade_count"] ?: m["trades"]) ?: 0.0).toInt()
      val volume = (toDouble(m["volume"] ?: m["totalVolume"]) ?: 0.0).toLong()
      DseMarketQuote(
        ticker = ticker,
        ltp = ltp.coerceAtLeast(0.0),
        changePct = roundTwoDecimals(changePct),
        tradeCount = tradeCount.coerceAtLeast(0),
        volume = volume.coerceAtLeast(0L),
      )
    }
  }

  fun saveCachedSnapshot(
    context: Context,
    quotes: List<DseMarketQuote>,
    syncedAtMillis: Long,
  ) {
    val arr = JSONArray()
    quotes.forEach { q ->
      arr.put(
        JSONObject()
          .put("ticker", q.ticker)
          .put("ltp", q.ltp)
          .put("changePct", q.changePct)
          .put("tradeCount", q.tradeCount)
          .put("volume", q.volume)
      )
    }
    context.applicationContext
      .getSharedPreferences(CACHE_PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_QUOTES_JSON, arr.toString())
      .putLong(KEY_SYNCED_AT_MILLIS, syncedAtMillis)
      .apply()
  }

  fun loadCachedSnapshot(context: Context): DseLiveMarketSnapshot? {
    val sp = context.applicationContext.getSharedPreferences(CACHE_PREFS_NAME, Context.MODE_PRIVATE)
    val raw = sp.getString(KEY_QUOTES_JSON, null) ?: return null
    val syncedAt = sp.getLong(KEY_SYNCED_AT_MILLIS, 0L)
    val quotes =
      runCatching {
        val arr = JSONArray(raw)
        buildList(arr.length()) {
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val ticker = obj.optString("ticker").trim().uppercase(Locale.US)
            if (ticker.isEmpty()) continue
            add(
              DseMarketQuote(
                ticker = ticker,
                ltp = obj.optDouble("ltp", 0.0).coerceAtLeast(0.0),
                changePct = obj.optDouble("changePct", 0.0),
                tradeCount = obj.optInt("tradeCount", 0).coerceAtLeast(0),
                volume = obj.optLong("volume", 0L).coerceAtLeast(0L),
              )
            )
          }
        }
      }.getOrDefault(emptyList())
    if (quotes.isEmpty()) return null
    return DseLiveMarketSnapshot(
      quotes = quotes,
      syncedAtMillis = syncedAt,
      source = DseMarketSyncSource.CACHE,
      isFromCache = true,
    )
  }

  private fun cleanHtmlText(raw: String, tagRegex: Regex): String =
    raw
      .replace(tagRegex, " ")
      .replace("&nbsp;", " ")
      .replace("&amp;", "&")
      .replace("&#39;", "'")
      .replace("&quot;", "\"")
      .replace(Regex("\\s+"), " ")
      .trim()

  private fun extractTicker(raw: String): String? {
    val candidate =
      raw.trim()
        .substringBefore(" ")
        .uppercase(Locale.US)
        .replace(Regex("[^A-Z0-9._-]"), "")
    if (candidate.length < 2 || candidate.length > 20) return null
    if (candidate in setOf("TOTAL", "AVERAGE", "TRADING", "CODE", "SYMBOL", "TICKER", "SL", "NO")) {
      return null
    }
    if (!candidate.any { it.isLetter() }) return null
    return candidate
  }

  private fun parseNumber(raw: String?): Double? {
    val clean =
      raw?.trim()
        ?.replace(",", "")
        ?.replace("৳", "")
        ?.replace("BDT", "", ignoreCase = true)
        ?.replace("%", "")
        ?.replace("*", "")
        ?.trim()
        .orEmpty()
    if (clean.isEmpty() || clean == "--" || clean == "-" || clean.equals("N/A", true)) return null
    return clean.toDoubleOrNull()
  }

  private fun parseSignedNumber(raw: String?): Double? {
    val clean =
      raw?.trim()
        ?.replace(",", "")
        ?.replace("%", "")
        ?.replace("+", "")
        ?.trim()
        .orEmpty()
    if (clean.isEmpty() || clean == "--" || clean == "-" || clean.equals("N/A", true)) return null
    return clean.toDoubleOrNull()
  }

  private fun parseInteger(raw: String?): Int? = parseNumber(raw)?.toInt()

  private fun parseLong(raw: String?): Long? = parseNumber(raw)?.toLong()

  private fun toDouble(raw: Any?): Double? =
    when (raw) {
      is Number -> raw.toDouble()
      is String -> parseSignedNumber(raw)
      else -> null
    }

  private fun roundTwoDecimals(value: Double): Double =
    if (value.isNaN() || value.isInfinite()) 0.0
    else kotlin.math.round(value * 100.0) / 100.0
}
