package com.example.ai

enum class AiProviderType(
  val label: String,
  val shortLabel: String,
  val defaultBaseUrl: String,
  val defaultModel: String,
  val presetModels: List<String>,
  val keyHint: String,
  val supportsFreeTier: Boolean = false,
) {
  OPENROUTER(
    label = "OpenRouter (Free by Default)",
    shortLabel = "OpenRouter",
    defaultBaseUrl = "https://openrouter.ai/api/v1",
    defaultModel = "openrouter/free",
    presetModels =
      listOf(
        "openrouter/free",
        "meta-llama/llama-3.3-70b-instruct:free",
        "deepseek/deepseek-r1:free",
        "google/gemini-2.0-flash-exp:free",
        "qwen/qwen-2.5-72b-instruct:free",
        "mistralai/mistral-small-3.1-24b-instruct:free",
      ),
    keyHint = "sk-or-v1-…",
    supportsFreeTier = true,
  ),
  GEMINI(
    label = "Google Gemini (API Key)",
    shortLabel = "Gemini",
    defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
    defaultModel = "gemini-2.5-flash",
    presetModels =
      listOf(
        "gemini-2.5-flash",
        "gemini-2.5-pro",
        "gemini-2.0-flash",
      ),
    keyHint = "AIza…",
    supportsFreeTier = true,
  ),
  OPENAI(
    label = "OpenAI",
    shortLabel = "OpenAI",
    defaultBaseUrl = "https://api.openai.com/v1",
    defaultModel = "gpt-4o-mini",
    presetModels =
      listOf(
        "gpt-4o-mini",
        "gpt-4.1-mini",
        "gpt-4o",
        "o4-mini",
      ),
    keyHint = "sk-proj-…",
  ),
  CLAUDE(
    label = "Anthropic Claude",
    shortLabel = "Claude",
    defaultBaseUrl = "https://api.anthropic.com/v1",
    defaultModel = "claude-sonnet-4-20250514",
    presetModels =
      listOf(
        "claude-sonnet-4-20250514",
        "claude-3-5-haiku-latest",
        "claude-3-7-sonnet-latest",
      ),
    keyHint = "sk-ant-…",
  ),
  CUSTOM_OPENAI(
    label = "OpenAI-Compatible (API Key)",
    shortLabel = "Compatible",
    defaultBaseUrl = "https://api.groq.com/openai/v1",
    defaultModel = "llama-3.3-70b-versatile",
    presetModels =
      listOf(
        "llama-3.3-70b-versatile",
        "deepseek-chat",
        "gemini-2.5-flash",
        "mistral-small-latest",
      ),
    keyHint = "Enter API key (optional for local Ollama)",
    supportsFreeTier = true,
  );

  companion object {
    fun fromRaw(raw: String?): AiProviderType =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPENROUTER
  }
}

data class OpenAiCompatiblePreset(
  val label: String,
  val baseUrl: String,
  val defaultModel: String,
  val keyHint: String,
  val isLocal: Boolean = false,
)

val OPENAI_COMPATIBLE_PRESETS: List<OpenAiCompatiblePreset> =
  listOf(
    OpenAiCompatiblePreset(
      label = "Groq Free",
      baseUrl = "https://api.groq.com/openai/v1",
      defaultModel = "llama-3.3-70b-versatile",
      keyHint = "gsk_…",
    ),
    OpenAiCompatiblePreset(
      label = "Gemini API",
      baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
      defaultModel = "gemini-2.5-flash",
      keyHint = "AIza…",
    ),
    OpenAiCompatiblePreset(
      label = "DeepSeek",
      baseUrl = "https://api.deepseek.com/v1",
      defaultModel = "deepseek-chat",
      keyHint = "sk-…",
    ),
    OpenAiCompatiblePreset(
      label = "Mistral",
      baseUrl = "https://api.mistral.ai/v1",
      defaultModel = "mistral-small-latest",
      keyHint = "Mistral API key",
    ),
    OpenAiCompatiblePreset(
      label = "Ollama Local",
      baseUrl = "http://10.0.2.2:11434/v1",
      defaultModel = "llama3.2",
      keyHint = "Optional for local Ollama",
      isLocal = true,
    ),
  )

enum class AiRiskProfile(val label: String, val guidance: String) {
  CONSERVATIVE("Conservative", "Capital preservation, Category A dividend leaders, tight downside limits."),
  MODERATE("Moderate", "Balanced quality growth & income, disciplined entry/exit ranges."),
  AGGRESSIVE("Aggressive", "Higher momentum/swing potential with strict stop-loss & position sizing.");

  companion object {
    fun fromRaw(raw: String?): AiRiskProfile =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MODERATE
  }
}

enum class AiHorizon(val label: String, val guidance: String) {
  SHORT_TERM("Short-Term (Days–4w)", "Focus on momentum, liquidity, near-term resistance, and tighter stops."),
  SWING("Swing (1–6 mo)", "Balance price trend, pullback entries, and mean-reversion profit taking."),
  LONG_TERM("Long-Term (6m–3y+)", "Prioritize business durability, Category A quality, valuation, and compounding.");

  companion object {
    fun fromRaw(raw: String?): AiHorizon =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SWING
  }
}

data class AiProviderConfig(
  val id: String,
  val providerType: AiProviderType,
  val displayName: String,
  val modelId: String,
  val customBaseUrl: String = "",
  val isActive: Boolean = false,
  val createdAtMillis: Long = 0L,
) {
  val effectiveBaseUrl: String
    get() =
      customBaseUrl.trim().trimEnd('/').ifBlank { providerType.defaultBaseUrl }

  val effectiveModelId: String
    get() = modelId.trim().ifBlank { providerType.defaultModel }
}

data class AiPreferences(
  val enabled: Boolean = true,
  val syncWithDailyBrief: Boolean = true,
  val selectedMarketCode: String = "DSE",
  val minPricePerShare: Double = 20.0,
  val maxPricePerShare: Double = 150.0,
  val riskProfile: AiRiskProfile = AiRiskProfile.MODERATE,
  val horizon: AiHorizon = AiHorizon.SWING,
  val maxBuySuggestions: Int = 5,
  val userGoalNote: String = "",
  val setupCompleted: Boolean = false,
  val selectedProviderIds: Set<String> = emptySet(),
)

data class AiBuySuggestion(
  val symbol: String,
  val companyName: String,
  val exchangeCode: String,
  val currentPrice: Double,
  val suggestedEntryRange: String,
  val targetPrice: String,
  val stopLoss: String,
  val sector: String,
  val category: String,
  val confidence: String,
  val convictionScore: Int,
  val whyMatchesPriceRange: String,
  val thesis: String,
  val risks: String,
  val peRatio: String = "",
  val eps: String = "",
  val growthOutlook: String = "",
  val dividendYield: String = "",
)

data class AiHoldingAdvice(
  val symbol: String,
  val exchangeCode: String,
  val sharesHeld: Double,
  val avgCostPrice: Double,
  val currentPrice: Double,
  val unrealizedPnLPct: Double,
  val recommendation: String,
  val urgency: String,
  val targetExitPrice: String,
  val stopLossPrice: String,
  val confidence: String,
  val historicalPattern: String,
  val rationale: String,
  val keyRisk: String,
  val fundamentalSummary: String = "",
) {
  val normalizedAction: String
    get() = recommendation.trim().uppercase()

  val isSellSignal: Boolean
    get() =
      normalizedAction.contains("SELL") ||
        normalizedAction.contains("TRIM") ||
        normalizedAction.contains("EXIT") ||
        normalizedAction.contains("STOP-LOSS") ||
        normalizedAction.contains("STOP LOSS") ||
        normalizedAction.contains("PARTIAL PROFIT")
}

data class AiDseCandidate(
  val ticker: String,
  val ltp: Double,
  val changePct: Double,
  val tradeCount: Int,
  val volume: Long,
)

data class AiDseHoldingSnapshot(
  val ticker: String,
  val quantity: Double,
  val avgBuyPrice: Double,
  val ltp: Double,
  val netPnLAfterCommission: Double,
  val netPnLPctAfterCommission: Double,
)

data class AiDseFilteredPayload(
  val maxPriceBdt: Double,
  val pickCount: Int,
  val topCandidates: List<AiDseCandidate>,
  val topGainers: List<AiDseCandidate>,
  val topLosers: List<AiDseCandidate>,
  val userHoldings: List<AiDseHoldingSnapshot>,
  val totalScanned: Int,
  val eligibleCount: Int,
  val syncedAtMillis: Long,
  val isFromCache: Boolean,
  val isMarketClosed: Boolean,
  val sourceLabel: String,
)

data class AiAnalysisReport(
  val generatedAtMillis: Long,
  val providerLabel: String,
  val modelId: String,
  val marketCode: String,
  val priceRangeLabel: String,
  val currencySymbol: String,
  val marketOutlook: String,
  val portfolioHealthSummary: String,
  val lessonsFromHistory: String,
  val briefHeadline: String,
  val briefBullets: List<String>,
  val buySuggestions: List<AiBuySuggestion>,
  val holdingAdvice: List<AiHoldingAdvice>,
  val disclaimer: String,
  val analyzedStocksCount: Int,
  val analyzedHoldingsCount: Int,
  val historyBarsAnalyzed: Int,
  val rawFallbackText: String = "",
  val marketPulse: String = "",
  val marketDataSyncedAtMillis: Long = 0L,
  val isCachedMarketData: Boolean = false,
  val isDseMarketClosed: Boolean = false,
)

data class AiConnectionTestResult(
  val ok: Boolean,
  val message: String,
  val latencyMillis: Long,
  val modelEcho: String = "",
)

data class AiModelEntry(
  val id: String,
  val name: String,
  val contextLength: Int = 0,
  val isFree: Boolean = false,
) {
  fun formattedContextLength(): String =
    when {
      contextLength >= 1_000_000 -> "${contextLength / 1_000_000}M ctx"
      contextLength >= 1_000 -> "${contextLength / 1_000}k ctx"
      else -> ""
    }
}

data class HoldingHistoryContext(
  val symbol: String,
  val exchangeCode: String,
  val category: String,
  val sharesHeld: Double,
  val avgBuyPrice: Double,
  val currentPrice: Double,
  val unrealizedPnL: Double,
  val unrealizedPnLPct: Double,
  val realizedPnL: Double,
  val buyTradesSummary: String,
  val sellTradesSummary: String,
  val holdingDays: Long,
  val priceBarsSummary: String,
  val barCount: Int,
)

data class AiProviderRunResult(
  val providerId: String,
  val providerLabel: String,
  val modelId: String,
  val report: AiAnalysisReport? = null,
  val errorMessage: String? = null,
  val latencyMillis: Long = 0L,
) {
  val isSuccess: Boolean get() = report != null
}

data class AiMultiProviderBatch(
  val batchId: String,
  val createdAtMillis: Long,
  val marketCode: String,
  val priceRangeLabel: String,
  val results: List<AiProviderRunResult>,
) {
  val successfulResults: List<AiProviderRunResult>
    get() = results.filter { it.report != null }

  val consensusBuySymbols: Map<String, Int>
    get() {
      val counts = LinkedHashMap<String, Int>()
      successfulResults.forEach { run ->
        run.report?.buySuggestions
          ?.map { it.symbol.trim().uppercase() }
          ?.filter { it.isNotEmpty() }
          ?.distinct()
          ?.forEach { sym -> counts[sym] = (counts[sym] ?: 0) + 1 }
      }
      return counts.filterValues { it >= 2 }
    }

  val consensusSellSymbols: Map<String, Int>
    get() {
      val counts = LinkedHashMap<String, Int>()
      successfulResults.forEach { run ->
        run.report?.holdingAdvice
          ?.filter { it.isSellSignal }
          ?.map { it.symbol.trim().uppercase() }
          ?.filter { it.isNotEmpty() }
          ?.distinct()
          ?.forEach { sym -> counts[sym] = (counts[sym] ?: 0) + 1 }
      }
      return counts.filterValues { it >= 2 }
    }
}
