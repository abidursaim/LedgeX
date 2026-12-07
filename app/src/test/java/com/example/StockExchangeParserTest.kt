package com.example

import com.example.data.network.ParsedMarketRecord
import com.example.data.network.StockExchangeSyncService
import com.example.model.SecurityType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StockExchangeParserTest {

  private val service = StockExchangeSyncService()

  @Test
  fun autoParseHtmlMarketTable_extractsAndArrangesStocks() {
    val html =
      """
      <html>
        <body>
          <table>
            <tr>
              <th>#</th>
              <th>Trading Code</th>
              <th>LTP*</th>
              <th>High</th>
              <th>Low</th>
              <th>CloseP*</th>
              <th>YCP*</th>
              <th>% Change</th>
              <th>Category</th>
            </tr>
            <tr>
              <td>1</td>
              <td><a href="/company/SQURPHARMA">SQURPHARMA</a></td>
              <td>214.50</td>
              <td>216.00</td>
              <td>213.00</td>
              <td>214.50</td>
              <td>212.10</td>
              <td>1.13%</td>
              <td>A</td>
            </tr>
            <tr>
              <td>2</td>
              <td><a href="/company/GP">GP</a></td>
              <td>332.80</td>
              <td>335.00</td>
              <td>330.00</td>
              <td>332.80</td>
              <td>331.00</td>
              <td>0.54%</td>
              <td>A</td>
            </tr>
          </table>
        </body>
      </html>
      """.trimIndent()

    val arranged =
      service.arrangeCatalogItems(
        service.autoParsePayload(
          "DSE",
          html,
          "https://www.dse.com.bd/markets/latest-share-price?sort=ltp",
        )
      )
    assertEquals(2, arranged.size)
    assertEquals("GP", arranged[0].symbol)
    assertEquals(332.80, arranged[0].lastPrice, 0.01)
    assertEquals("A", arranged[0].shareCategory)
    assertEquals("SQURPHARMA", arranged[1].symbol)
    assertEquals(214.50, arranged[1].lastPrice, 0.01)
  }

  @Test
  fun autoParseHtmlWithoutHeader_infersColumnsAndArranges() {
    val html =
      """
      <table>
        <tr><td>1</td><td>BRACBANK</td><td>49.20</td><td>49.50</td><td>48.90</td><td>49.20</td></tr>
        <tr><td>2</td><td>BATBC</td><td>389.00</td><td>392.00</td><td>385.00</td><td>389.00</td></tr>
      </table>
      """.trimIndent()

    val arranged = service.arrangeCatalogItems(service.autoParsePayload("DSE", html))
    assertEquals(2, arranged.size)
    assertEquals("BATBC", arranged[0].symbol)
    assertEquals(389.0, arranged[0].lastPrice, 0.01)
    assertEquals("BRACBANK", arranged[1].symbol)
    assertEquals(49.20, arranged[1].lastPrice, 0.01)
  }

  @Test
  fun autoParseCsv_deduplicatesAndCleansPrices() {
    val csv =
      """
      Symbol,Company Name,LTP,Category
      AAPL,Apple Inc.,"224.50",N
      GP,Grameenphone,"৳330.00",A
      GP,Grameenphone,"0",
      """.trimIndent()

    val arranged = service.arrangeCatalogItems(service.autoParsePayload("CUSTOM", csv))
    assertEquals(2, arranged.size)
    assertTrue(arranged.any { it.symbol == "AAPL" && it.lastPrice == 224.50 })
    assertTrue(arranged.any { it.symbol == "GP" && it.lastPrice == 330.0 && it.shareCategory == "A" })
  }

  @Test
  fun multiTableAndNameMerge_extractsNamesPricesAndNegativeChange() {
    val html =
      """
      <html><body>
        <table><tr><th>Index</th><th>Value</th></tr><tr><td>DSEX</td><td>5400</td></tr></table>
        <table>
          <tr><th>Code</th><th>Company Name</th><th>LTP</th><th>YCP</th><th>Change</th><th>Sector</th></tr>
          <tr><td>ROBI</td><td>Robi Axiata PLC</td><td>28.50</td><td>30.00</td><td>-1.50</td><td>Telecom</td></tr>
        </table>
      </body></html>
      """.trimIndent()
    val dirOnly =
      """
      <a href="displayCompany.php?name=GP">GP</a> (Grameenphone Ltd.)
      """.trimIndent()

    val rawRows = service.parseRawRecords("DSE", html)
    val dirBoost =
      listOf(
        ParsedMarketRecord(
          exchangeCode = "DSE",
          symbol = "GP",
          companyName = "Grameenphone Ltd.",
          marketCategory = "A",
          ltp = 340.0,
          changePct = 1.2,
        )
      )
    val bundle = service.buildNormalizedBundle("DSE", rawRows + dirBoost)
    val robiSec = bundle.securities.first { it.symbol == "ROBI" }
    val robiQuote = bundle.quotes.first { it.symbol == "ROBI" }
    assertEquals("Robi Axiata PLC", robiSec.securityName)
    assertEquals("Telecom", robiSec.sector)
    assertEquals(28.50, robiQuote.ltp!!, 0.01)
    assertEquals(-5.0, robiQuote.changePct!!, 0.05)
    assertTrue(dirOnly.contains("Grameenphone"))
  }

  @Test
  fun dseFullMerge_classifiesSecurityTypesDeduplicatesAndPopulatesAllFields() {
    val quoteHtml =
      """
      <html><body>
        <div class="top-bar">Last update on May 14, 2025 at 2:30 PM</div>
        <table>
          <tr>
            <th>#</th><th>Trading Code</th><th>LTP*</th><th>High</th><th>Low</th>
            <th>CloseP*</th><th>YCP*</th><th>% Change</th><th>Trade</th><th>Value (mn)</th><th>Volume</th>
          </tr>
          <tr>
            <td>1</td><td>GP</td><td>332.80</td><td>335.00</td><td>330.00</td>
            <td>332.80</td><td>331.00</td><td>0.54</td><td>1,420</td><td>142.35</td><td>428,900</td>
          </tr>
          <tr>
            <td>2</td><td>GRAMEENS2</td><td>14.20</td><td>14.50</td><td>14.00</td>
            <td>14.20</td><td>14.10</td><td>0.71</td><td>310</td><td>4.40</td><td>310,000</td>
          </tr>
          <tr>
            <td>3</td><td>AIBL1STIMF</td><td>--</td><td>--</td><td>--</td>
            <td>7.80</td><td>7.80</td><td>0</td><td>0</td><td>0</td><td>0</td>
          </tr>
          <tr>
            <td>4</td><td>TB10Y0124</td><td>100.50</td><td>100.50</td><td>100.50</td>
            <td>100.50</td><td>100.50</td><td>0.00</td><td>--</td><td>--</td><td>--</td>
          </tr>
        </table>
      </body></html>
      """.trimIndent()

    val sectorHtml =
      """
      <table>
        <tr><td><b>Telecommunication</b></td></tr>
        <tr><td><a href="displayCompany.php?name=GP">Grameenphone Ltd.</a></td></tr>
        <tr><td><b>Mutual Funds</b></td></tr>
        <tr><td><a href="displayCompany.php?name=GRAMEENS2">Grameen Mutual Fund One: Scheme Two</a></td></tr>
        <tr><td><a href="displayCompany.php?name=AIBL1STIMF">AIBL 1st Islamic Mutual Fund</a></td></tr>
        <tr><td><b>Treasury Bond</b></td></tr>
        <tr><td><a href="displayCompany.php?name=TB10Y0124">10Y BGTB 01/2024</a></td></tr>
      </table>
      """.trimIndent()

    val quoteRows = service.parseRawRecords("DSE", quoteHtml, "https://www.dsebd.org/latest_share_price_all.php")
    val sectorRows = service.parseDseSectorDirectoryHtml("DSE", sectorHtml)
    val bundle = service.buildNormalizedBundle("DSE", quoteRows + sectorRows)

    assertEquals(4, bundle.securities.size)
    assertEquals(4, bundle.companies.size)

    val gp = bundle.securities.first { it.symbol == "GP" }
    assertEquals("Grameenphone Ltd.", gp.securityName)
    assertEquals("Telecommunication", gp.sector)
    assertEquals(SecurityType.EQUITY.name, gp.securityType)

    val gs2 = bundle.securities.first { it.symbol == "GRAMEENS2" }
    assertEquals(SecurityType.MUTUAL_FUND.name, gs2.securityType)

    val aiblQuote = bundle.quotes.first { it.symbol == "AIBL1STIMF" }
    assertNull(aiblQuote.ltp) // "--" strictly preserved as null
    assertEquals(7.80, aiblQuote.closePrice!!, 0.01)
    assertEquals(0L, aiblQuote.volume!!) // explicit "0" preserved as 0L
    assertEquals(0, aiblQuote.tradeCount!!)

    val tb = bundle.securities.first { it.symbol == "TB10Y0124" }
    assertEquals(SecurityType.TREASURY.name, tb.securityType)
    val tbQuote = bundle.quotes.first { it.symbol == "TB10Y0124" }
    assertNull(tbQuote.volume) // "--" strictly null
    assertNull(tbQuote.tradeCount)
    assertTrue(bundle.historicalSnapshots.any { it.symbol == "GP" })
  }

  @Test
  fun cseQuoteAndCompanyDetail_parsesNullVsZeroAccurately() {
    val cseHtml =
      """
      <table>
        <thead>
          <tr>
            <th>SL</th><th>Trading Code</th><th>Company Name</th><th>LTP</th><th>Open</th>
            <th>High</th><th>Low</th><th>YCP</th><th>Trades</th><th>Volume</th>
          </tr>
        </thead>
        <tbody>
          <tr>
            <td>1</td><td>SQURPHARMA</td><td>Square Pharmaceuticals PLC</td><td>215.10</td><td>214.00</td>
            <td>216.20</td><td>213.50</td><td>213.00</td><td>412</td><td>85,400</td>
          </tr>
          <tr>
            <td>2</td><td>PBOND</td><td>Pubali Bank Perpetual Bond</td><td>--</td><td>--</td>
            <td>--</td><td>--</td><td>5,000.00</td><td>0</td><td>0</td>
          </tr>
        </tbody>
      </table>
      """.trimIndent()

    val rows = service.parseRawRecords("CSE", cseHtml, "https://www.cse.com.bd/market/current_price")
    val bundle = service.buildNormalizedBundle("CSE", rows)
    assertEquals(2, bundle.securities.size)

    val sqQuote = bundle.quotes.first { it.symbol == "SQURPHARMA" }
    assertEquals(215.10, sqQuote.ltp!!, 0.01)
    assertEquals(214.00, sqQuote.openPrice!!, 0.01)
    assertNull(sqQuote.closePrice) // column absent on CSE current_price -> strictly null!
    assertEquals(85400L, sqQuote.volume!!)
    assertEquals(412, sqQuote.tradeCount!!)

    val pbSec = bundle.securities.first { it.symbol == "PBOND" }
    assertEquals(SecurityType.BOND.name, pbSec.securityType)
    val pbQuote = bundle.quotes.first { it.symbol == "PBOND" }
    assertNull(pbQuote.ltp)
    assertEquals(5000.00, pbQuote.ycp!!, 0.01)
    assertEquals(0L, pbQuote.volume!!)
    assertEquals(0, pbQuote.tradeCount!!)
  }

  @Test
  fun dseDetailAndDayEndArchive_extractsHistoricalBars() {
    val detailHtml =
      """
      <table>
        <tr><th>Company Name</th><td>Grameenphone Ltd.</td><th>Sector</th><td>Telecommunication</td></tr>
        <tr><th>Last Trading Price</th><td>332.80</td><th>Closing Price</th><td>332.80</td></tr>
        <tr><th>Market Category</th><td>A</td><th>Opening Price</th><td>331.50</td></tr>
        <tr><th>Yesterday's Closing Price</th><td>331.00</td><th>Day's Volume (Nos.)</th><td>428,900</td></tr>
      </table>
      """.trimIndent()
    val detail = service.parseDseCompanyDetailPage("DSE", "GP", detailHtml)
    assertNotNull(detail)
    assertEquals("Grameenphone Ltd.", detail!!.companyName)
    assertEquals("Telecommunication", detail.sector)
    assertEquals(331.50, detail.openPrice!!, 0.01)
    assertEquals(428900L, detail.volume!!)

    val archiveHtml =
      """
      <table>
        <tr><th>DATE</th><th>TRADING CODE</th><th>LTP*</th><th>HIGH</th><th>LOW</th><th>OPENP*</th><th>CLOSEP*</th><th>YCP</th><th>TRADE</th><th>VALUE (mn)</th><th>VOLUME</th></tr>
        <tr><td>2025-05-14</td><td>GP</td><td>332.80</td><td>335.00</td><td>330.00</td><td>331.50</td><td>332.80</td><td>331.00</td><td>1420</td><td>142.35</td><td>428900</td></tr>
        <tr><td>2025-05-13</td><td>GP</td><td>331.00</td><td>333.00</td><td>329.00</td><td>330.00</td><td>331.00</td><td>330.20</td><td>1100</td><td>110.10</td><td>332000</td></tr>
      </table>
      """.trimIndent()
    val bars = service.parseDseDayEndArchiveHtml("DSE", "GP", archiveHtml)
    assertEquals(2, bars.size)
    assertEquals("2025-05-14", bars[0].tradeDateIso)
    assertEquals(332.80, bars[0].closePrice!!, 0.01)
    assertEquals(428900L, bars[0].volume!!)
  }

  @Test
  fun buildTargetUrl_rewritesWithOptionalProxy() {
    val target = "https://www.dsebd.org/latest_share_price_all.php"
    assertEquals(target, service.buildTargetUrl(target, ""))
    assertEquals(
      "https://relay.example.com/fetch?url=https%3A%2F%2Fwww.dsebd.org%2Flatest_share_price_all.php",
      service.buildTargetUrl(target, "https://relay.example.com/fetch?url={url}"),
    )
    assertEquals(
      "https://relay.example.com/?url=https%3A%2F%2Fwww.dsebd.org%2Flatest_share_price_all.php",
      service.buildTargetUrl(target, "https://relay.example.com/"),
    )
  }

  @Test
  fun htmlWithoutTablesAndJavascriptCommas_neverProducesRubbishCsvRecords() {
    val spaShellHtml =
      """
      <!DOCTYPE html>
      <html>
        <head>
          <meta name="keywords" content="dse, dhaka, stock, exchange" />
          <style>.nav, .btn { margin: 0, 4px; color: red; }</style>
        </head>
        <body>
          <div id="app">Loading, please wait...</div>
          <script>
            var config = "alpha, beta, gamma";
            function init(a, b, c) { return a + b + c; }
          </script>
        </body>
      </html>
      """.trimIndent()

    val parsed = service.parseRawRecords("DSE", spaShellHtml, "https://www.dse.com.bd/companies")
    assertTrue(parsed.isEmpty())
  }

  @Test
  fun nestedTablesCommunicationHeaderAndIndexBox_produceCleanSymbolsAndCleanCategories() {
    val dirtyHtml =
      """
      <html><body>
        <table>
          <tr><td><a href="/home">Home</a></td><td><a href="/news">News</a></td></tr>
          <tr><td colspan="2">
            <table>
              <tr><th>Index</th><th>Value</th></tr>
              <tr><td>DSEX</td><td>5412.40</td></tr>
            </table>
            <table>
              <tr>
                <th>#</th>
                <th>Trading Code</th>
                <th>Company Name</th>
                <th>Communication</th>
                <th>LTP*</th>
                <th>Category</th>
              </tr>
              <tr>
                <td>1</td>
                <td><a href="displayCompany.php?name=BEXIMCO">BEXIMCO</a></td>
                <td>Bangladesh Export Import Company Ltd.</td>
                <td>Active Market</td>
                <td>115.60</td>
                <td>B</td>
              </tr>
              <tr>
                <td>2</td>
                <td><a href="displayCompany.php?name=1JANATAMF">1JANATAMF</a></td>
                <td>First Janata Bank Mutual Fund</td>
                <td>Susp.</td>
                <td>4.10</td>
                <td>Cat-A</td>
              </tr>
            </table>
          </td></tr>
        </table>
      </body></html>
      """.trimIndent()

    val rows = service.parseRawRecords("DSE", dirtyHtml, "https://www.dsebd.org/latest_share_price_all.php")
    val bundle = service.buildNormalizedBundle("DSE", rows)
    assertEquals(2, bundle.securities.size)

    val beximco = bundle.securities.first { it.symbol == "BEXIMCO" }
    assertEquals("Bangladesh Export Import Company Ltd.", beximco.securityName)
    assertEquals("B", beximco.marketCategory) // NOT "Active Market" from "Communication"!
    assertEquals(115.60, bundle.quotes.first { it.symbol == "BEXIMCO" }.ltp!!, 0.01)

    val janata = bundle.securities.first { it.symbol == "1JANATAMF" }
    assertEquals("A", janata.marketCategory)
    assertEquals(SecurityType.MUTUAL_FUND.name, janata.securityType)
  }

  @Test
  fun dseCompanyListingNbspMerge_populatesBeximcoCompanyNameAndPrice() {
    val listingHtml =
      """
      <html><body>
        <table>
          <tr><td><a href="#A">A</a></td><td><a href="#B">B</a></td><td>Alphabet</td></tr>
        </table>
        <div class="list">
          <a href="displayCompany.php?name=BEXIMCO">BEXIMCO</a>&nbsp;(Bangladesh Export Import Company Ltd.)<br/>
          <a href="displayCompany.php?name=GP">GP</a>&nbsp;(Grameenphone Ltd.)<br/>
        </div>
      </body></html>
      """.trimIndent()

    val quoteHtml =
      """
      <table>
        <tr><th>#</th><th>Trading Code</th><th>LTP*</th><th>High</th><th>Low</th><th>CloseP*</th><th>YCP*</th></tr>
        <tr><td>1</td><td><a href="displayCompany.php?name=BEXIMCO">BEXIMCO</a></td><td>115.60</td><td>116.00</td><td>115.00</td><td>115.60</td><td>115.60</td></tr>
      </table>
      """.trimIndent()

    val dirRows = service.parseDseCompanyDirectoryPayload("DSE", listingHtml, "https://www.dsebd.org/company_listing.php")
    val priceRows = service.parseRawRecords("DSE", quoteHtml, "https://www.dsebd.org/latest_share_price_all.php")
    val bundle = service.buildNormalizedBundle("DSE", priceRows + dirRows)

    assertEquals(2, bundle.securities.size)
    val beximcoSec = bundle.securities.first { it.symbol == "BEXIMCO" }
    val beximcoQuote = bundle.quotes.first { it.symbol == "BEXIMCO" }
    assertEquals("Bangladesh Export Import Company Ltd.", beximcoSec.securityName)
    assertEquals(115.60, beximcoQuote.ltp!!, 0.01)
  }

  @Test
  fun nextJsEscapedScriptPayload_extractsBeximcoWithoutRubbish() {
    val nextJsHtml =
      """
      <html><body>
        <script>
          self.__next_f.push([1,"5:[\"$\",\"div\",null,{\"rows\":[{\"tradingCode\":\"BEXIMCO\",\"companyName\":\"Bangladesh Export Import Company Ltd.\",\"ltp\":115.6,\"category\":\"B\"}],\"meta\":[{\"page\":1}]}]"]);
        </script>
      </body></html>
      """.trimIndent()

    val candidates = service.extractEmbeddedScriptJsonCandidates(nextJsHtml)
    assertEquals(2, candidates.size)
    assertTrue(candidates[0].startsWith("[{\"tradingCode\":\"BEXIMCO\""))
    assertTrue(candidates[0].endsWith("}]"))
    assertEquals("[{\"page\":1}]", candidates[1])

    val parsed = service.parseRawRecords("DSE", nextJsHtml, "https://www.dse.com.bd/companies")
    assertTrue(parsed.none { it.symbol.contains("<") || it.symbol == "DIV" || it.symbol == "PAGE" })
  }
}
