package com.example

import com.example.domain.ExchangeSourceValidator
import com.example.model.ExchangeSourceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExchangeSourceValidatorTest {

  @Test
  fun validate_validHttpsCustomFeed_normalizesAndPasses() {
    val result =
      ExchangeSourceValidator.validate(
        rawCode = " lse feed ",
        rawName = "  London   Stock Exchange ",
        sourceType = ExchangeSourceType.CUSTOM_URL,
        rawUrl = "  https://api.example.com/lse.json  ",
      )

    assertTrue(result.isValid)
    assertEquals("LSE_FEED", result.normalizedCode)
    assertEquals("London Stock Exchange", result.normalizedName)
    assertEquals("https://api.example.com/lse.json", result.normalizedUrl)
    assertNull(result.errorMessage)
  }

  @Test
  fun validate_localFileWithoutUrl_passesWithFallbackName() {
    val result =
      ExchangeSourceValidator.validate(
        rawCode = "tsx",
        rawName = "   ",
        sourceType = ExchangeSourceType.LOCAL_FILE,
        rawUrl = "",
      )

    assertTrue(result.isValid)
    assertEquals("TSX", result.normalizedCode)
    assertEquals("TSX", result.normalizedName)
  }

  @Test
  fun validate_rejectsInvalidCodeAndMalformedUrls() {
    val shortCode =
      ExchangeSourceValidator.validate(
        rawCode = "1",
        rawName = "Invalid",
        sourceType = ExchangeSourceType.CUSTOM_URL,
        rawUrl = "https://example.com/feed.json",
      )
    assertFalse(shortCode.isValid)
    assertNotNull(shortCode.errorMessage)

    val emptyUrl =
      ExchangeSourceValidator.validate(
        rawCode = "LSE",
        rawName = "London",
        sourceType = ExchangeSourceType.CUSTOM_URL,
        rawUrl = "",
      )
    assertFalse(emptyUrl.isValid)

    val ftpUrl =
      ExchangeSourceValidator.validate(
        rawCode = "LSE",
        rawName = "London",
        sourceType = ExchangeSourceType.CUSTOM_URL,
        rawUrl = "ftp://example.com/feed.json",
      )
    assertFalse(ftpUrl.isValid)

    val urlWithSpaces =
      ExchangeSourceValidator.validate(
        rawCode = "LSE",
        rawName = "London",
        sourceType = ExchangeSourceType.CUSTOM_URL,
        rawUrl = "https://example.com/my feed.json",
      )
    assertFalse(urlWithSpaces.isValid)
  }
}
