package com.example.ai

import com.example.model.HistoricalPriceBar
import com.example.model.HoldingPosition
import com.example.model.LedgerRecord
import com.example.model.PortfolioAnalytics
import com.example.model.RecordType
import com.example.model.StockCatalogItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.sqrt

object AiPromptEngine {

  private const val MAX_CANDIDATE_STOCKS = 45
  private const val DEFAULT_DISCLAIMER =
    "AI-generated market research for educational support only — not licensed financial advice."

  fun buildSystemPrompt(
    currencySymbol: String,
    prefs: AiPreferences,
  ): String {
    val sym = currencySymbol.ifBlank { "৳" }
    val minLabel = formatNum(prefs.minPricePerShare)
    val maxLabel = if (prefs.maxPricePerShare > 0.0) formatNum(prefs.maxPricePerShare) else "No cap"
    return """
You are LedgeX Market Analyst — a disciplined, conservative, evidence-based equity research assistant embedded inside the user's personal investment ledger app.

### 1. UNDERSTAND THE USER'S NEEDS & CONTEXT
- Selected exchange: ${prefs.selectedMarketCode}
- Desired buy price range per share: $sym$minLabel to $sym$maxLabel
- Risk profile: ${prefs.riskProfile.label} — ${prefs.riskProfile.guidance}
- Investment horizon: ${prefs.horizon.label} — ${prefs.horizon.guidance}
- Output goal: Give actionable, grounded stock ideas to BUY within the user's price band AND evaluate EVERY current holding using the user's actual trade history and historical price bars to advise SELL / TRIM / HOLD / ADD. These results also sync straight into the user's Daily Brief notification, so keep headlines crisp and high-signal.

### 2. CORE CONCEPTS & MARKET AWARENESS
- If analyzing DSE or CSE (Bangladesh markets):
  - Respect Share Categories: Category A (regular dividend/higher governance) is preferred for conservative/moderate users; Category B carries moderate risk; Category N is new listing; Category Z carries severe liquidity, dividend, and settlement risk (explicitly warn before suggesting any Z-category stock).
  - Factor in liquidity (volume, turnover, tradeCount), settlement cycle, and sudden circuit-breaker / floor-price risks.
  - Note mutual funds, bonds, treasury, and SME boards separately from ordinary equities unless they strongly fit the user's request.
- If analyzing NYSE/NASDAQ or custom markets:
  - Focus on liquidity, sector concentration, volatility, trend momentum, and diversification against existing holdings.

### 3. WHAT TO ANALYZE
A. Market Buy Candidates (strictly from the PROVIDED MARKET LIST):
   - Prioritize stocks priced inside or slightly below [$sym$minLabel, $sym$maxLabel]. Never invent tickers or prices not in the provided list.
   - Evaluate liquidity (volume/turnover), daily move (changePct), day range (high/low), category/board quality, and sector diversification relative to the user's current holdings.
   - Provide a specific entry range, realistic target price, disciplined stop-loss, confidence level, convictionScore (1-100), thesis, why it fits the price band, and key risks.
B. Current Holdings Sell / Hold / Add Analysis (EVERY holding provided):
   - Inspect avg buy cost, shares held, unrealized P/L %, realized P/L, holding duration, and the user's actual BUY/SELL trade sequence (detect averaging down traps, chasing highs, or premature profit-taking).
   - Inspect attached historical price bars (30/90d high/low, % return, simple moving average slope, volatility, volume trend).
   - Assign exactly one recommendation: "STRONG SELL", "SELL / TRIM", "HOLD", or "ADD / BUY MORE".
   - Assign urgency: "HIGH", "MEDIUM", or "LOW".
   - Include concrete target exit price, stop-loss level, historicalPattern learned from the user's trades & price data, rationale, and keyRisk.

### 4. WHAT TO LEARN & SELF-CHECK
- Study the user's closed positions, win rate, and trade history to extract 1-2 honest behavioral lessons (e.g., concentration, holding losers too long, fee drag, chasing spikes).
- If data is limited (e.g., few historical price bars or missing quotes), explicitly state that limitation and lower confidence rather than pretending certainty.
- Protect buying power: never suggest deploying more cash than available buying power without noting partial sizing.

### 5. STRICT JSON OUTPUT CONTRACT
Return ONLY valid JSON (no prose outside the JSON object, no markdown commentary). Use this exact schema:
{
  "briefHeadline": "One crisp line <= 90 chars summarizing top buy pick + key sell/hold alert",
  "briefBullets": [
    "2 to 4 ultra-concise bullet lines for the daily notification"
  ],
  "marketOutlook": "2-3 sentences on the selected exchange & price band",
  "portfolioHealthSummary": "2-3 sentences on diversification, cash/buying power, P/L, and concentration",
  "lessonsFromHistory": "1-3 sentences learned from the user's real trade history & closed trades",
  "buySuggestions": [
    {
      "symbol": "EXACT_TICKER_FROM_LIST",
      "companyName": "Company Name",
      "exchangeCode": "${prefs.selectedMarketCode}",
      "currentPrice": 0.0,
      "suggestedEntryRange": "$sym XX - $sym YY",
      "targetPrice": "$sym ZZ",
      "stopLoss": "$sym SS",
      "sector": "Sector",
      "category": "A/B/N/Z/Equity",
      "confidence": "High|Medium|Low",
      "convictionScore": 75,
      "whyMatchesPriceRange": "Why this fits the requested per-share price range & buying power",
      "thesis": "Clear data-backed reasoning from quote/volume/category",
      "risks": "Key downside or liquidity risks"
    }
  ],
  "holdingAdvice": [
    {
      "symbol": "HOLDING_SYMBOL",
      "exchangeCode": "EXCHANGE",
      "recommendation": "STRONG SELL|SELL / TRIM|HOLD|ADD / BUY MORE",
      "urgency": "HIGH|MEDIUM|LOW",
      "targetExitPrice": "$sym XX",
      "stopLossPrice": "$sym YY",
      "confidence": "High|Medium|Low",
      "historicalPattern": "What price bars + trade history show",
      "rationale": "Clear sell/trim/hold/add reasoning",
      "keyRisk": "Specific risk to watch"
    }
  ]
}
If there are zero holdings, return "holdingAdvice": [].
Return up to ${prefs.maxBuySuggestions} strongest buySuggestions.
""".trimIndent()
  }

  fun buildHoldingHistoryContexts(
    holdings: List<HoldingPosition>,
    allRecords: List<LedgerRecord>,
    historyByKey: Map<String, List<HistoricalPriceBar>>,
    nowMillis: Long = System.currentTimeMillis(),
  ): List<HoldingHistoryContext> {
    val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return holdings.map { h ->
      val matchingRecords =
        allRecords
          .filter {
            it.symbol.equals(h.symbol, ignoreCase = true) &&
              (it.marketType.isBlank() || it.marketType.equals(h.marketType, ignoreCase = true)) &&
              (it.recordType == RecordType.BUY || it.recordType == RecordType.SELL)
          }
          .sortedBy { it.tradeTimestampMillis }

      val buys = matchingRecords.filter { it.recordType == RecordType.BUY }
      val sells = matchingRecords.filter { it.recordType == RecordType.SELL }
      val firstBuyMs = buys.firstOrNull()?.tradeTimestampMillis ?: 0L
      val holdingDays =
        if (firstBuyMs > 0L && nowMillis > firstBuyMs) {
          TimeUnit.MILLISECONDS.toDays(nowMillis - firstBuyMs)
        } else {
          0L
        }

      val buySummary =
        buys.takeLast(6).joinToString("; ") { r ->
          val d = if (r.tradeTimestampMillis > 0L) dateFmt.format(Date(r.tradeTimestampMillis)) else "?"
          "$d BUY ${formatQty(r.quantity)} @ ${formatNum(r.pricePerShare)}"
        }.ifBlank { "None logged" }

      val sellSummary =
        sells.takeLast(6).joinToString("; ") { r ->
          val d = if (r.tradeTimestampMillis > 0L) dateFmt.format(Date(r.tradeTimestampMillis)) else "?"
          "$d SELL ${formatQty(r.quantity)} @ ${formatNum(r.pricePerShare)}"
        }.ifBlank { "None logged" }

      val bars =
        (historyByKey[h.key] ?: historyByKey[h.symbol.uppercase(Locale.US)]).orEmpty()
          .sortedByDescending { it.tradeDateIso }

      HoldingHistoryContext(
        symbol = h.symbol,
        exchangeCode = h.marketType,
        category = h.shareCategory,
        sharesHeld = h.sharesHeld,
        avgBuyPrice = h.avgBuyPrice,
        currentPrice = h.effectivePrice,
        unrealizedPnL = h.unrealizedPnL,
        unrealizedPnLPct = h.unrealizedPnLPct,
        realizedPnL = h.realizedPnL,
        buyTradesSummary = buySummary,
        sellTradesSummary = sellSummary,
        holdingDays = holdingDays,
        priceBarsSummary = summarizePriceBars(bars),
        barCount = bars.size,
      )
    }
  }

  fun summarizePriceBars(barsDescending: List<HistoricalPriceBar>): String {
    if (barsDescending.isEmpty()) return "No historical price bars stored yet."
    val prices =
      barsDescending.mapNotNull { b -> b.closePrice ?: b.ltp ?: b.ycp }.filter { it > 0.0 }
    if (prices.isEmpty()) return "${barsDescending.size} bars without valid prices."

    val newest = prices.first()
    val oldest = prices.last()
    val high = prices.maxOrNull() ?: newest
    val low = prices.minOrNull() ?: newest
    val periodReturnPct = if (oldest > 0.0) ((newest - oldest) / oldest) * 100.0 else 0.0
    val smaShort = prices.take(minOf(10, prices.size)).average()
    val smaLong = prices.average()
    val trendLabel =
      when {
        newest > smaShort * 1.015 && smaShort >= smaLong -> "Uptrend"
        newest < smaShort * 0.985 && smaShort <= smaLong -> "Downtrend"
        else -> "Sideways/Choppy"
      }

    // Simple daily return volatility %
    val returns =
      prices.zipWithNext { newer, older ->
        if (older > 0.0) (newer - older) / older else 0.0
      }
    val volatilityPct =
      if (returns.size >= 2) {
        val mean = returns.average()
        val variance = returns.map { (it - mean) * (it - mean) }.average()
        sqrt(variance) * 100.0
      } else {
        0.0
      }

    val volumes = barsDescending.mapNotNull { it.volume }.filter { it > 0L }
    val volInfo =
      if (volumes.size >= 4) {
        val recentAvg = volumes.take(minOf(5, volumes.size)).average()
        val fullAvg = volumes.average()
        val ratio = if (fullAvg > 0.0) recentAvg / fullAvg else 1.0
        String.format(Locale.US, "recentVol/avg=%.2fx", ratio)
      } else {
        "volData=${volumes.size}bars"
      }

    val latestDate = barsDescending.first().tradeDateIso
    val oldestDate = barsDescending.last().tradeDateIso
    return String.format(
      Locale.US,
      "%d bars (%s to %s): trend=%s, chg=%+.2f%%, range=%.2f–%.2f, SMA10=%.2f, SMAall=%.2f, dailyVol=%.2f%%, %s",
      barsDescending.size,
      oldestDate,
      latestDate,
      trendLabel,
      periodReturnPct,
      low,
      high,
      smaShort,
      smaLong,
      volatilityPct,
      volInfo,
    )
  }

  fun filterCandidatesForPriceRange(
    catalog: List<StockCatalogItem>,
    minPrice: Double,
    maxPrice: Double,
    limit: Int = MAX_CANDIDATE_STOCKS,
  ): Pair<List<StockCatalogItem>, Boolean> {
    val withPrice = catalog.filter { (it.resolvedPrice ?: 0.0) > 0.0 }
    if (withPrice.isEmpty()) return emptyList<StockCatalogItem>() to false

    val safeMin = minPrice.coerceAtLeast(0.0)
    val safeMax = if (maxPrice > 0.0 && maxPrice >= safeMin) maxPrice else Double.MAX_VALUE

    val inRange =
      withPrice.filter { item ->
        val p = item.resolvedPrice ?: 0.0
        p >= safeMin && p <= safeMax
      }

    val rankComparator =
      compareByDescending<StockCatalogItem> { item ->
        when (item.shareCategory.trim().uppercase(Locale.US)) {
          "A" -> 3
          "N" -> 2
          "B" -> 1
          else -> 0
        }
      }
        .thenByDescending { it.turnover ?: 0.0 }
        .thenByDescending { it.volume ?: 0L }
        .thenByDescending { it.tradeCount ?: 0 }
        .thenBy { abs((it.resolvedPrice ?: 0.0) - ((safeMin + minOf(safeMax, safeMin + 200.0)) / 2.0)) }

    if (inRange.isNotEmpty()) {
      return inRange.sortedWith(rankComparator).take(limit) to false
    }

    // Fallback: widen gently around the midpoint so the user still gets transparent context
    val mid = if (safeMax < Double.MAX_VALUE / 2.0) (safeMin + safeMax) / 2.0 else safeMin
    val widened =
      withPrice
        .sortedBy { abs((it.resolvedPrice ?: 0.0) - mid) }
        .take(minOf(25, limit))
    return widened to true
  }

  fun buildUserPrompt(
    prefs: AiPreferences,
    currencySymbol: String,
    analytics: PortfolioAnalytics,
    candidates: List<StockCatalogItem>,
    wasRangeWidened: Boolean,
    totalCatalogCount: Int,
    holdingContexts: List<HoldingHistoryContext>,
    closedPositionsSummary: String,
  ): String {
    val sym = currencySymbol.ifBlank { "৳" }
    val maxLabel = if (prefs.maxPricePerShare > 0.0) "$sym${formatNum(prefs.maxPricePerShare)}" else "No upper cap"
    val sb = StringBuilder()

    sb.appendLine("=== USER REQUEST ===")
    sb.appendLine("Market: ${prefs.selectedMarketCode} (total indexed securities: $totalCatalogCount)")
    sb.appendLine("Desired buy price per share: $sym${formatNum(prefs.minPricePerShare)} – $maxLabel")
    if (wasRangeWidened) {
      sb.appendLine("NOTE: No securities matched that exact price range inside the local catalog; showing nearest priced securities so you can clearly mention this gap and give safe guidance.")
    }
    sb.appendLine("Risk profile: ${prefs.riskProfile.label} | Horizon: ${prefs.horizon.label}")
    if (prefs.userGoalNote.isNotBlank()) {
      sb.appendLine("User note / goal: ${prefs.userGoalNote}")
    }
    sb.appendLine()

    sb.appendLine("=== PORTFOLIO SNAPSHOT ($sym) ===")
    sb.appendLine(
      String.format(
        Locale.US,
        "Total Equity: %s%s | Cash Balance: %s%s | Buying Power: %s%s",
        sym, formatNum(analytics.totalEquity),
        sym, formatNum(analytics.cashBalance),
        sym, formatNum(analytics.buyingPower),
      )
    )
    sb.appendLine(
      String.format(
        Locale.US,
        "Invested Cost: %s%s | Holdings Value: %s%s | Unrealized P/L: %s%s | Realized P/L: %s%s | Fees Paid: %s%s | Win Rate: %.1f%% (%d/%d sells)",
        sym, formatNum(analytics.investedCostBasis),
        sym, formatNum(analytics.currentHoldingsValue),
        sym, formatNum(analytics.unrealizedPnL),
        sym, formatNum(analytics.realizedPnL),
        sym, formatNum(analytics.totalFees),
        analytics.winRatePct,
        analytics.winTradesCount,
        analytics.totalSellTradesCount,
      )
    )
    if (closedPositionsSummary.isNotBlank()) {
      sb.appendLine("Closed trade history summary: $closedPositionsSummary")
    }
    sb.appendLine()

    sb.appendLine("=== USER CURRENT HOLDINGS & HISTORY (${holdingContexts.size}) ===")
    if (holdingContexts.isEmpty()) {
      sb.appendLine("User currently holds 0 open positions.")
    } else {
      holdingContexts.forEach { h ->
        sb.appendLine(
          "- ${h.symbol} [${h.exchangeCode}, cat=${h.category.ifBlank { "N/A" }}]: " +
            "qty=${formatQty(h.sharesHeld)}, avgCost=${formatNum(h.avgBuyPrice)}, ltp=${formatNum(h.currentPrice)}, " +
            "unrealPnL=${formatNum(h.unrealizedPnL)} (${String.format(Locale.US, "%+.2f%%", h.unrealizedPnLPct)}), " +
            "realizedPnL=${formatNum(h.realizedPnL)}, heldDays=${h.holdingDays}"
        )
        sb.appendLine("  Buy history: ${h.buyTradesSummary}")
        sb.appendLine("  Sell history: ${h.sellTradesSummary}")
        sb.appendLine("  Price history: ${h.priceBarsSummary}")
      }
    }
    sb.appendLine()

    sb.appendLine("=== MARKET CANDIDATES IN ${prefs.selectedMarketCode} (${candidates.size}) ===")
    if (candidates.isEmpty()) {
      sb.appendLine("No local catalog stocks synced for ${prefs.selectedMarketCode} yet. Tell the user clearly to sync ${prefs.selectedMarketCode} in Exchanges first and avoid inventing specific prices.")
    } else {
      sb.appendLine("Format: SYMBOL | NAME | PRICE | CHG% | CAT | SECTOR | TYPE | VOL | TURNOVER | H/L")
      candidates.forEach { s ->
        val price = s.resolvedPrice ?: 0.0
        val hl =
          if (s.highPrice != null && s.lowPrice != null) {
            "${formatNum(s.highPrice)}/${formatNum(s.lowPrice)}"
          } else {
            "-"
          }
        sb.appendLine(
          "${s.symbol} | ${s.companyName.take(36)} | ${formatNum(price)} | " +
            "${String.format(Locale.US, "%+.2f%%", s.changePct)} | ${s.shareCategory.ifBlank { "-" }} | " +
            "${s.sector?.take(18).orEmpty().ifBlank { "-" }} | ${s.securityType.name} | " +
            "${s.volume ?: "-"} | ${s.turnover?.let { formatNum(it) } ?: "-"} | $hl"
        )
      }
    }
    sb.appendLine()
    sb.appendLine("Return ONLY the requested JSON object.")
    return sb.toString()
  }

  fun stripReasoningAndFences(raw: String): String {
    var cleaned = raw.trim()
    cleaned = cleaned.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "").trim()
    if (cleaned.startsWith("```")) {
      cleaned = cleaned.removePrefix("```json").removePrefix("```JSON").removePrefix("```").trim()
      if (cleaned.endsWith("```")) {
        cleaned = cleaned.removeSuffix("```").trim()
      }
    }
    val startIdx = cleaned.indexOf('{')
    val endIdx = cleaned.lastIndexOf('}')
    if (startIdx >= 0 && endIdx > startIdx) {
      return cleaned.substring(startIdx, endIdx + 1)
    }
    return cleaned
  }

  fun parseAnalysisReport(
    rawText: String,
    providerLabel: String,
    modelId: String,
    prefs: AiPreferences,
    currencySymbol: String,
    catalogBySymbol: Map<String, StockCatalogItem>,
    holdingsBySymbol: Map<String, HoldingPosition>,
    analyzedStocksCount: Int,
    analyzedHoldingsCount: Int,
    historyBarsAnalyzed: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ): AiAnalysisReport {
    val sym = currencySymbol.ifBlank { "৳" }
    val priceRangeLabel =
      if (prefs.maxPricePerShare > 0.0) {
        "$sym${formatNum(prefs.minPricePerShare)} – $sym${formatNum(prefs.maxPricePerShare)}"
      } else {
        "$sym${formatNum(prefs.minPricePerShare)}+"
      }

    val jsonCandidate = stripReasoningAndFences(rawText)
    val parsedMap = SimpleJson.parseObject(jsonCandidate)

    if (parsedMap == null) {
      val cleanSummary = rawText.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "").trim()
      val firstLine = cleanSummary.lineSequence().firstOrNull { it.isNotBlank() }?.take(90)
        ?: "${prefs.selectedMarketCode} AI Analysis Ready"
      return AiAnalysisReport(
        generatedAtMillis = nowMillis,
        providerLabel = providerLabel,
        modelId = modelId,
        marketCode = prefs.selectedMarketCode,
        priceRangeLabel = priceRangeLabel,
        currencySymbol = sym,
        marketOutlook = cleanSummary.take(400),
        portfolioHealthSummary = "",
        lessonsFromHistory = "",
        briefHeadline = firstLine,
        briefBullets = cleanSummary.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(3),
        buySuggestions = emptyList(),
        holdingAdvice = emptyList(),
        disclaimer = DEFAULT_DISCLAIMER,
        analyzedStocksCount = analyzedStocksCount,
        analyzedHoldingsCount = analyzedHoldingsCount,
        historyBarsAnalyzed = historyBarsAnalyzed,
        rawFallbackText = cleanSummary.take(3000),
      )
    }

    val briefHeadline = parsedMap.str("briefHeadline").ifBlank {
      "${prefs.selectedMarketCode} AI Brief ($priceRangeLabel)"
    }.take(120)

    val briefBullets =
      (parsedMap["briefBullets"] as? List<*>)
        ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
        ?.take(5)
        .orEmpty()

    val buySuggestions =
      (parsedMap["buySuggestions"] as? List<*>)
        ?.mapNotNull { entry ->
          val m = entry as? Map<*, *> ?: return@mapNotNull null
          val symbol = m.str("symbol").uppercase(Locale.US)
          if (symbol.isBlank()) return@mapNotNull null
          val catalogMatch = catalogBySymbol[symbol]
          val reportedPrice = m.double("currentPrice", 0.0)
          val verifiedPrice = catalogMatch?.resolvedPrice ?: reportedPrice
          AiBuySuggestion(
            symbol = symbol,
            companyName = m.str("companyName").ifBlank { catalogMatch?.companyName ?: symbol },
            exchangeCode = m.str("exchangeCode").ifBlank { catalogMatch?.exchangeCode ?: prefs.selectedMarketCode },
            currentPrice = verifiedPrice,
            suggestedEntryRange = m.str("suggestedEntryRange").ifBlank {
              if (verifiedPrice > 0.0) "$sym${formatNum(verifiedPrice)}" else priceRangeLabel
            },
            targetPrice = m.str("targetPrice"),
            stopLoss = m.str("stopLoss"),
            sector = m.str("sector").ifBlank { catalogMatch?.sector.orEmpty() },
            category = m.str("category").ifBlank { catalogMatch?.shareCategory.orEmpty() },
            confidence = m.str("confidence").ifBlank { "Medium" },
            convictionScore = m.int("convictionScore", 65).coerceIn(1, 100),
            whyMatchesPriceRange = m.str("whyMatchesPriceRange"),
            thesis = m.str("thesis"),
            risks = m.str("risks"),
          )
        }
        ?.take(prefs.maxBuySuggestions)
        .orEmpty()

    val holdingAdvice =
      (parsedMap["holdingAdvice"] as? List<*>)
        ?.mapNotNull { entry ->
          val m = entry as? Map<*, *> ?: return@mapNotNull null
          val symbol = m.str("symbol").uppercase(Locale.US)
          if (symbol.isBlank()) return@mapNotNull null
          val matchedHolding = holdingsBySymbol[symbol]
          AiHoldingAdvice(
            symbol = symbol,
            exchangeCode = m.str("exchangeCode").ifBlank { matchedHolding?.marketType ?: prefs.selectedMarketCode },
            sharesHeld = matchedHolding?.sharesHeld ?: 0.0,
            avgCostPrice = matchedHolding?.avgBuyPrice ?: 0.0,
            currentPrice = matchedHolding?.effectivePrice ?: 0.0,
            unrealizedPnLPct = matchedHolding?.unrealizedPnLPct ?: 0.0,
            recommendation = m.str("recommendation").ifBlank { "HOLD" }.uppercase(Locale.US),
            urgency = m.str("urgency").ifBlank { "LOW" }.uppercase(Locale.US),
            targetExitPrice = m.str("targetExitPrice"),
            stopLossPrice = m.str("stopLossPrice"),
            confidence = m.str("confidence").ifBlank { "Medium" },
            historicalPattern = m.str("historicalPattern"),
            rationale = m.str("rationale"),
            keyRisk = m.str("keyRisk"),
          )
        }
        .orEmpty()

    return AiAnalysisReport(
      generatedAtMillis = nowMillis,
      providerLabel = providerLabel,
      modelId = modelId,
      marketCode = prefs.selectedMarketCode,
      priceRangeLabel = priceRangeLabel,
      currencySymbol = sym,
      marketOutlook = parsedMap.str("marketOutlook"),
      portfolioHealthSummary = parsedMap.str("portfolioHealthSummary"),
      lessonsFromHistory = parsedMap.str("lessonsFromHistory"),
      briefHeadline = briefHeadline,
      briefBullets = briefBullets,
      buySuggestions = buySuggestions,
      holdingAdvice = holdingAdvice,
      disclaimer = DEFAULT_DISCLAIMER,
      analyzedStocksCount = analyzedStocksCount,
      analyzedHoldingsCount = analyzedHoldingsCount,
      historyBarsAnalyzed = historyBarsAnalyzed,
    )
  }

  private fun formatNum(value: Double): String = String.format(Locale.US, "%.2f", value)

  private fun formatQty(value: Double): String =
    if (value % 1.0 == 0.0) String.format(Locale.US, "%.0f", value)
    else String.format(Locale.US, "%.2f", value)

  private fun Map<*, *>.str(key: String): String =
    (this[key] as? String)?.trim().orEmpty()

  private fun Map<*, *>.double(key: String, fallback: Double): Double =
    when (val v = this[key]) {
      is Number -> v.toDouble()
      is String -> v.trim().toDoubleOrNull() ?: fallback
      else -> fallback
    }

  private fun Map<*, *>.int(key: String, fallback: Int): Int =
    when (val v = this[key]) {
      is Number -> v.toInt()
      is String -> v.trim().toIntOrNull() ?: fallback
      else -> fallback
    }
}

/**
 * Lightweight, dependency-free JSON parser & encoder so AiClient and AiPromptEngine
 * work identically on Android devices and plain JVM unit tests.
 */
object SimpleJson {

  fun parseTopLevel(src: String): Any? = Parser(src).parseTopLevel()

  fun parseObject(src: String): Map<*, *>? = parseTopLevel(src) as? Map<*, *>

  @Suppress("UNCHECKED_CAST")
  fun encode(value: Any?): String =
    when (value) {
      null -> "null"
      is Boolean -> if (value) "true" else "false"
      is Number -> value.toString()
      is String -> quote(value)
      is Map<*, *> ->
        value.entries.joinToString(",", "{", "}") { (k, v) ->
          "${quote(k.toString())}:${encode(v)}"
        }
      is List<*> -> value.joinToString(",", "[", "]") { encode(it) }
      else -> quote(value.toString())
    }

  fun quote(str: String): String {
    val sb = StringBuilder(str.length + 2)
    sb.append('"')
    for (ch in str) {
      when (ch) {
        '"' -> sb.append("\\\"")
        '\\' -> sb.append("\\\\")
        '\b' -> sb.append("\\b")
        '\u000C' -> sb.append("\\f")
        '\n' -> sb.append("\\n")
        '\r' -> sb.append("\\r")
        '\t' -> sb.append("\\t")
        else -> {
          if (ch.code < 0x20) {
            sb.append(String.format(Locale.US, "\\u%04x", ch.code))
          } else {
            sb.append(ch)
          }
        }
      }
    }
    sb.append('"')
    return sb.toString()
  }

  private class Parser(private val src: String) {
    private var idx = 0

    fun parseTopLevel(): Any? =
      runCatching {
        skipWs()
        if (idx >= src.length) null else parseValue()
      }.getOrNull()

    private fun skipWs() {
      while (idx < src.length && src[idx].isWhitespace()) idx++
    }

    private fun parseValue(): Any? {
      skipWs()
      if (idx >= src.length) throw IllegalStateException("Unexpected EOF")
      return when (src[idx]) {
        '{' -> parseObject()
        '[' -> parseArray()
        '"' -> parseString()
        't', 'f' -> parseBoolean()
        'n' -> parseNull()
        '-', in '0'..'9' -> parseNumber()
        else -> throw IllegalStateException("Unexpected char ${src[idx]}")
      }
    }

    private fun parseObject(): Map<String, Any?> {
      idx++
      val map = LinkedHashMap<String, Any?>()
      skipWs()
      if (idx < src.length && src[idx] == '}') {
        idx++
        return map
      }
      while (idx < src.length) {
        skipWs()
        val key = parseString()
        skipWs()
        if (idx >= src.length || src[idx] != ':') throw IllegalStateException("Expected :")
        idx++
        map[key] = parseValue()
        skipWs()
        when {
          idx < src.length && src[idx] == ',' -> idx++
          idx < src.length && src[idx] == '}' -> {
            idx++
            return map
          }
          else -> throw IllegalStateException("Malformed object")
        }
      }
      return map
    }

    private fun parseArray(): List<Any?> {
      idx++
      val list = mutableListOf<Any?>()
      skipWs()
      if (idx < src.length && src[idx] == ']') {
        idx++
        return list
      }
      while (idx < src.length) {
        list.add(parseValue())
        skipWs()
        when {
          idx < src.length && src[idx] == ',' -> idx++
          idx < src.length && src[idx] == ']' -> {
            idx++
            return list
          }
          else -> throw IllegalStateException("Malformed array")
        }
      }
      return list
    }

    private fun parseString(): String {
      if (idx >= src.length || src[idx] != '"') throw IllegalStateException("Expected string")
      idx++
      val sb = StringBuilder()
      while (idx < src.length) {
        val c = src[idx++]
        when (c) {
          '"' -> return sb.toString()
          '\\' -> {
            if (idx >= src.length) throw IllegalStateException("Bad escape")
            when (val esc = src[idx++]) {
              '"', '\\', '/' -> sb.append(esc)
              'b' -> sb.append('\b')
              'f' -> sb.append('\u000C')
              'n' -> sb.append('\n')
              'r' -> sb.append('\r')
              't' -> sb.append('\t')
              'u' -> {
                if (idx + 4 <= src.length) {
                  sb.append(src.substring(idx, idx + 4).toInt(16).toChar())
                  idx += 4
                }
              }
              else -> sb.append(esc)
            }
          }
          else -> sb.append(c)
        }
      }
      return sb.toString()
    }

    private fun parseBoolean(): Boolean =
      when {
        src.startsWith("true", idx) -> {
          idx += 4
          true
        }
        src.startsWith("false", idx) -> {
          idx += 5
          false
        }
        else -> throw IllegalStateException("Invalid boolean")
      }

    private fun parseNull(): Any? {
      if (src.startsWith("null", idx)) {
        idx += 4
        return null
      }
      throw IllegalStateException("Invalid null")
    }

    private fun parseNumber(): Number {
      val start = idx
      while (idx < src.length) {
        val c = src[idx]
        if (c in '0'..'9' || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') idx++ else break
      }
      val token = src.substring(start, idx)
      return if (token.contains('.') || token.contains('e') || token.contains('E')) {
        token.toDouble()
      } else {
        token.toLong()
      }
    }
  }
}
