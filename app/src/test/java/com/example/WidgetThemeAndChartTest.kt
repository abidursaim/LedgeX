package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeStyle
import com.example.model.ColorThemePreset
import com.example.model.EquityChartStyle
import com.example.model.EquityPoint
import com.example.model.ThemeMode
import com.example.ui.theme.designTokensFor
import com.example.widget.WidgetPrivacyPolicy
import com.example.widget.WidgetThemeHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetThemeAndChartTest {

  @Test
  fun widgetThemeHelper_switchesContainerAndPillDrawablesWithThemeStyle() {
    val materialContainerLight =
      WidgetThemeHelper.containerDrawableFor(AppThemeStyle.MATERIAL, ThemeMode.LIGHT, dark = false)
    val fluentContainerLight =
      WidgetThemeHelper.containerDrawableFor(AppThemeStyle.FLUENT, ThemeMode.LIGHT, dark = false)
    val komiContainerLight =
      WidgetThemeHelper.containerDrawableFor(AppThemeStyle.KOMI, ThemeMode.LIGHT, dark = false)

    val materialContainerDark =
      WidgetThemeHelper.containerDrawableFor(AppThemeStyle.MATERIAL, ThemeMode.DARK, dark = true)
    val fluentContainerDark =
      WidgetThemeHelper.containerDrawableFor(AppThemeStyle.FLUENT, ThemeMode.DARK, dark = true)
    val komiContainerDark =
      WidgetThemeHelper.containerDrawableFor(AppThemeStyle.KOMI, ThemeMode.DARK, dark = true)

    assertEquals(R.drawable.widget_container_material_light, materialContainerLight)
    assertEquals(R.drawable.widget_container_fluent_light, fluentContainerLight)
    assertEquals(R.drawable.widget_container_komi_light, komiContainerLight)

    assertEquals(R.drawable.widget_container_material_dark, materialContainerDark)
    assertEquals(R.drawable.widget_container_fluent_dark, fluentContainerDark)
    assertEquals(R.drawable.widget_container_komi_dark, komiContainerDark)

    val materialPill =
      WidgetThemeHelper.pillDrawableFor(AppThemeStyle.MATERIAL, ThemeMode.LIGHT, dark = false)
    val fluentPill =
      WidgetThemeHelper.pillDrawableFor(AppThemeStyle.FLUENT, ThemeMode.LIGHT, dark = false)
    val komiPill =
      WidgetThemeHelper.pillDrawableFor(AppThemeStyle.KOMI, ThemeMode.LIGHT, dark = false)

    assertNotEquals(materialPill, fluentPill)
    assertNotEquals(fluentPill, komiPill)
    assertNotEquals(materialPill, komiPill)
  }

  @Test
  fun equityChartStyle_andFluentWinUiTokens_areConsistent() {
    assertEquals(EquityChartStyle.BAR, EquityChartStyle.fromRaw("bar"))
    assertEquals(EquityChartStyle.BAR, EquityChartStyle.fromRaw("BAR"))
    assertEquals(EquityChartStyle.LINE, EquityChartStyle.fromRaw("line"))
    assertEquals(EquityChartStyle.LINE, EquityChartStyle.fromRaw("unknown"))

    val point =
      EquityPoint(
        timestampMillis = 2000L,
        equity = 11500.0,
        netDeposits = 10000.0,
        cashBalance = 2000.0,
      )
    assertTrue(point.equity > point.netDeposits)

    val fluentLight = designTokensFor(AppThemeStyle.FLUENT, darkTheme = false)
    assertEquals(4.dp, fluentLight.borderRadiusMedium)
    assertEquals(6.dp, fluentLight.borderRadiusLarge)
    assertEquals(8.dp, fluentLight.borderRadiusXLarge)
    assertEquals(Color(0xFFE5E5E5), fluentLight.barDividerColor)

    val fluentDark = designTokensFor(AppThemeStyle.FLUENT, darkTheme = true)
    assertEquals(Color(0xFF3D3D3D), fluentDark.barDividerColor)
  }

  @Test
  fun widgetPrivacyPolicy_masksPortfolioAndChartValuesByDefault() {
    assertFalse(
      WidgetPrivacyPolicy.shouldRevealValues(
        isGlobalPrivacyEnabled = false,
        isIndividuallyRevealed = false,
      )
    )
    assertEquals(
      WidgetPrivacyPolicy.MASKED_VALUE,
      WidgetPrivacyPolicy.maskIfHidden(
        rawValue = "৳12,400.00",
        isGlobalPrivacyEnabled = true,
        isIndividuallyRevealed = true,
      ),
    )
    assertEquals(ColorThemePreset.PURPLE, ColorThemePreset.fromRaw("missing"))
  }
}
