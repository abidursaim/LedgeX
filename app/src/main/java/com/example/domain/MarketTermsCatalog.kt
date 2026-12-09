package com.example.domain

enum class MarketTermCategory(val label: String) {
  ALL("All Terms"),
  QUOTES("Quotes & Prices"),
  BOARDS("Boards & Categories"),
  SECURITIES("Security Types"),
  PORTFOLIO("Portfolio & P/L"),
  EXCHANGES("Exchanges & Clearing"),
}

data class MarketTermEntry(
  val id: String,
  val badge: String,
  val title: String,
  val category: MarketTermCategory,
  val summary: String,
  val example: String,
)

object MarketTermsCatalog {

  val terms: List<MarketTermEntry> =
    listOf(
      MarketTermEntry(
        id = "ltp",
        badge = "LTP",
        title = "Last Traded Price",
        category = MarketTermCategory.QUOTES,
        summary =
          "The most recent executed trade price per share during the active or latest trading session. Note: some CSE feeds report LTP while untraded or suspended shares show unavailable (--).",
        example = "If GP last traded at ৳332.80, LTP is 332.80.",
      ),
      MarketTermEntry(
        id = "ycp",
        badge = "YCP",
        title = "Yesterday's Closing Price",
        category = MarketTermCategory.QUOTES,
        summary =
          "The official closing price from the previous trading session. Exchanges calculate daily % Change and upper/lower circuit breaker limits relative to YCP.",
        example = "YCP ৳330.00 → +1.0% today means LTP ৳333.30.",
      ),
      MarketTermEntry(
        id = "closep",
        badge = "CLOSEP",
        title = "Closing Price",
        category = MarketTermCategory.QUOTES,
        summary =
          "The official end-of-day settlement price (such as weighted average over the final session minutes). If no trades occur, exchanges may publish YCP or leave Close Price separate from LTP.",
        example = "Market close price at 2:30 PM on DSE or CSE.",
      ),
      MarketTermEntry(
        id = "ohl",
        badge = "O / H / L",
        title = "Open, Day's High & Day's Low",
        category = MarketTermCategory.QUOTES,
        summary =
          "Open is the first traded price of the day; High and Low show the highest and lowest prices traded during that session.",
        example = "Open 214.00 • High 216.20 • Low 213.50.",
      ),
      MarketTermEntry(
        id = "volume_turnover",
        badge = "VOL / VAL",
        title = "Volume, Turnover & Trade Count",
        category = MarketTermCategory.QUOTES,
        summary =
          "Volume is total shares exchanged; Turnover (Value) is total monetary value traded (often shown in millions, mn); Trades is the number of matched transactions.",
        example = "428,900 shares across 1,420 trades = ৳142.35 mn value.",
      ),
      MarketTermEntry(
        id = "cat_a_b_n_z",
        badge = "A / B / N / Z",
        title = "Share Categories (DSE & CSE)",
        category = MarketTermCategory.BOARDS,
        summary =
          "Quality & compliance tiers: Category A companies hold AGMs and declare ≥10% dividends; B declares <10% dividends; N is newly listed (<1st AGM); Z marks non-compliant or zero-dividend companies with longer settlement.",
        example = "Category Z typically has delayed T+3 settlement and higher margin rules.",
      ),
      MarketTermEntry(
        id = "boards",
        badge = "BOARDS",
        title = "Public, Spot, Block, SME & ATB",
        category = MarketTermCategory.BOARDS,
        summary =
          "Public is regular continuous trading; Spot requires instant same-day cash/share settlement (common before record dates); Block is negotiated bulk trades; SME & ATB list growth companies and corporate bonds/funds.",
        example = "CSE publishes dedicated Public, SME, and ATB price boards.",
      ),
      MarketTermEntry(
        id = "equity",
        badge = "EQUITY",
        title = "Ordinary Share / Common Stock",
        category = MarketTermCategory.SECURITIES,
        summary =
          "Ownership shares in a listed corporation granting voting rights and eligibility for cash or stock (bonus) dividends.",
        example = "SQURPHARMA, GP, BRACBANK, AAPL.",
      ),
      MarketTermEntry(
        id = "mutual_fund",
        badge = "MF",
        title = "Mutual Fund / Unit Fund",
        category = MarketTermCategory.SECURITIES,
        summary =
          "A pooled investment vehicle managed by an asset manager that invests across stocks and bonds, trading at a market price vs Net Asset Value (NAV).",
        example = "GRAMEENS2, AIBL1STIMF.",
      ),
      MarketTermEntry(
        id = "bond_gsec",
        badge = "BOND / G-SEC",
        title = "Corporate Bond, Sukuk & Treasury Bond",
        category = MarketTermCategory.SECURITIES,
        summary =
          "Fixed-income debt securities issued by corporations (Bonds/Debentures/Sukuk) or the Government/Bangladesh Bank (Treasury G-Sec) paying periodic coupons.",
        example = "PBOND, TB10Y0124.",
      ),
      MarketTermEntry(
        id = "cost_basis",
        badge = "AVG COST",
        title = "Weighted Average Cost Basis",
        category = MarketTermCategory.PORTFOLIO,
        summary =
          "Your average purchase cost per remaining share, factoring in buy prices (and buy brokerage fees when calculating total cost with fees). Used to measure true break-even.",
        example = "100 sh @ ৳200 + 100 sh @ ৳220 = 200 sh @ ৳210 avg.",
      ),
      MarketTermEntry(
        id = "realized_unrealized",
        badge = "P / L",
        title = "Realized vs Unrealized P/L",
        category = MarketTermCategory.PORTFOLIO,
        summary =
          "Unrealized P/L (paper profit/loss) changes dynamically with current market price on shares you still hold. Realized P/L is locked-in gain or loss from completed Sell trades after fees.",
        example = "Selling 50 shares above avg cost moves gains into Realized P/L.",
      ),
      MarketTermEntry(
        id = "buying_power",
        badge = "CASH",
        title = "Cash Balance & Buying Power",
        category = MarketTermCategory.PORTFOLIO,
        summary =
          "Cash Balance equals Deposits minus Withdrawals minus Buy totals & fees plus net Sell proceeds. Buying Power reflects cash available to open new positions.",
        example = "Deposit ৳50,000 - Buy ৳20,100 = ৳29,900 buying power.",
      ),
      MarketTermEntry(
        id = "win_rate",
        badge = "WIN RATE",
        title = "Win Rate & Profit Factor",
        category = MarketTermCategory.PORTFOLIO,
        summary =
          "Win Rate is the % of Sell exits closed at a net profit. Profit Factor divides total profitable sell gains by total losing sell losses (>1.5 is healthy).",
        example = "7 profitable sells out of 10 = 70% Win Rate.",
      ),
      MarketTermEntry(
        id = "brokerage_fee",
        badge = "FEE / HAWLA",
        title = "Brokerage Commission & Charges",
        category = MarketTermCategory.PORTFOLIO,
        summary =
          "Transaction fees charged by your broker, CDBL/exchange levy, and statutory charges (typically ~0.35%–0.50% in Bangladesh, or $0 commission on many US brokers).",
        example = "A ৳10,000 trade at 0.40% deducts ৳40 in commission.",
      ),
      MarketTermEntry(
        id = "dse_cse_composite",
        badge = "DSE + CSE",
        title = "Dual-Listed Securities (Exchange + Symbol)",
        category = MarketTermCategory.EXCHANGES,
        summary =
          "Many Bangladeshi companies trade on both Dhaka Stock Exchange (DSE) and Chittagong Stock Exchange (CSE) with separate order books and slightly different daily prices.",
        example = "LedgeX stores DSE+GP and CSE+GP separately so prices never collide.",
      ),
      MarketTermEntry(
        id = "cse_indices",
        badge = "CASPI",
        title = "CASPI, CSCX & CSE30 Indices",
        category = MarketTermCategory.EXCHANGES,
        summary =
          "CASPI (Chittagong All Share Price Index) tracks all listed equities on CSE, CSCX is the Selective Categories Index, and CSE30 tracks 30 top blue-chip companies.",
        example = "Published daily in CSE's Market Summary & Historical Data.",
      ),
      MarketTermEntry(
        id = "bo_cdbl",
        badge = "BO / CDBL",
        title = "BO Account & Electronic Clearing",
        category = MarketTermCategory.EXCHANGES,
        summary =
          "Beneficiary Owner (BO) account under CDBL holds electronic shares in Bangladesh. Trades usually settle T+2 (public A/B/N) or T+3 (Z category).",
        example = "Track multiple BO accounts separately inside LedgeX.",
      ),
    )

  fun filterTerms(category: MarketTermCategory, query: String): List<MarketTermEntry> {
    val cleanQuery = query.trim().lowercase()
    return terms.filter { entry ->
      val catMatches = category == MarketTermCategory.ALL || entry.category == category
      if (!catMatches) return@filter false
      if (cleanQuery.isEmpty()) return@filter true
      entry.title.lowercase().contains(cleanQuery) ||
        entry.badge.lowercase().contains(cleanQuery) ||
        entry.summary.lowercase().contains(cleanQuery) ||
        entry.example.lowercase().contains(cleanQuery)
    }
  }
}
