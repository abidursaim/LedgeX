package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.AppThemeStyle
import com.example.model.ColorThemePreset
import com.example.model.FontPreset
import com.example.model.ThemeMode

val ExpressiveShapes =
  Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

object StockFolioThemeTokens {
  val financial: FinancialColors
    @Composable @ReadOnlyComposable get() = LocalFinancialColors.current

  val design: AppDesignTokens
    @Composable @ReadOnlyComposable get() = LocalDesignTokens.current
}

@Composable
private fun animateColor(target: Color): Color =
  animateColorAsState(
    targetValue = target,
    animationSpec = tween(durationMillis = 320),
    label = "themeColor",
  ).value

@Composable
private fun animatedColorScheme(target: ColorScheme): ColorScheme {
  return target.copy(
    primary = animateColor(target.primary),
    onPrimary = animateColor(target.onPrimary),
    primaryContainer = animateColor(target.primaryContainer),
    onPrimaryContainer = animateColor(target.onPrimaryContainer),
    secondary = animateColor(target.secondary),
    onSecondary = animateColor(target.onSecondary),
    secondaryContainer = animateColor(target.secondaryContainer),
    onSecondaryContainer = animateColor(target.onSecondaryContainer),
    tertiary = animateColor(target.tertiary),
    onTertiary = animateColor(target.onTertiary),
    tertiaryContainer = animateColor(target.tertiaryContainer),
    onTertiaryContainer = animateColor(target.onTertiaryContainer),
    background = animateColor(target.background),
    onBackground = animateColor(target.onBackground),
    surface = animateColor(target.surface),
    onSurface = animateColor(target.onSurface),
    surfaceContainerLowest = animateColor(target.surfaceContainerLowest),
    surfaceContainerLow = animateColor(target.surfaceContainerLow),
    surfaceContainer = animateColor(target.surfaceContainer),
    surfaceContainerHigh = animateColor(target.surfaceContainerHigh),
    surfaceContainerHighest = animateColor(target.surfaceContainerHighest),
  )
}

@Composable
fun StockFolioTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  colorTheme: ColorThemePreset = ColorThemePreset.EMERALD,
  fontPreset: FontPreset = FontPreset.JAKARTA,
  themeStyle: AppThemeStyle = AppThemeStyle.MATERIAL,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val systemDark = isSystemInDarkTheme()
  val isDark =
    when (themeMode) {
      ThemeMode.SYSTEM -> systemDark
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }

  val targetScheme = schemeForPreset(colorTheme, isDark, context)
  val smoothScheme = animatedColorScheme(targetScheme)
  val baseFinancial = financialColorsForPreset(colorTheme, isDark, targetScheme)
  val targetFinancial =
    if (themeStyle == AppThemeStyle.KOMI) {
      baseFinancial.copy(
        heroStart = baseFinancial.heroStart,
        heroEnd = baseFinancial.heroEnd,
        navBarContainer = if (isDark) Color(0xFF151923) else Color(0xFFFFFDF6),
        chartPalette =
          listOf(
            targetScheme.primary,
            targetScheme.secondary,
            targetScheme.tertiary,
            baseFinancial.gain,
            baseFinancial.loss,
            baseFinancial.feeAccent,
            targetScheme.primary.copy(alpha = 0.72f),
          ),
      )
    } else {
      baseFinancial
    }
  val smoothFinancial =
    targetFinancial.copy(
      heroStart = animateColor(targetFinancial.heroStart),
      heroEnd = animateColor(targetFinancial.heroEnd),
      navBarContainer = animateColor(targetFinancial.navBarContainer),
      gain = animateColor(targetFinancial.gain),
      loss = animateColor(targetFinancial.loss),
    )

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        @Suppress("DEPRECATION")
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          window.isNavigationBarContrastEnforced = false
        }
        WindowCompat.getInsetsController(window, view).apply {
          isAppearanceLightStatusBars = !isDark
          isAppearanceLightNavigationBars = !isDark
        }
      }
    }
  }

  CompositionLocalProvider(LocalFinancialColors provides smoothFinancial) {
    AdaptiveAppTheme(
      style = themeStyle,
      darkTheme = isDark,
      materialColorScheme = smoothScheme,
      materialTypography = typographyForPreset(fontPreset),
      materialShapes = ExpressiveShapes,
      content = content,
    )
  }
}
