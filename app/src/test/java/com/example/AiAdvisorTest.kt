package com.example

import com.example.ai.AiAdvisorService
import com.example.ai.AiClient
import com.example.ai.AiHorizon
import com.example.ai.AiKeyStore
import com.example.ai.AiPreferences
import com.example.ai.AiPromptEngine
import com.example.ai.AiProviderConfig
import com.example.ai.AiProviderType
import com.example.ai.AiRiskProfile
import com.example.model.HistoricalPriceBar
import com.example.model.HoldingPosition
import com.example.model.LedgerRecord
import com.example.model.PortfolioAnalytics
import com.example.model.RecordType
import com.example.model.SecurityType
import com.example.model.StockCatalogItem
import com.example.notification.MarketBriefNotificationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiAdvisorTest {

  private fun sampleStock(
    symbol: String,
    price: Double,
    category: String = "A",
    turnover: Double = 100000.0,
    exchange: String = "DSE",
  ) = StockCatalogItem(
    catalogId = "${exchange}_$symbol",
    exchangeCode = exchange,
    symbol = symbol,
    companyName = "$symbol Ltd.",
    shareCategory = category,
    lastPrice = price,
    changePct = 1.5,
    updatedAtMillis = 1000L,
    securityType = SecurityType.EQUITY,
    sector = "Pharma",
    ltp = price,
    volume = 50000L,
    turnover = turnover,
  )

  @Test
  fun validateEndpointUrl_enforcesHttpsForRemoteAndAllowsLocalhost() {
    assertTrue(AiClient.validateEndpointUrl("https://openrouter.ai/api/v1").isSuccess)
    assertTrue(AiClient.validateEndpointUrl("http://localhost:11434/v1").isSuccess)
    assertTrue(AiClient.validateEndpointUrl("http://127.0.0.1:1234/v1").isSuccess)
    assertTrue(AiClient.validateEndpointUrl("http://remote-ai.example.com/v1").isFailure)
    assertTrue(AiClient.validateEndpointUrl("ftp://openrouter.ai/api/v1").isFailure)
  }

  @Test
  fun buildChatUrl_buildsProviderEndpointsWithoutQueryStringKeys() {
    val gemini =
      AiProviderConfig(
        id = "g1",
        providerType = AiProviderType.GEMINI,
        displayName = "Gemini",
        modelId = "gemini-2.5-flash",
      )
    val geminiUrl = AiClient.buildChatUrl(gemini).getOrThrow()
    assertEquals(
      "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent",
      geminiUrl,
    )
    assertFalse(geminiUrl.contains("key="))

    val openRouter =
      AiProviderConfig(
        id = "o1",
        providerType = AiProviderType.OPENROUTER,
        displayName = "OR",
        modelId = "meta-llama/llama-3.3-70b-instruct:free",
      )
    assertEquals(
      "https://openrouter.ai/api/v1/chat/completions",
      AiClient.buildChatUrl(openRouter).getOrThrow(),
    )

    val claude =
      AiProviderConfig(
        id = "c1",
        providerType = AiProviderType.CLAUDE,
        displayName = "Claude",
        modelId = "claude-sonnet-4-20250514",
      )
    assertEquals("https://api.anthropic.com/v1/messages", AiClient.buildChatUrl(claude).getOrThrow())
  }

  @Test
  fun extractCompletionText_parsesOpenAiGeminiAndClaudeShapes() {
    val openAiJson =
      """{"choices":[{"message":{"content":"{\"briefHeadline\":\"Top pick\"}"}}]}"""
    assertEquals(
      """{"briefHeadline":"Top pick"}""",
      AiClient.extractCompletionText(AiProviderType.OPENROUTER, openAiJson),
    )

    val geminiJson =
      """{"candidates":[{"content":{"parts":[{"text":"OK"}]}}]}"""
    assertEquals("OK", AiClient.extractCompletionText(AiProviderType.GEMINI, geminiJson))

    val claudeJson =
      """{"content":[{"type":"text","text":"Hello from Claude"}]}"""
    assertEquals("Hello from Claude", AiClient.extractCompletionText(AiProviderType.CLAUDE, claudeJson))
  }

  @Test
  fun filterCandidatesForPriceRange_prefersCategoryAAndWidensWhenEmpty() {
    val catalog =
      listOf(
        sampleStock("LOWZ", 45.0, category = "Z", turnover = 500000.0),
        sampleStock("GOODA", 80.0, category = "A", turnover = 200000.0),
        sampleStock("MIDB", 60.0, category = "B", turnover = 300000.0),
        sampleStock("HIGHP", 450.0, category = "A", turnover = 900000.0),
      )

    val (inRange, widened) = AiPromptEngine.filterCandidatesForPriceRange(catalog, 30.0, 120.0)
    assertFalse(widened)
    assertEquals(3, inRange.size)
    assertEquals("GOODA", inRange.first().symbol)

    val (fallback, wasWidened) = AiPromptEngine.filterCandidatesForPriceRange(catalog, 900.0, 1200.0)
    assertTrue(wasWidened)
    assertEquals("HIGHP", fallback.first().symbol)
  }

  @Test
  fun buildSystemPrompt_includesMarketCategoryRulesAndUserPreferences() {
    val prefs =
      AiPreferences(
        selectedMarketCode = "DSE",
        minPricePerShare = 40.0,
        maxPricePerShare = 120.0,
        riskProfile = AiRiskProfile.CONSERVATIVE,
        horizon = AiHorizon.LONG_TERM,
      )
    val prompt = AiPromptEngine.buildSystemPrompt("৳", prefs)
    assertTrue(prompt.contains("DSE"))
    assertTrue(prompt.contains("৳40.00 to ৳120.00"))
    assertTrue(prompt.contains("Category A"))
    assertTrue(prompt.contains("Category Z"))
    assertTrue(prompt.contains("STRONG SELL"))
    assertTrue(prompt.contains("buySuggestions"))
    assertTrue(prompt.contains("holdingAdvice"))
  }

  @Test
  fun summarizePriceBars_andBuildHoldingHistoryContexts_computeTrendAndTrades() {
    val bars =
      listOf(
        HistoricalPriceBar("h3", "s1", "DSE", "GP", "2026-12-22", closePrice = 110.0, volume = 12000),
        HistoricalPriceBar("h2", "s1", "DSE", "GP", "2026-12-21", closePrice = 105.0, volume = 10000),
        HistoricalPriceBar("h1", "s1", "DSE", "GP", "2026-12-20", closePrice = 100.0, volume = 8000),
      )
    val holding =
      HoldingPosition(
        key = "DSE:GP",
        symbol = "GP",
        marketType = "DSE",
        shareCategory = "A",
        sharesHeld = 10.0,
        avgBuyPrice = 95.0,
        totalCostBasis = 950.0,
        totalBuyFees = 5.0,
        totalSellFees = 0.0,
        latestTradePrice = 95.0,
        manualCurrentPrice = 110.0,
        effectivePrice = 110.0,
        marketValue = 1100.0,
        unrealizedPnL = 150.0,
        unrealizedPnLPct = 15.79,
        realizedPnL = 0.0,
      )
    val records =
      listOf(
        LedgerRecord(
          id = "r1",
          type = RecordType.BUY.name,
          marketType = "DSE",
          symbol = "GP",
          quantity = 10.0,
          pricePerShare = 95.0,
          tradeTimestampMillis = 1_700_000_000_000L,
        )
      )

    val contexts =
      AiPromptEngine.buildHoldingHistoryContexts(
        holdings = listOf(holding),
        allRecords = records,
        historyByKey = mapOf("DSE:GP" to bars),
        nowMillis = 1_700_000_000_000L + 86_400_000L * 10L,
      )
    assertEquals(1, contexts.size)
    assertEquals(10L, contexts[0].holdingDays)
    assertTrue(contexts[0].buyTradesSummary.contains("BUY 10 @ 95.00"))
    assertTrue(contexts[0].priceBarsSummary.contains("chg=+10.00%"))
  }

  @Test
  fun parseAnalysisReport_stripsThinkTagsAndFencesAndSyncsDailyBrief() {
    val raw =
      """
      <think>Checking liquidity and DSE category A quality...</think>
      ```json
      {
        "briefHeadline": "DSE Buy: SQURPHARMA • Trim XYZ",
        "briefBullets": ["SQURPHARMA fits 40-120 band", "Trim XYZ after +22% run"],
        "marketOutlook": "Steady demand in pharma leaders.",
        "portfolioHealthSummary": "Balanced cash buffer.",
        "lessonsFromHistory": "Avoid chasing Z-category spikes.",
        "buySuggestions": [
          {
            "symbol": "SQURPHARMA",
            "companyName": "Square Pharma",
            "exchangeCode": "DSE",
            "currentPrice": 999.0,
            "suggestedEntryRange": "৳80 - ৳92",
            "targetPrice": "৳112",
            "stopLoss": "৳76",
            "sector": "Pharma",
            "category": "A",
            "confidence": "High",
            "convictionScore": 84,
            "whyMatchesPriceRange": "Inside requested ৳40-৳120 band",
            "thesis": "Strong turnover and Category A governance",
            "risks": "Sector rotation"
          }
        ],
        "holdingAdvice": [
          {
            "symbol": "XYZ",
            "exchangeCode": "DSE",
            "recommendation": "SELL / TRIM",
            "urgency": "HIGH",
            "targetExitPrice": "৳120",
            "stopLossPrice": "৳98",
            "confidence": "Medium",
            "historicalPattern": "Extended above SMA10",
            "rationale": "Lock in partial profits",
            "keyRisk": "Pullback risk"
          }
        ]
      }
      ```
      """.trimIndent()

    val catalogStock = sampleStock("SQURPHARMA", 88.5)
    val prefs = AiPreferences(selectedMarketCode = "DSE", minPricePerShare = 40.0, maxPricePerShare = 120.0)
    val report =
      AiPromptEngine.parseAnalysisReport(
        rawText = raw,
        providerLabel = "OpenRouter",
        modelId = "deepseek/deepseek-r1:free",
        prefs = prefs,
        currencySymbol = "৳",
        catalogBySymbol = mapOf("SQURPHARMA" to catalogStock),
        holdingsBySymbol = emptyMap(),
        analyzedStocksCount = 12,
        analyzedHoldingsCount = 1,
        historyBarsAnalyzed = 30,
      )

    assertEquals("DSE Buy: SQURPHARMA • Trim XYZ", report.briefHeadline)
    assertEquals(1, report.buySuggestions.size)
    // Verifies catalog price overrides hallucinated AI price
    assertEquals(88.5, report.buySuggestions.first().currentPrice, 0.001)
    assertTrue(report.holdingAdvice.first().isSellSignal)

    val section = AiAdvisorService.formatBriefSection(report)
    assertTrue(section.contains("AI Buy Ideas: SQURPHARMA (৳88.50)"))
    assertTrue(section.contains("AI Sell Watch: SELL / TRIM XYZ"))

    val (_, briefBody) =
      MarketBriefNotificationManager.formatProfitLossBrief(
        analytics = PortfolioAnalytics(totalEquity = 5000.0, cashBalance = 5000.0, buyingPower = 5000.0),
        currencySymbol = "৳",
        appName = "LedgeX",
        aiReport = report,
      )
    assertTrue(briefBody.contains("AI Brief (DSE ৳40.00 – ৳120.00)"))
    assertTrue(briefBody.contains("AI Buy Ideas: SQURPHARMA"))
  }

  @Test
  fun parseAnalysisReport_handlesPlainTextFallbackGracefully() {
    val report =
      AiPromptEngine.parseAnalysisReport(
        rawText = "Hold your current banks and watch volume on DSE.",
        providerLabel = "OpenAI",
        modelId = "gpt-4o-mini",
        prefs = AiPreferences(selectedMarketCode = "DSE"),
        currencySymbol = "৳",
        catalogBySymbol = emptyMap(),
        holdingsBySymbol = emptyMap(),
        analyzedStocksCount = 0,
        analyzedHoldingsCount = 0,
        historyBarsAnalyzed = 0,
      )
    assertNotNull(report.briefHeadline)
    assertTrue(report.rawFallbackText.contains("Hold your current banks"))
    assertTrue(report.buySuggestions.isEmpty())
  }

  @Test
  fun maskApiKey_hidesMiddleSecretCharacters() {
    assertEquals("sk-o••••1234", AiKeyStore.maskApiKey("sk-or-v1-secret-1234"))
    assertEquals("••••34", AiKeyStore.maskApiKey("1234"))
    assertEquals("Not set", AiKeyStore.maskApiKey(""))
  }

  @Test
  fun multiProviderBatch_computesConsensusBuysAndSells() {
    val makeBuy = { sym: String ->
      com.example.ai.AiBuySuggestion(
        symbol = sym,
        companyName = sym,
        exchangeCode = "DSE",
        currentPrice = 100.0,
        suggestedEntryRange = "95-102",
        targetPrice = "120",
        stopLoss = "90",
        sector = "Pharma",
        category = "A",
        confidence = "High",
        convictionScore = 80,
        whyMatchesPriceRange = "Fits range",
        thesis = "Solid",
        risks = "Low",
      )
    }
    val makeAdvice = { sym: String, rec: String ->
      com.example.ai.AiHoldingAdvice(
        symbol = sym,
        exchangeCode = "DSE",
        sharesHeld = 10.0,
        avgCostPrice = 90.0,
        currentPrice = 105.0,
        unrealizedPnLPct = 16.6,
        recommendation = rec,
        urgency = "HIGH",
        targetExitPrice = "110",
        stopLossPrice = "95",
        confidence = "High",
        historicalPattern = "Breakout",
        rationale = "Review",
        keyRisk = "Pullback",
      )
    }
    val makeReport = { label: String, buys: List<String>, advice: List<Pair<String, String>> ->
      com.example.ai.AiAnalysisReport(
        generatedAtMillis = 1L,
        providerLabel = label,
        modelId = "m1",
        marketCode = "DSE",
        priceRangeLabel = "৳20–৳150",
        currencySymbol = "৳",
        marketOutlook = "",
        portfolioHealthSummary = "",
        lessonsFromHistory = "",
        briefHeadline = "Head",
        briefBullets = emptyList(),
        buySuggestions = buys.map(makeBuy),
        holdingAdvice = advice.map { makeAdvice(it.first, it.second) },
        disclaimer = "Edu",
        analyzedStocksCount = 10,
        analyzedHoldingsCount = 2,
        historyBarsAnalyzed = 30,
      )
    }

    val batch =
      com.example.ai.AiMultiProviderBatch(
        batchId = "b1",
        createdAtMillis = 1L,
        marketCode = "DSE",
        priceRangeLabel = "৳20–৳150",
        results =
          listOf(
            com.example.ai.AiProviderRunResult(
              providerId = "p1",
              providerLabel = "OpenRouter",
              modelId = "llama",
              report = makeReport("OpenRouter", listOf("GP", "SQURPHARMA"), listOf("XYZ" to "SELL", "ABC" to "HOLD")),
            ),
            com.example.ai.AiProviderRunResult(
              providerId = "p2",
              providerLabel = "Gemini",
              modelId = "gemini-2.5-flash",
              report = makeReport("Gemini", listOf("gp", "BATBC"), listOf("XYZ" to "TRIM", "ABC" to "HOLD")),
            ),
            com.example.ai.AiProviderRunResult(
              providerId = "p3",
              providerLabel = "OpenAI",
              modelId = "gpt-4o-mini",
              report = null,
              errorMessage = "HTTP 429",
            ),
          ),
      )

    assertEquals(2, batch.successfulResults.size)
    assertEquals(mapOf("GP" to 2), batch.consensusBuySymbols)
    assertEquals(mapOf("XYZ" to 2), batch.consensusSellSymbols)

    val primary = batch.successfulResults.first().report!!
    val briefSection = AiAdvisorService.formatBriefSection(primary, batch)
    assertTrue(briefSection.contains("2 AIs"))
    assertTrue(briefSection.contains("AI Consensus Buys: GP (2/2)"))
    assertTrue(briefSection.contains("AI Consensus Sell Watch: XYZ (2/2)"))

    val (_, fullBody) =
      MarketBriefNotificationManager.formatProfitLossBrief(
        analytics = PortfolioAnalytics(totalEquity = 10000.0, cashBalance = 5000.0, buyingPower = 5000.0),
        currencySymbol = "৳",
        appName = "LedgeX",
        aiReport = primary,
        aiBatch = batch,
      )
    assertTrue(fullBody.contains("AI Consensus Buys: GP (2/2)"))
    assertTrue(fullBody.contains("AI Consensus Sell Watch: XYZ (2/2)"))
  }
}
