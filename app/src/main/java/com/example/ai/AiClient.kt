package com.example.ai

import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

object AiClient {

  private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
  private const val OPENROUTER_MODELS_URL = "https://openrouter.ai/api/v1/models"
  private const val MODEL_CACHE_TTL_MS = 15 * 60 * 1000L
  internal const val OPENROUTER_MAX_RETRIES = 2
  internal const val OPENROUTER_RETRY_DELAY_MS = 2000L

  @Volatile private var cachedOpenRouterModels: List<AiModelEntry>? = null
  @Volatile private var cachedOpenRouterModelsAtMillis: Long = 0L

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(90, TimeUnit.SECONDS)
      .writeTimeout(30, TimeUnit.SECONDS)
      .build()
  }

  fun fallbackOpenRouterModels(): List<AiModelEntry> =
    listOf(
      AiModelEntry(
        id = "openrouter/free",
        name = "Free Models Router (Auto)",
        contextLength = 0,
        isFree = true,
      ),
      AiModelEntry(
        id = "meta-llama/llama-3.3-70b-instruct:free",
        name = "Meta: Llama 3.3 70B Instruct (free)",
        contextLength = 131_072,
        isFree = true,
      ),
      AiModelEntry(
        id = "deepseek/deepseek-r1:free",
        name = "DeepSeek: R1 (free)",
        contextLength = 163_840,
        isFree = true,
      ),
      AiModelEntry(
        id = "google/gemini-2.0-flash-exp:free",
        name = "Google: Gemini 2.0 Flash Experimental (free)",
        contextLength = 1_048_576,
        isFree = true,
      ),
      AiModelEntry(
        id = "qwen/qwen-2.5-72b-instruct:free",
        name = "Qwen: Qwen2.5 72B Instruct (free)",
        contextLength = 32_768,
        isFree = true,
      ),
      AiModelEntry(
        id = "mistralai/mistral-small-3.1-24b-instruct:free",
        name = "Mistral: Mistral Small 3.1 24B (free)",
        contextLength = 128_000,
        isFree = true,
      ),
    )

  suspend fun fetchOpenRouterModels(forceRefresh: Boolean = false): Result<List<AiModelEntry>> =
    withContext(Dispatchers.IO) {
      val now = System.currentTimeMillis()
      val cached = cachedOpenRouterModels
      if (!forceRefresh && cached != null && (now - cachedOpenRouterModelsAtMillis) < MODEL_CACHE_TTL_MS) {
        return@withContext Result.success(cached)
      }
      val request =
        Request.Builder()
          .url(OPENROUTER_MODELS_URL)
          .get()
          .header("Accept", "application/json")
          .header("User-Agent", "LedgeX-Android")
          .build()
      try {
        httpClient.newCall(request).execute().use { response ->
          val bodyText = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            return@withContext Result.failure(
              IllegalStateException("OpenRouter model index returned HTTP ${response.code}.")
            )
          }
          val parsed = parseOpenRouterModelsJson(bodyText)
          if (parsed.isEmpty()) {
            return@withContext Result.failure(
              IllegalStateException("No models found in OpenRouter index.")
            )
          }
          cachedOpenRouterModels = parsed
          cachedOpenRouterModelsAtMillis = now
          Result.success(parsed)
        }
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(
            e.localizedMessage?.takeIf { it.isNotBlank() }
              ?: "Couldn't load OpenRouter model index."
          )
        )
      }
    }

  fun parseOpenRouterModelsJson(responseBody: String): List<AiModelEntry> {
    val root = SimpleJson.parseObject(responseBody) ?: return emptyList()
    val data = root["data"] as? List<*> ?: return emptyList()
    val seen = HashSet<String>()
    val entries = ArrayList<AiModelEntry>(data.size + 1)
    for (item in data) {
      val map = item as? Map<*, *> ?: continue
      val id = (map["id"] as? String)?.trim().orEmpty()
      if (id.isEmpty() || !seen.add(id.lowercase(Locale.US))) continue
      val name = (map["name"] as? String)?.trim().takeUnless { it.isNullOrBlank() } ?: id
      val ctx = (map["context_length"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
      val pricing = map["pricing"] as? Map<*, *>
      val promptPrice = parsePricingNumber(pricing?.get("prompt"))
      val completionPrice = parsePricingNumber(pricing?.get("completion"))
      val isFree =
        id.equals("openrouter/free", ignoreCase = true) ||
          id.endsWith(":free", ignoreCase = true) ||
          (promptPrice == 0.0 && completionPrice == 0.0)
      entries.add(AiModelEntry(id = id, name = name, contextLength = ctx, isFree = isFree))
    }
    if (entries.isEmpty()) return emptyList()
    if (!seen.contains("openrouter/free")) {
      entries.add(
        AiModelEntry(
          id = "openrouter/free",
          name = "Free Models Router (Auto)",
          contextLength = 0,
          isFree = true,
        )
      )
    }
    return entries.sortedWith(
      compareByDescending<AiModelEntry> { it.id.equals("openrouter/free", ignoreCase = true) }
        .thenByDescending { it.isFree }
        .thenBy { it.name.lowercase(Locale.US) }
        .thenBy { it.id.lowercase(Locale.US) }
    )
  }

  fun filterOpenRouterModels(
    models: List<AiModelEntry>,
    query: String,
    freeOnly: Boolean,
  ): List<AiModelEntry> {
    val q = query.trim().lowercase(Locale.US)
    return models.filter { entry ->
      if (freeOnly && !entry.isFree) return@filter false
      if (q.isEmpty()) true
      else entry.id.lowercase(Locale.US).contains(q) || entry.name.lowercase(Locale.US).contains(q)
    }
  }

  private fun parsePricingNumber(raw: Any?): Double? =
    when (raw) {
      is Number -> raw.toDouble()
      is String -> raw.trim().toDoubleOrNull()
      else -> null
    }

  fun isLocalHostUrl(rawUrl: String): Boolean {
    val parsed = rawUrl.trim().toHttpUrlOrNull() ?: return false
    val host = parsed.host.lowercase(Locale.US)
    return host == "localhost" ||
      host == "127.0.0.1" ||
      host == "10.0.2.2" ||
      host.endsWith(".local")
  }

  fun validateEndpointUrl(rawUrl: String): Result<String> {
    val trimmed = rawUrl.trim().trimEnd('/')
    val parsed = trimmed.toHttpUrlOrNull()
      ?: return Result.failure(IllegalArgumentException("Enter a valid API base URL (e.g. https://openrouter.ai/api/v1)."))
    val scheme = parsed.scheme.lowercase(Locale.US)
    if (scheme != "https" && scheme != "http") {
      return Result.failure(IllegalArgumentException("Only HTTPS (or local HTTP) endpoints are allowed."))
    }
    if (scheme == "http" && !isLocalHostUrl(trimmed)) {
      return Result.failure(IllegalArgumentException("Use HTTPS for remote AI endpoints to protect your API key."))
    }
    return Result.success(trimmed)
  }

  fun buildChatUrl(config: AiProviderConfig): Result<String> {
    val baseResult = validateEndpointUrl(config.effectiveBaseUrl)
    val base = baseResult.getOrElse { return Result.failure(it) }
    val url =
      when (config.providerType) {
        AiProviderType.GEMINI -> {
          val encodedModel = URLEncoder.encode(config.effectiveModelId, "UTF-8").replace("+", "%20")
          "$base/models/$encodedModel:generateContent"
        }
        AiProviderType.CLAUDE -> "$base/messages"
        AiProviderType.OPENROUTER,
        AiProviderType.OPENAI,
        AiProviderType.CUSTOM_OPENAI -> {
          if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        }
      }
    return Result.success(url)
  }

  suspend fun testConnection(
    config: AiProviderConfig,
    apiKey: String,
  ): AiConnectionTestResult {
    val startMs = System.currentTimeMillis()
    val res =
      generateCompletion(
        config = config,
        apiKey = apiKey,
        systemPrompt = "You are a connectivity check assistant. Reply with exactly: OK",
        userPrompt = "Ping",
        maxTokens = 24,
      )
    val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
    return res.fold(
      onSuccess = { text ->
        AiConnectionTestResult(
          ok = true,
          message = "Connected to ${config.displayName} (${config.effectiveModelId}) in ${latency} ms.",
          latencyMillis = latency,
          modelEcho = text.trim().take(60),
        )
      },
      onFailure = { err ->
        AiConnectionTestResult(
          ok = false,
          message = err.localizedMessage ?: "Connection failed.",
          latencyMillis = latency,
        )
      },
    )
  }

  suspend fun generateCompletion(
    config: AiProviderConfig,
    apiKey: String,
    systemPrompt: String,
    userPrompt: String,
    maxTokens: Int = 4096,
    expectJson: Boolean = false,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      val cleanKey = apiKey.trim()
      val isLocal =
        config.providerType == AiProviderType.CUSTOM_OPENAI && isLocalHostUrl(config.effectiveBaseUrl)
      if (!isLocal && cleanKey.isEmpty()) {
        return@withContext Result.failure(
          IllegalArgumentException("API key is required for ${config.providerType.shortLabel}.")
        )
      }

      val targetUrl = buildChatUrl(config).getOrElse { return@withContext Result.failure(it) }
      val requestBodyJson =
        when (config.providerType) {
          AiProviderType.GEMINI ->
            buildGeminiBody(
              systemPrompt = systemPrompt,
              userPrompt = userPrompt,
              maxTokens = if (expectJson) maxOf(maxTokens, 8192) else maxTokens,
              expectJson = expectJson,
            )
          AiProviderType.CLAUDE ->
            buildClaudeBody(config.effectiveModelId, systemPrompt, userPrompt, maxTokens)
          AiProviderType.OPENROUTER,
          AiProviderType.OPENAI,
          AiProviderType.CUSTOM_OPENAI ->
            buildOpenAiBody(config.effectiveModelId, systemPrompt, userPrompt, maxTokens)
        }

      val builder =
        Request.Builder()
          .url(targetUrl)
          .post(requestBodyJson.toRequestBody(JSON_MEDIA_TYPE))
          .header("Content-Type", "application/json")
          .header("User-Agent", "LedgeX-Android")

      when (config.providerType) {
        AiProviderType.GEMINI -> {
          // Pass Gemini key in header rather than URL query string so it never leaks into logs/URLs.
          builder.header("x-goog-api-key", cleanKey)
        }
        AiProviderType.CLAUDE -> {
          builder.header("x-api-key", cleanKey)
          builder.header("anthropic-version", "2023-06-01")
        }
        AiProviderType.OPENROUTER -> {
          builder.header("Authorization", "Bearer $cleanKey")
          builder.header("HTTP-Referer", "https://github.com/abidursaim/LedgeX")
          builder.header("X-Title", "LedgeX")
        }
        AiProviderType.OPENAI,
        AiProviderType.CUSTOM_OPENAI -> {
          if (cleanKey.isNotEmpty()) {
            builder.header("Authorization", "Bearer $cleanKey")
          }
        }
      }

      val maxRetries =
        if (config.providerType == AiProviderType.OPENROUTER) OPENROUTER_MAX_RETRIES else 0
      executeWithRetry(
        maxRetries = maxRetries,
        retryDelayMs = OPENROUTER_RETRY_DELAY_MS,
        sleep = { delay(it) },
        attemptBlock = { executeSingleCompletion(builder.build(), config) },
      )
    }

  internal data class AttemptOutcome(
    val result: Result<String>,
    val shouldRetry: Boolean,
  )

  internal suspend fun executeWithRetry(
    maxRetries: Int,
    retryDelayMs: Long,
    sleep: suspend (Long) -> Unit,
    attemptBlock: suspend (attemptIndex: Int) -> AttemptOutcome,
  ): Result<String> {
    var lastResult: Result<String> =
      Result.failure(IllegalStateException("AI request did not execute."))
    val totalAttempts = maxRetries.coerceAtLeast(0) + 1
    for (attempt in 0 until totalAttempts) {
      val outcome = attemptBlock(attempt)
      lastResult = outcome.result
      if (outcome.result.isSuccess || !outcome.shouldRetry || attempt >= totalAttempts - 1) {
        return outcome.result
      }
      if (retryDelayMs > 0L) {
        sleep(retryDelayMs)
      }
    }
    return lastResult
  }

  private fun executeSingleCompletion(
    request: Request,
    config: AiProviderConfig,
  ): AttemptOutcome {
    return try {
      httpClient.newCall(request).execute().use { response ->
        val bodyText = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
          val retryableRateLimit =
            config.providerType == AiProviderType.OPENROUTER && response.code == 429
          return AttemptOutcome(
            result = Result.failure(IllegalStateException(formatHttpError(response.code, bodyText, config))),
            shouldRetry = retryableRateLimit,
          )
        }
        val extracted = extractCompletionText(config.providerType, bodyText)
        if (extracted.isNullOrBlank()) {
          val finishHint = extractFinishReasonHint(config.providerType, bodyText)
          val retryableEmpty = config.providerType == AiProviderType.OPENROUTER
          return AttemptOutcome(
            result =
              Result.failure(
                IllegalStateException(
                  finishHint
                    ?: "Provider returned an empty response. Try another model or retry."
                )
              ),
            shouldRetry = retryableEmpty,
          )
        }
        AttemptOutcome(
          result = Result.success(extracted),
          shouldRetry = false,
        )
      }
    } catch (e: Exception) {
      AttemptOutcome(
        result =
          Result.failure(
            IllegalStateException(
              e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Network error while contacting ${config.providerType.shortLabel}."
            )
          ),
        shouldRetry = false,
      )
    }
  }

  internal fun buildOpenAiBody(
    modelId: String,
    systemPrompt: String,
    userPrompt: String,
    maxTokens: Int,
  ): String {
    val payload =
      linkedMapOf<String, Any?>(
        "model" to modelId,
        "temperature" to 0.25,
        "max_tokens" to maxTokens,
        "messages" to
          listOf(
            linkedMapOf("role" to "system", "content" to systemPrompt),
            linkedMapOf("role" to "user", "content" to userPrompt),
          ),
      )
    return SimpleJson.encode(payload)
  }

  internal fun buildGeminiBody(
    systemPrompt: String,
    userPrompt: String,
    maxTokens: Int,
    expectJson: Boolean = false,
  ): String {
    val generationConfig =
      linkedMapOf<String, Any?>(
        "temperature" to 0.25,
        "maxOutputTokens" to maxTokens,
      )
    if (expectJson) {
      generationConfig["responseMimeType"] = "application/json"
    }
    val payload =
      linkedMapOf<String, Any?>(
        "system_instruction" to
          linkedMapOf("parts" to listOf(linkedMapOf("text" to systemPrompt))),
        "contents" to
          listOf(
            linkedMapOf(
              "role" to "user",
              "parts" to listOf(linkedMapOf("text" to userPrompt)),
            )
          ),
        "generationConfig" to generationConfig,
      )
    return SimpleJson.encode(payload)
  }

  internal fun buildClaudeBody(
    modelId: String,
    systemPrompt: String,
    userPrompt: String,
    maxTokens: Int,
  ): String {
    val payload =
      linkedMapOf<String, Any?>(
        "model" to modelId,
        "max_tokens" to maxTokens,
        "temperature" to 0.25,
        "system" to systemPrompt,
        "messages" to
          listOf(linkedMapOf("role" to "user", "content" to userPrompt)),
      )
    return SimpleJson.encode(payload)
  }

  fun extractCompletionText(providerType: AiProviderType, responseBody: String): String? {
    val root = SimpleJson.parseObject(responseBody) ?: return null
    return when (providerType) {
      AiProviderType.GEMINI -> {
        val candidates = root["candidates"] as? List<*> ?: return null
        val first = candidates.firstOrNull() as? Map<*, *> ?: return null
        val content = first["content"] as? Map<*, *> ?: return null
        val parts = content["parts"] as? List<*> ?: return null
        // Skip internal thinking parts emitted by Gemini 2.5+ reasoning models so JSON stays clean.
        val answerParts =
          parts.mapNotNull { part ->
            val m = part as? Map<*, *> ?: return@mapNotNull null
            if (m["thought"] == true) return@mapNotNull null
            m["text"] as? String
          }
        answerParts.joinToString("").trim().takeIf { it.isNotEmpty() }
      }
      AiProviderType.CLAUDE -> {
        val content = root["content"] as? List<*> ?: return null
        content
          .mapNotNull { (it as? Map<*, *>)?.takeIf { m -> m["type"] == "text" }?.get("text") as? String }
          .joinToString("")
          .trim()
          .takeIf { it.isNotEmpty() }
      }
      AiProviderType.OPENROUTER,
      AiProviderType.OPENAI,
      AiProviderType.CUSTOM_OPENAI -> {
        val choices = root["choices"] as? List<*> ?: return null
        val first = choices.firstOrNull() as? Map<*, *> ?: return null
        val msg = first["message"] as? Map<*, *> ?: return null
        when (val c = msg["content"]) {
          is String -> c.trim().takeIf { it.isNotEmpty() }
          is List<*> ->
            c.mapNotNull { (it as? Map<*, *>)?.get("text") as? String }
              .joinToString("")
              .trim()
              .takeIf { it.isNotEmpty() }
          else -> null
        }
      }
    }
  }

  private fun extractFinishReasonHint(providerType: AiProviderType, responseBody: String): String? {
    val root = SimpleJson.parseObject(responseBody) ?: return null
    return when (providerType) {
      AiProviderType.GEMINI -> {
        val first = (root["candidates"] as? List<*>)?.firstOrNull() as? Map<*, *>
        val reason = (first?.get("finishReason") as? String)?.uppercase(Locale.US)
        val promptFeedback = root["promptFeedback"] as? Map<*, *>
        val blockReason = (promptFeedback?.get("blockReason") as? String)?.uppercase(Locale.US)
        when {
          reason == "MAX_TOKENS" ->
            "Gemini hit its token limit before finishing the response. Try gemini-2.5-flash or reduce max picks."
          reason == "SAFETY" || !blockReason.isNullOrBlank() ->
            "Gemini blocked the response (${blockReason ?: reason}). Try rephrasing your focus note."
          else -> null
        }
      }
      AiProviderType.OPENROUTER,
      AiProviderType.OPENAI,
      AiProviderType.CUSTOM_OPENAI -> {
        val first = (root["choices"] as? List<*>)?.firstOrNull() as? Map<*, *>
        val reason = (first?.get("finish_reason") as? String)?.lowercase(Locale.US)
        if (reason == "length") {
          "Model hit its output token limit before completing JSON. Try a faster model or fewer picks."
        } else null
      }
      AiProviderType.CLAUDE -> {
        val reason = (root["stop_reason"] as? String)?.lowercase(Locale.US)
        if (reason == "max_tokens") {
          "Claude hit its output token limit. Reduce max picks and retry."
        } else null
      }
    }
  }

  private fun formatHttpError(code: Int, body: String, config: AiProviderConfig): String {
    val apiMsg =
      runCatching {
        val root = SimpleJson.parseObject(body)
        val errObj = root?.get("error") as? Map<*, *>
        (errObj?.get("message") as? String)
          ?: (root?.get("message") as? String)
          ?: ""
      }.getOrDefault("").trim().take(180)

    val hint =
      when (code) {
        401 -> "Invalid API key for ${config.providerType.shortLabel}."
        402 -> "Insufficient balance/credits on ${config.providerType.shortLabel}. Pick a ':free' OpenRouter model or add credits."
        403 -> "Access denied by ${config.providerType.shortLabel}. Check API key permissions."
        404 -> "Model '${config.effectiveModelId}' or endpoint was not found."
        429 -> "Rate limit hit on ${config.providerType.shortLabel}. Retry shortly or switch model."
        else -> "${config.providerType.shortLabel} returned HTTP $code."
      }
    return if (apiMsg.isNotBlank()) "$hint ($apiMsg)" else hint
  }
}
