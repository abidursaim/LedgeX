package com.example.ai

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

object AiConfigStore {

  private const val PREFS_NAME = "ledgex_ai_prefs"
  private const val KEY_PROVIDERS_JSON = "providers_json_v1"
  private const val KEY_PREFS_JSON = "ai_preferences_json_v1"
  private const val KEY_LATEST_REPORT_JSON = "latest_report_json_v1"
  private const val KEY_REPORT_HISTORY_JSON = "report_history_json_v1"
  private const val KEY_LATEST_BATCH_JSON = "latest_batch_json_v1"
  private const val MAX_REPORT_HISTORY = 10

  private val _latestReportFlow = MutableStateFlow<AiAnalysisReport?>(null)
  val latestReportFlow: StateFlow<AiAnalysisReport?> = _latestReportFlow.asStateFlow()

  private val _latestBatchFlow = MutableStateFlow<AiMultiProviderBatch?>(null)
  val latestBatchFlow: StateFlow<AiMultiProviderBatch?> = _latestBatchFlow.asStateFlow()

  fun loadProviders(context: Context): List<AiProviderConfig> {
    val raw =
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_PROVIDERS_JSON, null)
        ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("id").trim()
          if (id.isEmpty()) continue
          val type = AiProviderType.fromRaw(obj.optString("providerType"))
          add(
            AiProviderConfig(
              id = id,
              providerType = type,
              displayName = obj.optString("displayName").ifBlank { type.shortLabel },
              modelId = obj.optString("modelId").ifBlank { type.defaultModel },
              customBaseUrl = obj.optString("customBaseUrl"),
              isActive = obj.optBoolean("isActive", false),
              createdAtMillis = obj.optLong("createdAtMillis", 0L),
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  fun saveProviders(context: Context, providers: List<AiProviderConfig>) {
    val normalized =
      if (providers.isNotEmpty() && providers.none { it.isActive }) {
        providers.mapIndexed { idx, p -> p.copy(isActive = idx == 0) }
      } else {
        providers
      }
    val arr = JSONArray()
    normalized.forEach { p ->
      arr.put(
        JSONObject()
          .put("id", p.id)
          .put("providerType", p.providerType.name)
          .put("displayName", p.displayName)
          .put("modelId", p.modelId)
          .put("customBaseUrl", p.customBaseUrl)
          .put("isActive", p.isActive)
          .put("createdAtMillis", p.createdAtMillis)
      )
    }
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_PROVIDERS_JSON, arr.toString())
      .apply()
  }

  fun upsertProvider(context: Context, provider: AiProviderConfig, apiKeyOrNull: String? = null) {
    val existing = loadProviders(context).toMutableList()
    val index = existing.indexOfFirst { it.id == provider.id }
    val shouldActivate = provider.isActive || existing.isEmpty()
    val updatedList =
      existing.map { if (shouldActivate) it.copy(isActive = false) else it }.toMutableList()
    val finalItem = provider.copy(isActive = shouldActivate)
    if (index >= 0) {
      updatedList[index] = finalItem
    } else {
      updatedList.add(finalItem)
    }
    saveProviders(context, updatedList)
    if (apiKeyOrNull != null) {
      AiKeyStore.saveApiKey(context, provider.id, apiKeyOrNull)
    }
  }

  fun setActiveProvider(context: Context, providerId: String) {
    val updated = loadProviders(context).map { it.copy(isActive = it.id == providerId) }
    saveProviders(context, updated)
  }

  fun deleteProvider(context: Context, providerId: String) {
    val remaining = loadProviders(context).filterNot { it.id == providerId }
    saveProviders(context, remaining)
    AiKeyStore.deleteApiKey(context, providerId)
    val prefs = loadPreferences(context)
    if (providerId in prefs.selectedProviderIds) {
      savePreferences(context, prefs.copy(selectedProviderIds = prefs.selectedProviderIds - providerId))
    }
  }

  fun getActiveProvider(context: Context): AiProviderConfig? {
    val list = loadProviders(context)
    return list.firstOrNull { it.isActive } ?: list.firstOrNull()
  }

  fun isProviderReady(context: Context, provider: AiProviderConfig): Boolean {
    return if (provider.providerType == AiProviderType.CUSTOM_OPENAI && AiClient.isLocalHostUrl(provider.effectiveBaseUrl)) {
      true
    } else {
      AiKeyStore.hasApiKey(context, provider.id) && AiKeyStore.readApiKey(context, provider.id).isNotBlank()
    }
  }

  fun hasReadyActiveProvider(context: Context): Boolean {
    val active = getActiveProvider(context) ?: return false
    return isProviderReady(context, active)
  }

  fun resolveSelectedReadyProviders(context: Context): List<AiProviderConfig> {
    val all = loadProviders(context)
    if (all.isEmpty()) return emptyList()
    val prefs = loadPreferences(context)
    val explicit = all.filter { it.id in prefs.selectedProviderIds && isProviderReady(context, it) }
    if (explicit.isNotEmpty()) return explicit
    return all.filter { it.isActive && isProviderReady(context, it) }
      .ifEmpty { listOfNotNull(all.firstOrNull { isProviderReady(context, it) }) }
  }

  fun loadPreferences(context: Context): AiPreferences {
    val prefs =
      context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_PREFS_JSON, null) ?: return AiPreferences()
    val hasExistingReport = !prefs.getString(KEY_LATEST_REPORT_JSON, null).isNullOrBlank()
    return runCatching {
      val obj = JSONObject(raw)
      val selectedIds =
        buildSet {
          val arr = obj.optJSONArray("selectedProviderIds") ?: return@buildSet
          for (i in 0 until arr.length()) {
            val id = arr.optString(i).trim()
            if (id.isNotEmpty()) add(id)
          }
        }
      AiPreferences(
        enabled = obj.optBoolean("enabled", true),
        syncWithDailyBrief = obj.optBoolean("syncWithDailyBrief", true),
        selectedMarketCode = obj.optString("selectedMarketCode", "DSE").ifBlank { "DSE" },
        minPricePerShare = obj.optDouble("minPricePerShare", 20.0).coerceAtLeast(0.0),
        maxPricePerShare = obj.optDouble("maxPricePerShare", 150.0).coerceAtLeast(0.0),
        riskProfile = AiRiskProfile.fromRaw(obj.optString("riskProfile")),
        horizon = AiHorizon.fromRaw(obj.optString("horizon")),
        maxBuySuggestions = obj.optInt("maxBuySuggestions", 5).coerceIn(1, 10),
        userGoalNote = obj.optString("userGoalNote", ""),
        setupCompleted = obj.optBoolean("setupCompleted", hasExistingReport),
        selectedProviderIds = selectedIds,
      )
    }.getOrDefault(AiPreferences(setupCompleted = hasExistingReport))
  }

  fun savePreferences(context: Context, prefs: AiPreferences) {
    val idsArr = JSONArray().apply { prefs.selectedProviderIds.forEach { put(it) } }
    val obj =
      JSONObject()
        .put("enabled", prefs.enabled)
        .put("syncWithDailyBrief", prefs.syncWithDailyBrief)
        .put("selectedMarketCode", prefs.selectedMarketCode.trim().uppercase())
        .put("minPricePerShare", prefs.minPricePerShare.coerceAtLeast(0.0))
        .put("maxPricePerShare", prefs.maxPricePerShare.coerceAtLeast(0.0))
        .put("riskProfile", prefs.riskProfile.name)
        .put("horizon", prefs.horizon.name)
        .put("maxBuySuggestions", prefs.maxBuySuggestions.coerceIn(1, 10))
        .put("userGoalNote", prefs.userGoalNote.trim().take(300))
        .put("setupCompleted", prefs.setupCompleted)
        .put("selectedProviderIds", idsArr)
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_PREFS_JSON, obj.toString())
      .apply()
  }

  fun saveLatestReport(context: Context, report: AiAnalysisReport) {
    val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val json = serializeReport(report)
    val updatedHistory =
      (listOf(report) + loadReportHistory(context).filterNot {
        it.generatedAtMillis == report.generatedAtMillis &&
          it.providerLabel == report.providerLabel &&
          it.modelId == report.modelId
      }).take(MAX_REPORT_HISTORY)
    val historyArr = JSONArray().apply { updatedHistory.forEach { put(JSONObject(serializeReport(it))) } }
    sp.edit()
      .putString(KEY_LATEST_REPORT_JSON, json)
      .putString(KEY_REPORT_HISTORY_JSON, historyArr.toString())
      .apply()
    _latestReportFlow.value = report
  }

  fun saveLatestBatch(context: Context, batch: AiMultiProviderBatch) {
    val resultsArr =
      JSONArray().apply {
        batch.results.forEach { r ->
          val item =
            JSONObject()
              .put("providerId", r.providerId)
              .put("providerLabel", r.providerLabel)
              .put("modelId", r.modelId)
              .put("latencyMillis", r.latencyMillis)
          if (r.errorMessage != null) item.put("errorMessage", r.errorMessage)
          if (r.report != null) item.put("report", JSONObject(serializeReport(r.report)))
          put(item)
        }
      }
    val root =
      JSONObject()
        .put("batchId", batch.batchId)
        .put("createdAtMillis", batch.createdAtMillis)
        .put("marketCode", batch.marketCode)
        .put("priceRangeLabel", batch.priceRangeLabel)
        .put("results", resultsArr)
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_LATEST_BATCH_JSON, root.toString())
      .apply()
    _latestBatchFlow.value = batch
  }

  fun loadLatestBatch(context: Context): AiMultiProviderBatch? {
    _latestBatchFlow.value?.let { return it }
    val raw =
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_LATEST_BATCH_JSON, null)
        ?: return null
    val parsed =
      runCatching {
        val root = JSONObject(raw)
        val arr = root.optJSONArray("results") ?: JSONArray()
        val results =
          buildList {
            for (i in 0 until arr.length()) {
              val obj = arr.optJSONObject(i) ?: continue
              val reportObj = obj.optJSONObject("report")
              add(
                AiProviderRunResult(
                  providerId = obj.optString("providerId"),
                  providerLabel = obj.optString("providerLabel"),
                  modelId = obj.optString("modelId"),
                  report = reportObj?.let { deserializeReport(it.toString()) },
                  errorMessage = obj.optString("errorMessage").takeIf { it.isNotBlank() },
                  latencyMillis = obj.optLong("latencyMillis", 0L),
                )
              )
            }
          }
        AiMultiProviderBatch(
          batchId = root.optString("batchId"),
          createdAtMillis = root.optLong("createdAtMillis", 0L),
          marketCode = root.optString("marketCode"),
          priceRangeLabel = root.optString("priceRangeLabel"),
          results = results,
        )
      }.getOrNull()
    _latestBatchFlow.value = parsed
    return parsed
  }

  fun loadLatestReport(context: Context): AiAnalysisReport? {
    _latestReportFlow.value?.let { return it }
    val raw =
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_LATEST_REPORT_JSON, null)
        ?: return null
    val parsed = deserializeReport(raw)
    _latestReportFlow.value = parsed
    return parsed
  }

  fun loadReportHistory(context: Context): List<AiAnalysisReport> {
    val raw =
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_REPORT_HISTORY_JSON, null)
        ?: return listOfNotNull(loadLatestReport(context))
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          deserializeReport(obj.toString())?.let { add(it) }
        }
      }
    }.getOrDefault(emptyList())
  }

  fun clearReportHistory(context: Context) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .remove(KEY_REPORT_HISTORY_JSON)
      .apply()
  }

  fun serializeReport(report: AiAnalysisReport): String {
    val bulletsArr = JSONArray().apply { report.briefBullets.forEach { put(it) } }
    val buyArr =
      JSONArray().apply {
        report.buySuggestions.forEach { b ->
          put(
            JSONObject()
              .put("symbol", b.symbol)
              .put("companyName", b.companyName)
              .put("exchangeCode", b.exchangeCode)
              .put("currentPrice", b.currentPrice)
              .put("suggestedEntryRange", b.suggestedEntryRange)
              .put("targetPrice", b.targetPrice)
              .put("stopLoss", b.stopLoss)
              .put("sector", b.sector)
              .put("category", b.category)
              .put("confidence", b.confidence)
              .put("convictionScore", b.convictionScore)
              .put("whyMatchesPriceRange", b.whyMatchesPriceRange)
              .put("thesis", b.thesis)
              .put("risks", b.risks)
              .put("peRatio", b.peRatio)
              .put("eps", b.eps)
              .put("growthOutlook", b.growthOutlook)
              .put("dividendYield", b.dividendYield)
          )
        }
      }
    val holdArr =
      JSONArray().apply {
        report.holdingAdvice.forEach { h ->
          put(
            JSONObject()
              .put("symbol", h.symbol)
              .put("exchangeCode", h.exchangeCode)
              .put("sharesHeld", h.sharesHeld)
              .put("avgCostPrice", h.avgCostPrice)
              .put("currentPrice", h.currentPrice)
              .put("unrealizedPnLPct", h.unrealizedPnLPct)
              .put("recommendation", h.recommendation)
              .put("urgency", h.urgency)
              .put("targetExitPrice", h.targetExitPrice)
              .put("stopLossPrice", h.stopLossPrice)
              .put("confidence", h.confidence)
              .put("historicalPattern", h.historicalPattern)
              .put("rationale", h.rationale)
              .put("keyRisk", h.keyRisk)
              .put("fundamentalSummary", h.fundamentalSummary)
          )
        }
      }

    return JSONObject()
      .put("generatedAtMillis", report.generatedAtMillis)
      .put("providerLabel", report.providerLabel)
      .put("modelId", report.modelId)
      .put("marketCode", report.marketCode)
      .put("priceRangeLabel", report.priceRangeLabel)
      .put("currencySymbol", report.currencySymbol)
      .put("marketOutlook", report.marketOutlook)
      .put("portfolioHealthSummary", report.portfolioHealthSummary)
      .put("lessonsFromHistory", report.lessonsFromHistory)
      .put("briefHeadline", report.briefHeadline)
      .put("briefBullets", bulletsArr)
      .put("buySuggestions", buyArr)
      .put("holdingAdvice", holdArr)
      .put("disclaimer", report.disclaimer)
      .put("analyzedStocksCount", report.analyzedStocksCount)
      .put("analyzedHoldingsCount", report.analyzedHoldingsCount)
      .put("historyBarsAnalyzed", report.historyBarsAnalyzed)
      .put("rawFallbackText", report.rawFallbackText)
      .put("marketPulse", report.marketPulse)
      .put("marketDataSyncedAtMillis", report.marketDataSyncedAtMillis)
      .put("isCachedMarketData", report.isCachedMarketData)
      .put("isDseMarketClosed", report.isDseMarketClosed)
      .toString()
  }

  fun deserializeReport(raw: String): AiAnalysisReport? =
    runCatching {
      val obj = JSONObject(raw)
      val bullets =
        buildList {
          val arr = obj.optJSONArray("briefBullets") ?: return@buildList
          for (i in 0 until arr.length()) {
            val s = arr.optString(i).trim()
            if (s.isNotEmpty()) add(s)
          }
        }
      val buys =
        buildList {
          val arr = obj.optJSONArray("buySuggestions") ?: return@buildList
          for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            add(
              AiBuySuggestion(
                symbol = item.optString("symbol"),
                companyName = item.optString("companyName"),
                exchangeCode = item.optString("exchangeCode"),
                currentPrice = item.optDouble("currentPrice", 0.0),
                suggestedEntryRange = item.optString("suggestedEntryRange"),
                targetPrice = item.optString("targetPrice"),
                stopLoss = item.optString("stopLoss"),
                sector = item.optString("sector"),
                category = item.optString("category"),
                confidence = item.optString("confidence", "Medium"),
                convictionScore = item.optInt("convictionScore", 65),
                whyMatchesPriceRange = item.optString("whyMatchesPriceRange"),
                thesis = item.optString("thesis"),
                risks = item.optString("risks"),
                peRatio = item.optString("peRatio"),
                eps = item.optString("eps"),
                growthOutlook = item.optString("growthOutlook"),
                dividendYield = item.optString("dividendYield"),
              )
            )
          }
        }
      val holds =
        buildList {
          val arr = obj.optJSONArray("holdingAdvice") ?: return@buildList
          for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            add(
              AiHoldingAdvice(
                symbol = item.optString("symbol"),
                exchangeCode = item.optString("exchangeCode"),
                sharesHeld = item.optDouble("sharesHeld", 0.0),
                avgCostPrice = item.optDouble("avgCostPrice", 0.0),
                currentPrice = item.optDouble("currentPrice", 0.0),
                unrealizedPnLPct = item.optDouble("unrealizedPnLPct", 0.0),
                recommendation = item.optString("recommendation", "HOLD"),
                urgency = item.optString("urgency", "LOW"),
                targetExitPrice = item.optString("targetExitPrice"),
                stopLossPrice = item.optString("stopLossPrice"),
                confidence = item.optString("confidence", "Medium"),
                historicalPattern = item.optString("historicalPattern"),
                rationale = item.optString("rationale"),
                keyRisk = item.optString("keyRisk"),
                fundamentalSummary = item.optString("fundamentalSummary"),
              )
            )
          }
        }
      AiAnalysisReport(
        generatedAtMillis = obj.optLong("generatedAtMillis", 0L),
        providerLabel = obj.optString("providerLabel"),
        modelId = obj.optString("modelId"),
        marketCode = obj.optString("marketCode"),
        priceRangeLabel = obj.optString("priceRangeLabel"),
        currencySymbol = obj.optString("currencySymbol", "৳"),
        marketOutlook = obj.optString("marketOutlook"),
        portfolioHealthSummary = obj.optString("portfolioHealthSummary"),
        lessonsFromHistory = obj.optString("lessonsFromHistory"),
        briefHeadline = obj.optString("briefHeadline"),
        briefBullets = bullets,
        buySuggestions = buys,
        holdingAdvice = holds,
        disclaimer = obj.optString("disclaimer"),
        analyzedStocksCount = obj.optInt("analyzedStocksCount", 0),
        analyzedHoldingsCount = obj.optInt("analyzedHoldingsCount", 0),
        historyBarsAnalyzed = obj.optInt("historyBarsAnalyzed", 0),
        rawFallbackText = obj.optString("rawFallbackText"),
        marketPulse = obj.optString("marketPulse"),
        marketDataSyncedAtMillis = obj.optLong("marketDataSyncedAtMillis", 0L),
        isCachedMarketData = obj.optBoolean("isCachedMarketData", false),
        isDseMarketClosed = obj.optBoolean("isDseMarketClosed", false),
      )
    }.getOrNull()
}
