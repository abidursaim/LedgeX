package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeStyle
import com.example.model.ChangelogCatalog
import com.example.model.ColorThemePreset
import com.example.model.UserPortfolioSettings
import com.example.ui.theme.designTokensFor
import com.example.ui.theme.financialColorsForPreset
import com.example.ui.theme.schemeForPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveThemeTest {

  @Test
  fun appThemeStyle_defaultsToMaterialAndParsesSafely() {
    assertEquals(AppThemeStyle.MATERIAL, AppThemeStyle.fromRaw("unknown"))
    assertEquals(AppThemeStyle.MATERIAL, AppThemeStyle.fromRaw("IOS"))
    assertEquals(AppThemeStyle.FLUENT, AppThemeStyle.fromRaw("fluent"))
    assertEquals(AppThemeStyle.KOMI, AppThemeStyle.fromRaw("komi"))
    assertEquals(AppThemeStyle.KOMI, AppThemeStyle.fromRaw("COMI"))
  }

  @Test
  fun designTokensFor_matchesMaterialFluentAndKomiSpecs() {
    val materialTokens = designTokensFor(AppThemeStyle.MATERIAL, darkTheme = false)
    assertEquals(AppThemeStyle.MATERIAL, materialTokens.style)
    assertFalse(materialTokens.disableRipple)

    val fluentLight = designTokensFor(AppThemeStyle.FLUENT, darkTheme = false)
    assertEquals(AppThemeStyle.FLUENT, fluentLight.style)
    assertEquals(8.dp, fluentLight.cardCornerRadius)
    assertEquals(1.dp, fluentLight.cardBorderWidth)
    assertEquals(0.88f, fluentLight.cardSurfaceAlpha, 0.001f)
    assertEquals(0.85f, fluentLight.barSurfaceAlpha, 0.001f)
    assertEquals(listOf(Color(0x0F000000), Color(0x1F000000)), fluentLight.cardBorderGradientColors)

    val fluentDark = designTokensFor(AppThemeStyle.FLUENT, darkTheme = true)
    assertEquals(0.82f, fluentDark.cardSurfaceAlpha, 0.001f)
    assertEquals(listOf(Color(0x38FFFFFF), Color(0x0FFFFFFF)), fluentDark.cardBorderGradientColors)

    val komiLight = designTokensFor(AppThemeStyle.KOMI, darkTheme = false)
    assertEquals(AppThemeStyle.KOMI, komiLight.style)
    assertFalse(komiLight.disableRipple)
    assertEquals(2.dp, komiLight.cardCornerRadius)
    assertEquals(1.5.dp, komiLight.cardBorderWidth)
    assertEquals(3.dp, komiLight.hardShadowOffsetDp)
    assertEquals(Color(0xFF14120F), komiLight.solidBorderColor)
    assertEquals(Color(0xFF14120F), komiLight.hardShadowColor)

    val komiDark = designTokensFor(AppThemeStyle.KOMI, darkTheme = true)
    assertEquals(Color(0xFFE2E8F0), komiDark.solidBorderColor)
    assertEquals(Color(0xFF0091A8), komiDark.hardShadowColor)
    assertEquals(3.dp, komiDark.hardShadowOffsetDp)
  }

  @Test
  fun changelogCatalog_listsCurrentMajorReleaseFirst() {
    val entries = ChangelogCatalog.entries("4.3")
    assertTrue(entries.isNotEmpty())
    assertEquals(10, entries.size)
    assertEquals("4.3", entries[0].version)
    assertTrue(entries[0].isMinorRelease)
    assertTrue(entries[0].highlights.size >= 4)
    assertEquals("4.2", entries[1].version)
    assertEquals("4.1", entries[2].version)
    assertEquals("4.0", entries[3].version)
    assertTrue(entries[3].isMajorRelease)
    assertEquals("3.2", entries[4].version)
    assertEquals("3.1", entries[5].version)
    assertEquals("3.0", entries[6].version)
    assertEquals("2.9.0", entries[7].version)
    assertEquals("2.0.0", entries[8].version)
    assertEquals("1.0.0", entries[9].version)
    assertTrue(
      entries[0].highlights.any {
        it.description.contains("DSE", ignoreCase = true)
      }
    )
    assertTrue(
      entries[1].highlights.any {
        it.description.contains("AI Advisor", ignoreCase = true)
      }
    )
    assertTrue(
      entries[2].highlights.any {
        it.description.contains("Purple", ignoreCase = true)
      }
    )
  }

  @Test
  fun defaultOpeningColorTheme_isPurpleMatchingLxIcon() {
    val defaultSettings = UserPortfolioSettings()
    assertEquals(ColorThemePreset.PURPLE, defaultSettings.resolvedColorTheme)
    assertEquals(ColorThemePreset.PURPLE, ColorThemePreset.fromRaw(""))

    val lightScheme = schemeForPreset(ColorThemePreset.PURPLE, isDark = false)
    val darkScheme = schemeForPreset(ColorThemePreset.PURPLE, isDark = true)
    assertEquals(Color(0xFF6D28D9), lightScheme.primary)
    assertEquals(Color(0xFFC49BFF), darkScheme.primary)
    assertEquals(Color(0xFFECD074), darkScheme.tertiary)

    val lightFinancial = financialColorsForPreset(ColorThemePreset.PURPLE, isDark = false)
    val darkFinancial = financialColorsForPreset(ColorThemePreset.PURPLE, isDark = true)
    assertEquals(Color(0xFF2D258C), lightFinancial.heroStart)
    assertEquals(Color(0xFF7129E6), lightFinancial.heroEnd)
    assertEquals(Color(0xFF1A174D), darkFinancial.heroStart)
    assertEquals(Color(0xFF4D21A8), darkFinancial.heroEnd)
  }
}
