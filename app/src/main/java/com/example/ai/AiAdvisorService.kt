package com.example.ai

import android.content.Context
import com.example.data.PortfolioRepository
import com.example.data.network.DseLiveMarketDataService
import com.example.model.HistoricalPriceBar
import com.example.model.HoldingPosition
import com.example.model.SecurityType
import com.example.model.StockCatalogItem
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

object AiAdvisorService {

  private data class PreparedAnalysisContext(
    val prefs: AiPreferences,
    val currencySymbol: String,
    val systemPrompt: String,
    val userPrompt: String,
    val catalogBySymbol: Map<String, StockCatalogItem>,
    val holdingsBySymbol: Map<String, HoldingPosition>,
    val analyzedStocksCount: Int,
    val analyzedHoldingsCount: Int,
    val historyBarsAnalyzed: Int,
    val marketDataSyncedAtMillis: Long = 0L,
    val isCachedMarketData: Boolean = false,
    val isDseMarketClosed: Boolean = false,
  )

  private suspend fun prepareContext(
    context: Context,
    repository: PortfolioRepository,
    overridePrefs: AiPreferences?,
    onProgress: (String) -> Unit,
  ): PreparedAnalysisContext {
    val prefs = overridePrefs ?: AiConfigStore.loadPreferences(context)
    if (overridePrefs != null) {
      AiConfigStore.savePreferences(context, overridePrefs)
    }

    val isDse = prefs.selectedMarketCode.equals("DSE", ignoreCase = true)
    val marketStatus = DseLiveMarketDataService.getDseMarketStatus()
    val maxPriceLabel =
      if (prefs.maxPricePerShare > 0.0) {
        if (prefs.maxPricePerShare % 1.0 == 0.0) String.format(Locale.US, "%.0f", prefs.maxPricePerShare)
        else String.format(Locale.US, "%.2f", prefs.maxPricePerShare)
      } else {
        "any"
      }

    // Step 1: Fetch live DSE share prices (with CORS-safe AllOrigins & local cache fallback)
    onProgress(
      if (isDse) "1. Fetching live DSE prices..."
      else "1. Loading ${prefs.selectedMarketCode} market prices..."
    )
    val (analytics, settings) = repository.computeCurrentAnalytics()

    if (isDse) {
      val snapshot =
        DseLiveMarketDataService.fetchLiveDseQuotes(
          context = context,
          customProxyUrl = settings.marketProxyUrl,
        )

      // Step 2: Pre-filter in code before calling the AI model
      onProgress("2. Filtering stocks under $maxPriceLabel BDT...")
      val payload =
        AiPromptEngine.buildDsePreFilteredPayload(
          quotes = snapshot.quotes,
          holdings = analytics.holdings,
          maxPriceBdt = prefs.maxPricePerShare,
          pickCount = prefs.maxBuySuggestions,
          syncedAtMillis = snapshot.syncedAtMillis,
          isFromCache = snapshot.isFromCache,
          isMarketClosed = !marketStatus.isOpen,
          sourceLabel = snapshot.source.label,
        )

      val systemPrompt = AiPromptEngine.buildSystemPrompt("৳", prefs)
      val userPrompt = AiPromptEngine.buildDseUserPrompt(payload)

      val catalogBySymbol =
        snapshot.quotes.associate { q ->
          val sym = q.ticker.uppercase(Locale.US)
          sym to
            StockCatalogItem(
              catalogId = "DSE__$sym",
              exchangeCode = "DSE",
              symbol = sym,
              companyName = sym,
              shareCategory = "",
              lastPrice = q.ltp,
              changePct = q.changePct,
              updatedAtMillis = snapshot.syncedAtMillis,
              securityType = SecurityType.EQUITY,
              ltp = q.ltp,
              volume = q.volume,
              tradeCount = q.tradeCount,
            )
        }

      return PreparedAnalysisContext(
        prefs = prefs,
        currencySymbol = settings.currencySymbol.ifBlank { "৳" },
        systemPrompt = systemPrompt,
        userPrompt = userPrompt,
        catalogBySymbol = catalogBySymbol,
        holdingsBySymbol = analytics.holdings.associateBy { it.symbol.uppercase(Locale.US) },
        analyzedStocksCount = payload.topCandidates.size,
        analyzedHoldingsCount = payload.userHoldings.size,
        historyBarsAnalyzed = 0,
        marketDataSyncedAtMillis = snapshot.syncedAtMillis,
        isCachedMarketData = snapshot.isFromCache,
        isDseMarketClosed = !marketStatus.isOpen,
      )
    }

    // Non-DSE user-configured market fallback using local catalog snapshot + same 3-step UX
    val marketCatalog = repository.getMarketSnapshotForAi(prefs.selectedMarketCode, limit = 500)
    onProgress("2. Filtering stocks under $maxPriceLabel ${settings.currencySymbol}...")
    val (candidates, wasWidened) =
      AiPromptEngine.filterCandidatesForPriceRange(
        catalog = marketCatalog,
        minPrice = prefs.minPricePerShare,
        maxPrice = prefs.maxPricePerShare,
      )

    val allRecords = repository.getRecordsSnapshot()
    val historyByKey = LinkedHashMap<String, List<HistoricalPriceBar>>()
    var totalBars = 0
    for (holding in analytics.holdings) {
      val ex = holding.marketType.ifBlank { prefs.selectedMarketCode }
      val bars = repository.getHistoricalPricesForAi(ex, holding.symbol, limit = 90)
      historyByKey[holding.key] = bars
      historyByKey[holding.symbol.uppercase(Locale.US)] = bars
      totalBars += bars.size
    }

    val holdingContexts =
      AiPromptEngine.buildHoldingHistoryContexts(
        holdings = analytics.holdings,
        allRecords = allRecords,
        historyByKey = historyByKey,
      )

    val closedSummary =
      if (analytics.closedPositions.isEmpty()) {
        "No closed positions yet."
      } else {
        analytics.closedPositions
          .take(8)
          .joinToString("; ") { c ->
            String.format(Locale.US, "%s realized %+.2f", c.symbol, c.realizedPnL)
          }
      }

    val systemPrompt = AiPromptEngine.buildSystemPrompt(settings.currencySymbol, prefs)
    val userPrompt =
      AiPromptEngine.buildUserPrompt(
        prefs = prefs,
        currencySymbol = settings.currencySymbol,
        analytics = analytics,
        candidates = candidates,
        wasRangeWidened = wasWidened,
        totalCatalogCount = marketCatalog.size,
        holdingContexts = holdingContexts,
        closedPositionsSummary = closedSummary,
      )

    return PreparedAnalysisContext(
      prefs = prefs,
      currencySymbol = settings.currencySymbol,
      systemPrompt = systemPrompt,
      userPrompt = userPrompt,
      catalogBySymbol = marketCatalog.associateBy { it.symbol.uppercase(Locale.US) },
      holdingsBySymbol = analytics.holdings.associateBy { it.symbol.uppercase(Locale.US) },
      analyzedStocksCount = candidates.size,
      analyzedHoldingsCount = holdingContexts.size,
      historyBarsAnalyzed = totalBars,
      marketDataSyncedAtMillis = marketCatalog.maxOfOrNull { it.updatedAtMillis } ?: 0L,
      isCachedMarketData = true,
      isDseMarketClosed = false,
    )
  }

  private suspend fun runSingleProviderWithContext(
    context: Context,
    provider: AiProviderConfig,
    prepared: PreparedAnalysisContext,
  ): AiProviderRunResult {
    val startMs = System.currentTimeMillis()
    val apiKey = AiKeyStore.readApiKey(context, provider.id)
    val isLocal =
      provider.providerType == AiProviderType.CUSTOM_OPENAI &&
        AiClient.isLocalHostUrl(provider.effectiveBaseUrl)
    if (!isLocal && apiKey.isBlank()) {
      return AiProviderRunResult(
        providerId = provider.id,
        providerLabel = provider.displayName,
        modelId = provider.effectiveModelId,
        errorMessage = "API key missing for ${provider.displayName}. Edit the provider to add your key.",
        latencyMillis = 0L,
      )
    }

    val rawCompletion =
      AiClient.generateCompletion(
        config = provider,
        apiKey = apiKey,
        systemPrompt = prepared.systemPrompt,
        userPrompt = prepared.userPrompt,
        maxTokens = 4096,
        expectJson = true,
      )

    val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
    return rawCompletion.fold(
      onSuccess = { text ->
        val report =
          AiPromptEngine.parseAnalysisReport(
            rawText = text,
            providerLabel = provider.displayName,
            modelId = provider.effectiveModelId,
            prefs = prepared.prefs,
            currencySymbol = prepared.currencySymbol,
            catalogBySymbol = prepared.catalogBySymbol,
            holdingsBySymbol = prepared.holdingsBySymbol,
            analyzedStocksCount = prepared.analyzedStocksCount,
            analyzedHoldingsCount = prepared.analyzedHoldingsCount,
            historyBarsAnalyzed = prepared.historyBarsAnalyzed,
          ).copy(
            marketDataSyncedAtMillis = prepared.marketDataSyncedAtMillis,
            isCachedMarketData = prepared.isCachedMarketData,
            isDseMarketClosed = prepared.isDseMarketClosed,
          )
        AiProviderRunResult(
          providerId = provider.id,
          providerLabel = provider.displayName,
          modelId = provider.effectiveModelId,
          report = report,
          latencyMillis = latency,
        )
      },
      onFailure = { err ->
        AiProviderRunResult(
          providerId = provider.id,
          providerLabel = provider.displayName,
          modelId = provider.effectiveModelId,
          errorMessage = err.localizedMessage ?: "Request failed.",
          latencyMillis = latency,
        )
      },
    )
  }

  suspend fun runFullAnalysis(
    context: Context,
    repository: PortfolioRepository,
    overridePrefs: AiPreferences? = null,
    onProgress: (String) -> Unit = {},
  ): Result<AiAnalysisReport> =
    withContext(Dispatchers.IO) {
      val provider = AiConfigStore.getActiveProvider(context)
        ?: return@withContext Result.failure(
          IllegalStateException("No AI provider configured yet. Add OpenRouter, Gemini, OpenAI, or Claude first.")
        )
      val prepared = prepareContext(context, repository, overridePrefs, onProgress)
      onProgress("3. Analyzing with AI...")
      val result = runSingleProviderWithContext(context, provider, prepared)
      val report = result.report
        ?: return@withContext Result.failure(
          IllegalStateException(result.errorMessage ?: "AI analysis failed.")
        )
      AiConfigStore.saveLatestReport(context, report)
      AiConfigStore.saveLatestBatch(
        context,
        AiMultiProviderBatch(
          batchId = UUID.randomUUID().toString(),
          createdAtMillis = System.currentTimeMillis(),
          marketCode = report.marketCode,
          priceRangeLabel = report.priceRangeLabel,
          results = listOf(result),
        ),
      )
      Result.success(report)
    }

  suspend fun runMultiProviderAnalysis(
    context: Context,
    repository: PortfolioRepository,
    providers: List<AiProviderConfig>,
    overridePrefs: AiPreferences? = null,
    onProgress: (String) -> Unit = {},
  ): Result<AiMultiProviderBatch> =
    withContext(Dispatchers.IO) {
      if (providers.isEmpty()) {
        return@withContext Result.failure(
          IllegalStateException("Select at least one AI provider to run analysis.")
        )
      }
      val prepared = prepareContext(context, repository, overridePrefs, onProgress)
      val total = providers.size
      onProgress("3. Analyzing with AI...")

      val completed = AtomicInteger(0)
      val results = coroutineScope {
        providers.map { provider ->
          async {
            val run = runSingleProviderWithContext(context, provider, prepared)
            val done = completed.incrementAndGet()
            if (total > 1) {
              onProgress("3. Analyzing with AI... ($done/$total)")
            }
            run
          }
        }.awaitAll()
      }

      val successful = results.mapNotNull { it.report }
      if (successful.isEmpty()) {
        val summaryErr =
          results.joinToString("\n") { "${it.providerLabel}: ${it.errorMessage ?: "Failed"}" }
        return@withContext Result.failure(IllegalStateException(summaryErr))
      }

      successful.forEach { report -> AiConfigStore.saveLatestReport(context, report) }
      // Ensure the primary/active provider report (or first success) sits as latest for Daily Brief
      val primaryReport =
        results.firstOrNull { it.report != null && providers.firstOrNull { p -> p.isActive }?.id == it.providerId }?.report
          ?: successful.first()
      AiConfigStore.saveLatestReport(context, primaryReport)

      val batch =
        AiMultiProviderBatch(
          batchId = UUID.randomUUID().toString(),
          createdAtMillis = System.currentTimeMillis(),
          marketCode = primaryReport.marketCode,
          priceRangeLabel = primaryReport.priceRangeLabel,
          results = results,
        )
      AiConfigStore.saveLatestBatch(context, batch)
      Result.success(batch)
    }

  fun formatBriefSection(
    report: AiAnalysisReport,
    batch: AiMultiProviderBatch? = null,
  ): String {
    val lines = mutableListOf<String>()
    val okRuns = batch?.successfulResults.orEmpty()
    val statusFlags = buildList {
      if (report.isDseMarketClosed && report.marketCode.equals("DSE", ignoreCase = true)) {
        add("DSE Closed")
      }
      if (report.isCachedMarketData) {
        add("Cached")
      }
    }
    val statusSuffix = if (statusFlags.isNotEmpty()) " • ${statusFlags.joinToString(" • ")}" else ""
    if (okRuns.size >= 2) {
      lines.add("AI Brief (${report.marketCode} ${report.priceRangeLabel} • ${okRuns.size} AIs$statusSuffix): ${report.briefHeadline}")
      val agreedBuys = batch?.consensusBuySymbols.orEmpty()
      if (agreedBuys.isNotEmpty()) {
        val text = agreedBuys.entries.sortedByDescending { it.value }.take(5).joinToString(", ") { "${it.key} (${it.value}/${okRuns.size})" }
        lines.add("AI Consensus Buys: $text")
      }
      val agreedSells = batch?.consensusSellSymbols.orEmpty()
      if (agreedSells.isNotEmpty()) {
        val text = agreedSells.entries.sortedByDescending { it.value }.take(5).joinToString(", ") { "${it.key} (${it.value}/${okRuns.size})" }
        lines.add("AI Consensus Sell Watch: $text")
      }
    } else {
      lines.add("AI Brief (${report.marketCode} ${report.priceRangeLabel}$statusSuffix): ${report.briefHeadline}")
    }
    if (report.buySuggestions.isNotEmpty()) {
      val topBuys =
        report.buySuggestions.take(7).joinToString(", ") { b ->
          if (b.currentPrice > 0.0) {
            "${b.symbol} (${report.currencySymbol}${String.format(Locale.US, "%.2f", b.currentPrice)})"
          } else {
            b.symbol
          }
        }
      lines.add("AI Buy Ideas: $topBuys")
    }
    val sellAlerts = report.holdingAdvice.filter { it.isSellSignal }
    val holdPositions = report.holdingAdvice.filterNot { it.isSellSignal }
    if (sellAlerts.isNotEmpty()) {
      val alertText =
        sellAlerts.take(6).joinToString(", ") { "${it.recommendation} ${it.symbol}" }
      lines.add("AI Sell Watch: $alertText")
    }
    if (holdPositions.isNotEmpty()) {
      val holdText =
        holdPositions.take(6).joinToString(", ") { "${it.recommendation} ${it.symbol}" }
      lines.add(if (sellAlerts.isNotEmpty()) "AI Hold: $holdText" else "AI Holdings: $holdText")
    }
    if (report.marketCode.equals("DSE", ignoreCase = true)) {
      lines.add("BRAC EPL: Verify order-book depth before placing orders.")
    }
    return lines.joinToString("\n")
  }
}
