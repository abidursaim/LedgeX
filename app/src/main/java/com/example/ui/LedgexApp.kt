package com.example.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.rememberCoroutineScope
import com.example.domain.CountrySuggestionsCatalog
import com.example.launcher.LauncherIconManager
import com.example.notification.MarketBriefNotificationManager
import com.example.widget.LedgexWidgetsUpdater
import com.example.widget.WidgetPrivacyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.foundation.border
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppThemeStyle
import com.example.model.ColorThemePreset
import com.example.model.FontPreset
import com.example.model.HoldingPosition
import com.example.model.LedgerRecord
import com.example.model.NavbarStyle
import com.example.model.RecordType
import com.example.model.StockCatalogItem
import com.example.model.ThemeMode
import com.example.model.UiState
import com.example.security.BiometricLockManager
import com.example.security.BiometricLockManager.findFragmentActivity
import com.example.security.VaultLockType
import com.example.security.VaultStorageManager
import com.example.ui.components.AppLockOverlay
import com.example.ui.components.AppNavItem
import com.example.ui.components.AppNavigationBar
import com.example.ui.components.AppOpeningSplashOverlay
import com.example.ui.components.AppTopBar
import com.example.ui.components.CategoryManagerDialog
import com.example.ui.components.DecryptBackupDialog
import com.example.ui.components.EncryptionLockSetupOverlay
import com.example.ui.components.komiHardShadow
import com.example.ui.components.RecordEntrySheet
import com.example.ui.components.RoundLedgexLogo
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.components.UpdatePriceDialog
import com.example.ui.components.WelcomeOnboardingOverlay
import com.example.ui.components.adaptiveClickable
import com.example.ui.components.adaptiveFluentRimBrush
import com.example.ui.components.adaptivePillShape
import com.example.ui.components.adaptiveShape
import com.example.ui.screens.AiAdvisorScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.ExchangesScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.MarketTermsScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LedgexThemeTokens
import com.example.ui.theme.LocalDesignTokens
import com.example.update.AppUpdateCheckResult
import com.example.update.GitHubUpdateManager

enum class AppTab(
  val title: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val pageTitle: String = title,
) {
  OVERVIEW("Overview", Icons.Rounded.Home, Icons.Outlined.Home),
  LEDGER("Ledger", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
  ANALYTICS("Analytics", Icons.Rounded.Analytics, Icons.Outlined.Analytics),
  ADVISOR("Advisor", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, pageTitle = "AI Advisor"),
  SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

private enum class ActiveViewKey {
  OVERVIEW,
  LEDGER,
  ANALYTICS,
  ADVISOR,
  SETTINGS,
  MARKETS_DB,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgexApp(
  viewModel: PortfolioViewModel,
  initialAppLockEnabled: Boolean = false,
  blockScreenshots: Boolean = false,
  onBlockScreenshotsChange: (Boolean) -> Unit = {},
  initialNavbarStyle: NavbarStyle = NavbarStyle.NORMAL,
  initialHideBarsOnScroll: Boolean = false,
  initialDevUnlocked: Boolean = false,
  initialRegionCode: String = "BD",
  selectedThemeStyle: AppThemeStyle = AppThemeStyle.MATERIAL,
  onThemeStyleChange: (AppThemeStyle) -> Unit = {},
  widgetDestination: String? = null,
  onWidgetDestinationConsumed: () -> Unit = {},
  onThemeResolved: (ThemeMode, ColorThemePreset, FontPreset) -> Unit,
  onNavbarStyleResolved: (NavbarStyle) -> Unit = {},
  onAppLockResolved: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
  val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
  val syncingExchangeCode by viewModel.syncingExchangeCode.collectAsStateWithLifecycle()
  val isRefreshingQuotes by viewModel.isRefreshingQuotes.collectAsStateWithLifecycle()
  val isRemoteBusy by viewModel.isRemoteBusy.collectAsStateWithLifecycle()
  val catalogResults by viewModel.catalogSearchResults.collectAsStateWithLifecycle()
  val sheetCatalogResults by viewModel.sheetCatalogResults.collectAsStateWithLifecycle()
  val isEnrichingCatalogSecurity by
    viewModel.isEnrichingCatalogSecurity.collectAsStateWithLifecycle()
  val catalogSearchQuery by viewModel.catalogSearchQuery.collectAsStateWithLifecycle()
  val catalogExchangeFilter by viewModel.catalogExchangeFilter.collectAsStateWithLifecycle()
  val catalogSecurityTypeFilter by viewModel.catalogSecurityTypeFilter.collectAsStateWithLifecycle()
  val homeLookupQuery by viewModel.homeLookupQuery.collectAsStateWithLifecycle()
  val homeLookupExchange by viewModel.homeLookupExchange.collectAsStateWithLifecycle()
  val homeLookupResults by viewModel.homeLookupResults.collectAsStateWithLifecycle()
  val inspectedHistory by viewModel.inspectedHistory.collectAsStateWithLifecycle()
  val isLoadingSecurityDetail by viewModel.isLoadingSecurityDetail.collectAsStateWithLifecycle()
  val securityDetailNote by viewModel.securityDetailNote.collectAsStateWithLifecycle()

  val pendingEncryptedBackup by viewModel.pendingEncryptedBackup.collectAsStateWithLifecycle()
  val decryptBackupBusy by viewModel.decryptBackupBusy.collectAsStateWithLifecycle()
  val decryptBackupError by viewModel.decryptBackupError.collectAsStateWithLifecycle()

  val appPrefs = remember(context) { context.getSharedPreferences("ledgex_prefs", Context.MODE_PRIVATE) }
  var showOpeningSplash by remember { mutableStateOf(true) }
  var showWelcomeOverlay by remember {
    mutableStateOf(!appPrefs.getBoolean("welcome_completed", false))
  }
  var showMarketTermsScreen by remember { mutableStateOf(false) }

  var backupKeyConfigured by remember(context) {
    mutableStateOf(VaultStorageManager.isBackupKeyConfigured(context))
  }
  var backupLockType by remember(context) {
    mutableStateOf(VaultStorageManager.getBackupLockType(context))
  }
  var legacyVaultUnlockNeeded by remember(context) {
    mutableStateOf(
      VaultStorageManager.hasLegacyVaultDb(context) &&
        !VaultStorageManager.tryAutoUnsealLegacyDb(context)
    )
  }
  val legacyLockType = remember(context) { VaultStorageManager.getBackupLockType(context) }
  var showVaultSetupOverlay by remember { mutableStateOf(false) }
  var vaultSetupBusy by remember { mutableStateOf(false) }
  var vaultSetupError by remember { mutableStateOf<String?>(null) }
  var vaultUnlockBusy by remember { mutableStateOf(false) }
  var pendingAfterBackupKeySetup by remember { mutableStateOf<(() -> Unit)?>(null) }

  var isLocked by remember {
    mutableStateOf(initialAppLockEnabled || legacyVaultUnlockNeeded)
  }
  var isForegroundResumed by remember { mutableStateOf(true) }
  var hasAutoPromptedForLock by remember { mutableStateOf(false) }
  var isBiometricPromptActive by remember { mutableStateOf(false) }
  var biometricLaunchToken by remember { mutableIntStateOf(0) }
  var suppressNextBackgroundLock by remember { mutableStateOf(false) }
  var lockErrorMessage by remember { mutableStateOf<String?>(null) }

  val prefs = remember { context.getSharedPreferences("ledgex_prefs", Context.MODE_PRIVATE) }
  val coroutineScope = rememberCoroutineScope()

  var selectedTab by remember { mutableStateOf(AppTab.OVERVIEW) }
  var ledgerInitialSubTab by remember { mutableIntStateOf(0) }
  var showMarketsDbScreen by remember { mutableStateOf(false) }
  var isOverviewScrolled by remember { mutableStateOf(false) }
  var hideBarsOnScroll by remember { mutableStateOf(initialHideBarsOnScroll) }
  var barsVisible by remember { mutableStateOf(true) }
  var showDevOptions by remember { mutableStateOf(initialDevUnlocked) }
  var selectedRegionCode by remember { mutableStateOf(initialRegionCode) }
  var selectedLauncherIcon by remember {
    mutableStateOf(
      LauncherIconManager.normalizePresetId(
        prefs.getString("custom_launcher_icon", LauncherIconManager.DEFAULT_ID)
      )
    )
  }
  var customAppName by remember {
    mutableStateOf(
      prefs.getString("custom_app_name", "LedgeX").let {
        if (it.isNullOrBlank() || it == "Ledgex") "LedgeX" else it
      }
    )
  }
  var marketBriefEnabled by remember {
    mutableStateOf(prefs.getBoolean(MarketBriefNotificationManager.PREF_MARKET_BRIEF_ENABLED, false))
  }
  var marketBriefTimes by remember {
    mutableStateOf(MarketBriefNotificationManager.readSavedBriefTimes(context))
  }
  var marketBriefUseCustomTimes by remember {
    mutableStateOf(MarketBriefNotificationManager.readUseCustomTimes(context))
  }
  var marketSyncIntervalHours by remember {
    mutableIntStateOf(MarketBriefNotificationManager.readSavedIntervalHours(context))
  }
  var globalWidgetPrivacy by remember {
    mutableStateOf(WidgetPrivacyManager.isGlobalPrivacyEnabled(context))
  }
  var autoUpdateEnabled by remember {
    mutableStateOf(GitHubUpdateManager.isAutoUpdateEnabled(context))
  }
  var autoDownloadEnabled by remember {
    mutableStateOf(GitHubUpdateManager.isAutoDownloadEnabled(context))
  }
  var dismissedUpdateTag by remember {
    mutableStateOf(GitHubUpdateManager.readDismissedUpdateTag(context))
  }
  var includePrereleases by remember {
    mutableStateOf(GitHubUpdateManager.readIncludePrereleases(context))
  }
  var isCheckingUpdate by remember { mutableStateOf(false) }
  var updateResult by remember {
    mutableStateOf<AppUpdateCheckResult?>(GitHubUpdateManager.loadCachedState(context))
  }
  var focusAboutToken by remember { mutableIntStateOf(0) }
  var focusBackupToken by remember { mutableIntStateOf(0) }

  val runGitHubUpdateCheck: (Boolean, Boolean) -> Unit = { manual, includePre ->
    if (!isCheckingUpdate) {
      isCheckingUpdate = true
      coroutineScope.launch {
        val result = GitHubUpdateManager.checkForUpdates(context, includePrereleases = includePre)
        updateResult = result
        isCheckingUpdate = false
        val rel = result.release
        if (result.isUpdateAvailable && rel != null) {
          if (manual && dismissedUpdateTag == rel.tagName) {
            dismissedUpdateTag = null
            GitHubUpdateManager.setDismissedUpdateTag(context, null)
          }
          GitHubUpdateManager.restoreCachedApkState(context, rel)
          if (autoDownloadEnabled) {
            GitHubUpdateManager.startDownload(context, rel)
          }
          GitHubUpdateManager.notifyIfNewRelease(context, result)
          if (manual) {
            viewModel.showMessage(
              if (autoDownloadEnabled) "Update v${rel.versionName} found — downloading from GitHub…"
              else "Update available: v${rel.versionName} on GitHub"
            )
          }
        } else if (manual) {
          if (result.errorMessage != null) {
            viewModel.showMessage(result.errorMessage)
          } else {
            viewModel.showMessage("LedgeX v${result.currentVersion} is up to date")
          }
        }
      }
    }
  }

  LaunchedEffect(widgetDestination) {
    when (widgetDestination) {
      "overview" -> {
        showMarketsDbScreen = false
        selectedTab = AppTab.OVERVIEW
        onWidgetDestinationConsumed()
      }
      "analytics" -> {
        showMarketsDbScreen = false
        selectedTab = AppTab.ANALYTICS
        onWidgetDestinationConsumed()
      }
      "holdings" -> {
        showMarketsDbScreen = false
        ledgerInitialSubTab = 1
        selectedTab = AppTab.LEDGER
        onWidgetDestinationConsumed()
      }
      MarketBriefNotificationManager.NAV_DEST_ADVISOR -> {
        showMarketsDbScreen = false
        selectedTab = AppTab.ADVISOR
        onWidgetDestinationConsumed()
      }
      GitHubUpdateManager.NAV_DEST_SETTINGS_ABOUT -> {
        showMarketsDbScreen = false
        selectedTab = AppTab.SETTINGS
        focusAboutToken++
        onWidgetDestinationConsumed()
      }
    }
  }

  LaunchedEffect(selectedTab, showMarketsDbScreen, hideBarsOnScroll) {
    barsVisible = true
    if (selectedTab != AppTab.LEDGER) {
      ledgerInitialSubTab = 0
    }
  }

  var showRecordSheet by remember { mutableStateOf(false) }
  var sheetInitialType by remember { mutableStateOf(RecordType.BUY) }
  var editingRecord by remember { mutableStateOf<LedgerRecord?>(null) }
  var prefilledHolding by remember { mutableStateOf<HoldingPosition?>(null) }
  var prefilledCatalogItem by remember { mutableStateOf<StockCatalogItem?>(null) }
  var showCategoryManager by remember { mutableStateOf(false) }
  var priceTargetHolding by remember { mutableStateOf<HoldingPosition?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }

  val triggerBiometricUnlock: (Boolean) -> Unit = { userInitiated ->
    val activity = context.findFragmentActivity()
    if (activity == null) {
      lockErrorMessage = "Biometric prompt unavailable in this window."
    } else if (userInitiated || !isBiometricPromptActive) {
      val launchToken = ++biometricLaunchToken
      isBiometricPromptActive = true
      lockErrorMessage = null
      BiometricLockManager.authenticate(
        activity = activity,
        onSuccess = {
          if (launchToken == biometricLaunchToken) {
            isBiometricPromptActive = false
          }
          isLocked = false
          hasAutoPromptedForLock = false
          lockErrorMessage = null
        },
        onCancel = {
          if (launchToken == biometricLaunchToken) {
            isBiometricPromptActive = false
          }
        },
        onError = { msg ->
          if (launchToken == biometricLaunchToken) {
            isBiometricPromptActive = false
          }
          lockErrorMessage = msg
        },
      )
    }
  }

  LaunchedEffect(Unit) {
    viewModel.checkOverdueLocalAutoBackup(context)
    GitHubUpdateManager.ensureScheduledIfEnabled(context)
    if (GitHubUpdateManager.isAutoCheckDue(context) && !isCheckingUpdate) {
      isCheckingUpdate = true
      val res =
        GitHubUpdateManager.checkForUpdates(
          context = context,
          includePrereleases = includePrereleases,
        )
      updateResult = res
      isCheckingUpdate = false
      val resRelease = res.release
      if (res.isUpdateAvailable && resRelease != null) {
        GitHubUpdateManager.restoreCachedApkState(context, resRelease)
        if (autoDownloadEnabled) {
          GitHubUpdateManager.startDownload(context, resRelease)
        }
        GitHubUpdateManager.notifyIfNewRelease(context, res)
        viewModel.showMessage(
          if (autoDownloadEnabled) "LedgeX v${resRelease.versionName} found — downloading from GitHub…"
          else "LedgeX v${resRelease.versionName} is available on GitHub (Settings > About)"
        )
      }
    }
  }

  LaunchedEffect(bannerMessage) {
    val msg = bannerMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearMessage()
    }
  }

  LaunchedEffect(uiState) {
    val success = uiState as? UiState.Success
    if (success != null) {
      onThemeResolved(
        success.data.settings.resolvedThemeMode,
        success.data.settings.resolvedColorTheme,
        success.data.settings.resolvedFontPreset,
      )
      onNavbarStyleResolved(success.data.settings.resolvedNavbarStyle)
      onAppLockResolved(success.data.settings.appLockEnabled)
      if (!success.data.settings.appLockEnabled && !legacyVaultUnlockNeeded) {
        isLocked = false
        hasAutoPromptedForLock = false
      }
      if (success.data.allRecordsCount > 0 && !appPrefs.contains("welcome_completed")) {
        appPrefs.edit().putBoolean("welcome_completed", true).apply()
        showWelcomeOverlay = false
      }
    }
  }

  LaunchedEffect(
    showOpeningSplash,
    isLocked,
    isForegroundResumed,
    legacyVaultUnlockNeeded,
  ) {
    if (
      !showOpeningSplash &&
        isLocked &&
        isForegroundResumed &&
        !hasAutoPromptedForLock &&
        !legacyVaultUnlockNeeded
    ) {
      hasAutoPromptedForLock = true
      triggerBiometricUnlock(false)
    }
  }

  val currentSettingsSnapshot = (uiState as? UiState.Success)?.data?.settings
  DisposableEffect(
    lifecycleOwner,
    currentSettingsSnapshot?.appLockEnabled,
    currentSettingsSnapshot?.lockOnBackground,
  ) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_PAUSE -> {
          isForegroundResumed = false
        }
        Lifecycle.Event.ON_STOP -> {
          isForegroundResumed = false
          val s = currentSettingsSnapshot
          val shouldLockOnBg = (s?.appLockEnabled == true) && (s.lockOnBackground)
          if (
            shouldLockOnBg &&
              !isBiometricPromptActive &&
              !suppressNextBackgroundLock
          ) {
            isLocked = true
            hasAutoPromptedForLock = false
            lockErrorMessage = null
          }
          if (!isLocked) {
            isBiometricPromptActive = false
          }
        }
        Lifecycle.Event.ON_RESUME -> {
          isForegroundResumed = true
          suppressNextBackgroundLock = false
          if (isLocked) {
            isBiometricPromptActive = false
          }
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  BackHandler(enabled = isLocked) {
    // Keep portfolio gated while App Lock is active
  }

  BackHandler(enabled = !isLocked && showMarketTermsScreen) {
    showMarketTermsScreen = false
  }

  BackHandler(enabled = !isLocked && !showMarketTermsScreen && showWelcomeOverlay) {
    appPrefs.edit().putBoolean("welcome_completed", true).apply()
    showWelcomeOverlay = false
  }

  BackHandler(
    enabled =
      !isLocked &&
        !showMarketTermsScreen &&
        !showWelcomeOverlay &&
        showVaultSetupOverlay
  ) {
    showVaultSetupOverlay = false
    vaultSetupError = null
    pendingAfterBackupKeySetup = null
  }

  BackHandler(enabled = !isLocked && !showMarketTermsScreen && !showWelcomeOverlay && showMarketsDbScreen) {
    showMarketsDbScreen = false
  }

  BackHandler(
    enabled =
      !isLocked &&
        !showMarketTermsScreen &&
        !showWelcomeOverlay &&
        !showMarketsDbScreen &&
        selectedTab != AppTab.OVERVIEW
  ) {
    selectedTab = AppTab.OVERVIEW
  }

  Box(modifier = modifier.fillMaxSize()) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavigationRail = maxWidth >= 640.dp

      val currentSettings = (uiState as? UiState.Success)?.data?.settings
      val currentThemeMode = currentSettings?.resolvedThemeMode ?: ThemeMode.SYSTEM
      val navbarStyle = currentSettings?.resolvedNavbarStyle ?: initialNavbarStyle
      val showNavChrome = uiState is UiState.Success && !showMarketsDbScreen
      val effectiveBarsVisible = !hideBarsOnScroll || barsVisible || showMarketsDbScreen
      val isFloatingPillNavbar =
        !useNavigationRail && showNavChrome && navbarStyle == NavbarStyle.FLOATING_PILL
      val isVerticalPillNavbar =
        !useNavigationRail && showNavChrome && navbarStyle == NavbarStyle.VERTICAL_PILL
      val isOverlayNavbar = isFloatingPillNavbar || isVerticalPillNavbar
      val fabTargetBottomOffset =
        when {
          !isOverlayNavbar || !effectiveBarsVisible -> 0.dp
          isVerticalPillNavbar -> 80.dp
          isFloatingPillNavbar -> 68.dp
          else -> 0.dp
        }
      val fabBottomOffset by
        animateDpAsState(
          targetValue = fabTargetBottomOffset,
          animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
          label = "fabBottomOffset",
        )

      Row(modifier = Modifier.fillMaxSize()) {
        val navBarContainer = LedgexThemeTokens.financial.navBarContainer
        val tokens = LocalDesignTokens.current
        if (useNavigationRail && uiState is UiState.Success) {
          val railBg =
            when (tokens.style) {
              AppThemeStyle.MATERIAL -> navBarContainer
              AppThemeStyle.FLUENT, AppThemeStyle.KOMI ->
                MaterialTheme.colorScheme.surface.copy(alpha = tokens.barSurfaceAlpha)
            }
          Row(modifier = Modifier.fillMaxHeight()) {
            NavigationRail(
              modifier = Modifier.fillMaxHeight(),
              containerColor = railBg,
            ) {
              Spacer(modifier = Modifier.weight(0.15f))
              AppTab.entries.forEach { tab ->
                val selected = !showMarketsDbScreen && selectedTab == tab
                NavigationRailItem(
                  selected = selected,
                  onClick = {
                    showMarketsDbScreen = false
                    selectedTab = tab
                  },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.title,
                    )
                  },
                  label = { Text(tab.title) },
                  colors =
                    NavigationRailItemDefaults.colors(
                      selectedIconColor =
                        if (tokens.style == AppThemeStyle.MATERIAL)
                          MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.primary,
                      selectedTextColor = MaterialTheme.colorScheme.primary,
                      indicatorColor =
                        when (tokens.style) {
                          AppThemeStyle.MATERIAL -> MaterialTheme.colorScheme.primaryContainer
                          AppThemeStyle.FLUENT ->
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                          AppThemeStyle.KOMI -> MaterialTheme.colorScheme.primaryContainer
                        },
                      unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                  modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                )
              }
              Spacer(modifier = Modifier.weight(1f))
            }
            if (tokens.style != AppThemeStyle.MATERIAL) {
              VerticalDivider(
                thickness = tokens.barDividerWidth,
                color = tokens.barDividerColor,
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets =
              if (isOverlayNavbar || !showNavChrome) WindowInsets(0, 0, 0, 0)
              else WindowInsets.navigationBars,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
              SnackbarHost(
                hostState = snackbarHostState,
                modifier =
                  if (isOverlayNavbar) {
                    Modifier.navigationBarsPadding().padding(bottom = fabBottomOffset)
                  } else {
                    Modifier
                  },
              )
            },
            topBar = {
              androidx.compose.animation.AnimatedVisibility(
                visible = effectiveBarsVisible,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
              ) {
                AppTopBar(
                  navigationIcon = {
                    if (showMarketsDbScreen) {
                      IconButton(
                        onClick = { showMarketsDbScreen = false },
                        modifier = Modifier.size(48.dp).testTag("markets_back_button"),
                      ) {
                        Icon(
                          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                          contentDescription = "Back",
                        )
                      }
                    }
                  },
                  title = {
                    if (showMarketsDbScreen) {
                      Text(
                        text = "Market Databases",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                      )
                    } else if (selectedTab == AppTab.OVERVIEW) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                      ) {
                        RoundLedgexLogo(
                          size = 34.dp,
                          borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                          iconPreset = selectedLauncherIcon,
                        )
                        Text(
                          text = customAppName.ifBlank { "LedgeX" },
                          style = MaterialTheme.typography.headlineSmall,
                          fontWeight = FontWeight.Bold,
                        )
                      }
                    } else {
                      Text(
                        text = selectedTab.pageTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  },
                  actions = {
                    if (currentSettings != null) {
                      if (currentSettings.appLockEnabled) {
                        IconButton(
                          onClick = {
                            lockErrorMessage = null
                            hasAutoPromptedForLock = true
                            isBiometricPromptActive = false
                            isLocked = true
                          },
                          modifier = Modifier.size(48.dp).testTag("topbar_lock_now_button"),
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Lock LedgeX",
                          )
                        }
                      }
                      val nextTheme =
                        when (currentThemeMode) {
                          ThemeMode.SYSTEM -> ThemeMode.LIGHT
                          ThemeMode.LIGHT -> ThemeMode.DARK
                          ThemeMode.DARK -> ThemeMode.SYSTEM
                        }
                      val themeIcon =
                        when (currentThemeMode) {
                          ThemeMode.SYSTEM -> Icons.Rounded.PhoneAndroid
                          ThemeMode.LIGHT -> Icons.Rounded.LightMode
                          ThemeMode.DARK -> Icons.Rounded.DarkMode
                        }
                      IconButton(
                        onClick = { viewModel.setThemeMode(nextTheme) },
                        modifier = Modifier.size(48.dp).testTag("topbar_theme_cycle_button"),
                      ) {
                        Icon(
                          imageVector = themeIcon,
                          contentDescription = "Theme: ${currentThemeMode.label}. Tap to switch.",
                        )
                      }
                    }
                  },
                )
              }
            },
            floatingActionButton = {
              if (uiState is UiState.Success &&
                  !showMarketsDbScreen &&
                  selectedTab != AppTab.SETTINGS &&
                  selectedTab != AppTab.ADVISOR
              ) {
                val isFabExpanded = selectedTab == AppTab.OVERVIEW && !isOverviewScrolled
                val fabShape =
                  adaptiveShape(materialCorner = 20.dp, fluentCorner = 8.dp)
                val fabElevation =
                  if (tokens.style == AppThemeStyle.MATERIAL) {
                    FloatingActionButtonDefaults.elevation()
                  } else {
                    FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
                  }
                ExtendedFloatingActionButton(
                  onClick = {
                    editingRecord = null
                    prefilledHolding = null
                    prefilledCatalogItem = null
                    sheetInitialType = RecordType.BUY
                    showRecordSheet = true
                  },
                  expanded = isFabExpanded,
                  shape = fabShape,
                  elevation = fabElevation,
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                  icon = {
                    Icon(
                      imageVector = Icons.Rounded.Add,
                      contentDescription = "Add Record",
                    )
                  },
                  text = { Text("Add Record", fontWeight = FontWeight.SemiBold) },
                  modifier =
                    (if (isOverlayNavbar) {
                      Modifier.navigationBarsPadding().padding(bottom = fabBottomOffset)
                    } else {
                      Modifier
                    })
                      .let { base ->
                        when (tokens.style) {
                          AppThemeStyle.FLUENT -> base.border(BorderStroke(1.dp, adaptiveFluentRimBrush()), fabShape)
                          AppThemeStyle.KOMI ->
                            base
                              .komiHardShadow(offsetDp = tokens.hardShadowOffsetDp, cornerRadius = 2.dp)
                              .border(BorderStroke(1.5.dp, tokens.solidBorderColor), fabShape)
                          else -> base
                        }
                      }
                      .testTag("fab_add_record"),
                )
              }
            },
            bottomBar = {
              if (!useNavigationRail && showNavChrome && navbarStyle == NavbarStyle.NORMAL) {
                androidx.compose.animation.AnimatedVisibility(
                  visible = effectiveBarsVisible,
                  enter = slideInVertically { it } + fadeIn(),
                  exit = slideOutVertically { it } + fadeOut(),
                ) {
                  val navItems =
                    AppTab.entries.map { tab ->
                      AppNavItem(
                        label = tab.title,
                        selectedIcon = tab.selectedIcon,
                        unselectedIcon = tab.unselectedIcon,
                        testTag = "nav_${tab.name.lowercase()}",
                      )
                    }
                  AppNavigationBar(
                    items = navItems,
                    selectedIndex = AppTab.entries.indexOf(selectedTab).coerceAtLeast(0),
                    onSelect = { idx ->
                      showMarketsDbScreen = false
                      selectedTab = AppTab.entries[idx]
                    },
                    containerColor = navBarContainer,
                  )
                }
              }
            },
          ) { innerPadding ->
          when (val state = uiState) {
            UiState.Loading -> {
              Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
              ) {
                CircularProgressIndicator()
              }
            }

            is UiState.Error -> {
              Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp),
                contentAlignment = Alignment.Center,
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(44.dp),
                  )
                  Text(
                    text = "Unable to load local portfolio",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            is UiState.Success -> {
              val dashboard = state.data
              val activeView =
                if (showMarketsDbScreen) ActiveViewKey.MARKETS_DB
                else
                  when (selectedTab) {
                    AppTab.OVERVIEW -> ActiveViewKey.OVERVIEW
                    AppTab.LEDGER -> ActiveViewKey.LEDGER
                    AppTab.ANALYTICS -> ActiveViewKey.ANALYTICS
                    AppTab.ADVISOR -> ActiveViewKey.ADVISOR
                    AppTab.SETTINGS -> ActiveViewKey.SETTINGS
                  }

              val emphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
              val emphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

              AnimatedContent(
                targetState = activeView,
                transitionSpec = {
                  val fromIndex =
                    when (initialState) {
                      ActiveViewKey.OVERVIEW -> 0
                      ActiveViewKey.LEDGER -> 1
                      ActiveViewKey.ANALYTICS -> 2
                      ActiveViewKey.ADVISOR -> 3
                      ActiveViewKey.SETTINGS -> 4
                      ActiveViewKey.MARKETS_DB -> 10
                    }
                  val toIndex =
                    when (targetState) {
                      ActiveViewKey.OVERVIEW -> 0
                      ActiveViewKey.LEDGER -> 1
                      ActiveViewKey.ANALYTICS -> 2
                      ActiveViewKey.ADVISOR -> 3
                      ActiveViewKey.SETTINGS -> 4
                      ActiveViewKey.MARKETS_DB -> 10
                    }

                  if (toIndex >= 10 || fromIndex >= 10) {
                    (scaleIn(initialScale = 0.92f, animationSpec = tween(300, easing = emphasizedDecelerate)) +
                      fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)))
                      .togetherWith(
                        scaleOut(targetScale = 0.95f, animationSpec = tween(200, easing = emphasizedAccelerate)) +
                          fadeOut(animationSpec = tween(160))
                      )
                  } else if (toIndex > fromIndex) {
                    (slideInHorizontally(animationSpec = tween(320, easing = emphasizedDecelerate)) { it / 4 } +
                      fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing)))
                      .togetherWith(
                        slideOutHorizontally(animationSpec = tween(240, easing = emphasizedAccelerate)) { -it / 4 } +
                          fadeOut(animationSpec = tween(170))
                      )
                  } else {
                    (slideInHorizontally(animationSpec = tween(320, easing = emphasizedDecelerate)) { -it / 4 } +
                      fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing)))
                      .togetherWith(
                        slideOutHorizontally(animationSpec = tween(240, easing = emphasizedAccelerate)) { it / 4 } +
                          fadeOut(animationSpec = tween(170))
                      )
                  }
                },
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                label = "ledgexTabMotionTransition",
              ) { targetView ->
                when (targetView) {
                  ActiveViewKey.OVERVIEW ->
                    OverviewScreen(
                      state = dashboard,
                      isRefreshingQuotes = isRefreshingQuotes,
                      homeLookupQuery = homeLookupQuery,
                      homeLookupResults = homeLookupResults,
                      homeLookupExchange = homeLookupExchange,
                      inspectedHistory = inspectedHistory,
                      isLoadingSecurityDetail = isLoadingSecurityDetail,
                      securityDetailNote = securityDetailNote,
                      onSelectAccount = { id -> viewModel.selectBrokerageAccount(id) },
                      onHomeLookupQueryChange = { q ->
                        viewModel.updateHomeLookupQuery(q)
                      },
                      onHomeLookupExchangeChange = { ex -> viewModel.setHomeLookupExchange(ex) },
                      onInspectSecurity = { exCode, sym, fetchRemote ->
                        viewModel.inspectSecurity(exCode, sym, fetchRemote)
                      },
                      onSelectCatalogStockForBuy = { item ->
                        editingRecord = null
                        prefilledHolding = null
                        prefilledCatalogItem = item
                        sheetInitialType = RecordType.BUY
                        showRecordSheet = true
                      },
                      onQuickAction = { type ->
                        editingRecord = null
                        prefilledHolding = null
                        prefilledCatalogItem = null
                        sheetInitialType = type
                        showRecordSheet = true
                      },
                      onSellHolding = { holding ->
                        editingRecord = null
                        prefilledHolding = holding
                        prefilledCatalogItem = null
                        sheetInitialType = RecordType.SELL
                        showRecordSheet = true
                      },
                      onUpdateHoldingPrice = { holding -> priceTargetHolding = holding },
                      onViewAllLedger = { selectedTab = AppTab.LEDGER },
                      onOpenAnalytics = { selectedTab = AppTab.ANALYTICS },
                      onOpenMarketsDb = { showMarketsDbScreen = true },
                      onOpenMarketTerms = { showMarketTermsScreen = true },
                      onOpenAiAdvisor = {
                        showMarketsDbScreen = false
                        selectedTab = AppTab.ADVISOR
                      },
                      onRefreshHeldQuotes = {
                        viewModel.refreshActiveHoldingsQuotes(dashboard.analytics.holdings)
                      },
                      onEditRecord = { rec ->
                        editingRecord = rec
                        prefilledHolding = null
                        prefilledCatalogItem = null
                        sheetInitialType = rec.recordType
                        showRecordSheet = true
                      },
                      isFloatingNavbar = isOverlayNavbar,
                      onScrolledChanged = { scrolled -> isOverviewScrolled = scrolled },
                      onBarVisibilityChange = { visible -> barsVisible = visible },
                    )

                  ActiveViewKey.LEDGER ->
                    LedgerScreen(
                      state = dashboard,
                      isRefreshingQuotes = isRefreshingQuotes,
                      initialSubTabIndex = ledgerInitialSubTab,
                      onSelectAccount = { id -> viewModel.selectBrokerageAccount(id) },
                      onEditRecord = { rec ->
                        editingRecord = rec
                        prefilledHolding = null
                        prefilledCatalogItem = null
                        sheetInitialType = rec.recordType
                        showRecordSheet = true
                      },
                      onDeleteRecord = { rec ->
                        viewModel.deleteRecord(rec.id, dashboard.settings, context)
                      },
                      onUpdateHoldingPrice = { holding -> priceTargetHolding = holding },
                      onSellHolding = { holding ->
                        editingRecord = null
                        prefilledHolding = holding
                        prefilledCatalogItem = null
                        sheetInitialType = RecordType.SELL
                        showRecordSheet = true
                      },
                      onRefreshHeldQuotes = {
                        viewModel.refreshActiveHoldingsQuotes(dashboard.analytics.holdings)
                      },
                      isFloatingNavbar = isOverlayNavbar,
                      navbarStyle = navbarStyle,
                      fabBottomOffset = fabBottomOffset,
                      onBarVisibilityChange = { visible -> barsVisible = visible },
                    )

                  ActiveViewKey.ANALYTICS ->
                    AnalyticsScreen(
                      state = dashboard,
                      onSelectAccount = { id -> viewModel.selectBrokerageAccount(id) },
                      onUpdatePrice = { holding -> priceTargetHolding = holding },
                      isFloatingNavbar = isOverlayNavbar,
                      onBarVisibilityChange = { visible -> barsVisible = visible },
                    )

                  ActiveViewKey.ADVISOR ->
                    AiAdvisorScreen(
                      repository = viewModel.repository,
                      currencySymbol = dashboard.settings.currencySymbol,
                      availableMarkets = dashboard.exchanges.map { it.code },
                      onQuickBuy = { symbol, market, price ->
                        editingRecord = null
                        prefilledHolding = null
                        prefilledCatalogItem =
                          StockCatalogItem(
                            catalogId = "${market}_$symbol",
                            exchangeCode = market,
                            symbol = symbol,
                            companyName = symbol,
                            shareCategory = "",
                            lastPrice = price,
                            changePct = 0.0,
                            updatedAtMillis = System.currentTimeMillis(),
                          )
                        sheetInitialType = RecordType.BUY
                        showRecordSheet = true
                      },
                      onQuickSell = { symbol, market, price ->
                        val matched =
                          dashboard.analytics.holdings.firstOrNull {
                            it.symbol.equals(symbol, ignoreCase = true) &&
                              (market.isBlank() || it.marketType.equals(market, ignoreCase = true))
                          }
                        editingRecord = null
                        prefilledHolding = matched
                        prefilledCatalogItem =
                          if (matched == null) {
                            StockCatalogItem(
                              catalogId = "${market}_$symbol",
                              exchangeCode = market,
                              symbol = symbol,
                              companyName = symbol,
                              shareCategory = "",
                              lastPrice = price,
                              changePct = 0.0,
                              updatedAtMillis = System.currentTimeMillis(),
                            )
                          } else null
                        sheetInitialType = RecordType.SELL
                        showRecordSheet = true
                      },
                      onShowMessage = { msg -> viewModel.showMessage(msg) },
                      onOpenMarketsDb = { showMarketsDbScreen = true },
                      isFloatingNavbar = isOverlayNavbar,
                      onBarVisibilityChange = { visible -> barsVisible = visible },
                    )

                  ActiveViewKey.SETTINGS ->
                    SettingsScreen(
                      state = dashboard,
                      isRemoteBusy = isRemoteBusy,
                      selectedRegionCode = selectedRegionCode,
                      onRegionChange = { regionCode ->
                        selectedRegionCode = regionCode
                        prefs.edit().putString("selected_region_code", regionCode).apply()
                        viewModel.applyRegionProfile(
                          countryCode = regionCode,
                          activeExchangeCodes = dashboard.exchanges.map { it.code },
                        )
                      },
                      onThemeModeChange = { mode -> viewModel.setThemeMode(mode) },
                      onColorThemeChange = { preset -> viewModel.setColorTheme(preset) },
                      onFontPresetChange = { preset -> viewModel.setFontPreset(preset) },
                      onNavbarStyleChange = { style ->
                        onNavbarStyleResolved(style)
                        viewModel.setNavbarStyle(style)
                      },
                      hideBarsOnScroll = hideBarsOnScroll,
                      onHideBarsOnScrollChange = { enabled ->
                        hideBarsOnScroll = enabled
                        barsVisible = true
                        prefs.edit().putBoolean("hide_bars_on_scroll", enabled).apply()
                      },
                      onApplyLauncherIcon = { iconId ->
                        val applied = LauncherIconManager.applyIdentity(context, iconId)
                        selectedLauncherIcon = applied.id
                        prefs.edit().putString("custom_launcher_icon", applied.id).apply()
                        viewModel.showMessage(
                          "Applied '${applied.title}' launcher icon. Phone launcher may take a few seconds to refresh."
                        )
                      },
                      onAddCategory = { cat -> viewModel.addCategory(cat, dashboard.settings) },
                      onRemoveCategory = { cat -> viewModel.removeCategory(cat, dashboard.settings) },
                      onRestoreRegionalCategories = {
                        viewModel.restoreRegionalCategories(
                          countryCode = selectedRegionCode,
                          activeExchangeCodes = dashboard.exchanges.map { it.code },
                        )
                      },
                      onAddMarketBoard = { board ->
                        viewModel.addMarketBoard(board, dashboard.settings)
                      },
                      onRemoveMarketBoard = { board ->
                        viewModel.removeMarketBoard(board, dashboard.settings)
                      },
                      onRestoreDefaultMarketBoards = {
                        viewModel.resetDefaultMarketBoards(dashboard.settings)
                      },
                      onOpenMarketsDb = { showMarketsDbScreen = true },
                      onSelectBackupProvider = { provider -> viewModel.setBackupProvider(provider) },
                      onSaveAndTestRemote = { provider, url, user, secret, folder ->
                        viewModel.saveAndTestRemoteBackup(context, provider, url, user, secret, folder)
                      },
                      onBackupToRemote = { provider, url, user, secret, folder ->
                        if (!backupKeyConfigured) {
                          pendingAfterBackupKeySetup = {
                            viewModel.backupToRemoteProvider(context, provider, url, user, secret, folder)
                          }
                          vaultSetupError = null
                          showVaultSetupOverlay = true
                        } else {
                          viewModel.backupToRemoteProvider(context, provider, url, user, secret, folder)
                        }
                      },
                      onRestoreFromRemote = { provider, url, user, secret, folder ->
                        viewModel.restoreFromRemoteProvider(context, provider, url, user, secret, folder)
                      },
                      onAutoRemoteSyncChange = { enabled -> viewModel.setAutoRemoteSync(enabled) },
                      onClearRemoteConfig = { viewModel.clearRemoteBackupConfig(context) },
                      onExportBackupFile = { uri, format ->
                        suppressNextBackgroundLock = false
                        viewModel.exportBackupToFile(context, uri, format)
                      },
                      onImportBackupFile = { uri ->
                        suppressNextBackgroundLock = false
                        viewModel.importBackupFromFile(context, uri)
                      },
                      onSelectLocalAutoBackupFolder = { uri ->
                        suppressNextBackgroundLock = false
                        viewModel.configureLocalAutoBackupFolder(context, uri)
                      },
                      onLocalAutoBackupFrequencyChange = { freq ->
                        viewModel.setLocalAutoBackupFrequency(context, freq)
                      },
                      onRunLocalAutoBackupNow = {
                        if (!backupKeyConfigured) {
                          pendingAfterBackupKeySetup = {
                            viewModel.runLocalAutoBackupNow(context)
                          }
                          vaultSetupError = null
                          showVaultSetupOverlay = true
                        } else {
                          viewModel.runLocalAutoBackupNow(context)
                        }
                      },
                      onClearLocalAutoBackupFolder = {
                        viewModel.clearLocalAutoBackupFolder(context)
                      },
                      onSaveBrokerageAccount = { account ->
                        viewModel.saveBrokerageAccount(account)
                      },
                      onDeleteBrokerageAccount = { accountId ->
                        viewModel.deleteBrokerageAccount(accountId)
                      },
                      onTradeFeeSettingsChange = { mode, pct ->
                        viewModel.setTradeFeeSettings(mode, pct)
                      },
                      backupKeyConfigured = backupKeyConfigured,
                      backupLockType = backupLockType,
                      blockScreenshots = blockScreenshots,
                      onBlockScreenshotsChange = { enabled ->
                        onBlockScreenshotsChange(enabled)
                        viewModel.showMessage(
                          if (enabled) "Screen Capture Shield enabled — screenshots & recordings blocked"
                          else "Screen Capture Shield disabled"
                        )
                      },
                      onOpenBackupKeySetup = {
                        vaultSetupError = null
                        showVaultSetupOverlay = true
                      },
                      onAppLockToggleRequest = { wantEnable ->
                        val activity = context.findFragmentActivity()
                        if (activity == null) {
                          viewModel.showMessage("Biometric verification requires an active window")
                        } else {
                          isBiometricPromptActive = true
                          BiometricLockManager.authenticate(
                            activity = activity,
                            title = if (wantEnable) "Enable App Lock" else "Disable App Lock",
                            subtitle = "Confirm with Face Unlock, Fingerprint, or PIN",
                            description =
                              if (wantEnable)
                                "Verify your biometric credential to protect LedgeX."
                              else "Verify your identity before turning off App Lock.",
                            onSuccess = {
                              isBiometricPromptActive = false
                              viewModel.setAppLockEnabled(wantEnable)
                            },
                            onCancel = { isBiometricPromptActive = false },
                            onError = { err ->
                              isBiometricPromptActive = false
                              viewModel.showMessage(err)
                            },
                          )
                        }
                      },
                      onLockOnBackgroundChange = { enabled ->
                        viewModel.setLockOnBackground(enabled)
                      },
                      onTestAppLockPrompt = {
                        lockErrorMessage = null
                        hasAutoPromptedForLock = true
                        isBiometricPromptActive = false
                        isLocked = true
                      },
                      onBeforeExternalPicker = { suppressNextBackgroundLock = true },
                      onOpenWelcomeGuide = { showWelcomeOverlay = true },
                      onOpenMarketTerms = { showMarketTermsScreen = true },
                      marketBriefEnabled = marketBriefEnabled,
                      marketBriefTimes = marketBriefTimes,
                      marketBriefUseCustomTimes = marketBriefUseCustomTimes,
                      marketSyncIntervalHours = marketSyncIntervalHours,
                      onMarketBriefScheduleChange = { enabled, times, useCustom, intervalHours ->
                        val normalizedInterval =
                          MarketBriefNotificationManager.normalizeIntervalHours(intervalHours)
                        val normalizedTimes =
                          MarketBriefNotificationManager.normalizeBriefTimes(times)
                            .ifEmpty { MarketBriefNotificationManager.DEFAULT_MANUAL_BRIEF_TIMES }
                        marketBriefEnabled = enabled
                        marketBriefTimes = normalizedTimes
                        marketBriefUseCustomTimes = useCustom
                        marketSyncIntervalHours = normalizedInterval
                        MarketBriefNotificationManager.scheduleMarketBriefSchedule(
                          context = context,
                          enabled = enabled,
                          times = normalizedTimes,
                          useCustomTimes = useCustom,
                          intervalHours = normalizedInterval,
                        )
                        val msg =
                          if (!enabled) {
                            "Scheduled regional market sync disabled"
                          } else if (useCustom) {
                            "Market brief scheduled for ${normalizedTimes.joinToString(", ") { it.format12h() }} (${MarketBriefNotificationManager.localTimezoneSummary()})"
                          } else {
                            "Market sync scheduled every ${normalizedInterval}h from ${normalizedTimes.first().format12h()} (${MarketBriefNotificationManager.localTimezoneSummary()})"
                          }
                        viewModel.showMessage(msg)
                      },
                      onPullMarketAndSendBriefNow = { onFinished ->
                        coroutineScope.launch {
                          val res = MarketBriefNotificationManager.checkMarketAndSendBrief(context, viewModel.repository)
                          res.fold(
                            onSuccess = { summary ->
                              viewModel.showMessage("Market DB synced & brief sent")
                              onFinished(true, summary)
                            },
                            onFailure = { err ->
                              viewModel.showMessage("Failed to sync market: ${err.localizedMessage}")
                              onFinished(false, err.localizedMessage ?: "Unknown error")
                            },
                          )
                        }
                      },
                      globalWidgetPrivacy = globalWidgetPrivacy,
                      onGlobalWidgetPrivacyChange = { enabled ->
                        globalWidgetPrivacy = enabled
                        WidgetPrivacyManager.setGlobalPrivacyEnabled(context, enabled)
                        LedgexWidgetsUpdater.refreshAllWidgets(context)
                        viewModel.showMessage(
                          if (enabled) "Global Widget Privacy Mode enabled — all widgets masked"
                          else "Global Widget Privacy Mode disabled — widgets obey corner eye toggles"
                        )
                      },
                      onResetWidgetsHidden = {
                        WidgetPrivacyManager.clearAllRevealedWidgets(context)
                        LedgexWidgetsUpdater.refreshAllWidgets(context)
                        viewModel.showMessage("All home-screen widgets masked immediately")
                      },
                      showDevOptions = showDevOptions,
                      selectedLauncherIcon = selectedLauncherIcon,
                      customAppName = customAppName,
                      onApplyDisguiseIdentity = { disguiseId, inAppName ->
                        val applied = LauncherIconManager.applyIdentity(context, disguiseId)
                        selectedLauncherIcon = applied.id
                        customAppName = inAppName.ifBlank { applied.launcherLabel }
                        prefs.edit()
                          .putString("custom_launcher_icon", applied.id)
                          .putString("custom_app_name", customAppName)
                          .apply()
                        viewModel.showMessage(
                          "Applied '${applied.launcherLabel}' disguise identity. Launcher icon & label will update shortly."
                        )
                      },
                      onRestoreOriginalIdentity = {
                        val applied =
                          LauncherIconManager.applyIdentity(context, LauncherIconManager.DEFAULT_ID)
                        selectedLauncherIcon = applied.id
                        customAppName = "LedgeX"
                        prefs.edit()
                          .putString("custom_launcher_icon", applied.id)
                          .putString("custom_app_name", "LedgeX")
                          .apply()
                        viewModel.showMessage("Restored original LedgeX launcher icon & title")
                      },
                      onLockHiddenSettings = {
                        showDevOptions = false
                        prefs.edit().putBoolean("dev_options_unlocked", false).apply()
                        viewModel.showMessage("Hidden settings locked")
                      },
                      onDevUnlocked = {
                        showDevOptions = true
                        prefs.edit().putBoolean("dev_options_unlocked", true).apply()
                        viewModel.showMessage("Customization unlocked! Open Appearance & Navigation to switch themes & icons.")
                      },
                      selectedThemeStyle = selectedThemeStyle,
                      onThemeStyleChange = { style ->
                        onThemeStyleChange(style)
                        if (selectedLauncherIcon == LauncherIconManager.DEFAULT_ID ||
                            selectedLauncherIcon == "komi_retro") {
                          selectedLauncherIcon =
                            if (style == AppThemeStyle.KOMI) "komi_retro"
                            else LauncherIconManager.DEFAULT_ID
                        }
                      },
                      autoUpdateEnabled = autoUpdateEnabled,
                      autoDownloadEnabled = autoDownloadEnabled,
                      includePrereleases = includePrereleases,
                      isCheckingUpdate = isCheckingUpdate,
                      updateResult = updateResult,
                      onAutoUpdateToggle = { enabled ->
                        autoUpdateEnabled = enabled
                        GitHubUpdateManager.setAutoUpdateEnabled(context, enabled)
                        viewModel.showMessage(
                          if (enabled) "Auto-check for GitHub updates enabled"
                          else "Auto-check for GitHub updates disabled"
                        )
                      },
                      onAutoDownloadToggle = { enabled ->
                        autoDownloadEnabled = enabled
                        GitHubUpdateManager.setAutoDownloadEnabled(context, enabled)
                        viewModel.showMessage(
                          if (enabled) "Auto-download of GitHub updates enabled"
                          else "Auto-download disabled — you'll be prompted first"
                        )
                      },
                      onIncludePrereleasesToggle = { includePre ->
                        includePrereleases = includePre
                        GitHubUpdateManager.setIncludePrereleases(context, includePre)
                        runGitHubUpdateCheck(true, includePre)
                      },
                      onCheckForUpdatesNow = { runGitHubUpdateCheck(true, includePrereleases) },
                      focusAboutToken = focusAboutToken,
                      focusBackupToken = focusBackupToken,
                      isFloatingNavbar = isOverlayNavbar,
                      onBarVisibilityChange = { visible -> barsVisible = visible },
                    )

                  ActiveViewKey.MARKETS_DB ->
                    ExchangesScreen(
                      state = dashboard,
                      catalogResults = catalogResults,
                      catalogSearchQuery = catalogSearchQuery,
                      selectedExchangeFilter = catalogExchangeFilter,
                      selectedSecurityType = catalogSecurityTypeFilter,
                      inspectedHistory = inspectedHistory,
                      isLoadingSecurityDetail = isLoadingSecurityDetail,
                      securityDetailNote = securityDetailNote,
                      syncingExchangeCode = syncingExchangeCode,
                      isRefreshingQuotes = isRefreshingQuotes,
                      onSearchChange = { q -> viewModel.updateCatalogSearch(q) },
                      onExchangeFilterChange = { code -> viewModel.setCatalogExchangeFilter(code) },
                      onSecurityTypeFilterChange = { secType ->
                        viewModel.setCatalogSecurityTypeFilter(secType)
                      },
                      onInspectSecurity = { exCode, sym, fetchRemote ->
                        viewModel.inspectSecurity(exCode, sym, fetchRemote)
                      },
                      onSaveMarketProxyUrl = { url -> viewModel.setMarketProxyUrl(url) },
                      onPullExchange = { ex -> viewModel.pullExchangeDatabase(ex) },
                      onAddCustomExchange = { code, name, srcType, url, pullNow ->
                        viewModel.addCustomExchange(code, name, srcType, url, pullNow)
                      },
                      onUpdateExchangeSource = { oldCode, newCode, name, srcType, url, pullAfterSave ->
                        viewModel.updateExchangeSource(oldCode, newCode, name, srcType, url, pullAfterSave)
                      },
                      onImportExchangeFile = { code, name, uri ->
                        suppressNextBackgroundLock = false
                        viewModel.importExchangeFile(context, code, name, uri)
                      },
                      onAddManualStock = { exCode, sym, company, cat, price ->
                        viewModel.addManualStockToCatalog(exCode, sym, company, cat, price)
                      },
                      onRemoveExchange = { code -> viewModel.removeExchange(code) },
                      onRefreshHeldQuotes = {
                        viewModel.refreshActiveHoldingsQuotes(dashboard.analytics.holdings)
                      },
                      onSelectStockForBuy = { item ->
                        editingRecord = null
                        prefilledHolding = null
                        prefilledCatalogItem = item
                        sheetInitialType = RecordType.BUY
                        showRecordSheet = true
                      },
                      onBeforeExternalPicker = { suppressNextBackgroundLock = true },
                    )
                }
              }

              if (showRecordSheet) {
                RecordEntrySheet(
                  initialType = sheetInitialType,
                  editingRecord = editingRecord,
                  prefilledHolding = prefilledHolding,
                  prefilledCatalogItem = prefilledCatalogItem,
                  catalogResults = sheetCatalogResults,
                  isEnrichingSecurity = isEnrichingCatalogSecurity,
                  onSearchCatalog = { q, preferredEx ->
                    viewModel.updateSheetCatalogSearch(q, preferredEx)
                  },
                  onEnrichSecurity = { exCode, sym ->
                    viewModel.enrichCatalogSecurity(exCode, sym)
                  },
                  settings = dashboard.settings,
                  availableExchangeCodes = dashboard.exchanges.map { it.code },
                  accounts = dashboard.accounts,
                  selectedAccountId = dashboard.selectedAccountId,
                  cashBalance = dashboard.analytics.cashBalance,
                  holdings = dashboard.analytics.holdings,
                  isSaving = isSaving,
                  onSave = { record ->
                    viewModel.saveRecord(
                      record = record,
                      currentSettings = dashboard.settings,
                      isEdit = editingRecord != null,
                      context = context,
                      onSuccess = {
                        showRecordSheet = false
                        editingRecord = null
                        prefilledHolding = null
                        prefilledCatalogItem = null
                      },
                    )
                  },
                  onOpenCategoryManager = { showCategoryManager = true },
                  onDismiss = {
                    showRecordSheet = false
                    editingRecord = null
                    prefilledHolding = null
                    prefilledCatalogItem = null
                  },
                )
              }

              if (showCategoryManager) {
                CategoryManagerDialog(
                  categories = dashboard.settings.categories,
                  onAddCategory = { cat -> viewModel.addCategory(cat, dashboard.settings) },
                  onRemoveCategory = { cat -> viewModel.removeCategory(cat, dashboard.settings) },
                  onRestoreDefaults = { viewModel.resetDefaultCategories(dashboard.settings) },
                  onDismiss = { showCategoryManager = false },
                )
              }

              priceTargetHolding?.let { holding ->
                UpdatePriceDialog(
                  holding = holding,
                  currencySymbol = dashboard.settings.currencySymbol,
                  onSavePrice = { newPrice ->
                    viewModel.updateMarketPrice(holding.symbol, holding.marketType, newPrice)
                    priceTargetHolding = null
                  },
                  onDismiss = { priceTargetHolding = null },
                )
              }
            }
          }
        }

        // Floating capsule navbar rendered over content
        androidx.compose.animation.AnimatedVisibility(
          visible = isFloatingPillNavbar && effectiveBarsVisible,
          enter = slideInVertically { it } + fadeIn(),
          exit = slideOutVertically { it } + fadeOut(),
          modifier = Modifier.align(Alignment.BottomCenter),
        ) {
          val isFluent = tokens.style == AppThemeStyle.FLUENT
          val outerShape =
            adaptiveShape(materialCorner = 100.dp, fluentCorner = 6.dp)
          val itemShape = adaptivePillShape(fluentCorner = 6.dp)
          val pillColor =
            when (tokens.style) {
              AppThemeStyle.MATERIAL -> MaterialTheme.colorScheme.surfaceContainerHigh
              AppThemeStyle.FLUENT ->
                (if (tokens.isDark) Color(0xFF2C2C2C) else Color(0xFFF9F9F9)).copy(alpha = 0.96f)
              AppThemeStyle.KOMI -> MaterialTheme.colorScheme.surface
            }
          val pillBorder =
            when (tokens.style) {
              AppThemeStyle.MATERIAL ->
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
              AppThemeStyle.FLUENT ->
                BorderStroke(
                  1.dp,
                  if (tokens.isDark) Color(0xFF454545) else Color(0xFFD6D6D6),
                )
              AppThemeStyle.KOMI -> BorderStroke(1.5.dp, tokens.solidBorderColor)
            }
          Surface(
            shape = outerShape,
            color = pillColor,
            tonalElevation = if (tokens.style == AppThemeStyle.MATERIAL) 8.dp else 0.dp,
            shadowElevation = if (tokens.style == AppThemeStyle.MATERIAL) 12.dp else 0.dp,
            border = pillBorder,
            modifier =
              Modifier.navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .let { base ->
                  when (tokens.style) {
                    AppThemeStyle.FLUENT ->
                      base.shadow(
                        elevation = 16.dp,
                        shape = outerShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.14f),
                      )
                    AppThemeStyle.KOMI ->
                      base.komiHardShadow(offsetDp = tokens.hardShadowOffsetDp, cornerRadius = 2.dp)
                    AppThemeStyle.MATERIAL -> base
                  }
                }
                .testTag("floating_pill_navbar"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AppTab.entries.forEach { tab ->
                val selected = !showMarketsDbScreen && selectedTab == tab
                val fluentActiveBg =
                  if (tokens.isDark) Color(0xFF383838) else Color(0xFFEAEAEA)
                val itemBg by
                  animateColorAsState(
                    targetValue =
                      when {
                        !selected -> Color.Transparent
                        isFluent -> fluentActiveBg
                        else -> MaterialTheme.colorScheme.primaryContainer
                      },
                    label = "floatingPillBg",
                  )
                val itemFg by
                  animateColorAsState(
                    targetValue =
                      when {
                        !selected -> MaterialTheme.colorScheme.onSurfaceVariant
                        isFluent -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                      },
                    label = "floatingPillFg",
                  )
                val iconTint =
                  if (isFluent && selected) MaterialTheme.colorScheme.primary else itemFg
                Surface(
                  color = itemBg,
                  shape = itemShape,
                  modifier =
                    Modifier.height(48.dp)
                      .sizeIn(minWidth = 48.dp)
                      .animateContentSize(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                      )
                      .clip(itemShape)
                      .adaptiveClickable {
                        showMarketsDbScreen = false
                        selectedTab = tab
                      }
                      .testTag("nav_${tab.name.lowercase()}"),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Row(
                      modifier = Modifier.padding(horizontal = if (selected) 12.dp else 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.title,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp),
                      )
                      AnimatedVisibility(visible = selected) {
                        Text(
                          text = tab.title,
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.SemiBold,
                          color = itemFg,
                          maxLines = 1,
                          softWrap = false,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                    if (isFluent && selected) {
                      Box(
                        modifier =
                          Modifier.align(Alignment.BottomCenter)
                            .padding(bottom = 3.dp)
                            .width(16.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                      )
                    }
                  }
                }
              }
            }
          }
        }

        // Right-edge horizontal floating pill navbar rendered over content
        androidx.compose.animation.AnimatedVisibility(
          visible = isVerticalPillNavbar && effectiveBarsVisible,
          enter = slideInHorizontally { it } + fadeIn(),
          exit = slideOutHorizontally { it } + fadeOut(),
          modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 24.dp),
        ) {
          val isFluent = tokens.style == AppThemeStyle.FLUENT
          val outerShape =
            adaptiveShape(materialCorner = 28.dp, fluentCorner = 6.dp)
          val itemShape = adaptivePillShape(fluentCorner = 6.dp)
          val pillColor =
            when (tokens.style) {
              AppThemeStyle.MATERIAL -> MaterialTheme.colorScheme.surfaceContainerHigh
              AppThemeStyle.FLUENT ->
                (if (tokens.isDark) Color(0xFF2C2C2C) else Color(0xFFF9F9F9)).copy(alpha = 0.96f)
              AppThemeStyle.KOMI -> MaterialTheme.colorScheme.surface
            }
          val pillBorder =
            when (tokens.style) {
              AppThemeStyle.MATERIAL ->
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f))
              AppThemeStyle.FLUENT ->
                BorderStroke(
                  1.dp,
                  if (tokens.isDark) Color(0xFF454545) else Color(0xFFD6D6D6),
                )
              AppThemeStyle.KOMI -> BorderStroke(1.5.dp, tokens.solidBorderColor)
            }
          Surface(
            shape = outerShape,
            color = pillColor,
            tonalElevation = if (tokens.style == AppThemeStyle.MATERIAL) 8.dp else 0.dp,
            shadowElevation = if (tokens.style == AppThemeStyle.MATERIAL) 12.dp else 0.dp,
            border = pillBorder,
            modifier =
              Modifier.statusBarsPadding()
                .navigationBarsPadding()
                .let { base ->
                  when (tokens.style) {
                    AppThemeStyle.FLUENT ->
                      base.shadow(
                        elevation = 16.dp,
                        shape = outerShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.08f),
                        spotColor = Color.Black.copy(alpha = 0.14f),
                      )
                    AppThemeStyle.KOMI ->
                      base.komiHardShadow(offsetDp = tokens.hardShadowOffsetDp, cornerRadius = 2.dp)
                    AppThemeStyle.MATERIAL -> base
                  }
                }
                .testTag("right_pill_navbar"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              AppTab.entries.forEach { tab ->
                val selected = !showMarketsDbScreen && selectedTab == tab
                val fluentActiveBg =
                  if (tokens.isDark) Color(0xFF383838) else Color(0xFFEAEAEA)
                val itemBg by
                  animateColorAsState(
                    targetValue =
                      when {
                        !selected -> Color.Transparent
                        isFluent -> fluentActiveBg
                        else -> MaterialTheme.colorScheme.primaryContainer
                      },
                    label = "verticalPillBg",
                  )
                val itemFg by
                  animateColorAsState(
                    targetValue =
                      when {
                        !selected -> MaterialTheme.colorScheme.onSurfaceVariant
                        isFluent -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                      },
                    label = "verticalPillFg",
                  )
                Surface(
                  color = itemBg,
                  shape = itemShape,
                  modifier =
                    Modifier.size(48.dp)
                      .clip(itemShape)
                      .adaptiveClickable {
                        showMarketsDbScreen = false
                        selectedTab = tab
                      }
                      .testTag("nav_${tab.name.lowercase()}"),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.title,
                      tint = itemFg,
                      modifier = Modifier.size(22.dp),
                    )
                    if (isFluent && selected) {
                      Box(
                        modifier =
                          Modifier.align(Alignment.BottomCenter)
                            .padding(bottom = 3.dp)
                            .width(16.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

    AnimatedVisibility(
      visible = !showOpeningSplash && !isLocked && showWelcomeOverlay,
      enter = fadeIn(tween(240)),
      exit = fadeOut(tween(180)),
    ) {
      val currentExchanges = (uiState as? UiState.Success)?.data?.exchanges.orEmpty()
      WelcomeOnboardingOverlay(
        exchanges = currentExchanges,
        syncingExchangeCode = syncingExchangeCode,
        syncStatusMessage = bannerMessage,
        autoApplyInitialCurrency = !appPrefs.getBoolean("welcome_completed", false),
        onPullSuggestedExchange = { preset ->
          viewModel.pullSuggestedExchange(preset, currentExchanges)
        },
        onPullAllSuggestedExchanges = { presets ->
          viewModel.pullSuggestedExchanges(presets, currentExchanges)
        },
        onSelectCurrencyForCountry = { symbol, silent ->
          viewModel.setCurrencySymbol(symbol, silent = silent)
        },
        onOpenMarketTerms = { showMarketTermsScreen = true },
        onComplete = {
          appPrefs.edit().putBoolean("welcome_completed", true).apply()
          showWelcomeOverlay = false
        },
      )
    }

    AnimatedVisibility(
      visible = !showOpeningSplash && !isLocked && showMarketTermsScreen,
      enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 16 },
      exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 16 },
    ) {
      Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize().testTag("market_terms_overlay"),
      ) {
        MarketTermsScreen(
          onBack = { showMarketTermsScreen = false },
          isFloatingNavbar = false,
          modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        )
      }
    }

    pendingEncryptedBackup?.let { pending ->
      DecryptBackupDialog(
        initialLockType = pending.lockType,
        isBusy = decryptBackupBusy,
        errorMessage = decryptBackupError,
        offerSaveKey = !backupKeyConfigured,
        onDecryptSubmit = { lockType, credential, saveKey ->
          viewModel.submitDecryptPendingBackup(
            context = context,
            lockType = lockType,
            credential = credential,
            saveKeyForFutureBackups = saveKey,
            onBackupKeySaved = {
              backupKeyConfigured = VaultStorageManager.isBackupKeyConfigured(context)
              backupLockType = VaultStorageManager.getBackupLockType(context)
            },
          )
        },
        onDismiss = { viewModel.dismissPendingEncryptedBackup() },
      )
    }

    AnimatedVisibility(
      visible =
        !showOpeningSplash &&
          !showWelcomeOverlay &&
          !showMarketTermsScreen &&
          !isLocked &&
          showVaultSetupOverlay,
      enter = fadeIn(tween(220)),
      exit = fadeOut(tween(180)),
    ) {
      EncryptionLockSetupOverlay(
        isRotateMode = backupKeyConfigured,
        isBusy = vaultSetupBusy,
        errorMessage = vaultSetupError,
        onSaveBackupKey = { lockType, credential ->
          if (!vaultSetupBusy) {
            val wasRotateMode = backupKeyConfigured
            vaultSetupBusy = true
            vaultSetupError = null
            coroutineScope.launch {
              val res = withContext(Dispatchers.Default) {
                VaultStorageManager.setupOrRotateBackupKey(
                  context = context,
                  lockType = lockType,
                  rawCredential = credential,
                )
              }
              res.fold(
                onSuccess = {
                  backupKeyConfigured = VaultStorageManager.isBackupKeyConfigured(context)
                  backupLockType = VaultStorageManager.getBackupLockType(context)
                  showVaultSetupOverlay = false
                  vaultSetupError = null
                  val nextAction = pendingAfterBackupKeySetup
                  pendingAfterBackupKeySetup = null
                  nextAction?.invoke()
                  viewModel.showMessage(
                    if (wasRotateMode)
                      "Backup encryption key updated — future backups use the new key"
                    else
                      "AES-256 Backup Key saved — all exported & cloud backups are now encrypted"
                  )
                },
                onFailure = { err ->
                  vaultSetupError = err.localizedMessage ?: "Unable to save backup encryption key"
                },
              )
              vaultSetupBusy = false
            }
          }
        },
        onDismiss = {
          showVaultSetupOverlay = false
          vaultSetupError = null
          pendingAfterBackupKeySetup = null
        },
      )
    }

    AppLockOverlay(
      visible = !showOpeningSplash && isLocked,
      legacyVaultUnlockNeeded = legacyVaultUnlockNeeded,
      legacyLockType = legacyLockType,
      isUnlocking = vaultUnlockBusy,
      errorMessage = lockErrorMessage,
      onUnlockLegacyVault = { rawCredential ->
        if (!vaultUnlockBusy) {
          vaultUnlockBusy = true
          lockErrorMessage = null
          coroutineScope.launch {
            val res = withContext(Dispatchers.Default) {
              VaultStorageManager.unlockLegacyVaultOnce(context, rawCredential)
            }
            vaultUnlockBusy = false
            res.fold(
              onSuccess = {
                legacyVaultUnlockNeeded = false
                backupKeyConfigured = VaultStorageManager.isBackupKeyConfigured(context)
                backupLockType = VaultStorageManager.getBackupLockType(context)
                isLocked = false
                hasAutoPromptedForLock = false
                lockErrorMessage = null
                viewModel.onLegacyVaultUnlocked()
              },
              onFailure = { err ->
                lockErrorMessage =
                  err.localizedMessage ?: "Incorrect credential. Please check and try again."
              },
            )
          }
        }
      },
      onRequestBiometricUnlock = { triggerBiometricUnlock(true) },
    )

    val availableRelease = updateResult?.release
    if (
      !showOpeningSplash &&
        !showWelcomeOverlay &&
        !showMarketTermsScreen &&
        !isLocked &&
        !showVaultSetupOverlay &&
        pendingEncryptedBackup == null &&
        updateResult?.isUpdateAvailable == true &&
        availableRelease != null &&
        dismissedUpdateTag != availableRelease.tagName
    ) {
      UpdateAvailableDialog(
        release = availableRelease,
        onDismiss = {
          dismissedUpdateTag = availableRelease.tagName
          GitHubUpdateManager.setDismissedUpdateTag(context, availableRelease.tagName)
        },
        onNavigateToBackup = {
          dismissedUpdateTag = availableRelease.tagName
          GitHubUpdateManager.setDismissedUpdateTag(context, availableRelease.tagName)
          showMarketsDbScreen = false
          selectedTab = AppTab.SETTINGS
          focusBackupToken++
        },
        onBeforeExternalAction = { suppressNextBackgroundLock = true },
      )
    }

    AppOpeningSplashOverlay(
      visible = showOpeningSplash,
      onFinished = { showOpeningSplash = false },
      iconPreset = selectedLauncherIcon,
      appName = customAppName,
    )
  }
}
