package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeStyle
import com.example.model.ChangelogCatalog
import com.example.ui.theme.designTokensFor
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
    val entries = ChangelogCatalog.entries("3.2")
    assertTrue(entries.isNotEmpty())
    assertEquals(6, entries.size)
    assertEquals("3.2", entries[0].version)
    assertTrue(entries[0].isMajorRelease)
    assertTrue(entries[0].highlights.size >= 3)
    assertEquals("3.1", entries[1].version)
    assertEquals("3.0", entries[2].version)
    assertEquals("2.9.0", entries[3].version)
    assertEquals("2.0.0", entries[4].version)
    assertEquals("1.0.0", entries[5].version)
  }
}
