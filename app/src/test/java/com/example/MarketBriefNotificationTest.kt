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
    )

    // 4 hours and 30 minutes = 4.5 * 3,600,000 = 16,200,000 ms
    assertEquals(16_200_000L, delay)
  }

  @Test
  fun calculateDelayUntilNextTime_passedTime_schedulesForNextDay() {
    val now = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 18)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }

    val delay = MarketBriefNotificationManager.calculateDelayUntilNextTime(
      targetHour = 14,
      targetMinute = 30,
      nowCalendar = now,
    )

    // Next day at 14:30 is (24 - 18 + 14.5) hours = 20.5 hours = 73,800,000 ms
    assertEquals(73_800_000L, delay)
  }

  @Test
  fun formatProfitLossBrief_inProfit_formatsTitleAndHoldingAccurately() {
    val sampleHolding = HoldingPosition(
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

    val analytics = PortfolioAnalytics(
      totalEquity = 150_000.0,
      cashBalance = 25_000.0,
      totalNetPnL = 18_500.0,
      netReturnPct = 14.25,
      holdings = listOf(sampleHolding),
      bestHolding = sampleHolding,
    )

    val (title, body) = MarketBriefNotificationManager.formatProfitLossBrief(
      analytics = analytics,
      currencySymbol = "৳",
      appName = "Ledgex Pro",
    )

    assertTrue(title.contains("📈"))
    assertTrue(title.contains("Ledgex Pro"))
    assertTrue(title.contains("+৳18,500.00"))
    assertTrue(title.contains("+14.25%"))

    assertTrue(body.contains("Total Equity: ৳150,000.00"))
    assertTrue(body.contains("1 active holdings"))
    assertTrue(body.contains("BEXIMCO"))
  }

  @Test
  fun formatProfitLossBrief_inLoss_formatsTitleAndLaggingAccurately() {
    val sampleWorst = HoldingPosition(
      key = "NASDAQ__AAPL",
      symbol = "AAPL",
      marketType = "NASDAQ",
      shareCategory = "Tech",
      sharesHeld = 20.0,
      avgBuyPrice = 220.0,
      totalCostBasis = 4_400.0,
      totalBuyFees = 0.0,
      totalSellFees = 0.0,
      latestTradePrice = 190.0,
      manualCurrentPrice = null,
      effectivePrice = 190.0,
      marketValue = 3_800.0,
      unrealizedPnL = -600.0,
      unrealizedPnLPct = -13.64,
      realizedPnL = 0.0,
    )

    val analytics = PortfolioAnalytics(
      totalEquity = 85_000.0,
      cashBalance = 10_000.0,
      totalNetPnL = -7_200.0,
      netReturnPct = -7.83,
      holdings = listOf(sampleWorst),
      worstHolding = sampleWorst,
    )

    val (title, body) = MarketBriefNotificationManager.formatProfitLossBrief(
      analytics = analytics,
      currencySymbol = "$",
      appName = "MyFolio",
    )

    assertTrue(title.contains("📉"))
    assertTrue(title.contains("MyFolio"))
    assertTrue(title.contains("-$7,200.00"))
    assertTrue(body.contains("AAPL"))
  }

  @Test
  fun formatProfitLossBrief_emptyHoldings_formatsCashOnly() {
    val analytics = PortfolioAnalytics(
      totalEquity = 50_000.0,
      cashBalance = 50_000.0,
      totalNetPnL = 0.0,
      netReturnPct = 0.0,
      holdings = emptyList(),
    )

    val (title, body) = MarketBriefNotificationManager.formatProfitLossBrief(
      analytics = analytics,
      currencySymbol = "৳",
      appName = "Ledgex",
    )

    assertTrue(title.contains("Brief: Equity ৳50,000.00"))
    assertTrue(body.contains("No active stock positions"))
    assertTrue(body.contains("৳50,000.00"))
  }
}
