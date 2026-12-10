package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CountrySuggestionsCatalog
import com.example.launcher.LauncherIconManager
import com.example.model.AppThemeStyle
import com.example.model.BackupFileFormat
import com.example.model.BackupProviderType
import com.example.model.BrokerageAccount
import com.example.model.ColorThemePreset
import com.example.model.DEFAULT_ACCOUNT_TYPES
import com.example.model.FontPreset
import com.example.model.LocalBackupFrequency
import com.example.model.NavbarStyle
import com.example.model.ThemeMode
import com.example.model.TradeFeeMode
import com.example.notification.BriefScheduleTime
import com.example.notification.MarketBriefNotificationManager
import com.example.security.BiometricLockManager
import com.example.ui.PortfolioDashboardState
import com.example.ui.components.AboutDeveloperCreditsCard
import com.example.ui.components.AppAlertDialog
import com.example.ui.components.AppButton
import com.example.ui.components.AppCard
import com.example.ui.components.AppFilledTonalButton
import com.example.ui.components.AppFilterChip
import com.example.ui.components.AppHorizontalDivider
import com.example.ui.components.AppInputChip
import com.example.ui.components.AppOutlinedButton
import com.example.ui.components.AppSwitch
import com.example.ui.components.AppTextButton
import com.example.ui.components.SettingsAppearanceCard
import com.example.ui.components.SettingsBackupCard
import com.example.ui.components.SettingsHiddenOptionsCard
import com.example.ui.components.SettingsMarketBriefCard
import com.example.ui.components.SettingsWidgetPrivacyCard
import com.example.ui.components.adaptiveClickable
import com.example.ui.components.adaptiveFieldShape
import com.example.ui.components.adaptiveShape
import com.example.update.AppUpdateCheckResult
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Locale

private enum class SettingsAccordionSection {
  MARKETS_SYNC,
  ACCOUNTS_FEES,
  APPEARANCE_LAUNCHER,
  WIDGETS_PRIVACY,
  SECURITY,
  BACKUP,
  ABOUT,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  state: PortfolioDashboardState,
  isDriveBusy: Boolean,
  isRemoteBusy: Boolean,
  selectedRegionCode: String = "BD",
  onRegionChange: (String) -> Unit = {},
  onThemeModeChange: (ThemeMode) -> Unit,
  onColorThemeChange: (ColorThemePreset) -> Unit,
  onFontPresetChange: (FontPreset) -> Unit,
  onNavbarStyleChange: (NavbarStyle) -> Unit = {},
  hideBarsOnScroll: Boolean = false,
  onHideBarsOnScrollChange: (Boolean) -> Unit = {},
  onApplyLauncherIcon: (String) -> Unit = {},
  onAddCategory: (String) -> Unit,
  onRemoveCategory: (String) -> Unit,
  onRestoreRegionalCategories: () -> Unit = {},
  onAddMarketBoard: (String) -> Unit,
  onRemoveMarketBoard: (String) -> Unit,
  onRestoreDefaultMarketBoards: () -> Unit,
  onOpenMarketsDb: () -> Unit,
  onSelectBackupProvider: (BackupProviderType) -> Unit,
  onConnectGoogle: () -> Unit,
  onDisconnectGoogle: () -> Unit,
  onBackupToDrive: () -> Unit,
  onRestoreFromDrive: () -> Unit,
  onAutoDriveSyncChange: (Boolean) -> Unit,
  onSaveAndTestRemote: (BackupProviderType, String, String, String, String) -> Unit,
  onBackupToRemote: (BackupProviderType, String, String, String, String) -> Unit,
  onRestoreFromRemote: (BackupProviderType, String, String, String, String) -> Unit,
  onAutoRemoteSyncChange: (Boolean) -> Unit,
  onClearRemoteConfig: () -> Unit,
  onExportBackupFile: (Uri, BackupFileFormat) -> Unit,
  onImportBackupFile: (Uri) -> Unit,
  onSelectLocalAutoBackupFolder: (Uri) -> Unit = {},
  onLocalAutoBackupFrequencyChange: (LocalBackupFrequency) -> Unit = {},
  onRunLocalAutoBackupNow: () -> Unit = {},
  onClearLocalAutoBackupFolder: () -> Unit = {},
  onSaveBrokerageAccount: (BrokerageAccount) -> Unit = {},
  onDeleteBrokerageAccount: (String) -> Unit = {},
  onTradeFeeSettingsChange: (TradeFeeMode, Double) -> Unit = { _, _ -> },
  onAppLockToggleRequest: (Boolean) -> Unit,
  onLockOnBackgroundChange: (Boolean) -> Unit,
  onTestAppLockPrompt: () -> Unit,
  onBeforeExternalPicker: () -> Unit = {},
  onOpenWelcomeGuide: () -> Unit = {},
  onOpenMarketTerms: () -> Unit = {},
  marketBriefEnabled: Boolean = false,
  marketBriefTimes: List<BriefScheduleTime> = MarketBriefNotificationManager.DEFAULT_MANUAL_BRIEF_TIMES,
  marketBriefUseCustomTimes: Boolean = true,
  marketSyncIntervalHours: Int = MarketBriefNotificationManager.DEFAULT_INTERVAL_HOURS,
  onMarketBriefScheduleChange: (Boolean, List<BriefScheduleTime>, Boolean, Int) -> Unit = { _, _, _, _ -> },
  onPullMarketAndSendBriefNow: (onFinished: (Boolean, String) -> Unit) -> Unit = {},
  globalWidgetPrivacy: Boolean = false,
  onGlobalWidgetPrivacyChange: (Boolean) -> Unit = {},
  onResetWidgetsHidden: () -> Unit = {},
  showDevOptions: Boolean = false,
  selectedLauncherIcon: String = LauncherIconManager.DEFAULT_ID,
  customAppName: String = "LedgeX",
  onApplyDisguiseIdentity: (String, String) -> Unit = { _, _ -> },
  onRestoreOriginalIdentity: () -> Unit = {},
  onLockHiddenSettings: () -> Unit = {},
  onDevUnlocked: () -> Unit = {},
  selectedThemeStyle: AppThemeStyle = AppThemeStyle.MATERIAL,
  isExperimentalUiUnlocked: Boolean = false,
  onThemeStyleChange: (AppThemeStyle) -> Unit = {},
  onUnlockExperimentalUi: () -> Unit = {},
  onHideResetExperimentalUi: () -> Unit = {},
  autoUpdateEnabled: Boolean = true,
  includePrereleases: Boolean = false,
  isCheckingUpdate: Boolean = false,
  updateResult: AppUpdateCheckResult? = null,
  onAutoUpdateToggle: (Boolean) -> Unit = {},
  onIncludePrereleasesToggle: (Boolean) -> Unit = {},
  onCheckForUpdatesNow: () -> Unit = {},
  focusAboutToken: Int = 0,
  isFloatingNavbar: Boolean = false,
  onBarVisibilityChange: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val settings = state.settings
  val listState = rememberLazyListState()
  var expandedSection by remember {
    mutableStateOf<SettingsAccordionSection?>(
      if (focusAboutToken > 0) SettingsAccordionSection.ABOUT else null
    )
  }
  LaunchedEffect(focusAboutToken) {
    if (focusAboutToken > 0) {
      expandedSection = SettingsAccordionSection.ABOUT
      runCatching { listState.animateScrollToItem(6) }
    }
  }
  var previousExperimentalUiUnlocked by remember { mutableStateOf(isExperimentalUiUnlocked) }
  LaunchedEffect(isExperimentalUiUnlocked) {
    if (isExperimentalUiUnlocked && !previousExperimentalUiUnlocked) {
      runCatching { listState.animateScrollToItem(3) }
    }
    previousExperimentalUiUnlocked = isExperimentalUiUnlocked
  }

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

  var newCategory by remember { mutableStateOf("") }
  var newBoardType by remember { mutableStateOf("") }
  var editingAccountDialog by remember { mutableStateOf<BrokerageAccount?>(null) }
  var showAddAccountDialog by remember { mutableStateOf(false) }
  var defaultFeeModeState by remember(settings.tradeFeeMode) {
    mutableStateOf(settings.resolvedTradeFeeMode)
  }
  var defaultFeePctText by remember(settings.defaultTradeFeePercent) {
    mutableStateOf(
      if (settings.defaultTradeFeePercent > 0.0) settings.defaultTradeFeePercent.toString()
      else ""
    )
  }

  val supportedCountries = remember { CountrySuggestionsCatalog.supportedCountries() }
  val activeProfile =
    remember(selectedRegionCode) { CountrySuggestionsCatalog.resolveProfile(selectedRegionCode) }
  val activeExchangeCodes = remember(state.exchanges) { state.exchanges.map { it.code } }
  val regionalSupportedCategories =
    remember(selectedRegionCode, activeExchangeCodes) {
      CountrySuggestionsCatalog.supportedShareCategories(
        countryCode = selectedRegionCode,
        activeExchangeCodes = activeExchangeCodes,
      )
    }
  val visibleCategories =
    remember(settings.categories, regionalSupportedCategories) {
      val allowedUpper = regionalSupportedCategories.map { it.uppercase(Locale.US) }.toSet()
      val filtered =
        settings.categories.filter { cat ->
          cat.trim().uppercase(Locale.US) in allowedUpper ||
            cat.length > 2 // preserve user custom categories like ETF/Preferred/etc.
        }
      filtered.ifEmpty { regionalSupportedCategories }
    }

  val toggleSection: (SettingsAccordionSection) -> Unit = { section ->
    expandedSection = if (expandedSection == section) null else section
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      state = listState,
      modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
      contentPadding =
        PaddingValues(
          start = 16.dp,
          end = 16.dp,
          top = 12.dp,
          bottom = if (isFloatingNavbar) 144.dp else 112.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // =========================================================================
      // ACCORDION 1: MARKETS, REGION & SYNC
      // =========================================================================
      item(key = "accordion_markets_sync") {
        val syncSummary =
          if (!marketBriefEnabled) "Brief off"
          else if (marketBriefUseCustomTimes) {
            "${marketBriefTimes.size} brief(s)/day"
          } else {
            "Sync ${marketSyncIntervalHours}h"
          }
        SettingsAccordionCard(
          title = "Markets, Region & Sync",
          subtitle =
            "${activeProfile.countryCode} • ${settings.currencySymbol} • ${state.exchanges.size} exchange(s) • $syncSummary",
          icon = Icons.Rounded.Storefront,
          expanded = expandedSection == SettingsAccordionSection.MARKETS_SYNC,
          onToggle = { toggleSection(SettingsAccordionSection.MARKETS_SYNC) },
          testTag = "accordion_markets_sync",
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Region & Localization Card (automatically configures currency & categories)
            AppCard(
              materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
              materialShape = RoundedCornerShape(20.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = "Region & Localization",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    "Selecting a region automatically sets your display currency, share categories, and suggested markets.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                  modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  supportedCountries.forEach { country ->
                    AppFilterChip(
                      selected = selectedRegionCode.equals(country.countryCode, ignoreCase = true),
                      onClick = { onRegionChange(country.countryCode) },
                      label = {
                        Text(
                          "${country.countryName} (${country.currencySymbol})",
                          fontWeight = FontWeight.Medium,
                        )
                      },
                      materialShape = RoundedCornerShape(100.dp),
                      modifier = Modifier.testTag("settings_region_${country.countryCode.lowercase()}"),
                    )
                  }
                }

                AppCard(
                  materialContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                  materialShape = RoundedCornerShape(14.dp),
                  fluentCornerRadius = 6.dp,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Text(
                      text = "Active Region: ${activeProfile.countryName} • ${activeProfile.currencySymbol} (${activeProfile.currencyCode})",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text =
                        "Categories: ${regionalSupportedCategories.joinToString(", ")} • Exchanges: ${
                          activeProfile.suggestedExchanges.joinToString(", ") { it.code }
                        }",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }

            // Stock Exchange Databases Quick Entry
            AppCard(
              materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
              materialShape = RoundedCornerShape(20.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Storage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Column {
                    Text(
                      text = "Exchange Sources & Catalogs",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text =
                        "${state.totalCatalogCount} offline stocks across ${state.exchanges.size} exchange(s)",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                AppFilledTonalButton(
                  onClick = onOpenMarketsDb,
                  materialShape = RoundedCornerShape(100.dp),
                  modifier = Modifier.testTag("settings_open_markets_button"),
                ) {
                  Text("Manage")
                  Spacer(modifier = Modifier.size(4.dp))
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }

            // Regional Market Sync & Brief Notification
            SettingsMarketBriefCard(
              analytics = state.analytics,
              currencySymbol = settings.currencySymbol,
              customAppName = customAppName,
              marketBriefEnabled = marketBriefEnabled,
              marketBriefTimes = marketBriefTimes,
              useCustomTimes = marketBriefUseCustomTimes,
              marketSyncIntervalHours = marketSyncIntervalHours,
              onScheduleChange = onMarketBriefScheduleChange,
              onPullMarketAndSendBriefNow = onPullMarketAndSendBriefNow,
            )

            // Market Execution Types
            AppCard(
              materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
              materialShape = RoundedCornerShape(20.dp),
              modifier = Modifier.fillMaxWidth().animateContentSize(),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = "Market Execution Types",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Trade board options such as Public, Spot, Block, SME, ATB, or OTC.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedTextField(
                    value = newBoardType,
                    onValueChange = { newBoardType = it.take(24) },
                    label = { Text("Add board (e.g. Odd Lot)") },
                    singleLine = true,
                    keyboardOptions =
                      KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = adaptiveFieldShape(),
                    modifier = Modifier.weight(1f).testTag("settings_new_board_input"),
                  )
                  IconButton(
                    onClick = {
                      if (newBoardType.isNotBlank()) {
                        onAddMarketBoard(newBoardType)
                        newBoardType = ""
                      }
                    },
                    modifier = Modifier.size(48.dp).testTag("settings_add_board_button"),
                  ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add market execution type")
                  }
                }

                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  settings.marketBoards.forEach { board ->
                    AppInputChip(
                      selected = false,
                      onClick = { onRemoveMarketBoard(board) },
                      label = { Text(board, fontWeight = FontWeight.SemiBold) },
                      trailingIcon = {
                        Icon(
                          imageVector = Icons.Rounded.Close,
                          contentDescription = "Remove $board",
                          modifier = Modifier.size(16.dp),
                        )
                      },
                      materialShape = RoundedCornerShape(100.dp),
                    )
                  }
                }

                AppOutlinedButton(
                  onClick = onRestoreDefaultMarketBoards,
                  materialShape = RoundedCornerShape(100.dp),
                ) {
                  Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.size(6.dp))
                  Text("Restore Public, Spot, Block...")
                }
              }
            }

            // Regional Share Categories Manager
            AppCard(
              materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
              materialShape = RoundedCornerShape(20.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = "Share Categories",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    "Showing categories for ${activeProfile.countryName}" +
                      if (activeExchangeCodes.isNotEmpty()) " (${activeExchangeCodes.joinToString(", ")})"
                      else "",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedTextField(
                    value = newCategory,
                    onValueChange = { newCategory = it.take(20) },
                    label = { Text("Add category (e.g. ETF, REIT)") },
                    singleLine = true,
                    keyboardOptions =
                      KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    shape = adaptiveFieldShape(),
                    modifier = Modifier.weight(1f).testTag("settings_new_category_input"),
                  )
                  IconButton(
                    onClick = {
                      if (newCategory.isNotBlank()) {
                        onAddCategory(newCategory)
                        newCategory = ""
                      }
                    },
                    modifier = Modifier.size(48.dp).testTag("settings_add_category_button"),
                  ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add category")
                  }
                }

                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  visibleCategories.forEach { cat ->
                    AppInputChip(
                      selected = false,
                      onClick = { onRemoveCategory(cat) },
                      label = { Text(cat, fontWeight = FontWeight.SemiBold) },
                      trailingIcon = {
                        Icon(
                          imageVector = Icons.Rounded.Close,
                          contentDescription = "Remove category $cat",
                          modifier = Modifier.size(16.dp),
                        )
                      },
                      materialShape = RoundedCornerShape(100.dp),
                    )
                  }
                }

                AppOutlinedButton(
                  onClick = onRestoreRegionalCategories,
                  materialShape = RoundedCornerShape(100.dp),
                  modifier = Modifier.testTag("restore_regional_categories_button"),
                ) {
                  Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.size(6.dp))
                  Text("Sync ${activeProfile.countryCode} Categories (${regionalSupportedCategories.joinToString(", ")})")
                }
              }
            }
          }
        }
      }

      // =========================================================================
      // ACCORDION 2: BROKERAGE ACCOUNTS & TRADE FEES
      // =========================================================================
      item(key = "accordion_accounts_fees") {
        val feeSummary =
          if (settings.resolvedTradeFeeMode == TradeFeeMode.PERCENTAGE)
            "${settings.defaultTradeFeePercent}% fee"
          else "Fixed fee"
        SettingsAccordionCard(
          title = "Brokerage Accounts & Trade Fees",
          subtitle = "${state.accounts.size} account(s) • $feeSummary",
          icon = Icons.Rounded.AccountBalance,
          expanded = expandedSection == SettingsAccordionSection.ACCOUNTS_FEES,
          onToggle = { toggleSection(SettingsAccordionSection.ACCOUNTS_FEES) },
          testTag = "accordion_accounts_fees",
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AppCard(
              materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
              materialShape = RoundedCornerShape(20.dp),
              modifier = Modifier.fillMaxWidth().animateContentSize().testTag("brokerage_accounts_card"),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.AccountBalance,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                      Text(
                        text = "Brokerage & Investment Accounts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                      )
                      Text(
                        text = "${state.accounts.size} account(s) configured",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                  AppFilledTonalButton(
                    onClick = { showAddAccountDialog = true },
                    materialShape = RoundedCornerShape(100.dp),
                    modifier = Modifier.testTag("add_brokerage_account_button"),
                  ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("Add")
                  }
                }

                state.accounts.forEach { acc ->
                  AppCard(
                    materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    materialShape = RoundedCornerShape(16.dp),
                    fluentCornerRadius = 6.dp,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                      ) {
                        Box(
                          modifier =
                            Modifier.size(12.dp).clip(CircleShape).background(Color(acc.colorHex))
                        )
                        Column {
                          Text(
                            text = acc.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                          )
                          val details = buildString {
                            append(acc.accountType)
                            if (acc.brokerName.isNotBlank()) append(" • ${acc.brokerName}")
                            if (acc.defaultFeePercent > 0.0) append(" • ${acc.defaultFeePercent}% fee")
                          }
                          Text(
                            text = details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                      Row {
                        IconButton(
                          onClick = { editingAccountDialog = acc },
                          modifier = Modifier.size(40.dp).testTag("edit_account_${acc.id}"),
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit ${acc.name}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                          )
                        }
                        if (state.accounts.size > 1) {
                          IconButton(
                            onClick = { onDeleteBrokerageAccount(acc.id) },
                            modifier = Modifier.size(40.dp).testTag("delete_account_${acc.id}"),
                          ) {
                            Icon(
                              imageVector = Icons.Rounded.DeleteOutline,
                              contentDescription = "Delete ${acc.name}",
                              tint = MaterialTheme.colorScheme.error,
                              modifier = Modifier.size(18.dp),
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }

            AppCard(
              materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
              materialShape = RoundedCornerShape(20.dp),
              modifier = Modifier.fillMaxWidth().animateContentSize().testTag("commission_settings_card"),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Percent,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Column {
                    Text(
                      text = "Trade Fee & Commission Method",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text =
                        "Set a default Fixed amount or Percentage (%) for Buy & Sell trades.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                  TradeFeeMode.entries.forEachIndexed { idx, mode ->
                    SegmentedButton(
                      selected = defaultFeeModeState == mode,
                      onClick = {
                        defaultFeeModeState = mode
                        if (mode == TradeFeeMode.FIXED) {
                          onTradeFeeSettingsChange(
                            TradeFeeMode.FIXED,
                            defaultFeePctText.toDoubleOrNull() ?: 0.0,
                          )
                        }
                      },
                      shape =
                        SegmentedButtonDefaults.itemShape(
                          index = idx,
                          count = TradeFeeMode.entries.size,
                        ),
                      modifier = Modifier.testTag("settings_fee_mode_${mode.name.lowercase()}"),
                    ) {
                      Text(mode.label, maxLines = 1)
                    }
                  }
                }

                if (defaultFeeModeState == TradeFeeMode.PERCENTAGE) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    OutlinedTextField(
                      value = defaultFeePctText,
                      onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                          defaultFeePctText = input
                        }
                      },
                      label = { Text("Default Fee Percentage (%)") },
                      placeholder = { Text("e.g. 0.40") },
                      suffix = { Text("%") },
                      singleLine = true,
                      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                      shape = adaptiveFieldShape(),
                      modifier = Modifier.weight(1f).testTag("settings_fee_percent_input"),
                    )
                    AppButton(
                      onClick = {
                        val pct = (defaultFeePctText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 25.0)
                        onTradeFeeSettingsChange(TradeFeeMode.PERCENTAGE, pct)
                      },
                      materialShape = RoundedCornerShape(100.dp),
                      modifier = Modifier.testTag("settings_save_fee_percent_button"),
                    ) {
                      Text("Apply")
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    listOf("0.25", "0.40", "0.50", "1.00").forEach { pctPreset ->
                      AppFilterChip(
                        selected = defaultFeePctText == pctPreset,
                        onClick = {
                          defaultFeePctText = pctPreset
                          onTradeFeeSettingsChange(TradeFeeMode.PERCENTAGE, pctPreset.toDouble())
                        },
                        label = { Text("$pctPreset%") },
                        materialShape = RoundedCornerShape(100.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      // =========================================================================
      // ACCORDION 3: APPEARANCE, NAVIGATION & LAUNCHER ICONS
      // =========================================================================
      item(key = "accordion_appearance_launcher") {
        SettingsAccordionCard(
          title = "Appearance & Navigation",
          subtitle =
            "${settings.resolvedThemeMode.label} • ${settings.resolvedNavbarStyle.label} • Theme & Icons",
          icon = Icons.Rounded.Palette,
          expanded = expandedSection == SettingsAccordionSection.APPEARANCE_LAUNCHER,
          onToggle = { toggleSection(SettingsAccordionSection.APPEARANCE_LAUNCHER) },
          testTag = "accordion_appearance_launcher",
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsAppearanceCard(
              settings = settings,
              selectedLauncherIcon = selectedLauncherIcon,
              customAppName = customAppName,
              onApplyLauncherIcon = onApplyLauncherIcon,
              hideBarsOnScroll = hideBarsOnScroll,
              onHideBarsOnScrollChange = onHideBarsOnScrollChange,
              onThemeModeChange = onThemeModeChange,
              onColorThemeChange = onColorThemeChange,
              onFontPresetChange = onFontPresetChange,
              onNavbarStyleChange = onNavbarStyleChange,
            )
            if (showDevOptions) {
              SettingsHiddenOptionsCard(
                selectedIdentityId = selectedLauncherIcon,
                customAppName = customAppName,
                onApplyIdentity = onApplyDisguiseIdentity,
                onRestoreOriginal = onRestoreOriginalIdentity,
                onLockHiddenSettings = onLockHiddenSettings,
              )
            }
          }
        }
      }

      if (isExperimentalUiUnlocked) {
        item(key = "experimental_ui_themes_card") {
          ExperimentalUiThemesCard(
            selectedTheme = selectedThemeStyle,
            onSelectTheme = onThemeStyleChange,
            onHideReset = onHideResetExperimentalUi,
          )
        }
      }

      // =========================================================================
      // ACCORDION 4: HOME-SCREEN WIDGETS & PRIVACY
      // =========================================================================
      item(key = "accordion_widgets_privacy") {
        SettingsAccordionCard(
          title = "Home-Screen Widgets & Privacy",
          subtitle =
            if (globalWidgetPrivacy) "Global Privacy Lock Active"
            else "Masked by default • Tap eye icon on widgets",
          icon = Icons.Rounded.Widgets,
          expanded = expandedSection == SettingsAccordionSection.WIDGETS_PRIVACY,
          onToggle = { toggleSection(SettingsAccordionSection.WIDGETS_PRIVACY) },
          testTag = "accordion_widgets_privacy",
        ) {
          SettingsWidgetPrivacyCard(
            globalPrivacyEnabled = globalWidgetPrivacy,
            onGlobalPrivacyChange = onGlobalWidgetPrivacyChange,
            onResetWidgetsHidden = onResetWidgetsHidden,
          )
        }
      }

      // =========================================================================
      // ACCORDION 5: SECURITY & APP LOCK
      // =========================================================================
      item(key = "accordion_security") {
        val biometricSupport = remember(context) { BiometricLockManager.checkSupport(context) }
        SettingsAccordionCard(
          title = "Security & App Lock",
          subtitle = if (settings.appLockEnabled) "Biometric lock active" else "Unlocked",
          icon = Icons.Rounded.Shield,
          expanded = expandedSection == SettingsAccordionSection.SECURITY,
          onToggle = { toggleSection(SettingsAccordionSection.SECURITY) },
          testTag = "accordion_security",
        ) {
          AppCard(
            materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            materialShape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().animateContentSize().testTag("app_lock_settings_card"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Shield,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "App Lock & Privacy",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = biometricSupport.label,
                    style = MaterialTheme.typography.bodySmall,
                    color =
                      if (biometricSupport.canUseLock) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Icon(
                    imageVector = Icons.Rounded.Face,
                    contentDescription = "Face Unlock",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                  Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = "Fingerprint",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Biometric App Lock",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                  )
                  Text(
                    text =
                      "Protect balances with Face Unlock, Fingerprint, or PIN and hide recent app preview",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                AppSwitch(
                  checked = settings.appLockEnabled,
                  onCheckedChange = { wantEnable -> onAppLockToggleRequest(wantEnable) },
                  enabled = biometricSupport.canUseLock || settings.appLockEnabled,
                  modifier = Modifier.testTag("app_lock_toggle_switch"),
                )
              }

              if (settings.appLockEnabled) {
                AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant)

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "Auto-lock when leaving app",
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.Medium,
                    )
                    Text(
                      text = "Requires Face / Fingerprint again when reopening",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  AppSwitch(
                    checked = settings.lockOnBackground,
                    onCheckedChange = onLockOnBackgroundChange,
                    modifier = Modifier.testTag("lock_on_background_switch"),
                  )
                }

                AppOutlinedButton(
                  onClick = onTestAppLockPrompt,
                  materialShape = RoundedCornerShape(100.dp),
                  modifier = Modifier.testTag("lock_now_test_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.size(6.dp))
                  Text("Lock App Now")
                }
              }
            }
          }
        }
      }

      // =========================================================================
      // ACCORDION 6: BACKUP & CLOUD SYNC
      // =========================================================================
      item(key = "accordion_backup") {
        SettingsAccordionCard(
          title = "Backup & Cloud Sync",
          subtitle = "Google Drive, WebDAV, Nextcloud & Local JSON/CSV",
          icon = Icons.Rounded.CloudDone,
          expanded = expandedSection == SettingsAccordionSection.BACKUP,
          onToggle = { toggleSection(SettingsAccordionSection.BACKUP) },
          testTag = "accordion_backup",
        ) {
          SettingsBackupCard(
            settings = settings,
            isDriveBusy = isDriveBusy,
            isRemoteBusy = isRemoteBusy,
            onSelectBackupProvider = onSelectBackupProvider,
            onConnectGoogle = onConnectGoogle,
            onDisconnectGoogle = onDisconnectGoogle,
            onBackupToDrive = onBackupToDrive,
            onRestoreFromDrive = onRestoreFromDrive,
            onAutoDriveSyncChange = onAutoDriveSyncChange,
            onSaveAndTestRemote = onSaveAndTestRemote,
            onBackupToRemote = onBackupToRemote,
            onRestoreFromRemote = onRestoreFromRemote,
            onAutoRemoteSyncChange = onAutoRemoteSyncChange,
            onClearRemoteConfig = onClearRemoteConfig,
            onExportBackupFile = onExportBackupFile,
            onImportBackupFile = onImportBackupFile,
            onSelectLocalAutoBackupFolder = onSelectLocalAutoBackupFolder,
            onLocalAutoBackupFrequencyChange = onLocalAutoBackupFrequencyChange,
            onRunLocalAutoBackupNow = onRunLocalAutoBackupNow,
            onClearLocalAutoBackupFolder = onClearLocalAutoBackupFolder,
            onBeforeExternalPicker = onBeforeExternalPicker,
          )
        }
      }

      // =========================================================================
      // ACCORDION 7: ABOUT & DEVELOPER
      // =========================================================================
      item(key = "accordion_about") {
        val aboutSubtitle =
          when {
            updateResult?.isUpdateAvailable == true && updateResult.release != null ->
              "Update available: v${updateResult.release.versionName}"
            isExperimentalUiUnlocked -> "UI themes unlocked • Version & updates"
            else -> "Version info, GitHub updates & guides"
          }
        SettingsAccordionCard(
          title = "About & Developer",
          subtitle = aboutSubtitle,
          icon = Icons.Rounded.Info,
          expanded = expandedSection == SettingsAccordionSection.ABOUT,
          onToggle = { toggleSection(SettingsAccordionSection.ABOUT) },
          testTag = "accordion_about",
        ) {
          AboutDeveloperCreditsCard(
            onOpenWelcomeGuide = onOpenWelcomeGuide,
            onOpenMarketTerms = onOpenMarketTerms,
            isExperimentalUiUnlocked = isExperimentalUiUnlocked,
            onUnlockExperimentalUi = onUnlockExperimentalUi,
            autoUpdateEnabled = autoUpdateEnabled,
            includePrereleases = includePrereleases,
            isCheckingUpdate = isCheckingUpdate,
            updateResult = updateResult,
            onAutoUpdateToggle = onAutoUpdateToggle,
            onIncludePrereleasesToggle = onIncludePrereleasesToggle,
            onCheckForUpdatesNow = onCheckForUpdatesNow,
          )
        }
      }
    }
  }

  if (showAddAccountDialog || editingAccountDialog != null) {
    BrokerageAccountEditorDialog(
      existing = editingAccountDialog,
      onSave = { account ->
        onSaveBrokerageAccount(account)
        showAddAccountDialog = false
        editingAccountDialog = null
      },
      onDismiss = {
        showAddAccountDialog = false
        editingAccountDialog = null
      },
    )
  }
}

@Composable
private fun SettingsAccordionCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  expanded: Boolean,
  onToggle: () -> Unit,
  testTag: String,
  content: @Composable () -> Unit,
) {
  val chevronRotation by
    animateFloatAsState(
      targetValue = if (expanded) 180f else 0f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "accordionChevron",
    )

  AppCard(
    materialShape = RoundedCornerShape(24.dp),
    materialColors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    materialBorder =
      BorderStroke(
        1.dp,
        if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
      ),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(adaptiveShape(24.dp, fluentCorner = 8.dp))
            .adaptiveClickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          color =
            if (expanded) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHighest,
          shape = adaptiveShape(12.dp, fluentCorner = 6.dp),
          modifier = Modifier.size(38.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint =
                if (expanded) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Icon(
          imageVector = Icons.Rounded.ExpandMore,
          contentDescription = if (expanded) "Collapse $title" else "Expand $title",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(24.dp).rotate(chevronRotation),
        )
      }

      AnimatedVisibility(
        visible = expanded,
        enter =
          expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
        exit =
          shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
          content()
        }
      }
    }
  }
}

@Composable
private fun ExperimentalUiThemesCard(
  selectedTheme: AppThemeStyle,
  onSelectTheme: (AppThemeStyle) -> Unit,
  onHideReset: () -> Unit,
) {
  AppCard(
    materialShape = RoundedCornerShape(24.dp),
    materialColors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    materialBorder =
      BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
    modifier = Modifier.fillMaxWidth().testTag("experimental_ui_themes_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = adaptiveShape(12.dp, fluentCorner = 6.dp),
          modifier = Modifier.size(38.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Experimental UI Themes",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Switch between Material 3, Windows 11 Fluent, and Komi Retro Store styling",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppThemeStyle.entries.forEach { style ->
          val isSelected = selectedTheme == style
          val optionTint =
            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.surfaceContainer
          AppCard(
            onClick = { onSelectTheme(style) },
            selected = isSelected,
            materialContainerColor = optionTint,
            materialShape = RoundedCornerShape(16.dp),
            materialBorder =
              BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color =
                  if (isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
              ),
            tintColor = optionTint,
            fluentCornerRadius = 6.dp,
            modifier =
              Modifier.fillMaxWidth()
                .testTag("experimental_theme_option_${style.name.lowercase()}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              RadioButton(
                selected = isSelected,
                onClick = { onSelectTheme(style) },
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = style.label,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                )
                Text(
                  text = style.subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      AppOutlinedButton(
        onClick = onHideReset,
        materialShape = RoundedCornerShape(100.dp),
        modifier = Modifier.fillMaxWidth().testTag("experimental_ui_hide_reset_button"),
      ) {
        Text("Hide / Reset", fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@Composable
private fun BrokerageAccountEditorDialog(
  existing: BrokerageAccount?,
  onSave: (BrokerageAccount) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
  var brokerName by remember(existing) { mutableStateOf(existing?.brokerName ?: "") }
  var accountType by remember(existing) {
    mutableStateOf(existing?.accountType ?: DEFAULT_ACCOUNT_TYPES.first())
  }
  var feePercentText by remember(existing) {
    mutableStateOf(
      if (existing != null && existing.defaultFeePercent > 0.0) existing.defaultFeePercent.toString()
      else ""
    )
  }
  val swatchHexes =
    listOf(0xFF0A6847L, 0xFF0284C7L, 0xFF4F46E5L, 0xFFB45309L, 0xFFBE123CL, 0xFF0F766EL)
  var selectedColorHex by remember(existing) {
    mutableLongStateOf(existing?.colorHex ?: swatchHexes.first())
  }

  val dialogContext = LocalContext.current
  var selectedCountryCode by remember {
    mutableStateOf(CountrySuggestionsCatalog.detectBestRegion(dialogContext).countryCode)
  }
  val countryProfile =
    remember(selectedCountryCode) { CountrySuggestionsCatalog.resolveProfile(selectedCountryCode) }
  val supportedCountries = remember { CountrySuggestionsCatalog.supportedCountries() }
  var lastSuggestedShortName by remember { mutableStateOf("") }

  AppAlertDialog(
    onDismissRequest = onDismiss,
    materialShape = RoundedCornerShape(28.dp),
    title = {
      Text(
        text = if (existing == null) "Add Brokerage Account" else "Edit Brokerage Account",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Suggested Brokers (${countryProfile.countryName})",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          supportedCountries.forEach { country ->
            AppFilterChip(
              selected = selectedCountryCode == country.countryCode,
              onClick = { selectedCountryCode = country.countryCode },
              label = { Text(country.countryCode, style = MaterialTheme.typography.labelSmall) },
              materialShape = RoundedCornerShape(100.dp),
              modifier = Modifier.testTag("broker_country_chip_${country.countryCode}"),
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          countryProfile.suggestedBrokers.forEach { preset ->
            val picked = brokerName.equals(preset.name, ignoreCase = true)
            AppFilterChip(
              selected = picked,
              onClick = {
                if (name.isBlank() || name == lastSuggestedShortName) {
                  name = preset.shortName
                }
                lastSuggestedShortName = preset.shortName
                brokerName = preset.name
                accountType = preset.accountType
                feePercentText =
                  if (preset.defaultFeePercent > 0.0) preset.defaultFeePercent.toString() else ""
                selectedColorHex = preset.colorHex
              },
              label = { Text(preset.shortName, style = MaterialTheme.typography.labelSmall) },
              materialShape = RoundedCornerShape(100.dp),
              modifier = Modifier.testTag("broker_suggestion_${preset.shortName}"),
            )
          }
        }
        OutlinedTextField(
          value = name,
          onValueChange = { name = it.take(40) },
          label = { Text("Account Name") },
          placeholder = { Text("e.g. Fidelity IRA, IDLC BO") },
          singleLine = true,
          shape = adaptiveFieldShape(),
          modifier = Modifier.fillMaxWidth().testTag("account_dialog_name_input"),
        )
        OutlinedTextField(
          value = brokerName,
          onValueChange = { brokerName = it.take(48) },
          label = { Text("Broker / Institution (optional)") },
          placeholder = { Text("e.g. Interactive Brokers, LankaBangla") },
          singleLine = true,
          shape = adaptiveFieldShape(),
          modifier = Modifier.fillMaxWidth().testTag("account_dialog_broker_input"),
        )
        Text(
          text = "Account Type",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DEFAULT_ACCOUNT_TYPES.forEach { t ->
            AppFilterChip(
              selected = accountType == t,
              onClick = { accountType = t },
              label = { Text(t) },
              materialShape = RoundedCornerShape(100.dp),
            )
          }
        }
        OutlinedTextField(
          value = feePercentText,
          onValueChange = { input ->
            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
              feePercentText = input
            }
          },
          label = { Text("Account Commission % (optional)") },
          placeholder = { Text("e.g. 0.40") },
          suffix = { Text("%") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = adaptiveFieldShape(),
          modifier = Modifier.fillMaxWidth().testTag("account_dialog_fee_input"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          swatchHexes.forEach { hex ->
            val picked = selectedColorHex == hex
            Surface(
              shape = CircleShape,
              color = Color(hex),
              border =
                if (picked) BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface) else null,
              modifier =
                Modifier.size(30.dp)
                  .clip(CircleShape)
                  .adaptiveClickable { selectedColorHex = hex },
            ) {}
          }
        }
      }
    },
    confirmButton = {
      AppButton(
        onClick = {
          onSave(
            BrokerageAccount(
              id = existing?.id ?: "",
              name = name.trim(),
              brokerName = brokerName.trim(),
              accountType = accountType,
              defaultFeePercent = (feePercentText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 25.0),
              colorHex = selectedColorHex,
              createdAtMillis = existing?.createdAtMillis ?: 0L,
            )
          )
        },
        enabled = name.trim().isNotEmpty(),
        materialShape = RoundedCornerShape(100.dp),
        modifier = Modifier.testTag("account_dialog_save_button"),
      ) {
        Text(if (existing == null) "Create" else "Save")
      }
    },
    dismissButton = {
      AppTextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
