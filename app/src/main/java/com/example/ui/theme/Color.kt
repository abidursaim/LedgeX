package com.example.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.model.ColorThemePreset

// Light Neutral Surfaces
val LightBackground = Color(0xFFF6F9F7)
val LightOnBackground = Color(0xFF141D18)
val LightSurface = Color(0xFFF6F9F7)
val LightOnSurface = Color(0xFF141D18)
val LightSurfaceVariant = Color(0xFFDEE6E0)
val LightOnSurfaceVariant = Color(0xFF434E48)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF0F5F2)
val LightSurfaceContainer = Color(0xFFE9F0EC)
val LightSurfaceContainerHigh = Color(0xFFE1E9E4)
val LightSurfaceContainerHighest = Color(0xFFD8E2DC)
val LightOutline = Color(0xFF727E77)
val LightOutlineVariant = Color(0xFFC3CDC7)
val LightError = Color(0xFFC22D2D)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)

// Dark Neutral Surfaces
val DarkBackground = Color(0xFF0B1014)
val DarkOnBackground = Color(0xFFE4EAEF)
val DarkSurface = Color(0xFF0B1014)
val DarkOnSurface = Color(0xFFE4EAEF)
val DarkSurfaceVariant = Color(0xFF39424B)
val DarkOnSurfaceVariant = Color(0xFFB5C0CA)
val DarkSurfaceContainerLowest = Color(0xFF070A0D)
val DarkSurfaceContainerLow = Color(0xFF12181E)
val DarkSurfaceContainer = Color(0xFF182028)
val DarkSurfaceContainerHigh = Color(0xFF212B35)
val DarkSurfaceContainerHighest = Color(0xFF2B3642)
val DarkOutline = Color(0xFF7E8A96)
val DarkOutlineVariant = Color(0xFF38424D)
val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

@Immutable
data class FinancialColors(
  val gain: Color,
  val onGain: Color,
  val gainContainer: Color,
  val onGainContainer: Color,
  val loss: Color,
  val onLoss: Color,
  val lossContainer: Color,
  val onLossContainer: Color,
  val feeAccent: Color,
  val heroStart: Color,
  val heroEnd: Color,
  val navBarContainer: Color,
  val chartPalette: List<Color>,
)

val LightFinancialColors =
  FinancialColors(
    gain = Color(0xFF0B7D52),
    onGain = Color(0xFFFFFFFF),
    gainContainer = Color(0xFFD2F7E5),
    onGainContainer = Color(0xFF002819),
    loss = Color(0xFFC53030),
    onLoss = Color(0xFFFFFFFF),
    lossContainer = Color(0xFFFFE2E0),
    onLossContainer = Color(0xFF490808),
    feeAccent = Color(0xFFB26A00),
    heroStart = Color(0xFF2D258C),
    heroEnd = Color(0xFF7129E6),
    navBarContainer = Color(0xFFEDE7FA),
    chartPalette =
      listOf(
        Color(0xFF7129E6),
        Color(0xFF2D258C),
        Color(0xFFD4A73A),
        Color(0xFF0A6847),
        Color(0xFF0284C7),
        Color(0xFFDB2777),
        Color(0xFF0D9488),
      ),
  )

val DarkFinancialColors =
  FinancialColors(
    gain = Color(0xFF4EE4A5),
    onGain = Color(0xFF003824),
    gainContainer = Color(0xFF0C3D2A),
    onGainContainer = Color(0xFF9AF5CA),
    loss = Color(0xFFFF7D7D),
    onLoss = Color(0xFF4D0909),
    lossContainer = Color(0xFF4A1818),
    onLossContainer = Color(0xFFFFCBCB),
    feeAccent = Color(0xFFF6BE5B),
    heroStart = Color(0xFF1A174D),
    heroEnd = Color(0xFF4D21A8),
    navBarContainer = Color(0xFF191B2C),
    chartPalette =
      listOf(
        Color(0xFFC49BFF),
        Color(0xFF7EB3FF),
        Color(0xFFECD074),
        Color(0xFF5CE0A8),
        Color(0xFF2DD4BF),
        Color(0xFFF472B6),
        Color(0xFF818CF8),
      ),
  )

fun schemeForPreset(
  preset: ColorThemePreset,
  isDark: Boolean,
  context: Context? = null,
): ColorScheme {
  if (preset == ColorThemePreset.DYNAMIC && context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    return if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
  }
  return if (!isDark) {
    when (preset) {
      ColorThemePreset.DYNAMIC,
      ColorThemePreset.PURPLE ->
        lightColorScheme(
          primary = Color(0xFF6D28D9),
          onPrimary = Color.White,
          primaryContainer = Color(0xFFEDE4FF),
          onPrimaryContainer = Color(0xFF23005C),
          secondary = Color(0xFF2D258C),
          onSecondary = Color.White,
          secondaryContainer = Color(0xFFE0DFFF),
          onSecondaryContainer = Color(0xFF100A4D),
          tertiary = Color(0xFF9E700B),
          onTertiary = Color.White,
          tertiaryContainer = Color(0xFFFFEBB5),
          onTertiaryContainer = Color(0xFF2D1E00),
          background = Color(0xFFFAF8FF),
          onBackground = Color(0xFF171622),
          surface = Color(0xFFFAF8FF),
          onSurface = Color(0xFF171622),
          surfaceVariant = Color(0xFFE6E1F2),
          onSurfaceVariant = Color(0xFF494458),
          surfaceContainerLowest = Color.White,
          surfaceContainerLow = Color(0xFFF4F0FC),
          surfaceContainer = Color(0xFFEDE8F7),
          surfaceContainerHigh = Color(0xFFE5DFF2),
          surfaceContainerHighest = Color(0xFFDDD6EC),
          outline = Color(0xFF79738A),
          outlineVariant = Color(0xFFCAC4D8),
          error = LightError,
          onError = LightOnError,
          errorContainer = LightErrorContainer,
          onErrorContainer = LightOnErrorContainer,
        )

      ColorThemePreset.EMERALD ->
        lightColorScheme(
          primary = Color(0xFF0A6847),
          onPrimary = Color.White,
          primaryContainer = Color(0xFFA7F3D0),
          onPrimaryContainer = Color(0xFF002114),
          secondary = Color(0xFF2B4C7E),
          onSecondary = Color.White,
          secondaryContainer = Color(0xFFD6E3FF),
          onSecondaryContainer = Color(0xFF0B1F3A),
          tertiary = Color(0xFF8C5300),
          onTertiary = Color.White,
          tertiaryContainer = Color(0xFFFFDDB7),
          onTertiaryContainer = Color(0xFF2C1700),
          background = LightBackground,
          onBackground = LightOnBackground,
          surface = LightSurface,
          onSurface = LightOnSurface,
          surfaceVariant = LightSurfaceVariant,
          onSurfaceVariant = LightOnSurfaceVariant,
          surfaceContainerLowest = LightSurfaceContainerLowest,
          surfaceContainerLow = LightSurfaceContainerLow,
          surfaceContainer = LightSurfaceContainer,
          surfaceContainerHigh = LightSurfaceContainerHigh,
          surfaceContainerHighest = LightSurfaceContainerHighest,
          outline = LightOutline,
          outlineVariant = LightOutlineVariant,
          error = LightError,
          onError = LightOnError,
          errorContainer = LightErrorContainer,
          onErrorContainer = LightOnErrorContainer,
        )

      ColorThemePreset.OCEAN ->
        lightColorScheme(
          primary = Color(0xFF0369A1),
          onPrimary = Color.White,
          primaryContainer = Color(0xFFCBE9FF),
          onPrimaryContainer = Color(0xFF001E30),
          secondary = Color(0xFF0F766E),
          onSecondary = Color.White,
          secondaryContainer = Color(0xFFCCFBF1),
          onSecondaryContainer = Color(0xFF042F2E),
          tertiary = Color(0xFF4338CA),
          onTertiary = Color.White,
          tertiaryContainer = Color(0xFFE0E7FF),
          onTertiaryContainer = Color(0xFF1E1B4B),
          background = Color(0xFFF5F9FC),
          onBackground = Color(0xFF101C24),
          surface = Color(0xFFF5F9FC),
          onSurface = Color(0xFF101C24),
          surfaceVariant = Color(0xFFDCE6EE),
          onSurfaceVariant = Color(0xFF42505C),
          surfaceContainerLowest = Color.White,
          surfaceContainerLow = Color(0xFFEEF5FA),
          surfaceContainer = Color(0xFFE6EFF6),
          surfaceContainerHigh = Color(0xFFDDE8F1),
          surfaceContainerHighest = Color(0xFFD3E0EB),
          outline = Color(0xFF6E7D8A),
          outlineVariant = Color(0xFFC1CDD8),
          error = LightError,
          onError = LightOnError,
          errorContainer = LightErrorContainer,
          onErrorContainer = LightOnErrorContainer,
        )

      ColorThemePreset.INDIGO ->
        lightColorScheme(
          primary = Color(0xFF4F46E5),
          onPrimary = Color.White,
          primaryContainer = Color(0xFFE0E7FF),
          onPrimaryContainer = Color(0xFF1E1B4B),
          secondary = Color(0xFF0D9488),
          onSecondary = Color.White,
          secondaryContainer = Color(0xFFCCFBF1),
          onSecondaryContainer = Color(0xFF042F2E),
          tertiary = Color(0xFF9333EA),
          onTertiary = Color.White,
          tertiaryContainer = Color(0xFFF3E8FF),
          onTertiaryContainer = Color(0xFF3B0764),
          background = Color(0xFFF7F7FC),
          onBackground = Color(0xFF151624),
          surface = Color(0xFFF7F7FC),
          onSurface = Color(0xFF151624),
          surfaceVariant = Color(0xFFE2E2F0),
          onSurfaceVariant = Color(0xFF46475C),
          surfaceContainerLowest = Color.White,
          surfaceContainerLow = Color(0xFFF1F1F9),
          surfaceContainer = Color(0xFFE9EAF5),
          surfaceContainerHigh = Color(0xFFE0E2F0),
          surfaceContainerHighest = Color(0xFFD7D9EA),
          outline = Color(0xFF73758C),
          outlineVariant = Color(0xFFC5C6D9),
          error = LightError,
          onError = LightOnError,
          errorContainer = LightErrorContainer,
          onErrorContainer = LightOnErrorContainer,
        )

      ColorThemePreset.AMBER ->
        lightColorScheme(
          primary = Color(0xFFB45309),
          onPrimary = Color.White,
          primaryContainer = Color(0xFFFEF3C7),
          onPrimaryContainer = Color(0xFF451A03),
          secondary = Color(0xFF0F766E),
          onSecondary = Color.White,
          secondaryContainer = Color(0xFFCCFBF1),
          onSecondaryContainer = Color(0xFF042F2E),
          tertiary = Color(0xFF9F1239),
          onTertiary = Color.White,
          tertiaryContainer = Color(0xFFFFE4E6),
          onTertiaryContainer = Color(0xFF4C0519),
          background = Color(0xFFFCF9F5),
          onBackground = Color(0xFF211B13),
          surface = Color(0xFFFCF9F5),
          onSurface = Color(0xFF211B13),
          surfaceVariant = Color(0xFFECE3D7),
          onSurfaceVariant = Color(0xFF574D40),
          surfaceContainerLowest = Color.White,
          surfaceContainerLow = Color(0xFFF8F2EA),
          surfaceContainer = Color(0xFFF2EAE0),
          surfaceContainerHigh = Color(0xFFEBE1D5),
          surfaceContainerHighest = Color(0xFFE3D7C8),
          outline = Color(0xFF837666),
          outlineVariant = Color(0xFFD2C7B8),
          error = LightError,
          onError = LightOnError,
          errorContainer = LightErrorContainer,
          onErrorContainer = LightOnErrorContainer,
        )

      ColorThemePreset.CRIMSON ->
        lightColorScheme(
          primary = Color(0xFFBE123C),
          onPrimary = Color.White,
          primaryContainer = Color(0xFFFFE4E6),
          onPrimaryContainer = Color(0xFF4C0519),
          secondary = Color(0xFF1D4ED8),
          onSecondary = Color.White,
          secondaryContainer = Color(0xFFDBEAFE),
          onSecondaryContainer = Color(0xFF1E3A8A),
          tertiary = Color(0xFFB45309),
          onTertiary = Color.White,
          tertiaryContainer = Color(0xFFFEF3C7),
          onTertiaryContainer = Color(0xFF451A03),
          background = Color(0xFFFCF6F7),
          onBackground = Color(0xFF221417),
          surface = Color(0xFFFCF6F7),
          onSurface = Color(0xFF221417),
          surfaceVariant = Color(0xFFEDE0E3),
          onSurfaceVariant = Color(0xFF59464B),
          surfaceContainerLowest = Color.White,
          surfaceContainerLow = Color(0xFFF8EFF1),
          surfaceContainer = Color(0xFFF2E6E9),
          surfaceContainerHigh = Color(0xFFEBDCDE),
          surfaceContainerHighest = Color(0xFFE3D1D5),
          outline = Color(0xFF856F74),
          outlineVariant = Color(0xFFD4C1C5),
          error = LightError,
          onError = LightOnError,
          errorContainer = LightErrorContainer,
          onErrorContainer = LightOnErrorContainer,
        )
    }
  } else {
    when (preset) {
      ColorThemePreset.DYNAMIC,
      ColorThemePreset.PURPLE ->
        darkColorScheme(
          primary = Color(0xFFC49BFF),
          onPrimary = Color(0xFF33007D),
          primaryContainer = Color(0xFF4E1AB8),
          onPrimaryContainer = Color(0xFFEDE4FF),
          secondary = Color(0xFFA9B2FF),
          onSecondary = Color(0xFF17195E),
          secondaryContainer = Color(0xFF2D258C),
          onSecondaryContainer = Color(0xFFE0DFFF),
          tertiary = Color(0xFFECD074),
          onTertiary = Color(0xFF3B2B00),
          tertiaryContainer = Color(0xFF5A4300),
          onTertiaryContainer = Color(0xFFFFEBB5),
          background = Color(0xFF0E1019),
          onBackground = Color(0xFFE9E7F2),
          surface = Color(0xFF0E1019),
          onSurface = Color(0xFFE9E7F2),
          surfaceVariant = Color(0xFF3E3B4E),
          onSurfaceVariant = Color(0xFFC4BFD4),
          surfaceContainerLowest = Color(0xFF090B12),
          surfaceContainerLow = Color(0xFF141724),
          surfaceContainer = Color(0xFF1A1E2E),
          surfaceContainerHigh = Color(0xFF24283B),
          surfaceContainerHighest = Color(0xFF2E3348),
          outline = Color(0xFF8C879E),
          outlineVariant = Color(0xFF3E3B4E),
          error = DarkError,
          onError = DarkOnError,
          errorContainer = DarkErrorContainer,
          onErrorContainer = DarkOnErrorContainer,
        )

      ColorThemePreset.EMERALD ->
        darkColorScheme(
          primary = Color(0xFF5CE0A8),
          onPrimary = Color(0xFF003824),
          primaryContainer = Color(0xFF005136),
          onPrimaryContainer = Color(0xFFA7F3D0),
          secondary = Color(0xFFA6C8FF),
          onSecondary = Color(0xFF0A2E5E),
          secondaryContainer = Color(0xFF1D4173),
          onSecondaryContainer = Color(0xFFD6E3FF),
          tertiary = Color(0xFFF6BE5B),
          onTertiary = Color(0xFF4A2800),
          tertiaryContainer = Color(0xFF693C00),
          onTertiaryContainer = Color(0xFFFFDDB7),
          background = Color(0xFF0B110E),
          onBackground = Color(0xFFE1EAE4),
          surface = Color(0xFF0B110E),
          onSurface = Color(0xFFE1EAE4),
          surfaceVariant = Color(0xFF3A463F),
          onSurfaceVariant = Color(0xFFB5C1B9),
          surfaceContainerLowest = Color(0xFF070C09),
          surfaceContainerLow = Color(0xFF121915),
          surfaceContainer = Color(0xFF17201C),
          surfaceContainerHigh = Color(0xFF202B26),
          surfaceContainerHighest = Color(0xFF2A3630),
          outline = Color(0xFF818D86),
          outlineVariant = Color(0xFF39453E),
          error = DarkError,
          onError = DarkOnError,
          errorContainer = DarkErrorContainer,
          onErrorContainer = DarkOnErrorContainer,
        )

      ColorThemePreset.OCEAN ->
        darkColorScheme(
          primary = Color(0xFF56CCF2),
          onPrimary = Color(0xFF003349),
          primaryContainer = Color(0xFF004C6D),
          onPrimaryContainer = Color(0xFFCBE9FF),
          secondary = Color(0xFF5EEAD4),
          onSecondary = Color(0xFF003731),
          secondaryContainer = Color(0xFF0A4F48),
          onSecondaryContainer = Color(0xFFCCFBF1),
          tertiary = Color(0xFFA5B4FC),
          onTertiary = Color(0xFF1E1B4B),
          tertiaryContainer = Color(0xFF312E81),
          onTertiaryContainer = Color(0xFFE0E7FF),
          background = DarkBackground,
          onBackground = DarkOnBackground,
          surface = DarkSurface,
          onSurface = DarkOnSurface,
          surfaceVariant = DarkSurfaceVariant,
          onSurfaceVariant = DarkOnSurfaceVariant,
          surfaceContainerLowest = DarkSurfaceContainerLowest,
          surfaceContainerLow = DarkSurfaceContainerLow,
          surfaceContainer = DarkSurfaceContainer,
          surfaceContainerHigh = DarkSurfaceContainerHigh,
          surfaceContainerHighest = DarkSurfaceContainerHighest,
          outline = DarkOutline,
          outlineVariant = DarkOutlineVariant,
          error = DarkError,
          onError = DarkOnError,
          errorContainer = DarkErrorContainer,
          onErrorContainer = DarkOnErrorContainer,
        )

      ColorThemePreset.INDIGO ->
        darkColorScheme(
          primary = Color(0xFFA5B4FC),
          onPrimary = Color(0xFF1E1B4B),
          primaryContainer = Color(0xFF3730A3),
          onPrimaryContainer = Color(0xFFE0E7FF),
          secondary = Color(0xFF5EEAD4),
          onSecondary = Color(0xFF042F2E),
          secondaryContainer = Color(0xFF115E59),
          onSecondaryContainer = Color(0xFFCCFBF1),
          tertiary = Color(0xFFD8B4FE),
          onTertiary = Color(0xFF3B0764),
          tertiaryContainer = Color(0xFF581C87),
          onTertiaryContainer = Color(0xFFF3E8FF),
          background = Color(0xFF0C0C14),
          onBackground = Color(0xFFE5E6F2),
          surface = Color(0xFF0C0C14),
          onSurface = Color(0xFFE5E6F2),
          surfaceVariant = Color(0xFF3B3C4E),
          onSurfaceVariant = Color(0xFFB9BACD),
          surfaceContainerLowest = Color(0xFF07070D),
          surfaceContainerLow = Color(0xFF141521),
          surfaceContainer = Color(0xFF1A1C2B),
          surfaceContainerHigh = Color(0xFF242638),
          surfaceContainerHighest = Color(0xFF2E3145),
          outline = Color(0xFF838599),
          outlineVariant = Color(0xFF3A3C4F),
          error = DarkError,
          onError = DarkOnError,
          errorContainer = DarkErrorContainer,
          onErrorContainer = DarkOnErrorContainer,
        )

      ColorThemePreset.AMBER ->
        darkColorScheme(
          primary = Color(0xFFFBBF24),
          onPrimary = Color(0xFF422006),
          primaryContainer = Color(0xFF78350F),
          onPrimaryContainer = Color(0xFFFEF3C7),
          secondary = Color(0xFF5EEAD4),
          onSecondary = Color(0xFF042F2E),
          secondaryContainer = Color(0xFF115E59),
          onSecondaryContainer = Color(0xFFCCFBF1),
          tertiary = Color(0xFFFDA4AF),
          onTertiary = Color(0xFF4C0519),
          tertiaryContainer = Color(0xFF881337),
          onTertiaryContainer = Color(0xFFFFE4E6),
          background = Color(0xFF120E09),
          onBackground = Color(0xFFEDE4D8),
          surface = Color(0xFF120E09),
          onSurface = Color(0xFFEDE4D8),
          surfaceVariant = Color(0xFF493F34),
          onSurfaceVariant = Color(0xFFC8BCA9),
          surfaceContainerLowest = Color(0xFF0B0805),
          surfaceContainerLow = Color(0xFF1A150F),
          surfaceContainer = Color(0xFF221C15),
          surfaceContainerHigh = Color(0xFF2C251C),
          surfaceContainerHighest = Color(0xFF372F24),
          outline = Color(0xFF918373),
          outlineVariant = Color(0xFF483E33),
          error = DarkError,
          onError = DarkOnError,
          errorContainer = DarkErrorContainer,
          onErrorContainer = DarkOnErrorContainer,
        )

      ColorThemePreset.CRIMSON ->
        darkColorScheme(
          primary = Color(0xFFFB7185),
          onPrimary = Color(0xFF4C0519),
          primaryContainer = Color(0xFF881337),
          onPrimaryContainer = Color(0xFFFFE4E6),
          secondary = Color(0xFF93C5FD),
          onSecondary = Color(0xFF1E3A8A),
          secondaryContainer = Color(0xFF1E40AF),
          onSecondaryContainer = Color(0xFFDBEAFE),
          tertiary = Color(0xFFFCD34D),
          onTertiary = Color(0xFF451A03),
          tertiaryContainer = Color(0xFF78350F),
          onTertiaryContainer = Color(0xFFFEF3C7),
          background = Color(0xFF140B0E),
          onBackground = Color(0xFFF0E2E5),
          surface = Color(0xFF140B0E),
          onSurface = Color(0xFFF0E2E5),
          surfaceVariant = Color(0xFF4B393E),
          onSurfaceVariant = Color(0xFFCAB6BC),
          surfaceContainerLowest = Color(0xFF0C0608),
          surfaceContainerLow = Color(0xFF1C1115),
          surfaceContainer = Color(0xFF24171C),
          surfaceContainerHigh = Color(0xFF2F2026),
          surfaceContainerHighest = Color(0xFF3B2930),
          outline = Color(0xFF947D84),
          outlineVariant = Color(0xFF4A383E),
          error = DarkError,
          onError = DarkOnError,
          errorContainer = DarkErrorContainer,
          onErrorContainer = DarkOnErrorContainer,
        )
    }
  }
}

fun financialColorsForPreset(
  preset: ColorThemePreset,
  isDark: Boolean,
  activeScheme: ColorScheme? = null,
): FinancialColors {
  val base = if (isDark) DarkFinancialColors else LightFinancialColors
  if (preset == ColorThemePreset.DYNAMIC && activeScheme != null) {
    val heroStart =
      if (isDark) lerp(activeScheme.primaryContainer, Color(0xFF060A0E), 0.56f)
      else lerp(activeScheme.primary, Color(0xFF0A1412), 0.52f)
    val heroEnd =
      if (isDark) lerp(activeScheme.secondaryContainer, Color(0xFF0A1218), 0.44f)
      else lerp(lerp(activeScheme.primary, activeScheme.tertiary, 0.25f), Color(0xFF0E1B1A), 0.34f)
    return base.copy(
      heroStart = heroStart,
      heroEnd = heroEnd,
      navBarContainer = activeScheme.surfaceContainerHigh,
      chartPalette =
        listOf(
          activeScheme.primary,
          activeScheme.secondary,
          activeScheme.tertiary,
          base.chartPalette[0],
          base.chartPalette[1],
          base.chartPalette[2],
          base.chartPalette[3],
        ),
    )
  }
  val (heroStart, heroEnd) =
    when (preset) {
      ColorThemePreset.DYNAMIC,
      ColorThemePreset.PURPLE ->
        if (isDark) Color(0xFF1A174D) to Color(0xFF4D21A8)
        else Color(0xFF2D258C) to Color(0xFF7129E6)
      ColorThemePreset.EMERALD ->
        if (isDark) Color(0xFF103026) to Color(0xFF174738)
        else Color(0xFF0B3D2E) to Color(0xFF145C46)
      ColorThemePreset.OCEAN ->
        if (isDark) Color(0xFF0C2840) to Color(0xFF134168)
        else Color(0xFF0A3459) to Color(0xFF0369A1)
      ColorThemePreset.INDIGO ->
        if (isDark) Color(0xFF1C1A46) to Color(0xFF2E2A72)
        else Color(0xFF25206A) to Color(0xFF4338CA)
      ColorThemePreset.AMBER ->
        if (isDark) Color(0xFF33200B) to Color(0xFF523310)
        else Color(0xFF542805) to Color(0xFF92400E)
      ColorThemePreset.CRIMSON ->
        if (isDark) Color(0xFF3A101E) to Color(0xFF5E1930)
        else Color(0xFF590D22) to Color(0xFF9F1239)
    }
  val navBarContainer =
    when (preset) {
      ColorThemePreset.DYNAMIC,
      ColorThemePreset.PURPLE -> if (isDark) Color(0xFF191B2C) else Color(0xFFEDE7FA)
      ColorThemePreset.EMERALD -> if (isDark) Color(0xFF0F261E) else Color(0xFFDCF2E7)
      ColorThemePreset.OCEAN -> if (isDark) Color(0xFF0E2236) else Color(0xFFDDF0FC)
      ColorThemePreset.INDIGO -> if (isDark) Color(0xFF181A3A) else Color(0xFFE7E8FD)
      ColorThemePreset.AMBER -> if (isDark) Color(0xFF2B1D0D) else Color(0xFFFAECD5)
      ColorThemePreset.CRIMSON -> if (isDark) Color(0xFF2D121B) else Color(0xFFFCE5EA)
    }
  return base.copy(heroStart = heroStart, heroEnd = heroEnd, navBarContainer = navBarContainer)
}

val LocalFinancialColors = staticCompositionLocalOf { LightFinancialColors }
