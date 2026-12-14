package com.example.domain

import com.example.model.CategoryAllocation
import com.example.model.EquityPoint
import com.example.model.HoldingPosition
import com.example.model.LedgerRecord
import com.example.model.MarketAllocation
import com.example.model.PortfolioAnalytics
import com.example.model.RecordPnL
import com.example.model.RecordType
import com.example.model.StockQuote
import kotlin.math.max
import kotlin.math.min

object PortfolioCalculator {

  fun holdingKey(marketType: String, symbol: String): String {
    val cleanMarket = marketType.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "_")
    val cleanSymbol = symbol.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "_")
    return "${cleanMarket}__${cleanSymbol}"
  }

  private data class MutableHolding(
    val key: String,
    var symbol: String,
    var marketType: String,
    var shareCategory: String,
    var sharesHeld: Double = 0.0,
    var totalCostBasis: Double = 0.0,
    var totalBuyFees: Double = 0.0,
    var totalSellFees: Double = 0.0,
    var latestTradePrice: Double = 0.0,
    var realizedPnL: Double = 0.0,
  )

  fun compute(
    records: List<LedgerRecord>,
    quotes: List<StockQuote>,
    latestMarketQuotes: List<StockQuote> = emptyList(),
  ): PortfolioAnalytics {
    if (records.isEmpty()) return PortfolioAnalytics()

    val quoteMap = quotes.associateBy { holdingKey(it.marketType, it.symbol) }
    val latestMarketMap =
      latestMarketQuotes
        .filter { it.currentPrice > 0.0 }
        .associateBy { holdingKey(it.marketType, it.symbol) }

    val chronological =
      records.sortedWith(
        compareBy<LedgerRecord>(
          { it.tradeTimestampMillis },
          { it.createdAtMillis },
          { it.id },
        )
      )

    var totalDeposits = 0.0
    var totalWithdrawals = 0.0
    var cashBalance = 0.0
    var totalBuyFees = 0.0
    var totalSellFees = 0.0
    var totalFees = 0.0
    var totalBuyVolume = 0.0
    var totalSellVolume = 0.0
    var realizedPnLTotal = 0.0
    var winTradesCount = 0
    var totalSellTradesCount = 0

    val holdingsMap = linkedMapOf<String, MutableHolding>()
    val curve = mutableListOf<EquityPoint>()
    val sellPnLTemp = mutableMapOf<String, Pair<Double, Double>>()

    for (record in chronological) {
      when (record.recordType) {
        RecordType.DEPOSIT -> {
          totalDeposits += record.amount
          totalFees += record.fee
          cashBalance += (record.amount - record.fee)
        }
        RecordType.WITHDRAWAL -> {
          totalWithdrawals += record.amount
          totalFees += record.fee
          cashBalance -= (record.amount + record.fee)
        }
        RecordType.BUY -> {
          val gross = record.grossTotal
          totalBuyVolume += gross
          totalBuyFees += record.fee
          totalFees += record.fee
          cashBalance -= (gross + record.fee)

          val key = holdingKey(record.marketType, record.symbol)
          val holding =
            holdingsMap.getOrPut(key) {
              MutableHolding(
                key = key,
                symbol = record.symbol.trim().uppercase(),
                marketType = record.marketType.trim().uppercase(),
                shareCategory = record.shareCategory.trim(),
              )
            }
          holding.symbol = record.symbol.trim().uppercase()
          holding.marketType = record.marketType.trim().uppercase()
          if (record.shareCategory.isNotBlank()) {
            holding.shareCategory = record.shareCategory.trim()
          }
          holding.sharesHeld += record.quantity
          holding.totalCostBasis += gross
          holding.totalBuyFees += record.fee
          if (record.pricePerShare > 0.0) {
            holding.latestTradePrice = record.pricePerShare
          }
        }
        RecordType.SELL -> {
          val gross = record.grossTotal
          totalSellVolume += gross
          totalSellFees += record.fee
          totalFees += record.fee
          cashBalance += (gross - record.fee)
          totalSellTradesCount += 1

          val key = holdingKey(record.marketType, record.symbol)
          val holding =
            holdingsMap.getOrPut(key) {
              MutableHolding(
                key = key,
                symbol = record.symbol.trim().uppercase(),
                marketType = record.marketType.trim().uppercase(),
                shareCategory = record.shareCategory.trim(),
              )
            }
          val avgCost =
            if (holding.sharesHeld > 0.0) holding.totalCostBasis / holding.sharesHeld else 0.0
          val soldQty = min(record.quantity, holding.sharesHeld)
          val costOfSold = soldQty * avgCost
          val tradeRealizedPnL = gross - record.fee - costOfSold
          sellPnLTemp[record.id] = tradeRealizedPnL to costOfSold
          holding.realizedPnL += tradeRealizedPnL
          realizedPnLTotal += tradeRealizedPnL
          if (tradeRealizedPnL >= 0.0) {
            winTradesCount += 1
          }
          holding.sharesHeld = max(0.0, holding.sharesHeld - record.quantity)
          holding.totalCostBasis = max(0.0, holding.totalCostBasis - costOfSold)
          holding.totalSellFees += record.fee
          if (record.pricePerShare > 0.0) {
            holding.latestTradePrice = record.pricePerShare
          }
        }
      }

      val snapshotHoldingsValue =
        holdingsMap.values.sumOf { h ->
          if (h.sharesHeld > 0.000001) h.sharesHeld * h.latestTradePrice else 0.0
        }
      curve +=
        EquityPoint(
          timestampMillis = record.tradeTimestampMillis,
          equity = cashBalance + snapshotHoldingsValue,
          netDeposits = totalDeposits - totalWithdrawals,
          cashBalance = cashBalance,
        )
    }

    val allPositions =
      holdingsMap.values.map { h ->
        val manualQuoteObj = quoteMap[h.key]?.takeIf { it.currentPrice > 0.0 }
        val latestMarketObj = latestMarketMap[h.key]?.takeIf { it.currentPrice > 0.0 }
        val chosenMarketPrice =
          if (
            latestMarketObj != null &&
              (manualQuoteObj == null || latestMarketObj.updatedAtMillis > manualQuoteObj.updatedAtMillis)
          ) {
            latestMarketObj.currentPrice
          } else null
        val manualQuote = if (chosenMarketPrice == null) manualQuoteObj?.currentPrice else null
        val avgBuy = if (h.sharesHeld > 0.000001) h.totalCostBasis / h.sharesHeld else 0.0
        val effectivePrice =
          when {
            chosenMarketPrice != null -> chosenMarketPrice
            manualQuote != null -> manualQuote
            h.latestTradePrice > 0.0 -> h.latestTradePrice
            else -> avgBuy
          }
        val marketValue = if (h.sharesHeld > 0.000001) h.sharesHeld * effectivePrice else 0.0
        val unrealized =
          if (h.sharesHeld > 0.000001) marketValue - h.totalCostBasis else 0.0
        val unrealizedPct =
          if (h.totalCostBasis > 0.000001) (unrealized / h.totalCostBasis) * 100.0 else 0.0

        HoldingPosition(
          key = h.key,
          symbol = h.symbol,
          marketType = h.marketType,
          shareCategory = h.shareCategory.ifBlank { "A" },
          sharesHeld = h.sharesHeld,
          avgBuyPrice = avgBuy,
          totalCostBasis = h.totalCostBasis,
          totalBuyFees = h.totalBuyFees,
          totalSellFees = h.totalSellFees,
          latestTradePrice = h.latestTradePrice,
          manualCurrentPrice = manualQuote,
          effectivePrice = effectivePrice,
          marketValue = marketValue,
          unrealizedPnL = unrealized,
          unrealizedPnLPct = unrealizedPct,
          realizedPnL = h.realizedPnL,
        )
      }

    val activeHoldings =
      allPositions
        .filter { it.sharesHeld > 0.000001 }
        .sortedByDescending { it.marketValue }
    val closedPositions =
      allPositions
        .filter { it.sharesHeld <= 0.000001 }
        .sortedByDescending { it.realizedPnL }

    val currentHoldingsValue = activeHoldings.sumOf { it.marketValue }
    val investedCostBasis = activeHoldings.sumOf { it.totalCostBasis }
    val unrealizedPnL = activeHoldings.sumOf { it.unrealizedPnL }
    val totalEquity = cashBalance + currentHoldingsValue
    val netDeposits = totalDeposits - totalWithdrawals
    // Net P&L = Current Total Equity - Net Deposits (captures unrealized + realized - all fees)
    val totalNetPnL = totalEquity - netDeposits
    val capitalDenominator =
      when {
        totalDeposits > 0.0 -> totalDeposits
        investedCostBasis > 0.0 -> investedCostBasis
        else -> 0.0
      }
    val netReturnPct =
      if (capitalDenominator > 0.0) (totalNetPnL / capitalDenominator) * 100.0 else 0.0

    // Update final curve point if manual quotes changed latest holdings value
    if (curve.isNotEmpty()) {
      val last = curve.last()
      if (kotlin.math.abs(last.equity - totalEquity) > 0.01) {
        curve[curve.lastIndex] = last.copy(equity = totalEquity)
      }
    }

    val categoryAllocations =
      activeHoldings
        .groupBy { it.shareCategory }
        .map { (cat, list) ->
          val valSum = list.sumOf { it.marketValue }
          val costSum = list.sumOf { it.totalCostBasis }
          val pct =
            if (currentHoldingsValue > 0.0) ((valSum / currentHoldingsValue) * 100.0).toFloat()
            else 0f
          CategoryAllocation(
            category = cat,
            marketValue = valSum,
            costBasis = costSum,
            percentage = pct,
            holdingsCount = list.size,
          )
        }
        .sortedByDescending { it.marketValue }

    val marketAllocations =
      activeHoldings
        .groupBy { it.marketType }
        .map { (mkt, list) ->
          val valSum = list.sumOf { it.marketValue }
          val pct =
            if (currentHoldingsValue > 0.0) ((valSum / currentHoldingsValue) * 100.0).toFloat()
            else 0f
          MarketAllocation(
            marketType = mkt,
            marketValue = valSum,
            percentage = pct,
            holdingsCount = list.size,
          )
        }
        .sortedByDescending { it.marketValue }

    val winRatePct =
      if (totalSellTradesCount > 0) (winTradesCount.toDouble() / totalSellTradesCount) * 100.0
      else 0.0

    val rankedByPnL = allPositions.sortedByDescending { it.totalCombinedPnL }
    val positionsByKey = allPositions.associateBy { it.key }
    val recordPnLById = buildMap {
      for (record in chronological) {
        when (record.recordType) {
          RecordType.SELL -> {
            val pair = sellPnLTemp[record.id]
            if (pair != null) {
              val (pnl, costOfSold) = pair
              val pct = if (costOfSold > 0.000001) (pnl / costOfSold) * 100.0 else 0.0
              put(record.id, RecordPnL(amount = pnl, pct = pct, isRealized = true))
            }
          }
          RecordType.BUY -> {
            val key = holdingKey(record.marketType, record.symbol)
            val pos = positionsByKey[key]
            if (
              pos != null &&
                pos.sharesHeld > 0.000001 &&
                pos.effectivePrice > 0.0 &&
                record.quantity > 0.0 &&
                record.pricePerShare > 0.0
            ) {
              val cost = record.quantity * record.pricePerShare
              val unrealized = (pos.effectivePrice - record.pricePerShare) * record.quantity
              val pct = if (cost > 0.000001) (unrealized / cost) * 100.0 else 0.0
              put(
                record.id,
                RecordPnL(
                  amount = unrealized,
                  pct = pct,
                  isRealized = false,
                  latestPrice = pos.effectivePrice,
                ),
              )
            }
          }
          else -> Unit
        }
      }
    }

    return PortfolioAnalytics(
      totalDeposits = totalDeposits,
      totalWithdrawals = totalWithdrawals,
      netDeposits = netDeposits,
      cashBalance = cashBalance,
      buyingPower = max(0.0, cashBalance),
      investedCostBasis = investedCostBasis,
      currentHoldingsValue = currentHoldingsValue,
      totalEquity = totalEquity,
      totalBuyFees = totalBuyFees,
      totalSellFees = totalSellFees,
      totalFees = totalFees,
      totalBuyVolume = totalBuyVolume,
      totalSellVolume = totalSellVolume,
      realizedPnL = realizedPnLTotal,
      unrealizedPnL = unrealizedPnL,
      totalNetPnL = totalNetPnL,
      netReturnPct = netReturnPct,
      winTradesCount = winTradesCount,
      totalSellTradesCount = totalSellTradesCount,
      winRatePct = winRatePct,
      holdings = activeHoldings,
      closedPositions = closedPositions,
      equityCurve = curve,
      categoryAllocations = categoryAllocations,
      marketAllocations = marketAllocations,
      bestHolding = rankedByPnL.firstOrNull { it.totalCombinedPnL > 0.0 },
      worstHolding = rankedByPnL.lastOrNull { it.totalCombinedPnL < 0.0 },
      recordPnLById = recordPnLById,
    )
  }
}
