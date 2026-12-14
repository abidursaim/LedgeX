package com.example.widget

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.AppThemeStyle
import com.example.model.ColorThemePreset
import com.example.model.ThemeMode

object WidgetThemeHelper {

  fun resolveThemeMode(context: Context): ThemeMode {
    val prefs = context.getSharedPreferences("ledgex_prefs", Context.MODE_PRIVATE)
    val modeName = prefs.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
    return ThemeMode.fromRaw(modeName)
  }

  fun isDarkTheme(context: Context): Boolean {
    return when (resolveThemeMode(context)) {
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
    val prefs = context.getSharedPreferences("ledgex_prefs", Context.MODE_PRIVATE)
    val raw = prefs.getString("selected_theme_style", AppThemeStyle.MATERIAL.name)
      ?: AppThemeStyle.MATERIAL.name
    return AppThemeStyle.fromRaw(raw)
  }

  fun resolveColorPreset(context: Context): ColorThemePreset {
    val prefs = context.getSharedPreferences("ledgex_prefs", Context.MODE_PRIVATE)
    val colorThemeName =
      prefs.getString("color_theme", ColorThemePreset.PURPLE.name) ?: ColorThemePreset.PURPLE.name
    return ColorThemePreset.fromRaw(colorThemeName)
  }

  @DrawableRes
  fun resolveContainerDrawableRes(context: Context): Int {
    return containerDrawableFor(
      style = resolveThemeStyle(context),
      mode = resolveThemeMode(context),
      dark = isDarkTheme(context),
    )
  }

  @DrawableRes
  fun containerDrawableFor(
    style: AppThemeStyle,
    mode: ThemeMode,
    dark: Boolean,
  ): Int =
    when (style) {
      AppThemeStyle.KOMI ->
        if (dark) R.drawable.widget_container_komi_dark else R.drawable.widget_container_komi_light
      AppThemeStyle.FLUENT ->
        if (dark) R.drawable.widget_container_fluent_dark else R.drawable.widget_container_fluent_light
      AppThemeStyle.MATERIAL ->
        if (mode == ThemeMode.SYSTEM) R.drawable.widget_container_bg
        else if (dark) R.drawable.widget_container_material_dark
        else R.drawable.widget_container_material_light
    }

  @DrawableRes
  fun resolvePillDrawableRes(context: Context): Int {
    return pillDrawableFor(
      style = resolveThemeStyle(context),
      mode = resolveThemeMode(context),
      dark = isDarkTheme(context),
    )
  }

  @DrawableRes
  fun pillDrawableFor(
    style: AppThemeStyle,
    mode: ThemeMode,
    dark: Boolean,
  ): Int =
    when (style) {
      AppThemeStyle.KOMI ->
        if (dark) R.drawable.widget_pill_komi_dark else R.drawable.widget_pill_komi_light
      AppThemeStyle.FLUENT ->
        if (dark) R.drawable.widget_pill_fluent_dark else R.drawable.widget_pill_fluent_light
      AppThemeStyle.MATERIAL ->
        if (mode == ThemeMode.SYSTEM) R.drawable.widget_pill_bg
        else if (dark) R.drawable.widget_pill_material_dark
        else R.drawable.widget_pill_material_light
    }

  fun resolveAccentColor(context: Context): Int {
    val style = resolveThemeStyle(context)
    val dark = isDarkTheme(context)
    if (style == AppThemeStyle.KOMI) {
      return if (dark) 0xFF00E5FF.toInt() else 0xFF0048BA.toInt()
    }
    if (style == AppThemeStyle.FLUENT) {
      return if (dark) 0xFF4CC2FF.toInt() else 0xFF0067C0.toInt()
    }
    val colorPreset = resolveColorPreset(context)
    return when (colorPreset) {
      ColorThemePreset.DYNAMIC ->
        if (resolveThemeMode(context) == ThemeMode.SYSTEM) {
          ContextCompat.getColor(context, R.color.widget_accent)
        } else if (dark) {
          0xFFC49BFF.toInt()
        } else {
          0xFF6D28D9.toInt()
        }
      ColorThemePreset.PURPLE -> if (dark) 0xFFC49BFF.toInt() else 0xFF6D28D9.toInt()
      ColorThemePreset.EMERALD -> if (dark) 0xFF58D69B.toInt() else 0xFF0A6847.toInt()
      ColorThemePreset.OCEAN -> if (dark) 0xFF38BDF8.toInt() else 0xFF0284C7.toInt()
      ColorThemePreset.INDIGO -> if (dark) 0xFF818CF8.toInt() else 0xFF4F46E5.toInt()
      ColorThemePreset.AMBER -> if (dark) 0xFFFBBF24.toInt() else 0xFFB45309.toInt()
      ColorThemePreset.CRIMSON -> if (dark) 0xFFFB7185.toInt() else 0xFFBE123C.toInt()
    }
  }

  fun resolveTextPrimaryColor(context: Context): Int {
    val style = resolveThemeStyle(context)
    val mode = resolveThemeMode(context)
    val dark = isDarkTheme(context)
    return when (style) {
      AppThemeStyle.KOMI -> if (dark) 0xFFE2E8F0.toInt() else 0xFF14120F.toInt()
      AppThemeStyle.FLUENT -> if (dark) 0xFFFFFFFF.toInt() else 0xFF1A1A1A.toInt()
      AppThemeStyle.MATERIAL ->
        if (mode == ThemeMode.SYSTEM) ContextCompat.getColor(context, R.color.widget_text_primary)
        else if (dark) 0xFFE6F0EA.toInt()
        else 0xFF0F1F17.toInt()
    }
  }

  fun resolveTextSecondaryColor(context: Context): Int {
    val style = resolveThemeStyle(context)
    val mode = resolveThemeMode(context)
    val dark = isDarkTheme(context)
    return when (style) {
      AppThemeStyle.KOMI -> if (dark) 0xFF9BA8BC.toInt() else 0xFF4A453B.toInt()
      AppThemeStyle.FLUENT -> if (dark) 0xFFCCCCCC.toInt() else 0xFF5D5D5D.toInt()
      AppThemeStyle.MATERIAL ->
        if (mode == ThemeMode.SYSTEM) ContextCompat.getColor(context, R.color.widget_text_secondary)
        else if (dark) 0xFF9BB0A3.toInt()
        else 0xFF4A5D52.toInt()
    }
  }

  fun resolveGainColor(context: Context): Int {
    val style = resolveThemeStyle(context)
    val mode = resolveThemeMode(context)
    val dark = isDarkTheme(context)
    return when (style) {
      AppThemeStyle.KOMI -> if (dark) 0xFF4ADE80.toInt() else 0xFF15803D.toInt()
      AppThemeStyle.FLUENT -> if (dark) 0xFF6CCB5F.toInt() else 0xFF107C10.toInt()
      AppThemeStyle.MATERIAL ->
        if (mode == ThemeMode.SYSTEM) ContextCompat.getColor(context, R.color.widget_gain)
        else if (dark) 0xFF58D69B.toInt()
        else 0xFF0A6847.toInt()
    }
  }

  fun resolveLossColor(context: Context): Int {
    val style = resolveThemeStyle(context)
    val mode = resolveThemeMode(context)
    val dark = isDarkTheme(context)
    return when (style) {
      AppThemeStyle.KOMI -> if (dark) 0xFFFF5C5C.toInt() else 0xFFC92A2A.toInt()
      AppThemeStyle.FLUENT -> if (dark) 0xFFFF8A80.toInt() else 0xFFC42B1C.toInt()
      AppThemeStyle.MATERIAL ->
        if (mode == ThemeMode.SYSTEM) ContextCompat.getColor(context, R.color.widget_loss)
        else if (dark) 0xFFFFB4AB.toInt()
        else 0xFFBA1A1A.toInt()
    }
  }

  fun resolveBaselineColor(context: Context): Int {
    val style = resolveThemeStyle(context)
    val dark = isDarkTheme(context)
    return when (style) {
      AppThemeStyle.KOMI -> if (dark) 0xFFFFB703.toInt() else 0xFFD9480F.toInt()
      else -> if (dark) 0xFFF6BE5B.toInt() else 0xFFD97706.toInt()
    }
  }
}
