package com.example.domain

import com.example.model.ExchangeSourceType
import java.net.URI
import java.util.Locale

data class ExchangeSourceValidationResult(
  val isValid: Boolean,
  val normalizedCode: String = "",
  val normalizedName: String = "",
  val normalizedUrl: String = "",
  val errorMessage: String? = null,
)

object ExchangeSourceValidator {

  fun validate(
    rawCode: String,
    rawName: String,
    sourceType: ExchangeSourceType,
    rawUrl: String,
  ): ExchangeSourceValidationResult {
    val cleanCode =
      rawCode.trim()
        .uppercase(Locale.US)
        .replace(Regex("\\s+"), "_")
        .replace(Regex("[^A-Z0-9_\\-]"), "")
        .take(20)

    if (cleanCode.length < 2 || !cleanCode.any { it in 'A'..'Z' }) {
      return ExchangeSourceValidationResult(
        isValid = false,
        errorMessage = "Exchange code must be 2-20 characters (letters/numbers, e.g. DSE, LSE).",
      )
    }

    val cleanName = rawName.trim().replace(Regex("\\s+"), " ").ifBlank { cleanCode }.take(60)
    val cleanUrl = rawUrl.trim()

    if (sourceType != ExchangeSourceType.LOCAL_FILE) {
      if (cleanUrl.isBlank()) {
        return ExchangeSourceValidationResult(
          isValid = false,
          errorMessage = "Enter a valid http:// or https:// feed URL.",
        )
      }
      if (cleanUrl.any { it.isWhitespace() }) {
        return ExchangeSourceValidationResult(
          isValid = false,
          errorMessage = "Feed URL cannot contain spaces.",
        )
      }
      val parsedUri =
        runCatching { URI(cleanUrl) }.getOrNull()
          ?: return ExchangeSourceValidationResult(
            isValid = false,
            errorMessage = "Malformed URL format.",
          )
      val scheme = parsedUri.scheme?.lowercase(Locale.US).orEmpty()
      val host = parsedUri.host?.trim().orEmpty()
      if (scheme !in setOf("http", "https") || host.isBlank() || !host.contains('.')) {
        return ExchangeSourceValidationResult(
          isValid = false,
          errorMessage = "URL must start with https:// or http:// and include a valid domain.",
        )
      }
    }

    return ExchangeSourceValidationResult(
      isValid = true,
      normalizedCode = cleanCode,
      normalizedName = cleanName,
      normalizedUrl = cleanUrl,
      errorMessage = null,
    )
  }
}
