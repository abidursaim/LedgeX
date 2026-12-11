package com.example.widget

import android.content.Context
import android.content.res.Configuration
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.AppThemeStyle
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

  fun resolveThemeStyle(context: Context): AppThemeStyle {
    val prefs = context.getSharedPreferences("stockfolio_prefs", Context.MODE_PRIVATE)
    val raw = prefs.getString("selected_theme_style", AppThemeStyle.MATERIAL.name)
      ?: AppThemeStyle.MATERIAL.name
    return AppThemeStyle.fromRaw(raw)
  }

  fun resolveAccentColor(context: Context): Int {
    val style = resolveThemeStyle(context)
    val dark = isDarkTheme(context)
    if (style == AppThemeStyle.KOMI) {
      return if (dark) 0xFF00E5FF.toInt() else 0xFF0048BA.toInt()
    }
    val prefs = context.getSharedPreferences("stockfolio_prefs", Context.MODE_PRIVATE)
    val colorThemeName =
      prefs.getString("color_theme", ColorThemePreset.EMERALD.name) ?: ColorThemePreset.EMERALD.name
    val colorPreset = ColorThemePreset.fromRaw(colorThemeName)

    return when (colorPreset) {
      ColorThemePreset.DYNAMIC -> ContextCompat.getColor(context, R.color.widget_accent)
      ColorThemePreset.EMERALD -> if (dark) 0xFF58D69B.toInt() else 0xFF0A6847.toInt()
      ColorThemePreset.OCEAN -> if (dark) 0xFF38BDF8.toInt() else 0xFF0284C7.toInt()
      ColorThemePreset.INDIGO -> if (dark) 0xFF818CF8.toInt() else 0xFF4F46E5.toInt()
      ColorThemePreset.AMBER -> if (dark) 0xFFFBBF24.toInt() else 0xFFB45309.toInt()
      ColorThemePreset.CRIMSON -> if (dark) 0xFFFB7185.toInt() else 0xFFBE123C.toInt()
    }
  }

  fun resolveTextPrimaryColor(context: Context): Int {
    val style = resolveThemeStyle(context)
    val dark = isDarkTheme(context)
    return when (style) {
      AppThemeStyle.KOMI -> if (dark) 0xFFE2E8F0.toInt() else 0xFF14120F.toInt()
      AppThemeStyle.FLUENT -> if (dark) 0xFFFFFFFF.toInt() else 0xFF1A1A1A.toInt()
      AppThemeStyle.MATERIAL -> ContextCompat.getColor(context, R.color.widget_text_primary)
    }
  }

  fun resolveTextSecondaryColor(context: Context): Int {
    val style = resolveThemeStyle(context)
    val dark = isDarkTheme(context)
    return when (style) {
      AppThemeStyle.KOMI -> if (dark) 0xFF9BA8BC.toInt() else 0xFF4A453B.toInt()
      AppThemeStyle.FLUENT -> if (dark) 0xFFCCCCCC.toInt() else 0xFF5D5D5D.toInt()
      AppThemeStyle.MATERIAL -> ContextCompat.getColor(context, R.color.widget_text_secondary)
    }
  }

  fun resolveGainColor(context: Context): Int {
    val style = resolveThemeStyle(context)
    val dark = isDarkTheme(context)
    return when (style) {
      AppThemeStyle.KOMI -> if (dark) 0xFF4ADE80.toInt() else 0xFF15803D.toInt()
      else -> ContextCompat.getColor(context, R.color.widget_gain)
    }
  }

  fun resolveLossColor(context: Context): Int {
    val style = resolveThemeStyle(context)
    val dark = isDarkTheme(context)
    return when (style) {
      AppThemeStyle.KOMI -> if (dark) 0xFFFF5C5C.toInt() else 0xFFC92A2A.toInt()
      else -> ContextCompat.getColor(context, R.color.widget_loss)
    }
  }
}
