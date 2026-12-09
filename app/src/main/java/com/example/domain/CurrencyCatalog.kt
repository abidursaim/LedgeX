package com.example.domain

import java.util.Currency
import java.util.Locale

data class CurrencyInfo(
  val code: String,
  val symbol: String,
  val displayName: String,
  val isLocalOrDefault: Boolean = false,
)

object CurrencyCatalog {

  private val preferredPriorityOrder =
    listOf("BDT", "USD", "EUR", "GBP", "INR", "JPY", "AUD", "CAD", "SGD", "AED", "SAR", "CNY")

  private val wellKnownSymbols =
    mapOf(
      "BDT" to "৳",
      "USD" to "$",
      "EUR" to "€",
      "GBP" to "£",
      "INR" to "₹",
      "JPY" to "¥",
      "CNY" to "¥",
      "KRW" to "₩",
      "TRY" to "₺",
      "RUB" to "₽",
      "THB" to "฿",
      "PHP" to "₱",
      "VND" to "₫",
      "ILS" to "₪",
      "UAH" to "₴",
      "NGN" to "₦",
      "PKR" to "Rs",
      "LKR" to "Rs",
      "NPR" to "Rs",
      "CHF" to "CHF",
      "AED" to "AED",
      "SAR" to "SAR",
      "AUD" to "A$",
      "CAD" to "C$",
      "SGD" to "S$",
      "HKD" to "HK$",
      "MYR" to "RM",
      "IDR" to "Rp",
    )

  /**
   * Resolves the user's device locale currency symbol without requesting GPS permissions,
   * defaulting to Bangladeshi Taka ("৳") when the locale is Bangladesh or lacks a country currency.
   */
  fun resolveDefaultCurrencySymbol(locale: Locale = Locale.getDefault()): String {
    return resolveLocaleCurrency(locale).symbol
  }

  fun resolveLocaleCurrency(locale: Locale = Locale.getDefault()): CurrencyInfo {
    val country = locale.country
    if (country.isBlank() || country.equals("BD", ignoreCase = true)) {
      return CurrencyInfo(
        code = "BDT",
        symbol = "৳",
        displayName = "Bangladeshi Taka",
        isLocalOrDefault = true,
      )
    }
    return try {
      val currency = Currency.getInstance(locale)
      if (currency == null || currency.currencyCode == "XXX") {
        bdtFallback()
      } else {
        val code = currency.currencyCode
        val sym = resolveCompactSymbol(currency, locale)
        val name = currency.getDisplayName(locale).ifBlank { code }
        CurrencyInfo(
          code = code,
          symbol = sym,
          displayName = name,
          isLocalOrDefault = true,
        )
      }
    } catch (_: Exception) {
      bdtFallback()
    }
  }

  fun allCurrencies(locale: Locale = Locale.getDefault()): List<CurrencyInfo> {
    val localCurrency = resolveLocaleCurrency(locale)
    val available =
      try {
        Currency.getAvailableCurrencies()
      } catch (_: Exception) {
        emptySet()
      }

    val rawList =
      available
        .asSequence()
        .filter { c ->
          val code = c.currencyCode
          code.length == 3 && code != "XXX" && !code.startsWith("X")
        }
        .map { c ->
          val code = c.currencyCode
          val sym = resolveCompactSymbol(c, locale)
          val name =
            try {
              c.getDisplayName(locale).ifBlank { code }
            } catch (_: Exception) {
              code
            }
          CurrencyInfo(
            code = code,
            symbol = sym,
            displayName = name,
            isLocalOrDefault = code.equals(localCurrency.code, ignoreCase = true),
          )
        }
        .distinctBy { it.code }
        .toMutableList()

    if (rawList.none { it.code == "BDT" }) {
      rawList += CurrencyInfo("BDT", "৳", "Bangladeshi Taka", localCurrency.code == "BDT")
    }
    if (rawList.none { it.code == localCurrency.code }) {
      rawList += localCurrency
    }

    return rawList.sortedWith(
      compareBy<CurrencyInfo>(
        { !it.isLocalOrDefault },
        { if (it.code == "BDT") 0 else 1 },
        {
          val idx = preferredPriorityOrder.indexOf(it.code)
          if (idx >= 0) idx else Int.MAX_VALUE
        },
        { it.code },
      )
    )
  }

  fun quickPresetCurrencies(
    locale: Locale = Locale.getDefault(),
    countryCode: String? = null,
  ): List<CurrencyInfo> {
    val cleanCountry = countryCode?.trim()?.uppercase(Locale.US)?.takeIf { it.length == 2 }
    val resolvedLocale =
      if (cleanCountry != null) Locale.Builder().setLanguage(locale.language.ifBlank { "en" }).setRegion(cleanCountry).build()
      else locale
    val local = resolveLocaleCurrency(resolvedLocale)
    val allByCode = allCurrencies(resolvedLocale).associateBy { it.code }
    val codes =
      listOf(local.code, "BDT", "USD", "EUR", "GBP")
        .distinct()
        .take(4)
    return codes.mapNotNull { code ->
      if (code == local.code) local else allByCode[code]
    }
  }

  private fun resolveCompactSymbol(currency: Currency, locale: Locale): String {
    val code = currency.currencyCode
    wellKnownSymbols[code]?.let { return it }
    val raw =
      try {
        currency.getSymbol(locale)
      } catch (_: Exception) {
        code
      }
    return raw.trim().take(5).ifEmpty { code }
  }

  private fun bdtFallback() =
    CurrencyInfo(
      code = "BDT",
      symbol = "৳",
      displayName = "Bangladeshi Taka",
      isLocalOrDefault = true,
    )
}
