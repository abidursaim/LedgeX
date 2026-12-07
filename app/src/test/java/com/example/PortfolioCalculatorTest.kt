package com.example

import com.example.domain.PortfolioCalculator
import com.example.model.LedgerRecord
import com.example.model.RecordType
import com.example.model.StockQuote
import org.junit.Assert.assertEquals
import org.junit.Test

class PortfolioCalculatorTest {

  @Test
  fun depositBuySellWithdrawal_calculatesBalanceEquityAndPnLAccurately() {
    val records =
      listOf(
        LedgerRecord(
          id = "1",
          type = RecordType.DEPOSIT.name,
          amount = 10000.0,
          fee = 0.0,
          tradeTimestampMillis = 1000L,
        ),
        LedgerRecord(
          id = "2",
          type = RecordType.BUY.name,
          amount = 2000.0,
          fee = 20.0,
          marketType = "DSE",
          shareCategory = "A",
          symbol = "GP",
          quantity = 10.0,
          pricePerShare = 200.0,
          tradeTimestampMillis = 2000L,
        ),
        LedgerRecord(
          id = "3",
          type = RecordType.SELL.name,
          amount = 1250.0,
          fee = 10.0,
          marketType = "DSE",
          shareCategory = "A",
          symbol = "GP",
          quantity = 5.0,
          pricePerShare = 250.0,
          tradeTimestampMillis = 3000L,
        ),
        LedgerRecord(
          id = "4",
          type = RecordType.WITHDRAWAL.name,
          amount = 1000.0,
          fee = 0.0,
          tradeTimestampMillis = 4000L,
        ),
      )

    val quotes =
      listOf(
        StockQuote(
          id = "DSE__GP",
          symbol = "GP",
          marketType = "DSE",
          currentPrice = 260.0,
        )
      )

    val analytics = PortfolioCalculator.compute(records, quotes)

    // Cash: 10000 - (2000 + 20) + (1250 - 10) - 1000 = 8220.0
    assertEquals(8220.0, analytics.cashBalance, 0.01)
    assertEquals(8220.0, analytics.buyingPower, 0.01)

    // Remaining GP shares: 5 shares @ avg cost 200 = 1000 cost basis
    assertEquals(1, analytics.holdings.size)
    val gp = analytics.holdings.first()
    assertEquals(5.0, gp.sharesHeld, 0.001)
    assertEquals(1000.0, gp.totalCostBasis, 0.01)

    // Market value at manual quote 260 = 5 * 260 = 1300
    assertEquals(1300.0, analytics.currentHoldingsValue, 0.01)
    assertEquals(300.0, analytics.unrealizedPnL, 0.01)

    // Realized PnL from selling 5 shares @ 250 (1250 - 10 fee - 1000 cost) = 240
    assertEquals(240.0, analytics.realizedPnL, 0.01)

    // Total Equity = 8220 cash + 1300 holdings = 9520
    assertEquals(9520.0, analytics.totalEquity, 0.01)

    // Net Deposits = 10000 - 1000 = 9000 -> Total Net P/L = 9520 - 9000 = +520
    assertEquals(9000.0, analytics.netDeposits, 0.01)
    assertEquals(520.0, analytics.totalNetPnL, 0.01)
    assertEquals(30.0, analytics.totalFees, 0.01)
    assertEquals(100.0, analytics.winRatePct, 0.01)
  }

  @Test
  fun percentageFee_andAccountIsolation_calculateCorrectly() {
    val feePct = 0.5 // 0.5% commission on both Buy & Sell
    val buySubtotal = 10.0 * 100.0 // 1000.0
    val buyFee = buySubtotal * (feePct / 100.0) // 5.0
    val sellSubtotal = 10.0 * 120.0 // 1200.0
    val sellFee = sellSubtotal * (feePct / 100.0) // 6.0

    val allRecords =
      listOf(
        LedgerRecord(
          id = "a1_dep",
          accountId = "acc_1",
          type = RecordType.DEPOSIT.name,
          amount = 5000.0,
          tradeTimestampMillis = 1000L,
        ),
        LedgerRecord(
          id = "a1_buy",
          accountId = "acc_1",
          type = RecordType.BUY.name,
          amount = buySubtotal,
          fee = buyFee,
          feePercent = feePct,
          marketType = "NASDAQ",
          shareCategory = "A",
          symbol = "AAPL",
          quantity = 10.0,
          pricePerShare = 100.0,
          tradeTimestampMillis = 2000L,
        ),
        LedgerRecord(
          id = "a1_sell",
          accountId = "acc_1",
          type = RecordType.SELL.name,
          amount = sellSubtotal,
          fee = sellFee,
          feePercent = feePct,
          marketType = "NASDAQ",
          shareCategory = "A",
          symbol = "AAPL",
          quantity = 10.0,
          pricePerShare = 120.0,
          tradeTimestampMillis = 3000L,
        ),
        LedgerRecord(
          id = "a2_dep",
          accountId = "acc_2",
          type = RecordType.DEPOSIT.name,
          amount = 2000.0,
          tradeTimestampMillis = 4000L,
        ),
      )

    val acc1 = PortfolioCalculator.compute(allRecords.filter { it.accountId == "acc_1" }, emptyList())
    // Cash = 5000 - (1000 + 5) + (1200 - 6) = 5189.0
    assertEquals(5189.0, acc1.cashBalance, 0.01)
    assertEquals(11.0, acc1.totalFees, 0.01)
    assertEquals(5.0, acc1.totalBuyFees, 0.01)
    assertEquals(6.0, acc1.totalSellFees, 0.01)
    assertEquals(189.0, acc1.totalNetPnL, 0.01)

    val acc2 = PortfolioCalculator.compute(allRecords.filter { it.accountId == "acc_2" }, emptyList())
    assertEquals(2000.0, acc2.cashBalance, 0.01)
    assertEquals(0.0, acc2.totalFees, 0.01)

    val combined = PortfolioCalculator.compute(allRecords, emptyList())
    assertEquals(7189.0, combined.cashBalance, 0.01)
  }

  @Test
  fun profitAndLossHoldings_exposeAccurateCostPercentageAndClassification() {
    val records =
      listOf(
        LedgerRecord(
          id = "d1",
          type = RecordType.DEPOSIT.name,
          amount = 50000.0,
          tradeTimestampMillis = 1000L,
        ),
        LedgerRecord(
          id = "b1",
          type = RecordType.BUY.name,
          amount = 10000.0,
          fee = 40.0,
          marketType = "DSE",
          shareCategory = "A",
          symbol = "GP",
          quantity = 50.0,
          pricePerShare = 200.0,
          tradeTimestampMillis = 2000L,
        ),
        LedgerRecord(
          id = "b2",
          type = RecordType.BUY.name,
          amount = 10000.0,
          fee = 40.0,
          marketType = "DSE",
          shareCategory = "B",
          symbol = "BEXIMCO",
          quantity = 100.0,
          pricePerShare = 100.0,
          tradeTimestampMillis = 3000L,
        ),
      )

    val quotes =
      listOf(
        StockQuote(id = "DSE__GP", symbol = "GP", marketType = "DSE", currentPrice = 240.0),
        StockQuote(id = "DSE__BEXIMCO", symbol = "BEXIMCO", marketType = "DSE", currentPrice = 85.0),
      )

    val analytics = PortfolioCalculator.compute(records, quotes)
    val gp = analytics.holdings.first { it.symbol == "GP" }
    val beximco = analytics.holdings.first { it.symbol == "BEXIMCO" }

    assertEquals(10000.0, gp.totalCostBasis, 0.01)
    assertEquals(200.0, gp.avgBuyPrice, 0.01)
    assertEquals(2000.0, gp.unrealizedPnL, 0.01)
    assertEquals(20.0, gp.unrealizedPnLPct, 0.01)
    assertEquals(true, gp.isInProfit)
    assertEquals(false, gp.isInLoss)

    assertEquals(10000.0, beximco.totalCostBasis, 0.01)
    assertEquals(100.0, beximco.avgBuyPrice, 0.01)
    assertEquals(-1500.0, beximco.unrealizedPnL, 0.01)
    assertEquals(-15.0, beximco.unrealizedPnLPct, 0.01)
    assertEquals(false, beximco.isInProfit)
    assertEquals(true, beximco.isInLoss)
  }

  @Test
  fun latestMarketQuotes_updatesHoldingsProfitLossAndRespectsNewerTimestamp() {
    val records =
      listOf(
        LedgerRecord(
          id = "dep1",
          type = RecordType.DEPOSIT.name,
          amount = 30000.0,
          tradeTimestampMillis = 1000L,
        ),
        LedgerRecord(
          id = "buy1",
          type = RecordType.BUY.name,
          amount = 10000.0,
          fee = 0.0,
          marketType = "DSE",
          shareCategory = "A",
          symbol = "BEXIMCO",
          quantity = 100.0,
          pricePerShare = 100.0,
          tradeTimestampMillis = 2000L,
        ),
      )

    // Without manual StockQuote, latest exchange catalog quote (115.5) drives holding value & P/L
    val marketQuotes =
      listOf(
        StockQuote(
          id = "DSE__BEXIMCO",
          symbol = "BEXIMCO",
          marketType = "DSE",
          currentPrice = 115.5,
          updatedAtMillis = 5000L,
        )
      )

    val fromMarket = PortfolioCalculator.compute(records, quotes = emptyList(), latestMarketQuotes = marketQuotes)
    val posMarket = fromMarket.holdings.first()
    assertEquals(115.5, posMarket.effectivePrice, 0.001)
    assertEquals(null, posMarket.manualCurrentPrice)
    assertEquals(11550.0, posMarket.marketValue, 0.01)
    assertEquals(1550.0, posMarket.unrealizedPnL, 0.01)
    assertEquals(15.5, posMarket.unrealizedPnLPct, 0.01)
    assertEquals(true, posMarket.isInProfit)

    // Newer manual quote (updatedAtMillis = 9000L) overrides older catalog quote (5000L)
    val newerManual =
      listOf(
        StockQuote(
          id = "DSE__BEXIMCO",
          symbol = "BEXIMCO",
          marketType = "DSE",
          currentPrice = 92.0,
          updatedAtMillis = 9000L,
        )
      )
    val fromManual = PortfolioCalculator.compute(records, quotes = newerManual, latestMarketQuotes = marketQuotes)
    val posManual = fromManual.holdings.first()
    assertEquals(92.0, posManual.effectivePrice, 0.001)
    assertEquals(92.0, posManual.manualCurrentPrice ?: 0.0, 0.001)
    assertEquals(-800.0, posManual.unrealizedPnL, 0.01)
    assertEquals(-8.0, posManual.unrealizedPnLPct, 0.01)
    assertEquals(true, posManual.isInLoss)
  }
}
