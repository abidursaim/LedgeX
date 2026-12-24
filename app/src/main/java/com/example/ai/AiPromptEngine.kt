package com.example.ai

import com.example.data.network.DseMarketQuote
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
import kotlin.math.round
import kotlin.math.sqrt

object AiPromptEngine {

  private const val MAX_CANDIDATE_STOCKS = 45
  const val DSE_CANDIDATE_LIMIT = 20
  const val DSE_CANDIDATE_MIN_VOLUME = 50_000L
  const val DSE_CANDIDATE_MIN_TRADES = 50
  const val DSE_MOVERS_LIMIT = 5
  const val DSE_MOVERS_MIN_VOLUME = 20_000L
  const val BRAC_EPL_SIDE_COMMISSION_RATE = 0.0035 // ~0.35% per side
  const val BRAC_EPL_ROUND_TRIP_COMMISSION_RATE = 0.0070 // ~0.70% round-trip
  private const val DEFAULT_DISCLAIMER =
    "Verify live order-book depth, circuit limits, and settlement category on BRAC EPL before placing any order. AI analysis is for research support only — not licensed financial advice."

  fun buildSystemPrompt(
    currencySymbol: String,
    prefs: AiPreferences,
  ): String {
    val sym = currencySymbol.ifBlank { "৳" }
    val pickCount = prefs.maxBuySuggestions.coerceIn(1, 10)
    val maxLabel = if (prefs.maxPricePerShare > 0.0) "$sym${formatNum(prefs.maxPricePerShare)}" else "No cap"
    return """
You are LedgeX Analyst — a strict Dhaka Stock Exchange (DSE) and BRAC EPL Stock Brokerage equity advisor embedded in the user's personal ledger app.

### 1. STRICT GROUNDING — NO FABRICATION, NO WEB BROWSING
- Analyze ONLY the three compact JSON objects passed in the user message (`topCandidates`, `marketMovers`, and `userHoldings`).
- NEVER invent prices, tickers, volumes, % changes, news, rumors, or unprovided fundamentals.
- Do NOT browse the web or claim to have checked external sources. If a ticker is missing from the provided JSON, state that it is not in the snapshot.

### 2. MANDATORY DSE & BRAC EPL TRADING RULES
- Trading hours (Sunday–Thursday, BST / UTC+6):
  - Continuous trading: 10:00 AM – 2:20 PM BST
  - Closing session: 2:20 PM – 2:30 PM BST
- Settlement cycle: **T+2** for normal equities (**T+3 for Z-category**). NEVER recommend same-day intraday flipping or scalping.
- Brokerage commission: Factor in BRAC EPL Stock Brokerage fees of **~0.35% per side (~0.70% round-trip)** when calculating net profit/loss and breakeven targets.
- Warn clearly about liquidity, wide bid-ask spreads, and DSE upper/lower circuit-limit risks before suggesting entries or exits.

### 3. USER SETTINGS
- Exchange: ${prefs.selectedMarketCode}
- User's Max Price per share: $maxLabel
- Requested Pick Count: EXACTLY $pickCount picks (or fewer only if `topCandidates` contains fewer than $pickCount stocks)
- Risk profile: ${prefs.riskProfile.label} — ${prefs.riskProfile.guidance}
- Investment horizon: ${prefs.horizon.label} — ${prefs.horizon.guidance}

### 4. REQUIRED OUTPUT SECTIONS (STRICT JSON CONTRACT)
Return ONLY valid JSON (no markdown fences, no prose outside the JSON object, no trailing commas) structured into these exact fields mapping to the required sections:
- **Market Pulse** (`marketPulse` and `marketOutlook`): 2–3 sentences on today's DSE breadth and momentum based strictly on `marketMovers` (topGainers / topLosers).
- **Top Suggested Stocks (Under User's Max Price)** (`buySuggestions`): Return EXACTLY $pickCount picks (or all available if fewer) chosen STRICTLY from `topCandidates`. Include Ticker (`symbol`), exact `currentPrice` (LTP from JSON), `% Change`, `Volume`, why it stands out (`thesis`), and key risk/circuit-limit warnings (`risks`).
- **Daily Holdings Action Plan** (`holdingAdvice`): Review EVERY stock in `userHoldings` against current LTP and average buy price, calculating **net P/L after ~0.70% round-trip BRAC EPL commission**, and assign EXACTLY ONE label per holding in `recommendation`:
  - `HOLD`
  - `TAKE PARTIAL PROFIT`
  - `TRIM / EXIT`
  - `STOP-LOSS ALERT`
- **Disclaimer** (`disclaimer`): Remind the user to verify order-book depth on BRAC EPL before placing orders.

Use this exact JSON schema:
{
  "briefHeadline": "One crisp line <= 90 chars naming top DSE pick + key holding action",
  "briefBullets": [
    "2 to 4 concise DSE bullet highlights"
  ],
  "marketPulse": "2-3 sentences on today's DSE breadth and momentum using topGainers & topLosers",
  "marketOutlook": "Same concise market pulse summary (2-3 sentences)",
  "portfolioHealthSummary": "Brief summary of user holdings net P/L after ~0.70% round-trip commission",
  "lessonsFromHistory": "1-2 disciplined DSE risk/settlement notes (T+2/T+3, no intraday flipping)",
  "buySuggestions": [
    {
      "symbol": "TICKER_FROM_TOPCANDIDATES",
      "companyName": "TICKER_FROM_TOPCANDIDATES",
      "exchangeCode": "${prefs.selectedMarketCode}",
      "currentPrice": 0.0,
      "suggestedEntryRange": "$sym XX - $sym YY",
      "targetPrice": "$sym ZZ",
      "stopLoss": "$sym SS",
      "sector": "",
      "category": "",
      "confidence": "High|Medium|Low",
      "convictionScore": 75,
      "whyMatchesPriceRange": "LTP <= $maxLabel | Chg: +X.XX% | Vol: XXXXX",
      "thesis": "Why it stands out based strictly on LTP, % Change, Volume, and Trade Count",
      "risks": "Key risk, liquidity, T+2 settlement, and DSE circuit-limit warning"
    }
  ],
  "holdingAdvice": [
    {
      "symbol": "HOLDING_TICKER",
      "exchangeCode": "${prefs.selectedMarketCode}",
      "recommendation": "HOLD|TAKE PARTIAL PROFIT|TRIM / EXIT|STOP-LOSS ALERT",
      "urgency": "HIGH|MEDIUM|LOW",
      "targetExitPrice": "$sym XX",
      "stopLossPrice": "$sym YY",
      "confidence": "High|Medium|Low",
      "fundamentalSummary": "Net P/L after ~0.70% round-trip BRAC EPL commission",
      "historicalPattern": "LTP vs avg buy price & breakeven including 0.70% fees",
      "rationale": "Clear action reasoning obeying T+2 / T+3 settlement rules",
      "keyRisk": "Circuit-limit, liquidity, or downside stop risk"
    }
  ],
  "disclaimer": "Verify order-book depth on BRAC EPL before placing orders. Not licensed financial advice."
}
If `userHoldings` is empty, return "holdingAdvice": [].
""".trimIndent()
  }

  /**
   * Builds the strict 6-step DSE pre-filter payload before sending any prompt to OpenRouter or Gemini:
   * 1. Uses user's Max Price (BDT) and Pick Count (3, 5, or 7).
   * 2. Filters ONLY stocks where ltp > 0, ltp <= maxPrice (when > 0), volume >= 50,000, tradeCount >= 50.
   * 3. Sorts filtered stocks by highest volume descending and keeps top 20 candidates.
   * 4. Extracts overall market's Top 5 Gainers and Top 5 Losers (by % Change, volume >= 20,000).
   * 5. Reads user's current portfolio holdings (ticker, quantity, avg buy price) with live LTP & net P/L after ~0.70% round-trip fee.
   * 6. Prepares compact 3-object JSON bundle via [buildDseUserPrompt].
   */
  fun buildDsePreFilteredPayload(
    quotes: List<DseMarketQuote>,
    holdings: List<HoldingPosition>,
    maxPriceBdt: Double,
    pickCount: Int,
    syncedAtMillis: Long,
    isFromCache: Boolean,
    isMarketClosed: Boolean,
    sourceLabel: String,
  ): AiDseFilteredPayload {
    val cleanMax = maxPriceBdt.coerceAtLeast(0.0)
    val cleanPicks = pickCount.coerceIn(1, 10)

    val eligible =
      quotes.filter { q ->
        q.ltp > 0.0 &&
          (cleanMax <= 0.0 || q.ltp <= cleanMax) &&
          q.volume >= DSE_CANDIDATE_MIN_VOLUME &&
          q.tradeCount >= DSE_CANDIDATE_MIN_TRADES
      }

    val topCandidates =
      eligible
        .sortedWith(
          compareByDescending<DseMarketQuote> { it.volume }
            .thenByDescending { it.tradeCount }
            .thenBy { it.ticker }
        )
        .take(DSE_CANDIDATE_LIMIT)
        .map { q ->
          AiDseCandidate(
            ticker = q.ticker,
            ltp = round2(q.ltp),
            changePct = round2(q.changePct),
            tradeCount = q.tradeCount,
            volume = q.volume,
          )
        }

    val moverPool =
      quotes.filter { q ->
        q.ltp > 0.0 && q.volume >= DSE_MOVERS_MIN_VOLUME
      }

    val topGainers =
      moverPool
        .sortedWith(
          compareByDescending<DseMarketQuote> { it.changePct }
            .thenByDescending { it.volume }
        )
        .take(DSE_MOVERS_LIMIT)
        .map { q ->
          AiDseCandidate(
            ticker = q.ticker,
            ltp = round2(q.ltp),
            changePct = round2(q.changePct),
            tradeCount = q.tradeCount,
            volume = q.volume,
          )
        }

    val topLosers =
      moverPool
        .sortedWith(
          compareBy<DseMarketQuote> { it.changePct }
            .thenByDescending { it.volume }
        )
        .take(DSE_MOVERS_LIMIT)
        .map { q ->
          AiDseCandidate(
            ticker = q.ticker,
            ltp = round2(q.ltp),
            changePct = round2(q.changePct),
            tradeCount = q.tradeCount,
            volume = q.volume,
          )
        }

    val quotesByTicker = quotes.associateBy { it.ticker.uppercase(Locale.US) }
    val holdingSnapshots =
      holdings.map { h ->
        val ticker = h.symbol.trim().uppercase(Locale.US)
        val liveLtp = quotesByTicker[ticker]?.ltp?.takeIf { it > 0.0 } ?: h.effectivePrice
        val buyCostGross = h.sharesHeld * h.avgBuyPrice
        val buyFee = buyCostGross * BRAC_EPL_SIDE_COMMISSION_RATE
        val sellProceedsGross = h.sharesHeld * liveLtp
        val sellFee = sellProceedsGross * BRAC_EPL_SIDE_COMMISSION_RATE
        val totalCostNet = buyCostGross + buyFee
        val netPnL =
          if (liveLtp > 0.0 && h.sharesHeld > 0.0 && h.avgBuyPrice > 0.0) {
            (sellProceedsGross - sellFee) - totalCostNet
          } else {
            0.0
          }
        val netPnLPct =
          if (totalCostNet > 0.0 && liveLtp > 0.0) (netPnL / totalCostNet) * 100.0 else 0.0
        AiDseHoldingSnapshot(
          ticker = ticker,
          quantity = round2(h.sharesHeld),
          avgBuyPrice = round2(h.avgBuyPrice),
          ltp = round2(liveLtp),
          netPnLAfterCommission = round2(netPnL),
          netPnLPctAfterCommission = round2(netPnLPct),
        )
      }

    return AiDseFilteredPayload(
      maxPriceBdt = cleanMax,
      pickCount = cleanPicks,
      topCandidates = topCandidates,
      topGainers = topGainers,
      topLosers = topLosers,
      userHoldings = holdingSnapshots,
      totalScanned = quotes.size,
      eligibleCount = eligible.size,
      syncedAtMillis = syncedAtMillis,
      isFromCache = isFromCache,
      isMarketClosed = isMarketClosed,
      sourceLabel = sourceLabel,
    )
  }

  /**
   * Bundles ONLY the three compact JSON objects (topCandidates, marketMovers, userHoldings)
   * into the user prompt sent to OpenRouter / Gemini / other providers.
   */
  fun buildDseUserPrompt(payload: AiDseFilteredPayload): String {
    val candidatesJson =
      payload.topCandidates.map { c ->
        linkedMapOf<String, Any?>(
          "ticker" to c.ticker,
          "ltp" to c.ltp,
          "changePct" to c.changePct,
          "tradeCount" to c.tradeCount,
          "volume" to c.volume,
        )
      }

    val moversJson =
      linkedMapOf<String, Any?>(
        "topGainers" to
          payload.topGainers.map { g ->
            linkedMapOf<String, Any?>(
              "ticker" to g.ticker,
              "ltp" to g.ltp,
              "changePct" to g.changePct,
              "volume" to g.volume,
            )
          },
        "topLosers" to
          payload.topLosers.map { l ->
            linkedMapOf<String, Any?>(
              "ticker" to l.ticker,
              "ltp" to l.ltp,
              "changePct" to l.changePct,
              "volume" to l.volume,
            )
          },
      )

    val holdingsJson =
      payload.userHoldings.map { h ->
        linkedMapOf<String, Any?>(
          "ticker" to h.ticker,
          "quantity" to h.quantity,
          "avgBuyPrice" to h.avgBuyPrice,
          "ltp" to h.ltp,
          "netPnLAfterCommission" to h.netPnLAfterCommission,
          "netPnLPctAfterCommission" to h.netPnLPctAfterCommission,
        )
      }

    return buildString {
      appendLine("topCandidates = ${SimpleJson.encode(candidatesJson)}")
      appendLine("marketMovers = ${SimpleJson.encode(moversJson)}")
      appendLine("userHoldings = ${SimpleJson.encode(holdingsJson)}")
    }.trim()
  }

  private fun round2(value: Double): Double =
    if (value.isNaN() || value.isInfinite()) 0.0 else round(value * 100.0) / 100.0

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
      sb.appendLine(
        "No local catalog quotes are synced for ${prefs.selectedMarketCode} yet. " +
          "Still provide up to ${prefs.maxBuySuggestions} well-known, liquid, fundamentally strong ${prefs.selectedMarketCode} research watchlist stocks in buySuggestions, " +
          "analyzing estimated P/E ratio, EPS, growth outlook, dividend yield, sector, and risks. " +
          "Set currentPrice to 0.0 and mention clearly in marketOutlook & whyMatchesPriceRange that syncing ${prefs.selectedMarketCode} in Settings unlocks live quotes."
      )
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
    sb.appendLine("Task checklist: (1) Return up to ${prefs.maxBuySuggestions} buySuggestions with peRatio, eps, growthOutlook, dividendYield, targetPrice, and stopLoss. (2) Return one holdingAdvice entry for EVERY holding listed above (${holdingContexts.size} holdings) telling the user whether to SELL/TRIM, HOLD, or ADD with fundamentalSummary. (3) Return ONLY valid JSON with no trailing commas.")
    return sb.toString()
  }

  fun stripReasoningAndFences(raw: String): String {
    var cleaned = raw.trim()
    cleaned = cleaned.replace(Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE), "").trim()
    cleaned = cleaned.replace(Regex("^```(?:json)?\\s*", RegexOption.IGNORE_CASE), "")
    cleaned = cleaned.replace(Regex("\\s*```$"), "").trim()
    val startIdx = cleaned.indexOf('{')
    val endIdx = cleaned.lastIndexOf('}')
    val slice =
      if (startIdx >= 0 && endIdx > startIdx) {
        cleaned.substring(startIdx, endIdx + 1)
      } else {
        cleaned
      }
    return removeTrailingCommas(slice)
  }

  private fun removeTrailingCommas(json: String): String {
    val sb = StringBuilder(json.length)
    var inString = false
    var escaped = false
    var i = 0
    while (i < json.length) {
      val ch = json[i]
      if (inString) {
        sb.append(ch)
        if (escaped) {
          escaped = false
        } else if (ch == '\\') {
          escaped = true
        } else if (ch == '"') {
          inString = false
        }
        i++
        continue
      }
      if (ch == '"') {
        inString = true
        sb.append(ch)
        i++
        continue
      }
      if (ch == ',') {
        var j = i + 1
        while (j < json.length && json[j].isWhitespace()) j++
        if (j < json.length && (json[j] == '}' || json[j] == ']')) {
          // Drop trailing comma before closing bracket/brace
          i++
          continue
        }
      }
      sb.append(ch)
      i++
    }
    return sb.toString()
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

    val briefHeadline =
      parsedMap.strAny("briefHeadline", "brief_headline", "headline").ifBlank {
        "${prefs.selectedMarketCode} AI Brief ($priceRangeLabel)"
      }.take(120)

    val briefBullets =
      parsedMap.listAny("briefBullets", "brief_bullets", "bullets")
        ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
        ?.take(5)
        .orEmpty()

    val buySuggestions =
      parsedMap.listAny(
          "buySuggestions",
          "buy_suggestions",
          "topSuggestedStocks",
          "top_suggested_stocks",
          "buys",
          "recommendations",
        )
        ?.mapNotNull { entry ->
          val m = entry as? Map<*, *> ?: return@mapNotNull null
          val symbol = m.strAny("symbol", "ticker").uppercase(Locale.US)
          if (symbol.isBlank()) return@mapNotNull null
          val catalogMatch = catalogBySymbol[symbol]
          val reportedPrice = m.doubleAny("currentPrice", "current_price", "ltp", "price", fallback = 0.0)
          val verifiedPrice = catalogMatch?.resolvedPrice ?: reportedPrice
          val defaultMetaLine =
            if (catalogMatch != null) {
              val volPart = catalogMatch.volume?.let { " | Vol: $it" }.orEmpty()
              "LTP: $sym${formatNum(verifiedPrice)} | Chg: ${String.format(Locale.US, "%+.2f%%", catalogMatch.changePct)}$volPart"
            } else {
              ""
            }
          AiBuySuggestion(
            symbol = symbol,
            companyName = m.strAny("companyName", "company_name", "name").ifBlank { catalogMatch?.companyName ?: symbol },
            exchangeCode = m.strAny("exchangeCode", "exchange_code", "exchange", "market").ifBlank { catalogMatch?.exchangeCode ?: prefs.selectedMarketCode },
            currentPrice = verifiedPrice,
            suggestedEntryRange = m.strAny("suggestedEntryRange", "suggested_entry_range", "entryRange", "entry_range").ifBlank {
              if (verifiedPrice > 0.0) "$sym${formatNum(verifiedPrice)}" else priceRangeLabel
            },
            targetPrice = m.strAny("targetPrice", "target_price", "target"),
            stopLoss = m.strAny("stopLoss", "stop_loss"),
            sector = m.strAny("sector").ifBlank { catalogMatch?.sector.orEmpty() },
            category = m.strAny("category").ifBlank { catalogMatch?.shareCategory.orEmpty() },
            confidence = m.strAny("confidence").ifBlank { "Medium" },
            convictionScore = m.intAny("convictionScore", "conviction_score", "score", fallback = 65).coerceIn(1, 100),
            whyMatchesPriceRange = m.strAny("whyMatchesPriceRange", "why_matches_price_range", "fit").ifBlank { defaultMetaLine },
            thesis = m.strAny("thesis", "whyItStandsOut", "reason", "rationale"),
            risks = m.strAny("risks", "risk", "keyRisk", "key_risk", "circuitWarning"),
            peRatio = m.strAny("peRatio", "pe_ratio", "pe"),
            eps = m.strAny("eps", "EPS"),
            growthOutlook = m.strAny("growthOutlook", "growth_outlook", "growth"),
            dividendYield = m.strAny("dividendYield", "dividend_yield", "dividend"),
          )
        }
        ?.take(prefs.maxBuySuggestions)
        .orEmpty()

    val holdingAdvice =
      parsedMap.listAny(
          "holdingAdvice",
          "holding_advice",
          "dailyHoldingsActionPlan",
          "daily_holdings_action_plan",
          "holdings",
          "sellWatch",
          "sell_watch",
        )
        ?.mapNotNull { entry ->
          val m = entry as? Map<*, *> ?: return@mapNotNull null
          val symbol = m.strAny("symbol", "ticker").uppercase(Locale.US)
          if (symbol.isBlank()) return@mapNotNull null
          val matchedHolding = holdingsBySymbol[symbol]
          val catalogMatch = catalogBySymbol[symbol]
          val resolvedCurrentPrice =
            catalogMatch?.resolvedPrice ?: matchedHolding?.effectivePrice ?: 0.0
          val avgCost = matchedHolding?.avgBuyPrice ?: 0.0
          val shares = matchedHolding?.sharesHeld ?: 0.0
          val netPnLPct =
            if (avgCost > 0.0 && resolvedCurrentPrice > 0.0) {
              val netBuy = avgCost * (1.0 + BRAC_EPL_SIDE_COMMISSION_RATE)
              val netSell = resolvedCurrentPrice * (1.0 - BRAC_EPL_SIDE_COMMISSION_RATE)
              ((netSell - netBuy) / netBuy) * 100.0
            } else {
              matchedHolding?.unrealizedPnLPct ?: 0.0
            }
          AiHoldingAdvice(
            symbol = symbol,
            exchangeCode = m.strAny("exchangeCode", "exchange_code", "exchange", "market").ifBlank { matchedHolding?.marketType ?: prefs.selectedMarketCode },
            sharesHeld = shares,
            avgCostPrice = avgCost,
            currentPrice = resolvedCurrentPrice,
            unrealizedPnLPct = round2(netPnLPct),
            recommendation = m.strAny("recommendation", "action", "label", "verdict").ifBlank { "HOLD" }.uppercase(Locale.US),
            urgency = m.strAny("urgency", "priority").ifBlank { "LOW" }.uppercase(Locale.US),
            targetExitPrice = m.strAny("targetExitPrice", "target_exit_price", "targetPrice", "target_price"),
            stopLossPrice = m.strAny("stopLossPrice", "stop_loss_price", "stopLoss", "stop_loss"),
            confidence = m.strAny("confidence").ifBlank { "Medium" },
            historicalPattern = m.strAny("historicalPattern", "historical_pattern"),
            rationale = m.strAny("rationale", "reason"),
            keyRisk = m.strAny("keyRisk", "key_risk", "risk"),
            fundamentalSummary = m.strAny("fundamentalSummary", "fundamental_summary", "netPnLNote", "fundamentals"),
          )
        }
        .orEmpty()

    val marketPulse = parsedMap.strAny("marketPulse", "market_pulse")
    val marketOutlook = parsedMap.strAny("marketOutlook", "market_outlook", "outlook").ifBlank { marketPulse }
    val disclaimer = parsedMap.strAny("disclaimer").ifBlank { DEFAULT_DISCLAIMER }

    return AiAnalysisReport(
      generatedAtMillis = nowMillis,
      providerLabel = providerLabel,
      modelId = modelId,
      marketCode = prefs.selectedMarketCode,
      priceRangeLabel = priceRangeLabel,
      currencySymbol = sym,
      marketOutlook = marketOutlook,
      portfolioHealthSummary = parsedMap.strAny("portfolioHealthSummary", "portfolio_health_summary", "portfolioHealth"),
      lessonsFromHistory = parsedMap.strAny("lessonsFromHistory", "lessons_from_history", "lessons"),
      briefHeadline = briefHeadline,
      briefBullets = briefBullets,
      buySuggestions = buySuggestions,
      holdingAdvice = holdingAdvice,
      disclaimer = disclaimer,
      analyzedStocksCount = analyzedStocksCount,
      analyzedHoldingsCount = analyzedHoldingsCount,
      historyBarsAnalyzed = historyBarsAnalyzed,
      marketPulse = marketPulse.ifBlank { marketOutlook },
    )
  }

  private fun formatNum(value: Double): String = String.format(Locale.US, "%.2f", value)

  private fun formatQty(value: Double): String =
    if (value % 1.0 == 0.0) String.format(Locale.US, "%.0f", value)
    else String.format(Locale.US, "%.2f", value)

  private fun Map<*, *>.strAny(vararg keys: String): String {
    for (k in keys) {
      val v = this[k]
      if (v is String && v.isNotBlank()) return v.trim()
      if (v is Number) return v.toString()
    }
    return ""
  }

  private fun Map<*, *>.listAny(vararg keys: String): List<*>? {
    for (k in keys) {
      val v = this[k] as? List<*>
      if (v != null) return v
    }
    return null
  }

  private fun Map<*, *>.doubleAny(vararg keys: String, fallback: Double): Double {
    for (k in keys) {
      when (val v = this[k]) {
        is Number -> return v.toDouble()
        is String -> v.trim().replace(",", "").toDoubleOrNull()?.let { return it }
      }
    }
    return fallback
  }

  private fun Map<*, *>.intAny(vararg keys: String, fallback: Int): Int {
    for (k in keys) {
      when (val v = this[k]) {
        is Number -> return v.toInt()
        is String -> v.trim().replace("%", "").toDoubleOrNull()?.toInt()?.let { return it }
      }
    }
    return fallback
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
