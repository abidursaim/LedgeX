package com.example

import com.example.model.HoldingPosition
import com.example.model.PortfolioAnalytics
import com.example.notification.MarketBriefNotificationManager
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketBriefNotificationTest {

  @Test
  fun calculateDelayUntilNextTime_sameDayFutureTime_returnsCorrectPositiveDifference() {
    val now = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 10)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }

    val delay = MarketBriefNotificationManager.calculateDelayUntilNextTime(
      targetHour = 14,
      targetMinute = 30,
      nowCalendar = now,
      intervalHours = 24,
    )

    assertEquals(16_200_000L, delay)
  }

  @Test
  fun calculateDelayUntilNextTime_passedTime_schedulesForNextDayOrNextInterval() {
    val now = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 18)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }

    val dailyDelay = MarketBriefNotificationManager.calculateDelayUntilNextTime(
      targetHour = 14,
      targetMinute = 30,
      nowCalendar = now,
      intervalHours = 24,
    )
    assertEquals(73_800_000L, dailyDelay)

    // With 12-hour interval, anchor at 09:00 rolls forward to 21:00 today = 3 hours later
    val twiceDailyDelay = MarketBriefNotificationManager.calculateDelayUntilNextTime(
      targetHour = 9,
      targetMinute = 0,
      nowCalendar = now,
      intervalHours = 12,
    )
    assertEquals(3 * 3_600_000L, twiceDailyDelay)

    // With 6-hour interval, anchor at 08:00 rolls forward to 20:00 today = 2 hours later
    val sixHourDelay = MarketBriefNotificationManager.calculateDelayUntilNextTime(
      targetHour = 8,
      targetMinute = 0,
      nowCalendar = now,
      intervalHours = 6,
    )
    assertEquals(2 * 3_600_000L, sixHourDelay)
  }

  @Test
  fun normalizeIntervalHours_supportsOnlyConfiguredHourlySteps() {
    assertEquals(6, MarketBriefNotificationManager.normalizeIntervalHours(6))
    assertEquals(8, MarketBriefNotificationManager.normalizeIntervalHours(8))
    assertEquals(12, MarketBriefNotificationManager.normalizeIntervalHours(12))
    assertEquals(24, MarketBriefNotificationManager.normalizeIntervalHours(24))
    assertEquals(24, MarketBriefNotificationManager.normalizeIntervalHours(5))
  }

  @Test
  fun manualBriefSlots_parseSerializeDeduplicateAndSortCorrectly() {
    val parsed = MarketBriefNotificationManager.parseBriefTimes("14:00, 10:00, 14:00, invalid, 25:99")
    assertEquals(2, parsed.size)
    assertEquals("10:00", parsed[0].format24h())
    assertEquals("10:00 AM", parsed[0].format12h())
    assertEquals("14:00", parsed[1].format24h())
    assertEquals("2:00 PM", parsed[1].format12h())
    assertEquals("10:00,14:00", MarketBriefNotificationManager.serializeBriefTimes(parsed))
    assertEquals("1st", MarketBriefNotificationManager.ordinalSlotLabel(0))
    assertEquals("2nd", MarketBriefNotificationManager.ordinalSlotLabel(1))
  }

  @Test
  fun formatProfitLossBrief_multipleHoldings_includesAllFiveMetrics() {
    val best = HoldingPosition(
      key = "DSE__BEXIMCO",
      symbol = "BEXIMCO",
      marketType = "DSE",
      shareCategory = "A",
      sharesHeld = 500.0,
      avgBuyPrice = 110.0,
      totalCostBasis = 55_000.0,
      totalBuyFees = 0.0,
      totalSellFees = 0.0,
      latestTradePrice = 135.0,
      manualCurrentPrice = null,
      effectivePrice = 135.0,
      marketValue = 67_500.0,
      unrealizedPnL = 12_500.0,
      unrealizedPnLPct = 22.73,
      realizedPnL = 0.0,
    )
    val worst = HoldingPosition(
      key = "DSE__ROBI",
      symbol = "ROBI",
      marketType = "DSE",
      shareCategory = "A",
      sharesHeld = 200.0,
      avgBuyPrice = 35.0,
      totalCostBasis = 7_000.0,
      totalBuyFees = 0.0,
      totalSellFees = 0.0,
      latestTradePrice = 30.0,
      manualCurrentPrice = null,
      effectivePrice = 30.0,
      marketValue = 6_000.0,
      unrealizedPnL = -1_000.0,
      unrealizedPnLPct = -14.29,
      realizedPnL = 0.0,
    )

    val analytics = PortfolioAnalytics(
      totalEquity = 150_000.0,
      cashBalance = 25_000.0,
      buyingPower = 25_000.0,
      investedCostBasis = 62_000.0,
      unrealizedPnL = 11_500.0,
      totalNetPnL = 18_500.0,
      netReturnPct = 14.25,
      holdings = listOf(best, worst),
      bestHolding = best,
      worstHolding = worst,
    )

    val (title, body) = MarketBriefNotificationManager.formatProfitLossBrief(
      analytics = analytics,
      currencySymbol = "৳",
      appName = "LedgeX Pro",
    )

    assertTrue(title.contains("📈"))
    assertTrue(title.contains("LedgeX Pro"))
    assertTrue(body.contains("Total Equity: ৳150,000.00"))
    assertTrue(body.contains("Buying Power: ৳25,000.00"))
    assertTrue(body.contains("Unrealized P/L: +৳11,500.00"))
    assertTrue(body.contains("Best: BEXIMCO"))
    assertTrue(body.contains("Worst: ROBI"))
  }

  @Test
  fun formatProfitLossBrief_singleHoldingInLossAndMissingQuote_handlesEdgeCases() {
    val missingQuote = HoldingPosition(
      key = "NASDAQ__AAPL",
      symbol = "AAPL",
      marketType = "NASDAQ",
      shareCategory = "Common",
      sharesHeld = 20.0,
      avgBuyPrice = 220.0,
      totalCostBasis = 4_400.0,
      totalBuyFees = 0.0,
      totalSellFees = 0.0,
      latestTradePrice = 0.0,
      manualCurrentPrice = null,
      effectivePrice = 0.0,
      marketValue = 0.0,
      unrealizedPnL = -4_400.0,
      unrealizedPnLPct = -100.0,
      realizedPnL = 0.0,
    )

    val analytics = PortfolioAnalytics(
      totalEquity = 10_000.0,
      cashBalance = 10_000.0,
      buyingPower = 10_000.0,
      investedCostBasis = 4_400.0,
      unrealizedPnL = -4_400.0,
      totalNetPnL = -4_400.0,
      netReturnPct = -30.55,
      holdings = listOf(missingQuote),
      worstHolding = missingQuote,
    )

    val (title, body) = MarketBriefNotificationManager.formatProfitLossBrief(
      analytics = analytics,
      currencySymbol = "$",
      appName = "MyFolio",
    )

    assertTrue(title.contains("📉"))
    assertTrue(title.contains("MyFolio"))
    assertTrue(body.contains("Buying Power: $10,000.00"))
    assertTrue(body.contains("Best: N/A"))
    assertTrue(body.contains("Worst: AAPL"))
    assertTrue(body.contains("missing live market quotes"))
  }

  @Test
  fun formatProfitLossBrief_emptyHoldings_includesZeroStateFiveMetrics() {
    val analytics = PortfolioAnalytics(
      totalEquity = 50_000.0,
      cashBalance = 50_000.0,
      buyingPower = 50_000.0,
      totalNetPnL = 0.0,
      netReturnPct = 0.0,
      holdings = emptyList(),
    )

    val (title, body) = MarketBriefNotificationManager.formatProfitLossBrief(
      analytics = analytics,
      currencySymbol = "৳",
      appName = "LedgeX",
    )

    assertTrue(title.contains("Brief: Equity ৳50,000.00"))
    assertTrue(body.contains("No active stock positions"))
    assertTrue(body.contains("Buying Power: ৳50,000.00"))
    assertTrue(body.contains("Unrealized P/L: ৳0.00"))
    assertTrue(body.contains("Best Holding: Unavailable"))
    assertTrue(body.contains("Worst Holding: Unavailable"))
  }
}
