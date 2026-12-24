package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiAdvisorService
import com.example.ai.AiAnalysisReport
import com.example.ai.AiConfigStore
import com.example.ai.AiPreferences
import com.example.ai.AiProviderConfig
import com.example.ai.AiProviderType
import com.example.data.PortfolioRepository
import com.example.data.network.DseLiveMarketDataService
import com.example.notification.MarketBriefNotificationManager
import com.example.ui.components.AiAnalysisProgressCard
import com.example.ui.components.AiBuySuggestionCard
import com.example.ui.components.AiConnectedProviderChip
import com.example.ui.components.AiConsensusBanner
import com.example.ui.components.AiDailyBriefBanner
import com.example.ui.components.AiHoldingAdviceCard
import com.example.ui.components.AiMarketStatusBadges
import com.example.ui.components.AiProviderComparisonCard
import com.example.ui.components.AiProviderEditorDialog
import com.example.ui.components.AiProviderQuickStartCard
import com.example.ui.components.AiReportHistoryCard
import com.example.ui.components.AiReportMetricsStrip
import com.example.ui.components.AiScannerSettingsCard
import com.example.ui.components.AiSetupStepper
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilledTonalButton
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppHorizontalDivider
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppSwitch
import com.example.ui.components.AppTextButton
import com.example.ui.components.adaptivePillShape
import com.example.ui.components.adaptiveShape
import com.example.ui.components.formatReportForShare
import com.example.ui.components.formatSharePrice
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private enum class AdvisorReportTab(val label: String) {
  OVERVIEW("Overview"),
  BUYS("Buys"),
  HOLDINGS("Holdings"),
  HISTORY("History"),
}

private enum class HoldingFilterMode(val label: String) {
  ALL("All"),
  SELL("Sell / Trim"),
  HOLD("Hold"),
  ADD("Add"),
}

private enum class BuySortMode(val label: String) {
  CONVICTION("Conviction"),
  LOW_PRICE("Lowest Price"),
}

@Composable
fun AiAdvisorScreen(
  repository: PortfolioRepository,
  currencySymbol: String,
  availableMarkets: List<String>,
  onQuickBuy: (symbol: String, market: String, price: Double) -> Unit = { _, _, _ -> },
  onQuickSell: (symbol: String, market: String, price: Double) -> Unit = { _, _, _ -> },
  onShowMessage: (String) -> Unit = {},
  onOpenMarketsDb: () -> Unit = {},
  isFloatingNavbar: Boolean = false,
  onBarVisibilityChange: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  val listState = rememberLazyListState()

  LaunchedEffect(listState) {
    var prevIndex = listState.firstVisibleItemIndex
    var prevOffset = listState.firstVisibleItemScrollOffset
    var accumulatedDelta = 0
    snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
      .distinctUntilChanged()
      .collect { (index, offset) ->
        if (index == 0 && offset < 24) {
          accumulatedDelta = 0
          onBarVisibilityChange(true)
        } else {
          val rawDelta =
            when {
              index > prevIndex -> 36
              index < prevIndex -> -36
              else -> offset - prevOffset
            }
          accumulatedDelta =
            if ((accumulatedDelta > 0 && rawDelta < 0) || (accumulatedDelta < 0 && rawDelta > 0)) {
              rawDelta
            } else {
              accumulatedDelta + rawDelta
            }
          if (accumulatedDelta > 28) {
            onBarVisibilityChange(false)
            accumulatedDelta = 0
          } else if (accumulatedDelta < -28) {
            onBarVisibilityChange(true)
            accumulatedDelta = 0
          }
        }
        prevIndex = index
        prevOffset = offset
      }
  }

  var providers by remember { mutableStateOf(AiConfigStore.loadProviders(context)) }
  var providerKeyVersion by remember { mutableIntStateOf(0) }
  var prefs by remember { mutableStateOf(AiConfigStore.loadPreferences(context)) }

  val flowBatch by AiConfigStore.latestBatchFlow.collectAsStateWithLifecycle()
  val flowReport by AiConfigStore.latestReportFlow.collectAsStateWithLifecycle()

  var latestBatch by remember { mutableStateOf(AiConfigStore.loadLatestBatch(context)) }
  var activeReport by remember {
    val initialBatch = AiConfigStore.loadLatestBatch(context)
    val initialActiveProviderId = providers.firstOrNull { it.isActive }?.id
    val preferredFromBatch =
      initialBatch?.results
        ?.firstOrNull { it.report != null && initialActiveProviderId != null && it.providerId == initialActiveProviderId }
        ?.report
        ?: initialBatch?.successfulResults?.firstOrNull()?.report
    mutableStateOf(
      AiConfigStore.loadLatestReport(context)?.let { saved ->
        if (preferredFromBatch == null || saved.generatedAtMillis >= preferredFromBatch.generatedAtMillis) saved
        else preferredFromBatch
      } ?: preferredFromBatch
    )
  }
  var reportHistory by remember { mutableStateOf(AiConfigStore.loadReportHistory(context)) }

  // Multi-result viewer mode: null = Compare mode (when batch has 2+ results), otherwise providerId
  var selectedBatchProviderId by remember { mutableStateOf<String?>(null) }
  var viewingHistoryReport by remember { mutableStateOf<AiAnalysisReport?>(null) }
  var reportTab by remember { mutableStateOf(AdvisorReportTab.OVERVIEW) }
  var holdingFilter by remember { mutableStateOf(HoldingFilterMode.ALL) }
  var buySort by remember { mutableStateOf(BuySortMode.CONVICTION) }
  var showSettingsEditor by remember { mutableStateOf(false) }

  // Keep UI synchronized with background Daily Brief runs without overriding history preview
  LaunchedEffect(flowBatch) {
    val externalBatch = flowBatch ?: return@LaunchedEffect
    val isNewerBatch = externalBatch.createdAtMillis > (latestBatch?.createdAtMillis ?: 0L)
    val isDifferentBatch = externalBatch.batchId.isNotBlank() && externalBatch.batchId != latestBatch?.batchId
    if (isNewerBatch || isDifferentBatch) {
      latestBatch = externalBatch
      reportHistory = AiConfigStore.loadReportHistory(context)
      if (viewingHistoryReport == null) {
        val okRuns = externalBatch.successfulResults
        val activeId = providers.firstOrNull { it.isActive }?.id
        val primaryRun =
          okRuns.firstOrNull { activeId != null && it.providerId == activeId }
            ?: okRuns.firstOrNull()
        selectedBatchProviderId =
          if (externalBatch.results.size > 1) null else primaryRun?.providerId
        activeReport = primaryRun?.report ?: activeReport
      }
    }
  }

  LaunchedEffect(flowReport) {
    val externalReport = flowReport ?: return@LaunchedEffect
    if (externalReport.generatedAtMillis >= (activeReport?.generatedAtMillis ?: 0L) &&
        viewingHistoryReport == null) {
      reportHistory = AiConfigStore.loadReportHistory(context)
      if (latestBatch == null || latestBatch?.results?.size == 1 || activeReport == null) {
        activeReport = externalReport
      }
    }
  }

  var editingProvider by remember { mutableStateOf<AiProviderConfig?>(null) }
  var showAddProviderDialog by remember { mutableStateOf(false) }
  var dialogInitialType by remember { mutableStateOf(AiProviderType.OPENROUTER) }

  var minPriceText by remember {
    mutableStateOf(
      if (prefs.minPricePerShare % 1.0 == 0.0) String.format(Locale.US, "%.0f", prefs.minPricePerShare)
      else String.format(Locale.US, "%.2f", prefs.minPricePerShare)
    )
  }
  var maxPriceText by remember {
    mutableStateOf(
      if (prefs.maxPricePerShare <= 0.0) ""
      else if (prefs.maxPricePerShare % 1.0 == 0.0) String.format(Locale.US, "%.0f", prefs.maxPricePerShare)
      else String.format(Locale.US, "%.2f", prefs.maxPricePerShare)
    )
  }
  var goalNoteText by remember { mutableStateOf(prefs.userGoalNote) }

  var isAnalyzing by remember { mutableStateOf(false) }
  var progressText by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }
  var isSendingBrief by remember { mutableStateOf(false) }

  val marketOptions = remember(availableMarkets) {
    availableMarkets
      .map { it.trim().uppercase(Locale.US) }
      .filter { it.isNotBlank() }
      .distinct()
  }

  LaunchedEffect(marketOptions) {
    if (marketOptions.isNotEmpty() && marketOptions.none { it.equals(prefs.selectedMarketCode, ignoreCase = true) }) {
      val next = prefs.copy(selectedMarketCode = marketOptions.first())
      prefs = next
      AiConfigStore.savePreferences(context, next)
    }
  }

  val selectedProviders = remember(providers, prefs.selectedProviderIds) {
    val explicit = providers.filter { it.id in prefs.selectedProviderIds }
    if (explicit.isNotEmpty()) explicit
    else listOfNotNull(providers.firstOrNull { it.isActive } ?: providers.firstOrNull())
  }

  val readyMap = remember(providers, providerKeyVersion) {
    providers.associate { it.id to AiConfigStore.isProviderReady(context, it) }
  }

  val persistPrefs: (AiPreferences) -> Unit = { next ->
    prefs = next
    AiConfigStore.savePreferences(context, next)
  }

  val isPriceRangeInvalid: () -> Boolean = {
    val minVal = minPriceText.trim().toDoubleOrNull()
    val maxVal = maxPriceText.trim().toDoubleOrNull()
    minVal != null && maxVal != null && maxVal > 0.0 && maxVal < minVal
  }

  val mergeCurrentInputs: (AiPreferences, Boolean) -> AiPreferences = { base, markSetupComplete ->
    val minVal = minPriceText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: base.minPricePerShare
    val maxVal =
      if (maxPriceText.isBlank()) 0.0
      else maxPriceText.trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: base.maxPricePerShare
    val safeMax = if (maxVal > 0.0 && maxVal < minVal) base.maxPricePerShare else maxVal
    base.copy(
      minPricePerShare = minVal,
      maxPricePerShare = safeMax,
      userGoalNote = goalNoteText.trim().take(300),
      setupCompleted = markSetupComplete || base.setupCompleted,
    )
  }

  val copyText: (String, String) -> Unit = { label, text ->
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    onShowMessage("$label copied")
  }

  val shareReport: (AiAnalysisReport) -> Unit = { rep ->
    val sendIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "LedgeX AI Advisor — ${rep.marketCode}")
        putExtra(Intent.EXTRA_TEXT, formatReportForShare(rep))
      }
    context.startActivity(Intent.createChooser(sendIntent, "Share AI Report"))
  }

  val runAnalysisFor: (List<AiProviderConfig>, Boolean) -> Unit = { targets, markComplete ->
    if (marketOptions.isEmpty()) {
      errorText = "No markets added yet. Add an exchange in Settings → Exchanges first."
    } else if (isPriceRangeInvalid()) {
      errorText = "Max price must be greater than or equal to Min price."
    } else {
      val effectiveMarket =
        if (marketOptions.any { it.equals(prefs.selectedMarketCode, ignoreCase = true) }) prefs.selectedMarketCode
        else marketOptions.first()
      val currentPrefs = mergeCurrentInputs(prefs.copy(selectedMarketCode = effectiveMarket), markComplete)
      persistPrefs(currentPrefs)
      if (targets.isEmpty()) {
        dialogInitialType = AiProviderType.OPENROUTER
        showAddProviderDialog = true
      } else {
        val readyTargets = targets.filter { AiConfigStore.isProviderReady(context, it) }
        if (readyTargets.isEmpty()) {
          errorText = "Add an API key for ${targets.joinToString { it.displayName }} before running."
        } else if (!isAnalyzing) {
          val skippedCount = targets.size - readyTargets.size
          isAnalyzing = true
          errorText = null
          showSettingsEditor = false
          progressText =
            if (effectiveMarket.equals("DSE", ignoreCase = true)) "1. Fetching live DSE prices..."
            else "1. Loading $effectiveMarket market prices..."
          coroutineScope.launch {
            val result =
              AiAdvisorService.runMultiProviderAnalysis(
                context = context,
                repository = repository,
                providers = readyTargets,
                overridePrefs = currentPrefs,
                onProgress = { step -> progressText = step },
              )
            isAnalyzing = false
            progressText = ""
            result.fold(
              onSuccess = { batch ->
                latestBatch = batch
                viewingHistoryReport = null
                reportHistory = AiConfigStore.loadReportHistory(context)
                val okRuns = batch.successfulResults
                selectedBatchProviderId =
                  if (batch.results.size > 1) null else okRuns.firstOrNull()?.providerId
                activeReport = okRuns.firstOrNull()?.report
                reportTab = AdvisorReportTab.OVERVIEW
                val failedCount = batch.results.size - okRuns.size
                val skippedNote = if (skippedCount > 0) " ($skippedCount skipped: missing key)" else ""
                val msg =
                  when {
                    okRuns.size > 1 && failedCount > 0 ->
                      "${okRuns.size}/${batch.results.size} AIs completed — ready to compare$skippedNote"
                    okRuns.size > 1 && currentPrefs.syncWithDailyBrief ->
                      "${okRuns.size} AI reports ready & synced to Daily Brief$skippedNote"
                    okRuns.size > 1 ->
                      "${okRuns.size} AI reports ready to compare$skippedNote"
                    currentPrefs.syncWithDailyBrief ->
                      "AI analysis ready & synced for your Daily Brief$skippedNote"
                    else ->
                      "AI analysis ready$skippedNote"
                  }
                onShowMessage(msg)
              },
              onFailure = { err ->
                errorText = err.localizedMessage ?: "AI analysis failed."
              },
            )
          }
        }
      }
    }
  }

  val isCompareMode =
    viewingHistoryReport == null &&
      latestBatch != null &&
      (latestBatch?.results?.size ?: 0) > 1 &&
      selectedBatchProviderId == null

  val shownReport: AiAnalysisReport? =
    viewingHistoryReport
      ?: if (selectedBatchProviderId != null && latestBatch != null) {
        latestBatch?.results?.firstOrNull { it.providerId == selectedBatchProviderId }?.report
          ?: activeReport
      } else {
        activeReport
      }

  val hasAnySavedReport =
    activeReport != null || latestBatch?.successfulResults?.isNotEmpty() == true
  val setupStep =
    when {
      providers.isEmpty() -> 1
      !prefs.setupCompleted && !hasAnySavedReport -> 2
      else -> 3
    }

  Box(
    modifier = modifier.fillMaxSize().testTag("ai_advisor_screen"),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      state = listState,
      modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
      contentPadding =
        PaddingValues(
          start = 16.dp,
          end = 16.dp,
          top = 8.dp,
          bottom = if (isFloatingNavbar) 104.dp else 28.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Stage 1: First ask for adding AI provider(s)
      if (setupStep == 1) {
        item(key = "step1_header") {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AiSetupStepper(currentStep = 1)
            Surface(
              shape = adaptiveShape(materialCorner = 20.dp, fluentCorner = 8.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier =
                  Modifier.fillMaxWidth()
                    .background(
                      Brush.linearGradient(
                        listOf(
                          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                          MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        )
                      )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(44.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                  )
                }
                Text(
                  text = "Step 1: Add your AI provider",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                  text = "Connect one or multiple AI models to compare buy ideas and sell alerts side-by-side. You'll configure your market & price range next.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.86f),
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.size(13.dp),
                  )
                  Text(
                    text = "API keys stay encrypted on-device in Android Keystore",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                  )
                }
              }
            }
          }
        }

        item(key = "step1_providers") {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AiProviderQuickStartCard(
              type = AiProviderType.OPENROUTER,
              subtitle = "Defaults to 'openrouter/free' with searchable live model index",
              badge = "FREE",
              onClick = {
                dialogInitialType = AiProviderType.OPENROUTER
                showAddProviderDialog = true
              },
            )
            AiProviderQuickStartCard(
              type = AiProviderType.GEMINI,
              subtitle = "API Key mode • Gemini 2.5 Flash & Pro with structured JSON analysis",
              badge = "API KEY",
              onClick = {
                dialogInitialType = AiProviderType.GEMINI
                showAddProviderDialog = true
              },
            )
            AiProviderQuickStartCard(
              type = AiProviderType.OPENAI,
              subtitle = "API Key mode • GPT-4o mini, GPT-4.1 mini, GPT-4o & o4-mini",
              badge = null,
              onClick = {
                dialogInitialType = AiProviderType.OPENAI
                showAddProviderDialog = true
              },
            )
            AiProviderQuickStartCard(
              type = AiProviderType.CLAUDE,
              subtitle = "API Key mode • Anthropic Claude Sonnet 4 & Haiku",
              badge = null,
              onClick = {
                dialogInitialType = AiProviderType.CLAUDE
                showAddProviderDialog = true
              },
            )
            AiProviderQuickStartCard(
              type = AiProviderType.CUSTOM_OPENAI,
              subtitle = "API Key mode • Groq, DeepSeek, Mistral, Gemini API or local Ollama",
              badge = "API KEY / LOCAL",
              onClick = {
                dialogInitialType = AiProviderType.CUSTOM_OPENAI
                showAddProviderDialog = true
              },
            )
          }
        }
      }

      // Stage 2: Providers added, configure settings first (editable anytime later)
      if (setupStep == 2) {
        item(key = "step2_header") {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AiSetupStepper(currentStep = 2)
            AppCard(
              materialContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
              materialShape = adaptiveShape(18.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "Connected (${providers.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  AppFilledTonalButton(
                    onClick = {
                      dialogInitialType = AiProviderType.GEMINI
                      showAddProviderDialog = true
                    },
                    materialShape = adaptivePillShape(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("ai_add_provider_button"),
                  ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Add Another AI", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                  }
                }
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  providers.forEach { p ->
                    val isChecked = selectedProviders.any { it.id == p.id }
                    AiConnectedProviderChip(
                      displayName = p.displayName,
                      selected = isChecked,
                      isReady = readyMap[p.id] == true,
                      onToggleSelect = {
                        val currentIds = selectedProviders.map { it.id }.toMutableSet()
                        if (isChecked && currentIds.size > 1) currentIds.remove(p.id)
                        else currentIds.add(p.id)
                        persistPrefs(mergeCurrentInputs(prefs, false).copy(selectedProviderIds = currentIds))
                      },
                      onEdit = { editingProvider = p },
                    )
                  }
                }
              }
            }
          }
        }

        item(key = "step2_settings") {
          AiScannerSettingsCard(
            title = "Step 2: Configure your market strategy",
            subtitle = "You can edit all of these anytime from the AI Advisor page.",
            prefs = prefs,
            currencySymbol = currencySymbol,
            marketOptions = marketOptions,
            minPriceText = minPriceText,
            maxPriceText = maxPriceText,
            goalNoteText = goalNoteText,
            onMinPriceChange = {
              minPriceText = it
              if (errorText != null) errorText = null
            },
            onMaxPriceChange = {
              maxPriceText = it
              if (errorText != null) errorText = null
            },
            onGoalNoteChange = { goalNoteText = it },
            onPrefsChange = { next -> persistPrefs(mergeCurrentInputs(next, false)) },
            onOpenMarketsDb = onOpenMarketsDb,
            showDailyBriefToggle = true,
          )
        }

        item(key = "step2_actions") {
          val maxLabel =
            if (prefs.maxPricePerShare > 0.0) {
              if (prefs.maxPricePerShare % 1.0 == 0.0) String.format(Locale.US, "%.0f", prefs.maxPricePerShare)
              else String.format(Locale.US, "%.2f", prefs.maxPricePerShare)
            } else "any"
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isAnalyzing) {
              AiAnalysisProgressCard(
                progressText = progressText,
                maxPriceLabel = maxLabel,
              )
            }
            AppButton(
              onClick = { runAnalysisFor(selectedProviders, true) },
              enabled = !isAnalyzing,
              materialShape = adaptivePillShape(),
              contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_analyze_now_button"),
            ) {
              if (isAnalyzing) {
                CircularProgressIndicator(
                  strokeWidth = 2.dp,
                  modifier = Modifier.size(18.dp),
                  color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                  text = progressText.ifBlank { "Analyzing…" },
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                  text =
                    if (selectedProviders.size > 1) "Save & Run ${selectedProviders.size} AIs"
                    else "Save & Run First Analysis",
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            AppOutlinedButton(
              onClick = {
                if (isPriceRangeInvalid()) {
                  errorText = "Max price must be greater than or equal to Min price."
                } else {
                  errorText = null
                  persistPrefs(mergeCurrentInputs(prefs, true))
                  onShowMessage("AI strategy saved — ready whenever you run analysis")
                }
              },
              materialShape = adaptivePillShape(),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_save_only_button"),
            ) {
              Text("Save Settings Only", maxLines = 1, softWrap = false)
            }
            AnimatedVisibility(
              visible = errorText != null,
              enter = expandVertically() + fadeIn(),
              exit = shrinkVertically() + fadeOut(),
            ) {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                shape = adaptiveShape(12.dp, fluentCorner = 6.dp, komiCorner = 2.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                  )
                }
              }
            }
          }
        }
      }

      // Stage 3: Dedicated Multi-Provider Workspace
      if (setupStep == 3) {
        // Compact control header card so analyzed results stay prominent above the fold
        item(key = "workspace_header") {
          AppCard(
            materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            materialShape = adaptiveShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text =
                      when {
                        selectedProviders.size > 1 -> "${selectedProviders.size} of ${providers.size} AIs"
                        providers.size > 1 && selectedProviders.size == 1 ->
                          "${selectedProviders.first().displayName} (1/${providers.size})"
                        else -> selectedProviders.firstOrNull()?.displayName ?: "AI Advisor"
                      },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text =
                      if (selectedProviders.size > 1) "Parallel multi-AI analysis"
                      else selectedProviders.firstOrNull()?.effectiveModelId?.substringAfterLast('/') ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                AppTextButton(
                  onClick = { showSettingsEditor = !showSettingsEditor },
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("ai_toggle_settings_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.size(4.dp))
                  Text(if (showSettingsEditor) "Hide" else "Edit", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                }
                AppFilledTonalButton(
                  onClick = {
                    dialogInitialType = AiProviderType.OPENROUTER
                    showAddProviderDialog = true
                  },
                  materialShape = adaptivePillShape(),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier.heightIn(min = 48.dp).testTag("ai_add_provider_button"),
                ) {
                  Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.size(4.dp))
                  Text("Add AI", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (providers.size > 1) {
                  val allSelected = selectedProviders.size == providers.size
                  AppFilterChip(
                    selected = allSelected,
                    onClick = {
                      val nextIds =
                        if (allSelected) setOf(providers.first().id)
                        else providers.map { it.id }.toSet()
                      persistPrefs(mergeCurrentInputs(prefs, true).copy(selectedProviderIds = nextIds))
                    },
                    label = { Text("All (${providers.size})", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("ai_select_all_providers_chip"),
                  )
                }
                providers.forEach { p ->
                  val isChecked = selectedProviders.any { it.id == p.id }
                  AiConnectedProviderChip(
                    displayName = p.displayName,
                    selected = isChecked,
                    isReady = readyMap[p.id] == true,
                    onToggleSelect = {
                      val nextIds = selectedProviders.map { it.id }.toMutableSet()
                      if (isChecked && nextIds.size > 1) nextIds.remove(p.id)
                      else nextIds.add(p.id)
                      persistPrefs(mergeCurrentInputs(prefs, true).copy(selectedProviderIds = nextIds))
                    },
                    onEdit = { editingProvider = p },
                  )
                }
              }

              val dseStatus = remember(activeReport?.generatedAtMillis) { DseLiveMarketDataService.getDseMarketStatus() }
              val cachedSnapshot = remember(activeReport?.generatedAtMillis, isAnalyzing) {
                DseLiveMarketDataService.loadCachedSnapshot(context)
              }
              val isUsingCached = activeReport?.isCachedMarketData == true || (cachedSnapshot != null && activeReport == null)
              val syncLabel =
                DseLiveMarketDataService.formatSyncTimestamp(
                  activeReport?.marketDataSyncedAtMillis?.takeIf { it > 0L }
                    ?: cachedSnapshot?.syncedAtMillis
                    ?: 0L
                )
              if (prefs.selectedMarketCode.equals("DSE", ignoreCase = true)) {
                AiMarketStatusBadges(
                  isMarketClosed = !dseStatus.isOpen,
                  marketStatusLabel = dseStatus.statusLabel,
                  isCachedData = isUsingCached,
                  syncTimestampLabel = syncLabel,
                )
              }

              AppHorizontalDivider(
                materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
              )

              // Compact strategy summary + Daily Brief sync switch
              val priceSummary =
                if (prefs.maxPricePerShare <= 0.0) {
                  "${formatSharePrice(prefs.minPricePerShare, currencySymbol)}+"
                } else {
                  "${formatSharePrice(prefs.minPricePerShare, currencySymbol)}–${formatSharePrice(prefs.maxPricePerShare, currencySymbol)}"
                }
              val activeMarketLabel =
                if (marketOptions.isEmpty()) "No market added"
                else prefs.selectedMarketCode
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  tint =
                    if (prefs.syncWithDailyBrief) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "$activeMarketLabel • $priceSummary • ${prefs.maxBuySuggestions} picks • ${prefs.riskProfile.label}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text =
                      if (prefs.syncWithDailyBrief) "Daily Brief sync ON"
                      else "Daily Brief sync OFF",
                    style = MaterialTheme.typography.labelSmall,
                    color =
                      if (prefs.syncWithDailyBrief) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                }
                AppSwitch(
                  checked = prefs.syncWithDailyBrief,
                  onCheckedChange = { checked ->
                    persistPrefs(
                      mergeCurrentInputs(prefs, true).copy(
                        enabled = if (checked) true else prefs.enabled,
                        syncWithDailyBrief = checked,
                      )
                    )
                    onShowMessage(
                      if (checked) "AI advice synced with Daily Brief notifications"
                      else "AI advice paused for Daily Brief notifications"
                    )
                  },
                  modifier = Modifier.testTag("ai_page_sync_daily_brief_switch"),
                )
              }

              AnimatedVisibility(
                visible = showSettingsEditor,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
              ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                  AppHorizontalDivider(
                    materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                  )
                  AiScannerSettingsCard(
                    title = "Edit Scanner Strategy",
                    subtitle = null,
                    prefs = prefs,
                    currencySymbol = currencySymbol,
                    marketOptions = marketOptions,
                    minPriceText = minPriceText,
                    maxPriceText = maxPriceText,
                    goalNoteText = goalNoteText,
                    onMinPriceChange = {
                      minPriceText = it
                      if (errorText != null) errorText = null
                    },
                    onMaxPriceChange = {
                      maxPriceText = it
                      if (errorText != null) errorText = null
                    },
                    onGoalNoteChange = { goalNoteText = it },
                    onPrefsChange = { next -> persistPrefs(mergeCurrentInputs(next, true)) },
                    onOpenMarketsDb = onOpenMarketsDb,
                    showDailyBriefToggle = false,
                    flatContainer = true,
                  )
                }
              }

              val activeMaxLabel =
                if (prefs.maxPricePerShare > 0.0) {
                  if (prefs.maxPricePerShare % 1.0 == 0.0) String.format(Locale.US, "%.0f", prefs.maxPricePerShare)
                  else String.format(Locale.US, "%.2f", prefs.maxPricePerShare)
                } else "any"
              AnimatedVisibility(
                visible = isAnalyzing,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
              ) {
                AiAnalysisProgressCard(
                  progressText = progressText,
                  maxPriceLabel = activeMaxLabel,
                )
              }

              AppButton(
                onClick = { runAnalysisFor(selectedProviders, true) },
                enabled = !isAnalyzing,
                materialShape = adaptivePillShape(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_analyze_now_button"),
              ) {
                if (isAnalyzing) {
                  CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                  Spacer(modifier = Modifier.size(8.dp))
                  Text(
                    text = progressText.ifBlank { "Analyzing…" },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                } else {
                  Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.size(8.dp))
                  Text(
                    text =
                      if (selectedProviders.size > 1) "Analyze with ${selectedProviders.size} AIs"
                      else "Analyze ${prefs.selectedMarketCode} & Holdings",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              AnimatedVisibility(
                visible = errorText != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                  shape = adaptiveShape(12.dp, fluentCorner = 6.dp, komiCorner = 2.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.ErrorOutline,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onErrorContainer,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = errorText.orEmpty(),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                  }
                }
              }
            }
          }
        }

        // Multi-provider result switcher bar (shown whenever batch has 2+ runs)
        val batch = latestBatch
        if (batch != null && batch.results.size > 1) {
          item(key = "batch_switcher") {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AppFilterChip(
                selected = isCompareMode,
                onClick = {
                  viewingHistoryReport = null
                  selectedBatchProviderId = null
                },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = {
                  Text(
                    text = "Compare (${batch.successfulResults.size}/${batch.results.size})",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false,
                  )
                },
                modifier = Modifier.testTag("ai_compare_mode_chip"),
              )
              batch.results.forEach { run ->
                val isSelected = viewingHistoryReport == null && selectedBatchProviderId == run.providerId
                val latency =
                  if (run.latencyMillis > 0L) String.format(Locale.US, " %.1fs", run.latencyMillis / 1000.0)
                  else ""
                AppFilterChip(
                  selected = isSelected,
                  onClick = {
                    if (run.report != null) {
                      viewingHistoryReport = null
                      selectedBatchProviderId = run.providerId
                      activeReport = run.report
                      reportTab = AdvisorReportTab.OVERVIEW
                    } else {
                      viewingHistoryReport = null
                      selectedBatchProviderId = null
                      onShowMessage(run.errorMessage ?: "This provider run failed.")
                    }
                  },
                  leadingIcon =
                    if (run.report == null) {
                      {
                        Icon(
                          imageVector = Icons.Rounded.ErrorOutline,
                          contentDescription = "Failed",
                          tint = MaterialTheme.colorScheme.error,
                          modifier = Modifier.size(15.dp),
                        )
                      }
                    } else null,
                  label = {
                    Text(
                      text = "${run.providerLabel}$latency",
                      style = MaterialTheme.typography.labelSmall,
                      maxLines = 1,
                      softWrap = false,
                    )
                  },
                )
              }
            }
          }
        }

        // Compare mode body
        if (isCompareMode && batch != null) {
          item(key = "consensus_banner") {
            AiConsensusBanner(
              batch = batch,
              onViewFullAdvice = {
                val activeId = providers.firstOrNull { it.isActive }?.id
                val targetRun =
                  batch.successfulResults.firstOrNull { activeId != null && it.providerId == activeId }
                    ?: batch.successfulResults.firstOrNull()
                if (targetRun?.report != null) {
                  selectedBatchProviderId = targetRun.providerId
                  activeReport = targetRun.report
                  reportTab = AdvisorReportTab.OVERVIEW
                }
              },
            )
          }
          items(batch.results, key = { "cmp_${it.providerId}" }) { run ->
            AiProviderComparisonCard(
              run = run,
              currencySymbol = currencySymbol,
              onOpenFullReport = {
                if (run.report != null) {
                  selectedBatchProviderId = run.providerId
                  activeReport = run.report
                  reportTab = AdvisorReportTab.OVERVIEW
                }
              },
              onRetryProvider = {
                providers.firstOrNull { it.id == run.providerId }?.let { target ->
                  runAnalysisFor(listOf(target), true)
                }
              },
            )
          }
        } else if (shownReport == null) {
          item(key = "empty_report") {
            AppCard(
              materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              materialShape = adaptiveShape(18.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                  modifier = Modifier.size(32.dp),
                )
                Text(
                  text = "Ready to run your first scan",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Tap Analyze above to scan ${prefs.selectedMarketCode} stocks in your price range and review your holdings using 90-day history bars.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          val historySnapshot = viewingHistoryReport
          if (historySnapshot != null) {
            item(key = "history_viewing_banner") {
              val savedDate =
                remember(historySnapshot.generatedAtMillis) {
                  if (historySnapshot.generatedAtMillis <= 0L) "Earlier run"
                  else SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()).format(Date(historySnapshot.generatedAtMillis))
                }
              Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                shape = adaptiveShape(14.dp, fluentCorner = 6.dp, komiCorner = 2.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "Saved report • $savedDate",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  AppTextButton(
                    onClick = {
                      viewingHistoryReport = null
                      val okRuns = latestBatch?.successfulResults.orEmpty()
                      selectedBatchProviderId =
                        if ((latestBatch?.results?.size ?: 0) > 1) null else okRuns.firstOrNull()?.providerId
                      activeReport = okRuns.firstOrNull()?.report ?: AiConfigStore.loadLatestReport(context)
                      reportTab = AdvisorReportTab.OVERVIEW
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("ai_back_to_latest_button"),
                  ) {
                    Text("Back to Latest", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                  }
                }
              }
            }
          }

          // Single-report interactive tab bar
          item(key = "report_tabs") {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AdvisorReportTab.entries.forEach { tab ->
                val countSuffix =
                  when (tab) {
                    AdvisorReportTab.OVERVIEW -> ""
                    AdvisorReportTab.BUYS -> " (${shownReport.buySuggestions.size})"
                    AdvisorReportTab.HOLDINGS -> " (${shownReport.holdingAdvice.size})"
                    AdvisorReportTab.HISTORY -> " (${reportHistory.size})"
                  }
                AppFilterChip(
                  selected = reportTab == tab,
                  onClick = { reportTab = tab },
                  label = {
                    Text(
                      text = "${tab.label}$countSuffix",
                      style = MaterialTheme.typography.labelMedium,
                      maxLines = 1,
                      softWrap = false,
                    )
                  },
                  modifier = Modifier.testTag("ai_report_tab_${tab.name.lowercase()}"),
                )
              }
            }
          }

          when (reportTab) {
            AdvisorReportTab.OVERVIEW -> {
              item(key = "overview_metrics") {
                AiReportMetricsStrip(report = shownReport)
              }
              item(key = "brief_banner") {
                AiDailyBriefBanner(
                  report = shownReport,
                  isBriefSynced = prefs.syncWithDailyBrief,
                  isSending = isSendingBrief,
                  onSendBriefNow = {
                    isSendingBrief = true
                    coroutineScope.launch {
                      val res = MarketBriefNotificationManager.checkMarketAndSendBrief(context, repository)
                      isSendingBrief = false
                      val refreshedBatch = AiConfigStore.loadLatestBatch(context)
                      val refreshedReport = AiConfigStore.loadLatestReport(context)
                      if (refreshedBatch != null) latestBatch = refreshedBatch
                      if (refreshedReport != null && viewingHistoryReport == null) {
                        activeReport = refreshedReport
                      }
                      reportHistory = AiConfigStore.loadReportHistory(context)
                      onShowMessage(
                        when {
                          res.isSuccess && prefs.syncWithDailyBrief ->
                            "Daily Brief sent with latest AI advice"
                          res.isSuccess ->
                            "Daily Brief sent (AI sync is paused)"
                          else ->
                            res.exceptionOrNull()?.localizedMessage ?: "Failed to send brief notification"
                        }
                      )
                    }
                  },
                  onCopyReport = { copyText("AI Report", formatReportForShare(shownReport)) },
                  onShareReport = { shareReport(shownReport) },
                )
              }
              val pulseText = shownReport.marketPulse.ifBlank { shownReport.marketOutlook }
              if (pulseText.isNotBlank() ||
                  shownReport.portfolioHealthSummary.isNotBlank() ||
                  shownReport.lessonsFromHistory.isNotBlank() ||
                  (shownReport.rawFallbackText.isNotBlank() &&
                    shownReport.buySuggestions.isEmpty() &&
                    shownReport.holdingAdvice.isEmpty())) {
                item(key = "summary_card") {
                  AppCard(
                    materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    materialShape = adaptiveShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("ai_market_pulse_card"),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxWidth().padding(14.dp),
                      verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      if (pulseText.isNotBlank()) {
                        Text(
                          text = "Market Pulse",
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.Bold,
                        )
                        Text(
                          text = pulseText,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      if (shownReport.portfolioHealthSummary.isNotBlank()) {
                        Text(
                          text = "Portfolio Health",
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.Bold,
                        )
                        Text(
                          text = shownReport.portfolioHealthSummary,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      if (shownReport.lessonsFromHistory.isNotBlank()) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                          )
                          Text(
                            text = "Lessons Learned From Your History",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                          )
                        }
                        Text(
                          text = shownReport.lessonsFromHistory,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      if (shownReport.rawFallbackText.isNotBlank() &&
                          shownReport.buySuggestions.isEmpty() &&
                          shownReport.holdingAdvice.isEmpty()) {
                        Text(text = shownReport.rawFallbackText, style = MaterialTheme.typography.bodySmall)
                      }
                    }
                  }
                }
              }

              // Inline Top Suggested Stocks (Buys) right on the main Advisor page
              if (shownReport.buySuggestions.isNotEmpty()) {
                item(key = "overview_buys_header") {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("ai_overview_buys_section"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Text(
                      text = "Top Suggested Stocks (${shownReport.buySuggestions.size})",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    AppTextButton(
                      onClick = { reportTab = AdvisorReportTab.BUYS },
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                      modifier = Modifier.heightIn(min = 48.dp).testTag("ai_overview_open_buys_tab"),
                    ) {
                      Text("Sort & Expand", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    }
                  }
                }
                items(
                  shownReport.buySuggestions,
                  key = { "ov_buy_${it.symbol}_${it.exchangeCode}" },
                ) { pick ->
                  AiBuySuggestionCard(
                    pick = pick,
                    currencySymbol = shownReport.currencySymbol,
                    defaultExpanded = false,
                    onCopyPick = {
                      val priceLabel = formatSharePrice(pick.currentPrice, shownReport.currencySymbol)
                      copyText(
                        pick.symbol,
                        "${pick.symbol} (${pick.exchangeCode}) — $priceLabel | Entry: ${pick.suggestedEntryRange} | Target: ${pick.targetPrice.ifBlank { "—" }} | ${pick.thesis}",
                      )
                    },
                    onQuickBuy = { onQuickBuy(pick.symbol, pick.exchangeCode, pick.currentPrice) },
                  )
                }
              }

              // Inline Daily Holdings Action Plan right on the main Advisor page
              if (shownReport.holdingAdvice.isNotEmpty()) {
                item(key = "overview_holdings_header") {
                  val sellAlertsCount = shownReport.holdingAdvice.count { it.isSellSignal }
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("ai_overview_holdings_section"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "Daily Holdings Action Plan (${shownReport.holdingAdvice.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      if (sellAlertsCount > 0) {
                        Text(
                          text = "$sellAlertsCount action alert${if (sellAlertsCount == 1) "" else "s"} expanded below",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.error,
                          maxLines = 1,
                        )
                      }
                    }
                    AppTextButton(
                      onClick = { reportTab = AdvisorReportTab.HOLDINGS },
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                      modifier = Modifier.heightIn(min = 48.dp).testTag("ai_overview_open_holdings_tab"),
                    ) {
                      Text("Filter", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    }
                  }
                }
                items(
                  shownReport.holdingAdvice,
                  key = { "ov_hold_${it.symbol}_${it.exchangeCode}" },
                ) { advice ->
                  AiHoldingAdviceCard(
                    advice = advice,
                    currencySymbol = shownReport.currencySymbol,
                    onCopyAdvice = {
                      val pnlLabel =
                        if (advice.currentPrice > 0.0) " (${String.format(Locale.US, "%+.2f%%", advice.unrealizedPnLPct)})"
                        else " (quote unavailable)"
                      copyText(
                        advice.symbol,
                        "${advice.symbol}: ${advice.recommendation}$pnlLabel — ${advice.rationale}",
                      )
                    },
                    onQuickSell = { onQuickSell(advice.symbol, advice.exchangeCode, advice.currentPrice) },
                    onQuickBuyMore = { onQuickBuy(advice.symbol, advice.exchangeCode, advice.currentPrice) },
                  )
                }
              }

              item(key = "overview_footer_disclaimer") {
                AppCard(
                  materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                  materialShape = adaptiveShape(14.dp, fluentCorner = 6.dp, komiCorner = 2.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text = "${shownReport.providerLabel} • ${shownReport.modelId}",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = shownReport.disclaimer,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    )
                  }
                }
              }
            }

            AdvisorReportTab.BUYS -> {
              item(key = "buys_sort") {
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "Sort:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                  )
                  BuySortMode.entries.forEach { mode ->
                    AppFilterChip(
                      selected = buySort == mode,
                      onClick = { buySort = mode },
                      label = { Text(mode.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                    )
                  }
                }
              }
              val sortedBuys =
                when (buySort) {
                  BuySortMode.CONVICTION -> shownReport.buySuggestions.sortedByDescending { it.convictionScore }
                  BuySortMode.LOW_PRICE ->
                    shownReport.buySuggestions.sortedBy {
                      if (it.currentPrice > 0.0) it.currentPrice else Double.MAX_VALUE
                    }
                }
              if (sortedBuys.isEmpty()) {
                item(key = "no_buys") {
                  AppCard(
                    materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    materialShape = adaptiveShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = "No buy suggestions in this report. Try widening your price range or adjusting your focus note.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.padding(16.dp),
                    )
                  }
                }
              } else {
                items(sortedBuys, key = { "buy_${it.symbol}_${it.exchangeCode}" }) { pick ->
                  AiBuySuggestionCard(
                    pick = pick,
                    currencySymbol = shownReport.currencySymbol,
                    onCopyPick = {
                      val priceLabel = formatSharePrice(pick.currentPrice, shownReport.currencySymbol)
                      copyText(
                        pick.symbol,
                        "${pick.symbol} (${pick.exchangeCode}) — $priceLabel | Entry: ${pick.suggestedEntryRange} | Target: ${pick.targetPrice.ifBlank { "—" }} | ${pick.thesis}",
                      )
                    },
                    onQuickBuy = { onQuickBuy(pick.symbol, pick.exchangeCode, pick.currentPrice) },
                  )
                }
              }
            }

            AdvisorReportTab.HOLDINGS -> {
              item(key = "holdings_filter") {
                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  HoldingFilterMode.entries.forEach { mode ->
                    AppFilterChip(
                      selected = holdingFilter == mode,
                      onClick = { holdingFilter = mode },
                      label = { Text(mode.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
                    )
                  }
                }
              }
              val filteredHoldings =
                shownReport.holdingAdvice.filter { adv ->
                  when (holdingFilter) {
                    HoldingFilterMode.ALL -> true
                    HoldingFilterMode.SELL -> adv.isSellSignal
                    HoldingFilterMode.HOLD -> !adv.isSellSignal && !adv.normalizedAction.contains("ADD")
                    HoldingFilterMode.ADD -> adv.normalizedAction.contains("ADD")
                  }
                }
              if (filteredHoldings.isEmpty()) {
                item(key = "no_holdings") {
                  AppCard(
                    materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    materialShape = adaptiveShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = "No holdings match this filter.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.padding(16.dp),
                    )
                  }
                }
              } else {
                items(filteredHoldings, key = { "hold_${it.symbol}_${it.exchangeCode}" }) { advice ->
                  AiHoldingAdviceCard(
                    advice = advice,
                    currencySymbol = shownReport.currencySymbol,
                    onCopyAdvice = {
                      val pnlLabel =
                        if (advice.currentPrice > 0.0) " (${String.format(Locale.US, "%+.2f%%", advice.unrealizedPnLPct)})"
                        else " (quote unavailable)"
                      copyText(
                        advice.symbol,
                        "${advice.symbol}: ${advice.recommendation}$pnlLabel — ${advice.rationale}",
                      )
                    },
                    onQuickSell = { onQuickSell(advice.symbol, advice.exchangeCode, advice.currentPrice) },
                    onQuickBuyMore = { onQuickBuy(advice.symbol, advice.exchangeCode, advice.currentPrice) },
                  )
                }
              }
            }

            AdvisorReportTab.HISTORY -> {
              if (reportHistory.isNotEmpty()) {
                item(key = "history_header") {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "Recent Saved Reports (${reportHistory.size})",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f),
                    )
                    AppTextButton(
                      onClick = {
                        AiConfigStore.clearReportHistory(context)
                        reportHistory = AiConfigStore.loadReportHistory(context)
                        onShowMessage("Cleared older AI reports")
                      },
                      modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(modifier = Modifier.size(4.dp))
                      Text("Clear", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    }
                  }
                }
              }
              items(
                reportHistory,
                key = { "hist_${it.generatedAtMillis}_${it.providerLabel}_${it.modelId}" },
              ) { past ->
                val isSelected =
                  past.generatedAtMillis == shownReport.generatedAtMillis &&
                    past.providerLabel == shownReport.providerLabel &&
                    past.modelId == shownReport.modelId
                AiReportHistoryCard(
                  report = past,
                  isSelected = isSelected,
                  onSelect = {
                    viewingHistoryReport = past
                    activeReport = past
                    selectedBatchProviderId = null
                    reportTab = AdvisorReportTab.OVERVIEW
                  },
                )
              }
            }
          }
        }
      }
    }
  }

  if (showAddProviderDialog || editingProvider != null) {
    AiProviderEditorDialog(
      existing = editingProvider,
      initialProviderType = dialogInitialType,
      onSave = { config, keyOrNull ->
        val wasEmpty = providers.isEmpty()
        AiConfigStore.upsertProvider(context, config, keyOrNull)
        providers = AiConfigStore.loadProviders(context)
        providerKeyVersion++
        val updatedSelection =
          (prefs.selectedProviderIds + config.id).filter { id -> providers.any { it.id == id } }.toSet()
        persistPrefs(prefs.copy(selectedProviderIds = updatedSelection))
        showAddProviderDialog = false
        editingProvider = null
        onShowMessage(
          if (wasEmpty) "${config.displayName} added! Now configure your strategy."
          else "${config.displayName} saved (key encrypted on-device)"
        )
      },
      onDelete = { deleteId ->
        AiConfigStore.deleteProvider(context, deleteId)
        providers = AiConfigStore.loadProviders(context)
        providerKeyVersion++
        prefs = AiConfigStore.loadPreferences(context)
        if (selectedBatchProviderId == deleteId) selectedBatchProviderId = null
        showAddProviderDialog = false
        editingProvider = null
        onShowMessage("AI provider removed")
      },
      onDismiss = {
        showAddProviderDialog = false
        editingProvider = null
      },
    )
  }
}
