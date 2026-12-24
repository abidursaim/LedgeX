package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.PortfolioRepository
import com.example.domain.CountrySuggestionsCatalog
import com.example.launcher.LauncherIconManager
import com.example.model.AppThemeStyle
import com.example.model.ColorThemePreset
import com.example.model.FontPreset
import com.example.model.NavbarStyle
import com.example.model.ThemeMode
import com.example.ui.LedgexApp
import com.example.ui.PortfolioViewModel
import com.example.ui.theme.LedgexTheme
import com.example.ui.theme.ThemePreferences
import com.example.widget.BaseLedgexWidgetProvider
import com.example.widget.LedgexWidgetsUpdater

class MainActivity : FragmentActivity() {
  private var widgetDestinationState by mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    widgetDestinationState = intent?.getStringExtra(BaseLedgexWidgetProvider.EXTRA_NAV_DESTINATION)

    val prefs = applicationContext.getSharedPreferences("ledgex_prefs", Context.MODE_PRIVATE)
    val initialTheme =
      ThemeMode.fromRaw(prefs.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
    val initialColorTheme =
      ColorThemePreset.fromRaw(
        prefs.getString("color_theme", ColorThemePreset.PURPLE.name) ?: ColorThemePreset.PURPLE.name
      )
    val initialFontPreset =
      FontPreset.fromRaw(
        prefs.getString("font_preset", FontPreset.JAKARTA.name) ?: FontPreset.JAKARTA.name
      )
    val initialNavbarStyle =
      NavbarStyle.fromRaw(
        prefs.getString("navbar_style", NavbarStyle.NORMAL.name) ?: NavbarStyle.NORMAL.name
      )
    val initialHideBarsOnScroll = prefs.getBoolean("hide_bars_on_scroll", false)
    val initialDevUnlocked = prefs.getBoolean("dev_options_unlocked", false)
    val initialThemeStyle = ThemePreferences.readSelectedTheme(applicationContext)
    val initialRegionCode =
      prefs
        .getString("selected_region_code", null)
        ?.takeIf { it.isNotBlank() }
        ?: CountrySuggestionsCatalog.detectBestRegion(applicationContext).countryCode

    val initialAppLockEnabled = prefs.getBoolean("app_lock_enabled", false)
    val initialBlockScreenshots = prefs.getBoolean("block_screenshots_enabled", false)
    if (initialBlockScreenshots) {
      window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } else {
      window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    setContent {
      var activeThemeMode by remember { mutableStateOf(initialTheme) }
      var activeColorTheme by remember { mutableStateOf(initialColorTheme) }
      var activeFontPreset by remember { mutableStateOf(initialFontPreset) }
      var activeThemeStyle by remember { mutableStateOf(initialThemeStyle) }
      var activeBlockScreenshots by remember { mutableStateOf(initialBlockScreenshots) }

      LedgexTheme(
        themeMode = activeThemeMode,
        colorTheme = activeColorTheme,
        fontPreset = activeFontPreset,
        themeStyle = activeThemeStyle,
      ) {
        val viewModel: PortfolioViewModel =
          viewModel(
            factory =
              viewModelFactory {
                initializer {
                  val app =
                    checkNotNull(this[APPLICATION_KEY]) {
                      "APPLICATION_KEY missing from CreationExtras"
                    }
                  PortfolioViewModel(repository = PortfolioRepository(app.applicationContext))
                }
              }
          )

        LedgexApp(
          viewModel = viewModel,
          initialAppLockEnabled = initialAppLockEnabled,
          blockScreenshots = activeBlockScreenshots,
          onBlockScreenshotsChange = { enabled ->
            activeBlockScreenshots = enabled
            prefs.edit().putBoolean("block_screenshots_enabled", enabled).apply()
            if (enabled) {
              window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
              window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
          },
          initialNavbarStyle = initialNavbarStyle,
          initialHideBarsOnScroll = initialHideBarsOnScroll,
          initialDevUnlocked = initialDevUnlocked,
          initialRegionCode = initialRegionCode,
          selectedThemeStyle = activeThemeStyle,
          onThemeStyleChange = { style ->
            activeThemeStyle = style
            ThemePreferences.writeSelectedTheme(applicationContext, style)
            val customIcon = prefs.getString("custom_launcher_icon", LauncherIconManager.DEFAULT_ID)
            val isUserCustomIcon =
              customIcon == "dark_logo" ||
                customIcon == "candlestick" ||
                customIcon == "bull_surge" ||
                customIcon == "rocket_growth" ||
                customIcon == "vault_shield" ||
                (customIcon?.startsWith("disguise_") == true)
            if (!isUserCustomIcon) {
              val targetIcon = if (style == AppThemeStyle.KOMI) "komi_retro" else LauncherIconManager.DEFAULT_ID
              LauncherIconManager.applyIdentity(applicationContext, targetIcon)
              prefs.edit().putString("custom_launcher_icon", targetIcon).commit()
            }
            LedgexWidgetsUpdater.refreshAllWidgets(applicationContext)
          },
          widgetDestination = widgetDestinationState,
          onWidgetDestinationConsumed = { widgetDestinationState = null },
          onThemeResolved = { mode, colorPreset, fontPreset ->
            activeThemeMode = mode
            activeColorTheme = colorPreset
            activeFontPreset = fontPreset
            prefs
              .edit()
              .putString("theme_mode", mode.name)
              .putString("color_theme", colorPreset.name)
              .putString("font_preset", fontPreset.name)
              .commit()
            LedgexWidgetsUpdater.refreshAllWidgets(applicationContext)
          },
          onNavbarStyleResolved = { style ->
            prefs.edit().putString("navbar_style", style.name).apply()
          },
          onAppLockResolved = { appLockEnabled ->
            prefs.edit().putBoolean("app_lock_enabled", appLockEnabled).apply()
          },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    val route = intent.getStringExtra(BaseLedgexWidgetProvider.EXTRA_NAV_DESTINATION)
    if (!route.isNullOrBlank()) {
      widgetDestinationState = route
    }
  }
}
