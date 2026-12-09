package com.example.widget

import android.content.Context
import android.content.res.Configuration
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.ColorThemePreset
import com.example.model.ThemeMode

object WidgetThemeHelper {

  fun isDarkTheme(context: Context): Boolean {
    val prefs = context.getSharedPreferences("stockfolio_prefs", Context.MODE_PRIVATE)
    val modeName = prefs.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
    return when (ThemeMode.fromRaw(modeName)) {
      ThemeMode.DARK -> true
      ThemeMode.LIGHT -> false
      ThemeMode.SYSTEM -> {
        val currentNightMode =
          context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        currentNightMode == Configuration.UI_MODE_NIGHT_YES
      }
    }
  }

  fun resolveAccentColor(context: Context): Int {
    val prefs = context.getSharedPreferences("stockfolio_prefs", Context.MODE_PRIVATE)
    val colorThemeName =
      prefs.getString("color_theme", ColorThemePreset.EMERALD.name) ?: ColorThemePreset.EMERALD.name
    val colorPreset = ColorThemePreset.fromRaw(colorThemeName)
    val dark = isDarkTheme(context)

    return when (colorPreset) {
      ColorThemePreset.DYNAMIC -> ContextCompat.getColor(context, R.color.widget_accent)
      ColorThemePreset.EMERALD -> if (dark) 0xFF58D69B.toInt() else 0xFF0A6847.toInt()
      ColorThemePreset.OCEAN -> if (dark) 0xFF38BDF8.toInt() else 0xFF0284C7.toInt()
      ColorThemePreset.INDIGO -> if (dark) 0xFF818CF8.toInt() else 0xFF4F46E5.toInt()
      ColorThemePreset.AMBER -> if (dark) 0xFFFBBF24.toInt() else 0xFFB45309.toInt()
      ColorThemePreset.CRIMSON -> if (dark) 0xFFFB7185.toInt() else 0xFFBE123C.toInt()
    }
  }

  fun resolveTextPrimaryColor(context: Context): Int =
    ContextCompat.getColor(context, R.color.widget_text_primary)

  fun resolveTextSecondaryColor(context: Context): Int =
    ContextCompat.getColor(context, R.color.widget_text_secondary)

  fun resolveGainColor(context: Context): Int =
    ContextCompat.getColor(context, R.color.widget_gain)

  fun resolveLossColor(context: Context): Int =
    ContextCompat.getColor(context, R.color.widget_loss)
}
