package com.example.ui.theme

import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeStyle

@Immutable
data class AppDesignTokens(
  val style: AppThemeStyle = AppThemeStyle.MATERIAL,
  val isDark: Boolean = false,
  val disableRipple: Boolean = false,
  val cardCornerRadius: Dp = 24.dp,
  val cardBorderWidth: Dp = 0.dp,
  val cardBorderGradientColors: List<Color> = emptyList(),
  val solidBorderColor: Color = Color.Transparent,
  val hardShadowOffsetDp: Dp = 0.dp,
  val hardShadowColor: Color = Color.Transparent,
  val cardSurfaceAlpha: Float = 1f,
  val barSurfaceAlpha: Float = 1f,
  val barDividerWidth: Dp = 0.dp,
  val barDividerColor: Color = Color.Transparent,
)

val LocalDesignTokens = staticCompositionLocalOf { AppDesignTokens() }

object ThemePreferences {
  private const val PREFS_NAME = "stockfolio_prefs"
  private const val KEY_SELECTED_THEME = "selected_theme_style"

  fun readSelectedTheme(context: Context): AppThemeStyle {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_SELECTED_THEME, AppThemeStyle.MATERIAL.name)
      ?: AppThemeStyle.MATERIAL.name
    return AppThemeStyle.fromRaw(raw)
  }

  fun writeSelectedTheme(context: Context, style: AppThemeStyle) {
    context
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_SELECTED_THEME, style.name)
      .apply()
  }
}

private val FluentLightColorScheme =
  lightColorScheme(
    primary = Color(0xFF0067C0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6EAFF),
    onPrimaryContainer = Color(0xFF00284E),
    secondary = Color(0xFF005FB8),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE5F0FB),
    onSecondaryContainer = Color(0xFF002344),
    tertiary = Color(0xFF0F7B0F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDFF6DD),
    onTertiaryContainer = Color(0xFF093A09),
    background = Color(0xFFF3F3F3),
    onBackground = Color(0xFF1A1A1A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1A1A),
    surfaceVariant = Color(0xFFF9F9F9),
    onSurfaceVariant = Color(0xFF5D5D5D),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9F9F9),
    surfaceContainer = Color(0xFFF3F3F3),
    surfaceContainerHigh = Color(0xFFEDEDED),
    surfaceContainerHighest = Color(0xFFE5E5E5),
    outline = Color(0xFF8A8A8A),
    outlineVariant = Color(0x1F000000),
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
  )

private val FluentDarkColorScheme =
  darkColorScheme(
    primary = Color(0xFF60CDFF),
    onPrimary = Color(0xFF002E45),
    primaryContainer = Color(0xFF004B6F),
    onPrimaryContainer = Color(0xFFD0F0FF),
    secondary = Color(0xFF4CC2FF),
    onSecondary = Color(0xFF002B40),
    secondaryContainer = Color(0xFF1A3A4A),
    onSecondaryContainer = Color(0xFFCDEEFF),
    tertiary = Color(0xFF6CCB5F),
    onTertiary = Color(0xFF093506),
    tertiaryContainer = Color(0xFF1B4A17),
    onTertiaryContainer = Color(0xFFD2F7CC),
    background = Color(0xFF202020),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF2C2C2C),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF272727),
    onSurfaceVariant = Color(0xFFCCCCCC),
    surfaceContainerLowest = Color(0xFF1A1A1A),
    surfaceContainerLow = Color(0xFF272727),
    surfaceContainer = Color(0xFF2C2C2C),
    surfaceContainerHigh = Color(0xFF343434),
    surfaceContainerHighest = Color(0xFF3E3E3E),
    outline = Color(0xFF7A7A7A),
    outlineVariant = Color(0x1FFFFFFF),
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
  )

private val KomiLightColorScheme =
  lightColorScheme(
    primary = Color(0xFF0048BA),
    onPrimary = Color(0xFFFFFDF6),
    primaryContainer = Color(0xFFD6E6FF),
    onPrimaryContainer = Color(0xFF001B4D),
    secondary = Color(0xFF15803D),
    onSecondary = Color(0xFFFFFDF6),
    secondaryContainer = Color(0xFFD4F7DE),
    onSecondaryContainer = Color(0xFF053315),
    tertiary = Color(0xFFD9480F),
    onTertiary = Color(0xFFFFFDF6),
    tertiaryContainer = Color(0xFFFFE2D1),
    onTertiaryContainer = Color(0xFF4D1602),
    background = Color(0xFFF4EFE0),
    onBackground = Color(0xFF14120F),
    surface = Color(0xFFFFFDF6),
    onSurface = Color(0xFF14120F),
    surfaceVariant = Color(0xFFE6DFCB),
    onSurfaceVariant = Color(0xFF4A453B),
    surfaceContainerLowest = Color(0xFFFFFDF6),
    surfaceContainerLow = Color(0xFFFAF5E6),
    surfaceContainer = Color(0xFFEFE9D6),
    surfaceContainerHigh = Color(0xFFE4DEC8),
    surfaceContainerHighest = Color(0xFFD8D1B8),
    outline = Color(0xFF14120F),
    outlineVariant = Color(0xFF14120F),
    error = Color(0xFFC92A2A),
    onError = Color(0xFFFFFDF6),
    errorContainer = Color(0xFFFFE3E3),
    onErrorContainer = Color(0xFF520808),
  )

private val KomiDarkColorScheme =
  darkColorScheme(
    primary = Color(0xFF00E5FF),
    onPrimary = Color(0xFF031B22),
    primaryContainer = Color(0xFF093647),
    onPrimaryContainer = Color(0xFFB8F7FF),
    secondary = Color(0xFF4ADE80),
    onSecondary = Color(0xFF042410),
    secondaryContainer = Color(0xFF0E3B20),
    onSecondaryContainer = Color(0xFFC7F9D7),
    tertiary = Color(0xFFFFB703),
    onTertiary = Color(0xFF291A00),
    tertiaryContainer = Color(0xFF3D2900),
    onTertiaryContainer = Color(0xFFFFE8AD),
    background = Color(0xFF0B0D13),
    onBackground = Color(0xFFE2E8F0),
    surface = Color(0xFF151923),
    onSurface = Color(0xFFE2E8F0),
    surfaceVariant = Color(0xFF1F2636),
    onSurfaceVariant = Color(0xFF9BA8BC),
    surfaceContainerLowest = Color(0xFF080A0F),
    surfaceContainerLow = Color(0xFF11151E),
    surfaceContainer = Color(0xFF181E2B),
    surfaceContainerHigh = Color(0xFF21293A),
    surfaceContainerHighest = Color(0xFF2B354B),
    outline = Color(0xFFE2E8F0),
    outlineVariant = Color(0xFF475569),
    error = Color(0xFFFF5C5C),
    onError = Color(0xFF2B0202),
    errorContainer = Color(0xFF4F0A0A),
    onErrorContainer = Color(0xFFFFD6D6),
  )

private val FluentShapes =
  Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(8.dp),
  )

private val KomiShapes =
  Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(2.dp),
    large = RoundedCornerShape(2.dp),
    extraLarge = RoundedCornerShape(2.dp),
  )

fun designTokensFor(
  style: AppThemeStyle,
  darkTheme: Boolean,
  accentColor: Color = Color(0xFF00E5FF),
): AppDesignTokens =
  when (style) {
    AppThemeStyle.MATERIAL ->
      AppDesignTokens(
        style = AppThemeStyle.MATERIAL,
        isDark = darkTheme,
        disableRipple = false,
      )
    AppThemeStyle.FLUENT ->
      AppDesignTokens(
        style = AppThemeStyle.FLUENT,
        isDark = darkTheme,
        disableRipple = false,
        cardCornerRadius = 8.dp,
        cardBorderWidth = 1.dp,
        cardBorderGradientColors =
          if (darkTheme) listOf(Color(0x38FFFFFF), Color(0x0FFFFFFF))
          else listOf(Color(0x0F000000), Color(0x1F000000)),
        cardSurfaceAlpha = if (darkTheme) 0.82f else 0.88f,
        barSurfaceAlpha = 0.85f,
        barDividerWidth = 1.dp,
        barDividerColor = if (darkTheme) Color(0x14FFFFFF) else Color(0x14000000),
      )
    AppThemeStyle.KOMI -> {
      val resolvedDarkShadow =
        if (accentColor == Color(0xFF00E5FF)) Color(0xFF0091A8)
        else lerp(accentColor, Color(0xFF080A0F), 0.38f)
      AppDesignTokens(
        style = AppThemeStyle.KOMI,
        isDark = darkTheme,
        disableRipple = false,
        cardCornerRadius = 2.dp,
        cardBorderWidth = 1.5.dp,
        cardBorderGradientColors = emptyList(),
        solidBorderColor = if (darkTheme) Color(0xFFE2E8F0) else Color(0xFF14120F),
        hardShadowOffsetDp = 3.dp,
        hardShadowColor = if (darkTheme) resolvedDarkShadow else Color(0xFF14120F),
        cardSurfaceAlpha = 1f,
        barSurfaceAlpha = 1f,
        barDividerWidth = 2.dp,
        barDividerColor = if (darkTheme) Color(0xFFE2E8F0) else Color(0xFF14120F),
      )
    }
  }

@Composable
fun AdaptiveAppTheme(
  style: AppThemeStyle,
  darkTheme: Boolean,
  materialColorScheme: ColorScheme = MaterialTheme.colorScheme,
  materialTypography: Typography = MaterialTheme.typography,
  materialShapes: Shapes = MaterialTheme.shapes,
  content: @Composable () -> Unit,
) {
  val tokens =
    designTokensFor(
      style = style,
      darkTheme = darkTheme,
      accentColor = materialColorScheme.primary,
    )

  when (style) {
    AppThemeStyle.MATERIAL -> {
      CompositionLocalProvider(LocalDesignTokens provides tokens) {
        MaterialTheme(
          colorScheme = materialColorScheme,
          typography = materialTypography,
          shapes = materialShapes,
          content = content,
        )
      }
    }
    AppThemeStyle.FLUENT -> {
      val baseFluent = if (darkTheme) FluentDarkColorScheme else FluentLightColorScheme
      val fluentScheme =
        baseFluent.copy(
          primary = materialColorScheme.primary,
          onPrimary = materialColorScheme.onPrimary,
          primaryContainer = materialColorScheme.primaryContainer,
          onPrimaryContainer = materialColorScheme.onPrimaryContainer,
          secondary = materialColorScheme.secondary,
          onSecondary = materialColorScheme.onSecondary,
          secondaryContainer = materialColorScheme.secondaryContainer,
          onSecondaryContainer = materialColorScheme.onSecondaryContainer,
          tertiary = materialColorScheme.tertiary,
          onTertiary = materialColorScheme.onTertiary,
          tertiaryContainer = materialColorScheme.tertiaryContainer,
          onTertiaryContainer = materialColorScheme.onTertiaryContainer,
          background = lerp(baseFluent.background, materialColorScheme.background, 0.14f),
          surfaceContainerLow = lerp(baseFluent.surfaceContainerLow, materialColorScheme.surfaceContainerLow, 0.12f),
        )
      CompositionLocalProvider(LocalDesignTokens provides tokens) {
        MaterialTheme(
          colorScheme = fluentScheme,
          typography = materialTypography,
          shapes = FluentShapes,
          content = content,
        )
      }
    }
    AppThemeStyle.KOMI -> {
      val baseKomi = if (darkTheme) KomiDarkColorScheme else KomiLightColorScheme
      val komiScheme =
        baseKomi.copy(
          primary = materialColorScheme.primary,
          onPrimary = materialColorScheme.onPrimary,
          primaryContainer = materialColorScheme.primaryContainer,
          onPrimaryContainer = materialColorScheme.onPrimaryContainer,
          secondary = materialColorScheme.secondary,
          onSecondary = materialColorScheme.onSecondary,
          secondaryContainer = materialColorScheme.secondaryContainer,
          onSecondaryContainer = materialColorScheme.onSecondaryContainer,
          tertiary = materialColorScheme.tertiary,
          onTertiary = materialColorScheme.onTertiary,
          tertiaryContainer = materialColorScheme.tertiaryContainer,
          onTertiaryContainer = materialColorScheme.onTertiaryContainer,
          background = lerp(baseKomi.background, materialColorScheme.background, 0.08f),
          surfaceContainerLow = lerp(baseKomi.surfaceContainerLow, materialColorScheme.surfaceContainerLow, 0.06f),
          surfaceContainer = lerp(baseKomi.surfaceContainer, materialColorScheme.surfaceContainer, 0.06f),
        )
      CompositionLocalProvider(LocalDesignTokens provides tokens) {
        MaterialTheme(
          colorScheme = komiScheme,
          typography = KomiRetroTypography,
          shapes = KomiShapes,
          content = content,
        )
      }
    }
  }
}
