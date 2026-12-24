package com.example

import com.example.ai.AiAdvisorService
import com.example.ai.AiAnalysisReport
import com.example.ai.AiBuySuggestion
import com.example.ai.AiClient
import com.example.ai.AiHoldingAdvice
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
    assertTrue(prompt.contains("BRAC EPL"))
    assertTrue(prompt.contains("10:00 AM – 2:20 PM"))
    assertTrue(prompt.contains("2:20 PM – 2:30 PM"))
    assertTrue(prompt.contains("T+2"))
    assertTrue(prompt.contains("T+3"))
    assertTrue(prompt.contains("0.35%"))
    assertTrue(prompt.contains("0.70%"))
    assertTrue(prompt.contains("TAKE PARTIAL PROFIT"))
    assertTrue(prompt.contains("TRIM / EXIT"))
    assertTrue(prompt.contains("STOP-LOSS ALERT"))
    assertTrue(prompt.contains("topCandidates"))
    assertTrue(prompt.contains("marketMovers"))
    assertTrue(prompt.contains("userHoldings"))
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

  @Test
  fun openRouterDefaultsToFreeRouter() {
    assertEquals("openrouter/free", AiProviderType.OPENROUTER.defaultModel)
    assertEquals("openrouter/free", AiProviderType.OPENROUTER.presetModels.first())
    assertTrue(AiProviderType.OPENROUTER.supportsFreeTier)
  }

  @Test
  fun parseAndFilterOpenRouterModels_detectsFreeAndSupportsSearch() {
    val sampleJson =
      """
      {
        "data": [
          {
            "id": "openai/gpt-4o",
            "name": "OpenAI: GPT-4o",
            "context_length": 128000,
            "pricing": { "prompt": "0.0000025", "completion": "0.00001" }
          },
          {
            "id": "deepseek/deepseek-r1:free",
            "name": "DeepSeek: R1 (free)",
            "context_length": 163840,
            "pricing": { "prompt": "0", "completion": "0" }
          },
          {
            "id": "openrouter/auto",
            "name": "Auto Router",
            "context_length": 2000000,
            "pricing": { "prompt": "-1", "completion": "-1" }
          },
          {
            "id": "qwen/qwen-zero",
            "name": "Qwen Zero Priced",
            "context_length": 32768,
            "pricing": { "prompt": "0.0", "completion": 0 }
          },
          {
            "id": "meta-llama/llama-3.3-70b-instruct:free",
            "name": "Meta: Llama 3.3 70B Instruct (free)",
            "context_length": 131072,
            "pricing": { "prompt": "0", "completion": "0" }
          },
          {
            "id": "deepseek/deepseek-r1:free",
            "name": "Duplicate DeepSeek",
            "context_length": 163840,
            "pricing": { "prompt": "0", "completion": "0" }
          }
        ]
      }
      """.trimIndent()

    val parsed = AiClient.parseOpenRouterModelsJson(sampleJson)
    // openrouter/free is auto-pinned first, deduplicated, free sorted before paid
    assertEquals("openrouter/free", parsed.first().id)
    assertTrue(parsed.first().isFree)
    assertEquals(6, parsed.size)

    val byId = parsed.associateBy { it.id }
    assertTrue(byId["deepseek/deepseek-r1:free"]!!.isFree)
    assertTrue(byId["qwen/qwen-zero"]!!.isFree)
    assertTrue(byId["meta-llama/llama-3.3-70b-instruct:free"]!!.isFree)
    assertEquals(false, byId["openai/gpt-4o"]!!.isFree)
    assertEquals(false, byId["openrouter/auto"]!!.isFree)

    // Free-only filter excludes paid and dynamic-priced routers
    val freeOnly = AiClient.filterOpenRouterModels(parsed, query = "", freeOnly = true)
    assertEquals(4, freeOnly.size)
    assertTrue(freeOnly.all { it.isFree })

    // Search by id or display name (case-insensitive)
    val searchFreeDeepseek = AiClient.filterOpenRouterModels(parsed, query = "DEEPSEEK", freeOnly = true)
    assertEquals(listOf("deepseek/deepseek-r1:free"), searchFreeDeepseek.map { it.id })

    val searchAllGpt = AiClient.filterOpenRouterModels(parsed, query = "gpt-4o", freeOnly = false)
    assertEquals(listOf("openai/gpt-4o"), searchAllGpt.map { it.id })

    val searchFreeGpt = AiClient.filterOpenRouterModels(parsed, query = "gpt-4o", freeOnly = true)
    assertTrue(searchFreeGpt.isEmpty())

    val searchByName = AiClient.filterOpenRouterModels(parsed, query = "zero priced", freeOnly = true)
    assertEquals(listOf("qwen/qwen-zero"), searchByName.map { it.id })

    assertEquals("131k ctx", byId["meta-llama/llama-3.3-70b-instruct:free"]!!.formattedContextLength())
    assertEquals("2M ctx", byId["openrouter/auto"]!!.formattedContextLength())
  }

  @Test
  fun geminiBody_enablesJsonModeAndSkipsThinkingParts() {
    val analysisBody =
      AiClient.buildGeminiBody(
        systemPrompt = "sys",
        userPrompt = "usr",
        maxTokens = 8192,
        expectJson = true,
      )
    assertTrue(analysisBody.contains("\"responseMimeType\":\"application/json\""))
    assertTrue(analysisBody.contains("\"maxOutputTokens\":8192"))

    val pingBody =
      AiClient.buildGeminiBody(
        systemPrompt = "sys",
        userPrompt = "ping",
        maxTokens = 24,
        expectJson = false,
      )
    assertEquals(false, pingBody.contains("responseMimeType"))

    val geminiThinkingResponse =
      """
      {
        "candidates": [
          {
            "content": {
              "parts": [
                { "thought": true, "text": "Let me analyze P/E and EPS {internal scratchpad}..." },
                { "text": "{\"briefHeadline\":\"Top pick GP\",\"buySuggestions\":[]}" }
              ]
            }
          }
        ]
      }
      """.trimIndent()
    val extracted = AiClient.extractCompletionText(AiProviderType.GEMINI, geminiThinkingResponse)
    assertEquals("{\"briefHeadline\":\"Top pick GP\",\"buySuggestions\":[]}", extracted)
  }

  @Test
  fun promptAndParser_includeFundamentalsHandleTrailingCommasAndEmptyCatalog() {
    val prefs =
      AiPreferences(
        selectedMarketCode = "DSE",
        minPricePerShare = 20.0,
        maxPricePerShare = 250.0,
        maxBuySuggestions = 5,
      )
    val sysPrompt = AiPromptEngine.buildSystemPrompt("৳", prefs)
    assertTrue(sysPrompt.contains("BRAC EPL"))
    assertTrue(sysPrompt.contains("0.70%"))
    assertTrue(sysPrompt.contains("T+2"))
    assertTrue(sysPrompt.contains("STOP-LOSS ALERT"))
    assertTrue(sysPrompt.contains("TRIM / EXIT"))
    assertTrue(sysPrompt.contains("order-book depth"))

    val emptyCatalogUserPrompt =
      AiPromptEngine.buildUserPrompt(
        prefs = prefs,
        currencySymbol = "৳",
        analytics = PortfolioAnalytics(totalEquity = 50000.0, cashBalance = 20000.0, buyingPower = 20000.0),
        candidates = emptyList(),
        wasRangeWidened = false,
        totalCatalogCount = 0,
        holdingContexts =
          listOf(
            com.example.ai.HoldingHistoryContext(
              symbol = "XYZ",
              exchangeCode = "DSE",
              category = "Z",
              sharesHeld = 100.0,
              avgBuyPrice = 50.0,
              currentPrice = 35.0,
              unrealizedPnL = -1500.0,
              unrealizedPnLPct = -30.0,
              realizedPnL = 0.0,
              buyTradesSummary = "2026-01-01 BUY 100 @ 50.00",
              sellTradesSummary = "None logged",
              holdingDays = 60L,
              priceBarsSummary = "30 bars: trend=Downtrend",
              barCount = 30,
            )
          ),
        closedPositionsSummary = "",
      )
    assertTrue(emptyCatalogUserPrompt.contains("research watchlist stocks"))
    assertTrue(emptyCatalogUserPrompt.contains("peRatio"))
    assertTrue(emptyCatalogUserPrompt.contains("holdingAdvice entry for EVERY holding"))

    // Response with <think>, markdown fences, snake_case keys, and trailing commas
    val messyJson =
      """
      <think>Checking valuation and trailing comma handling</think>
      ```json
      {
        "brief_headline": "GP looks undervalued; review XYZ",
        "buy_suggestions": [
          {
            "symbol": "GP",
            "company_name": "Grameenphone",
            "current_price": 0.0,
            "pe_ratio": "Est. 11.2x",
            "eps": "Est. ৳24.50",
            "growth_outlook": "Steady telecom cash flows",
            "dividend_yield": "Est. 7.8%",
            "target_price": "৳340",
            "stop_loss": "৳275",
            "conviction_score": 82,
          },
        ],
        "holding_advice": [
          {
            "symbol": "XYZ",
            "recommendation": "SELL / TRIM",
            "urgency": "HIGH",
            "fundamental_summary": "Z-category, weak EPS",
            "rationale": "Down 30% in downtrend with poor governance",
          },
        ],
      }
      ```
      """.trimIndent()

    val report =
      AiPromptEngine.parseAnalysisReport(
        rawText = messyJson,
        providerLabel = "Gemini",
        modelId = "gemini-2.5-flash",
        prefs = prefs,
        currencySymbol = "৳",
        catalogBySymbol = emptyMap(),
        holdingsBySymbol = emptyMap(),
        analyzedStocksCount = 0,
        analyzedHoldingsCount = 1,
        historyBarsAnalyzed = 30,
      )
    assertEquals("GP looks undervalued; review XYZ", report.briefHeadline)
    assertEquals(1, report.buySuggestions.size)
    assertEquals("GP", report.buySuggestions.first().symbol)
    assertEquals("Est. 11.2x", report.buySuggestions.first().peRatio)
    assertEquals("Est. ৳24.50", report.buySuggestions.first().eps)
    assertEquals("Est. 7.8%", report.buySuggestions.first().dividendYield)
    assertEquals("Steady telecom cash flows", report.buySuggestions.first().growthOutlook)
    assertEquals(82, report.buySuggestions.first().convictionScore)

    assertEquals(1, report.holdingAdvice.size)
    assertEquals("XYZ", report.holdingAdvice.first().symbol)
    assertTrue(report.holdingAdvice.first().isSellSignal)
    assertEquals("Z-category, weak EPS", report.holdingAdvice.first().fundamentalSummary)
  }

  @Test
  fun openAiCompatiblePresets_buildValidEndpointsAndLauncherIconsHaveLightDefault() {
    com.example.ai.OPENAI_COMPATIBLE_PRESETS.forEach { preset ->
      val cfg =
        AiProviderConfig(
          id = "test_${preset.label}",
          providerType = AiProviderType.CUSTOM_OPENAI,
          displayName = preset.label,
          modelId = preset.defaultModel,
          customBaseUrl = preset.baseUrl,
        )
      val built = AiClient.buildChatUrl(cfg)
      assertTrue("Expected valid URL for ${preset.label}: ${built.exceptionOrNull()}", built.isSuccess)
      assertTrue(built.getOrThrow().endsWith("/chat/completions"))
      assertEquals(preset.isLocal, AiClient.isLocalHostUrl(preset.baseUrl))
    }

    val lightDefault = com.example.launcher.LauncherIconManager.findOption(null)
    assertEquals(com.example.launcher.LauncherIconManager.DEFAULT_ID, lightDefault.id)
    assertEquals("LedgeX Light", lightDefault.title)
    assertEquals(com.example.R.drawable.ledgex_logo_light_mark, lightDefault.foregroundRes)
    assertEquals(com.example.R.drawable.ic_launcher_background_light, lightDefault.backgroundRes)

    val darkOption = com.example.launcher.LauncherIconManager.findOption("dark_logo")
    assertEquals("dark_logo", darkOption.id)
    assertEquals("LedgeX Dark", darkOption.title)
    assertEquals(com.example.R.drawable.ledgex_logo_dark_mark, darkOption.foregroundRes)
    assertEquals(com.example.R.drawable.ic_launcher_background_dark, darkOption.backgroundRes)
  }

  @Test
  fun dseLiveMarketDataService_parsesHtmlFallbackChainAndMarketHours() {
    val html =
      """
      <html><body>
        <table class="shares-table">
          <thead>
            <tr>
              <th>#</th>
              <th>Trading Code</th>
              <th>LTP*</th>
              <th>% Change</th>
              <th>Trade</th>
              <th>Volume</th>
            </tr>
          </thead>
          <tbody>
            <tr><td>1</td><td><a href="/d/ROBI">ROBI</a></td><td>28.40</td><td>+2.16%</td><td>1,250</td><td>450,000</td></tr>
            <tr><td>2</td><td>BEXIMCO</td><td>115.60</td><td>-1.45%</td><td>840</td><td>120,500</td></tr>
            <tr><td>3</td><td>LOWVOL</td><td>19.00</td><td>+5.00%</td><td>12</td><td>5,000</td></tr>
          </tbody>
        </table>
      </body></html>
      """.trimIndent()

    val quotes = com.example.data.network.DseLiveMarketDataService.parseDseLatestSharePriceHtml(html)
    assertEquals(3, quotes.size)
    val robi = quotes.first { it.ticker == "ROBI" }
    assertEquals(28.40, robi.ltp, 0.001)
    assertEquals(2.16, robi.changePct, 0.001)
    assertEquals(1250, robi.tradeCount)
    assertEquals(450_000L, robi.volume)

    val beximco = quotes.first { it.ticker == "BEXIMCO" }
    assertEquals(-1.45, beximco.changePct, 0.001)

    // Verify AllOrigins encoded URL
    val allOriginsUrl = com.example.data.network.DseLiveMarketDataService.buildAllOriginsUrl()
    assertTrue(allOriginsUrl.startsWith("https://api.allorigins.win/raw?url="))
    assertTrue(allOriginsUrl.contains("https%3A%2F%2Fwww.dse.com.bd%2Fmarkets%2Flatest-share-price%3Fsort%3Dltp"))

    // Verify fallback chain: direct fails -> allOrigins succeeds
    val requestedUrls = mutableListOf<String>()
    val liveFromProxy =
      com.example.data.network.DseLiveMarketDataService.fetchWithFallbackChain(
        nowMillis = 123456L,
        httpGet = { url ->
          requestedUrls.add(url)
          if (url.startsWith("https://api.allorigins.win/raw?url=")) Result.success(html)
          else Result.failure(IllegalStateException("Network blocked"))
        },
      )
    assertEquals(2, requestedUrls.size)
    assertEquals(com.example.data.network.DseMarketSyncSource.ALL_ORIGINS, liveFromProxy.source)
    assertFalse(liveFromProxy.isFromCache)
    assertEquals(3, liveFromProxy.quotes.size)
    assertEquals(123456L, liveFromProxy.syncedAtMillis)

    // Verify fallback chain: all live attempts fail -> returns cached snapshot with timestamp
    val cachedSnapshot =
      com.example.data.network.DseLiveMarketSnapshot(
        quotes = listOf(com.example.data.network.DseMarketQuote("ROBI", 27.9, 1.0, 400, 90_000L)),
        syncedAtMillis = 999L,
        source = com.example.data.network.DseMarketSyncSource.CACHE,
        isFromCache = true,
      )
    val offlineFallback =
      com.example.data.network.DseLiveMarketDataService.fetchWithFallbackChain(
        cachedFallback = cachedSnapshot,
        httpGet = { Result.failure(IllegalStateException("Offline")) },
      )
    assertTrue(offlineFallback.isFromCache)
    assertEquals(com.example.data.network.DseMarketSyncSource.CACHE, offlineFallback.source)
    assertEquals(999L, offlineFallback.syncedAtMillis)
    assertEquals(1, offlineFallback.quotes.size)

    // Verify BST market hours (Sun-Thu 10:00 AM - 2:30 PM BST) — Dec 20 2026 is Sunday, Dec 24 is Thursday, Dec 25 is Friday
    val tz = java.util.TimeZone.getTimeZone("Asia/Dhaka")
    val cal = java.util.Calendar.getInstance(tz)
    cal.set(2026, java.util.Calendar.DECEMBER, 20, 10, 30, 0)
    assertTrue(com.example.data.network.DseLiveMarketDataService.getDseMarketStatus(cal.timeInMillis).isOpen)
    cal.set(2026, java.util.Calendar.DECEMBER, 24, 14, 25, 0)
    val closing = com.example.data.network.DseLiveMarketDataService.getDseMarketStatus(cal.timeInMillis)
    assertTrue(closing.isOpen)
    assertTrue(closing.isClosingSession)
    cal.set(2026, java.util.Calendar.DECEMBER, 24, 14, 35, 0)
    assertFalse(com.example.data.network.DseLiveMarketDataService.getDseMarketStatus(cal.timeInMillis).isOpen)
    cal.set(2026, java.util.Calendar.DECEMBER, 25, 11, 0, 0)
    assertFalse(com.example.data.network.DseLiveMarketDataService.getDseMarketStatus(cal.timeInMillis).isOpen)
  }

  @Test
  fun dsePreFilter_enforcesLiquidityPriceTop20MoversCommissionAndCompactJson() {
    val quotes = buildList {
      // 25 liquid candidates under 50 BDT (volumes 100k..124k)
      for (i in 1..25) {
        add(
          com.example.data.network.DseMarketQuote(
            ticker = "STK$i",
            ltp = 20.0 + (i % 25),
            changePct = (i - 10) * 0.5,
            tradeCount = 100 + i,
            volume = 100_000L + i * 1_000L,
          )
        )
      }
      // Excluded: price > maxPrice (50)
      add(com.example.data.network.DseMarketQuote("EXPENSIVE", 95.0, 9.5, 500, 300_000L))
      // Excluded: volume < 50k (but >= 20k so eligible for movers!)
      add(com.example.data.network.DseMarketQuote("MIDMOVER", 35.0, -8.8, 200, 30_000L))
      // Excluded: trades < 50
      add(com.example.data.network.DseMarketQuote("FEWTRADES", 30.0, 1.0, 40, 80_000L))
      // Excluded: ltp == 0
      add(com.example.data.network.DseMarketQuote("HALTED", 0.0, 0.0, 100, 90_000L))
    }

    val holdings =
      listOf(
        HoldingPosition(
          key = "DSE:STK25",
          symbol = "STK25",
          marketType = "DSE",
          shareCategory = "A",
          sharesHeld = 100.0,
          avgBuyPrice = 40.0,
          totalCostBasis = 4000.0,
          totalBuyFees = 0.0,
          totalSellFees = 0.0,
          latestTradePrice = 40.0,
          manualCurrentPrice = 40.0,
          effectivePrice = 40.0,
          marketValue = 4000.0,
          unrealizedPnL = 0.0,
          unrealizedPnLPct = 0.0,
          realizedPnL = 0.0,
        )
      )

    val payload =
      AiPromptEngine.buildDsePreFilteredPayload(
        quotes = quotes,
        holdings = holdings,
        maxPriceBdt = 50.0,
        pickCount = 5,
        syncedAtMillis = 555_000L,
        isFromCache = false,
        isMarketClosed = true,
        sourceLabel = "Live (DSE)",
      )

    assertEquals(20, payload.topCandidates.size)
    assertEquals("STK25", payload.topCandidates.first().ticker)
    assertTrue(payload.topCandidates.all { it.ltp > 0.0 && it.ltp <= 50.0 && it.volume >= 50_000L && it.tradeCount >= 50 })

    // Movers use volume >= 20k across entire market (including EXPENSIVE & MIDMOVER)
    assertEquals(5, payload.topGainers.size)
    assertEquals("EXPENSIVE", payload.topGainers.first().ticker)
    assertEquals(5, payload.topLosers.size)
    assertEquals("MIDMOVER", payload.topLosers.first().ticker)

    // Holding uses live LTP (STK25 ltp=20.0) and deducts ~0.35% per side BRAC EPL fee
    assertEquals(1, payload.userHoldings.size)
    val h = payload.userHoldings.first()
    assertEquals("STK25", h.ticker)
    assertEquals(100.0, h.quantity, 0.001)
    assertEquals(40.0, h.avgBuyPrice, 0.001)
    assertEquals(20.0, h.ltp, 0.001)
    assertTrue(h.netPnLAfterCommission < -2000.0)

    val userPrompt = AiPromptEngine.buildDseUserPrompt(payload)
    assertEquals(3, userPrompt.lines().size)
    assertTrue(userPrompt.startsWith("topCandidates = ["))
    assertTrue(userPrompt.contains("marketMovers = {"))
    assertTrue(userPrompt.contains("userHoldings = ["))
  }

  @Test
  fun openRouterRetry_retriesTwiceWithTwoSecondDelayOnRateLimitOrEmpty() {
    kotlinx.coroutines.runBlocking {
      val delays = mutableListOf<Long>()
      var attempts = 0
      val eventualSuccess =
        AiClient.executeWithRetry(
          maxRetries = AiClient.OPENROUTER_MAX_RETRIES,
          retryDelayMs = AiClient.OPENROUTER_RETRY_DELAY_MS,
          sleep = { delays.add(it) },
          attemptBlock = { idx ->
            attempts++
            if (idx < 2) {
              AiClient.AttemptOutcome(Result.failure(IllegalStateException("HTTP 429")), shouldRetry = true)
            } else {
              AiClient.AttemptOutcome(Result.success("{\"briefHeadline\":\"Recovered\"}"), shouldRetry = false)
            }
          },
        )
      assertTrue(eventualSuccess.isSuccess)
      assertEquals(3, attempts)
      assertEquals(listOf(2000L, 2000L), delays)

      // Non-retryable failure (e.g., 401 invalid API key) fails immediately without delay
      val noRetryDelays = mutableListOf<Long>()
      var authAttempts = 0
      val authFail =
        AiClient.executeWithRetry(
          maxRetries = AiClient.OPENROUTER_MAX_RETRIES,
          retryDelayMs = AiClient.OPENROUTER_RETRY_DELAY_MS,
          sleep = { noRetryDelays.add(it) },
          attemptBlock = {
            authAttempts++
            AiClient.AttemptOutcome(Result.failure(IllegalStateException("HTTP 401")), shouldRetry = false)
          },
        )
      assertTrue(authFail.isFailure)
      assertEquals(1, authAttempts)
      assertTrue(noRetryDelays.isEmpty())
    }
  }

  @Test
  fun formatBriefSection_includesAllBuyPicksHoldAndSellStatusesFlagsAndBracEplReminder() {
    val buys =
      (1..5).map { idx ->
        AiBuySuggestion(
          symbol = "PICK$idx",
          companyName = "Pick Company $idx",
          exchangeCode = "DSE",
          currentPrice = 20.0 + idx,
          suggestedEntryRange = "20-25",
          targetPrice = "29",
          stopLoss = "19",
          sector = "Telecom",
          category = "A",
          confidence = "HIGH",
          convictionScore = 85,
          whyMatchesPriceRange = "Under ৳50",
          thesis = "High volume breakout",
          risks = "Circuit limit watch",
          peRatio = "12.0",
          eps = "2.1",
          growthOutlook = "Liquid leader",
        )
      }
    val holdings =
      listOf(
        AiHoldingAdvice(
          symbol = "SAFE",
          exchangeCode = "DSE",
          sharesHeld = 100.0,
          avgCostPrice = 40.0,
          currentPrice = 42.0,
          unrealizedPnLPct = 4.3,
          recommendation = "HOLD",
          urgency = "LOW",
          targetExitPrice = "48",
          stopLossPrice = "38",
          confidence = "MEDIUM",
          historicalPattern = "Steady",
          rationale = "Steady momentum after fees",
          keyRisk = "Market breadth",
        ),
        AiHoldingAdvice(
          symbol = "RISK1",
          exchangeCode = "DSE",
          sharesHeld = 50.0,
          avgCostPrice = 32.0,
          currentPrice = 30.0,
          unrealizedPnLPct = -6.9,
          recommendation = "TRIM / EXIT",
          urgency = "MEDIUM",
          targetExitPrice = "31",
          stopLossPrice = "28",
          confidence = "HIGH",
          historicalPattern = "Distribution",
          rationale = "Weakness below average buy",
          keyRisk = "Low bid depth",
        ),
        AiHoldingAdvice(
          symbol = "RISK2",
          exchangeCode = "DSE",
          sharesHeld = 200.0,
          avgCostPrice = 24.0,
          currentPrice = 18.0,
          unrealizedPnLPct = -25.7,
          recommendation = "STOP-LOSS ALERT",
          urgency = "HIGH",
          targetExitPrice = "20",
          stopLossPrice = "17",
          confidence = "HIGH",
          historicalPattern = "Downtrend",
          rationale = "Heavy drawdown after fees",
          keyRisk = "Further downside",
        ),
      )
    val report =
      AiAnalysisReport(
        generatedAtMillis = 1000L,
        providerLabel = "OpenRouter",
        modelId = "openrouter/free",
        marketCode = "DSE",
        priceRangeLabel = "Up to ৳50.00",
        currencySymbol = "৳",
        marketOutlook = "Selective accumulation.",
        portfolioHealthSummary = "Mixed.",
        lessonsFromHistory = "Manage risk.",
        briefHeadline = "5 liquid ideas under ৳50",
        briefBullets = listOf("Watch volume"),
        buySuggestions = buys,
        holdingAdvice = holdings,
        disclaimer = "Verify order-book depth on BRAC EPL.",
        analyzedStocksCount = 20,
        analyzedHoldingsCount = 3,
        historyBarsAnalyzed = 0,
        marketPulse = "Neutral DSE breadth.",
        marketDataSyncedAtMillis = 1000L,
        isCachedMarketData = true,
        isDseMarketClosed = true,
      )

    val section = AiAdvisorService.formatBriefSection(report)
    assertTrue(section.contains("DSE Closed"))
    assertTrue(section.contains("Cached"))
    for (idx in 1..5) {
      assertTrue("Expected PICK$idx in brief section: $section", section.contains("PICK$idx"))
    }
    assertTrue(section.contains("AI Sell Watch: TRIM / EXIT RISK1, STOP-LOSS ALERT RISK2"))
    assertTrue(section.contains("AI Hold: HOLD SAFE"))
    assertTrue(section.contains("BRAC EPL: Verify order-book depth before placing orders."))
  }
}
