package com.example

import android.content.Context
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
import com.example.model.ColorThemePreset
import com.example.model.FontPreset
import com.example.model.ThemeMode
import com.example.ui.PortfolioViewModel
import com.example.ui.StockFolioApp
import com.example.ui.theme.StockFolioTheme

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val prefs = applicationContext.getSharedPreferences("stockfolio_prefs", Context.MODE_PRIVATE)
    val initialTheme =
      ThemeMode.fromRaw(prefs.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
    val initialColorTheme =
      ColorThemePreset.fromRaw(
        prefs.getString("color_theme", ColorThemePreset.EMERALD.name) ?: ColorThemePreset.EMERALD.name
      )
    val initialFontPreset =
      FontPreset.fromRaw(
        prefs.getString("font_preset", FontPreset.JAKARTA.name) ?: FontPreset.JAKARTA.name
      )
    val initialAppLockEnabled = prefs.getBoolean("app_lock_enabled", false)
    if (initialAppLockEnabled) {
      window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    setContent {
      var activeThemeMode by remember { mutableStateOf(initialTheme) }
      var activeColorTheme by remember { mutableStateOf(initialColorTheme) }
      var activeFontPreset by remember { mutableStateOf(initialFontPreset) }
      StockFolioTheme(
        themeMode = activeThemeMode,
        colorTheme = activeColorTheme,
        fontPreset = activeFontPreset,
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

        StockFolioApp(
          viewModel = viewModel,
          initialAppLockEnabled = initialAppLockEnabled,
          onThemeResolved = { mode, colorPreset, fontPreset ->
            activeThemeMode = mode
            activeColorTheme = colorPreset
            activeFontPreset = fontPreset
            prefs
              .edit()
              .putString("theme_mode", mode.name)
              .putString("color_theme", colorPreset.name)
              .putString("font_preset", fontPreset.name)
              .apply()
          },
          onAppLockResolved = { appLockEnabled ->
            prefs.edit().putBoolean("app_lock_enabled", appLockEnabled).apply()
            if (appLockEnabled) {
              window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
              window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
          },
        )
      }
    }
  }
}
