package com.example.ai

import android.content.Context
import com.example.data.PortfolioRepository
import com.example.model.HistoricalPriceBar
import com.example.model.HoldingPosition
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

    onProgress("Reading portfolio holdings & trade history…")
    val (analytics, settings) = repository.computeCurrentAnalytics()
    val allRecords = repository.getRecordsSnapshot()

    onProgress("Scanning ${prefs.selectedMarketCode} catalog around your price range…")
    val marketCatalog = repository.getMarketSnapshotForAi(prefs.selectedMarketCode, limit = 500)
    val (candidates, wasWidened) =
      AiPromptEngine.filterCandidatesForPriceRange(
        catalog = marketCatalog,
        minPrice = prefs.minPricePerShare,
        maxPrice = prefs.maxPricePerShare,
      )

    onProgress("Analyzing historical price bars for ${analytics.holdings.size} holdings…")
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
        maxTokens = 2400,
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
      onProgress("Asking ${provider.displayName} (${provider.effectiveModelId})…")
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
      onProgress(
        if (total == 1) "Asking ${providers.first().displayName}…"
        else "Running $total AI providers in parallel…"
      )

      val completed = AtomicInteger(0)
      val results = coroutineScope {
        providers.map { provider ->
          async {
            val run = runSingleProviderWithContext(context, provider, prepared)
            val done = completed.incrementAndGet()
            onProgress("Completed $done/$total: ${provider.displayName}")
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
    if (okRuns.size >= 2) {
      lines.add("AI Brief (${report.marketCode} ${report.priceRangeLabel} • ${okRuns.size} AIs): ${report.briefHeadline}")
      val agreedBuys = batch?.consensusBuySymbols.orEmpty()
      if (agreedBuys.isNotEmpty()) {
        val text = agreedBuys.entries.sortedByDescending { it.value }.take(3).joinToString(", ") { "${it.key} (${it.value}/${okRuns.size})" }
        lines.add("AI Consensus Buys: $text")
      }
      val agreedSells = batch?.consensusSellSymbols.orEmpty()
      if (agreedSells.isNotEmpty()) {
        val text = agreedSells.entries.sortedByDescending { it.value }.take(3).joinToString(", ") { "${it.key} (${it.value}/${okRuns.size})" }
        lines.add("AI Consensus Sell Watch: $text")
      }
    } else {
      lines.add("AI Brief (${report.marketCode} ${report.priceRangeLabel}): ${report.briefHeadline}")
    }
    if (report.buySuggestions.isNotEmpty()) {
      val topBuys =
        report.buySuggestions.take(3).joinToString(", ") { b ->
          if (b.currentPrice > 0.0) {
            "${b.symbol} (${report.currencySymbol}${String.format(Locale.US, "%.2f", b.currentPrice)})"
          } else {
            b.symbol
          }
        }
      lines.add("AI Buy Ideas: $topBuys")
    }
    val sellAlerts = report.holdingAdvice.filter { it.isSellSignal }
    if (sellAlerts.isNotEmpty()) {
      val alertText =
        sellAlerts.take(3).joinToString(", ") { "${it.recommendation} ${it.symbol}" }
      lines.add("AI Sell Watch: $alertText")
    } else if (report.holdingAdvice.isNotEmpty()) {
      val holdText = report.holdingAdvice.take(3).joinToString(", ") { "${it.recommendation} ${it.symbol}" }
      lines.add("AI Holdings: $holdText")
    }
    return lines.joinToString("\n")
  }
}
