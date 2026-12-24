package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.launcher.LauncherIconManager
import com.example.model.AppThemeStyle
import com.example.model.NavbarStyle
import com.example.model.UserPortfolioSettings
import com.example.ui.components.LauncherIconPreviewBadge
import com.example.ui.components.RoundLedgexLogo
import com.example.ui.components.SettingsAppearanceCard
import com.example.ui.components.SettingsHiddenOptionsCard
import com.example.ui.theme.LedgexTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class SettingsUiRegressionTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun settingsAppearanceCard_showsNavbarSelectorAlwaysAndInvokesCallback() {
    var selectedNavbar: NavbarStyle? = null
    composeTestRule.setContent {
      LedgexTheme {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          SettingsAppearanceCard(
            settings = UserPortfolioSettings(navbarStyle = NavbarStyle.NORMAL.name),
            onThemeModeChange = {},
            onColorThemeChange = {},
            onFontPresetChange = {},
            onNavbarStyleChange = { selectedNavbar = it },
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("navbar_style_normal").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("navbar_style_floating_pill").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("navbar_style_vertical_pill").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("navbar_style_floating_pill").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(NavbarStyle.FLOATING_PILL, selectedNavbar)

    composeTestRule.onNodeWithTag("navbar_style_vertical_pill").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(NavbarStyle.VERTICAL_PILL, selectedNavbar)
  }

  @Test
  fun settingsHiddenOptionsCard_rendersWithoutDrawableCrash() {
    composeTestRule.setContent {
      LedgexTheme {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          SettingsHiddenOptionsCard(
            selectedThemeStyle = AppThemeStyle.MATERIAL,
            onThemeStyleChange = {},
            selectedLauncherIcon = LauncherIconManager.DEFAULT_ID,
            customAppName = "LedgeX",
            onApplyLauncherIcon = {},
            onApplyIdentity = { _, _ -> },
            onRestoreOriginal = {},
            onLockHiddenSettings = {},
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("settings_hidden_options_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("launcher_icon_live_preview").assertExists()
    composeTestRule.onNodeWithTag("launcher_icon_preset_default").assertExists()
    composeTestRule.onNodeWithTag("launcher_icon_preset_dark_logo").assertExists()
    composeTestRule.onNodeWithTag("launcher_icon_preset_komi_retro").assertExists()
  }

  @Test
  fun allLauncherIconsAndRoundLogos_renderSafelyWithPainterResource() {
    composeTestRule.setContent {
      LedgexTheme {
        Column {
          LauncherIconManager.allOptions.forEach { option ->
            LauncherIconPreviewBadge(option = option, sizeDp = 40)
          }
          RoundLedgexLogo(iconPreset = LauncherIconManager.DEFAULT_ID)
          RoundLedgexLogo(iconPreset = "dark_logo")
          RoundLedgexLogo(iconPreset = "komi_retro")
        }
      }
    }
    composeTestRule.waitForIdle()
  }
}
