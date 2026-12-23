package com.example.ai

import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

object AiClient {

  private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(20, TimeUnit.SECONDS)
      .readTimeout(90, TimeUnit.SECONDS)
      .writeTimeout(30, TimeUnit.SECONDS)
      .build()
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
    maxTokens: Int = 2200,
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
          AiProviderType.GEMINI -> buildGeminiBody(systemPrompt, userPrompt, maxTokens)
          AiProviderType.CLAUDE -> buildClaudeBody(config.effectiveModelId, systemPrompt, userPrompt, maxTokens)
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
          builder.header("HTTP-Referer", "https://github.com/abidursaim/LedgeX-")
          builder.header("X-Title", "LedgeX")
        }
        AiProviderType.OPENAI,
        AiProviderType.CUSTOM_OPENAI -> {
          if (cleanKey.isNotEmpty()) {
            builder.header("Authorization", "Bearer $cleanKey")
          }
        }
      }

      try {
        httpClient.newCall(builder.build()).execute().use { response ->
          val bodyText = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            return@withContext Result.failure(
              IllegalStateException(formatHttpError(response.code, bodyText, config))
            )
          }
          val extracted = extractCompletionText(config.providerType, bodyText)
          if (extracted.isNullOrBlank()) {
            return@withContext Result.failure(
              IllegalStateException("Provider returned an empty response. Try another model or retry.")
            )
          }
          Result.success(extracted)
        }
      } catch (e: Exception) {
        Result.failure(
          IllegalStateException(
            e.localizedMessage?.takeIf { it.isNotBlank() }
              ?: "Network error while contacting ${config.providerType.shortLabel}."
          )
        )
      }
    }

  private fun buildOpenAiBody(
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

  private fun buildGeminiBody(
    systemPrompt: String,
    userPrompt: String,
    maxTokens: Int,
  ): String {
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
        "generationConfig" to
          linkedMapOf(
            "temperature" to 0.25,
            "maxOutputTokens" to maxTokens,
          ),
      )
    return SimpleJson.encode(payload)
  }

  private fun buildClaudeBody(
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
        parts.mapNotNull { (it as? Map<*, *>)?.get("text") as? String }.joinToString("").trim()
          .takeIf { it.isNotEmpty() }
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
