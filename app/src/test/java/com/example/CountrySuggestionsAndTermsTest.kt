package com.example

import com.example.domain.CountrySuggestionsCatalog
import com.example.domain.MarketTermCategory
import com.example.domain.MarketTermsCatalog
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CountrySuggestionsAndTermsTest {

  @Test
  fun countryCatalog_resolvesBangladeshUnitedStatesAndFallbackSafely() {
    assertEquals(
      "BD",
      CountrySuggestionsCatalog.detectCountryCode(
        Locale.Builder().setLanguage("bn").setRegion("BD").build()
      ),
    )
    assertEquals("US", CountrySuggestionsCatalog.detectCountryCode(Locale.US))
    assertEquals("BD", CountrySuggestionsCatalog.detectCountryCode(Locale.ROOT))

    val bd = CountrySuggestionsCatalog.resolveProfile("bd")
    assertEquals("Bangladesh", bd.countryName)
    assertEquals("৳", bd.currencySymbol)
    assertTrue(bd.suggestedExchanges.any { it.code == "DSE" })
    assertTrue(bd.suggestedExchanges.any { it.code == "CSE" })
    assertTrue(bd.suggestedBrokers.isNotEmpty())

    val us = CountrySuggestionsCatalog.resolveProfile("US")
    assertEquals("$", us.currencySymbol)
    assertTrue(us.suggestedExchanges.any { it.code == "NASDAQ" })

    val fallback = CountrySuggestionsCatalog.resolveProfile("ZZ")
    assertTrue(fallback.suggestedExchanges.isNotEmpty())
    assertTrue(fallback.suggestedBrokers.isNotEmpty())
  }

  @Test
  fun marketTermsCatalog_filtersByCategoryAndQuery() {
    val all = MarketTermsCatalog.filterTerms(MarketTermCategory.ALL, "")
    assertTrue(all.size >= 15)

    val ltpMatches = MarketTermsCatalog.filterTerms(MarketTermCategory.ALL, "LTP")
    assertTrue(ltpMatches.any { it.badge.equals("LTP", ignoreCase = true) })

    val cseMatches = MarketTermsCatalog.filterTerms(MarketTermCategory.EXCHANGES, "CASPI")
    assertTrue(cseMatches.any { it.badge.contains("CASPI") || it.title.contains("CASPI") })

    val emptyMatches = MarketTermsCatalog.filterTerms(MarketTermCategory.ALL, "nonexistent_term_xyz")
    assertTrue(emptyMatches.isEmpty())
  }

  @Test
  fun multiSignalRegionDetection_prioritizesNetworkSimTimeZoneAndLocale() {
    val networkWins =
      CountrySuggestionsCatalog.detectBestRegionFromSignals(
        networkCountryIso = "bd",
        simCountryIso = "gb",
        timeZoneId = "America/New_York",
        locale = Locale.US,
      )
    assertEquals("BD", networkWins.countryCode)
    assertEquals("Mobile Network", networkWins.sourceLabel)

    val simWins =
      CountrySuggestionsCatalog.detectBestRegionFromSignals(
        networkCountryIso = "",
        simCountryIso = "in",
        timeZoneId = "America/New_York",
        locale = Locale.US,
      )
    assertEquals("IN", simWins.countryCode)
    assertEquals("SIM Card", simWins.sourceLabel)

    // Solves user in Dhaka whose Android phone language is set to English (US)
    val timezoneWinsOverUsLanguage =
      CountrySuggestionsCatalog.detectBestRegionFromSignals(
        networkCountryIso = null,
        simCountryIso = null,
        timeZoneId = "Asia/Dhaka",
        locale = Locale.US,
      )
    assertEquals("BD", timezoneWinsOverUsLanguage.countryCode)
    assertEquals("Time Zone", timezoneWinsOverUsLanguage.sourceLabel)

    val localeFallback =
      CountrySuggestionsCatalog.detectBestRegionFromSignals(
        networkCountryIso = null,
        simCountryIso = null,
        timeZoneId = "Etc/UTC",
        locale = Locale.UK,
      )
    assertEquals("GB", localeFallback.countryCode)
    assertEquals("Device Locale", localeFallback.sourceLabel)
  }
}
