package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiAnalysisReport
import com.example.ai.AiBuySuggestion
import com.example.ai.AiConfigStore
import com.example.ai.AiHoldingAdvice
import com.example.ai.AiMultiProviderBatch
import com.example.ai.AiPreferences
import com.example.ai.AiProviderConfig
import com.example.ai.AiProviderRunResult
import com.example.ai.AiProviderType
import com.example.data.PortfolioRepository
import com.example.ui.components.AiConsensusBanner
import com.example.ui.components.AiReportMetricsStrip
import com.example.ui.screens.AiAdvisorScreen
import com.example.ui.theme.LedgexTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class AiAdvisorUiTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private fun sampleReport() = AiAnalysisReport(
    generatedAtMillis = System.currentTimeMillis(),
    providerLabel = "OpenRouter",
    modelId = "openrouter/free",
    marketCode = "DSE",
    priceRangeLabel = "৳10–৳50",
    currencySymbol = "৳",
    marketOutlook = "Breadth is mixed with steady banking volume.",
    marketPulse = "DSE breadth improved modestly across liquid issues under ৳50.",
    portfolioHealthSummary = "Your holdings are balanced.",
    lessonsFromHistory = "",
    briefHeadline = "3 liquid picks under ৳50 • 1 sell watch",
    briefBullets = listOf("Watch volume confirmation before entry"),
    buySuggestions = listOf(
      AiBuySuggestion(
        symbol = "ROBI",
        companyName = "Robi Axiata",
        exchangeCode = "DSE",
        currentPrice = 28.5,
        suggestedEntryRange = "৳27.5–৳28.5",
        targetPrice = "৳32.0",
        stopLoss = "৳26.0",
        sector = "Telecom",
        category = "A",
        confidence = "High",
        convictionScore = 82,
        whyMatchesPriceRange = "Under ৳50 with strong volume",
        thesis = "Consistent turnover and improving momentum.",
        risks = "Circuit-limit swings around news",
      ),
    ),
    holdingAdvice = listOf(
      AiHoldingAdvice(
        symbol = "GP",
        exchangeCode = "DSE",
        sharesHeld = 100.0,
        avgCostPrice = 320.0,
        currentPrice = 305.0,
        unrealizedPnLPct = -5.39,
        recommendation = "STOP-LOSS ALERT",
        urgency = "HIGH",
        targetExitPrice = "৳318.0",
        stopLossPrice = "৳298.0",
        confidence = "Medium",
        historicalPattern = "Testing near-term support",
        rationale = "Net P/L is -5.39% after ~0.70% BRAC EPL round-trip fee.",
        keyRisk = "Further downside below support",
      ),
    ),
    disclaimer = "Verify order-book depth on BRAC EPL before placing orders.",
    analyzedStocksCount = 20,
    analyzedHoldingsCount = 1,
    historyBarsAnalyzed = 0,
    isCachedMarketData = true,
    isDseMarketClosed = true,
  )

  @Test
  fun advisorOverview_showsMarketPulseBuysAndHoldingsDirectlyWithoutNotification() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    AiConfigStore.saveProviders(
      context,
      listOf(
        AiProviderConfig(
          id = "or1",
          providerType = AiProviderType.OPENROUTER,
          displayName = "OpenRouter",
          modelId = "openrouter/free",
          isActive = true,
        )
      ),
    )
    AiConfigStore.savePreferences(context, AiPreferences(setupCompleted = false))
    AiConfigStore.saveLatestReport(context, sampleReport())

    val repo = PortfolioRepository(context)
    composeTestRule.setContent {
      LedgexTheme {
        AiAdvisorScreen(
          repository = repo,
          currencySymbol = "৳",
          availableMarkets = listOf("DSE"),
        )
      }
    }
    composeTestRule.waitForIdle()

    // Even with setupCompleted=false, saved report opens straight into the Advisor workspace
    val listNode = composeTestRule.onNode(hasScrollToIndexAction())
    listNode.performScrollToNode(hasTestTag("ai_daily_brief_banner"))
    composeTestRule.onNodeWithTag("ai_daily_brief_banner").assertIsDisplayed()

    listNode.performScrollToNode(hasTestTag("ai_market_pulse_card"))
    composeTestRule.onNodeWithTag("ai_market_pulse_card").assertIsDisplayed()

    listNode.performScrollToNode(hasTestTag("ai_overview_buys_section"))
    composeTestRule.onNodeWithTag("ai_overview_buys_section").assertIsDisplayed()

    listNode.performScrollToNode(hasTestTag("ai_overview_holdings_section"))
    composeTestRule.onNodeWithTag("ai_overview_holdings_section").assertIsDisplayed()
  }

  @Test
  fun metricsStrip_displaysHoldingsWhenNoHistoryBars() {
    composeTestRule.setContent {
      LedgexTheme {
        AiReportMetricsStrip(report = sampleReport())
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Holdings").assertIsDisplayed()
    composeTestRule.onNodeWithText("Buys").assertIsDisplayed()
    composeTestRule.onNodeWithText("Sell Watch").assertIsDisplayed()
    composeTestRule.onNodeWithText("Screened").assertIsDisplayed()
  }

  @Test
  fun consensusBanner_invokesFullAdviceCallback() {
    var clicked = false
    val rep = sampleReport()
    val batch = AiMultiProviderBatch(
      batchId = "b1",
      createdAtMillis = System.currentTimeMillis(),
      marketCode = "DSE",
      priceRangeLabel = "৳10–৳50",
      results = listOf(
        AiProviderRunResult("p1", "OpenRouter", "openrouter/free", report = rep),
        AiProviderRunResult("p2", "Gemini", "gemini-2.5-flash", report = rep),
      ),
    )
    composeTestRule.setContent {
      LedgexTheme {
        AiConsensusBanner(batch = batch, onViewFullAdvice = { clicked = true })
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("ai_view_full_advice_button").performClick()
    assertTrue(clicked)
  }
}
