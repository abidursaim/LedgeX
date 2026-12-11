package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.launcher.LauncherIconManager
import com.example.launcher.LauncherIdentityOption
import com.example.model.AppThemeStyle
import com.example.model.NavbarStyle
import com.example.model.UserPortfolioSettings
import com.example.ui.theme.LocalDesignTokens

@Composable
fun SettingsWidgetPrivacyCard(
  globalPrivacyEnabled: Boolean,
  onGlobalPrivacyChange: (Boolean) -> Unit,
  onResetWidgetsHidden: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AppCard(
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    materialShape = RoundedCornerShape(24.dp),
    modifier = modifier.fillMaxWidth().testTag("settings_widget_privacy_card"),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Widgets,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Home-Screen Widgets & Privacy",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "All LedgeX widgets hide balances by default until you tap their corner eye toggle.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Global Widget Privacy Mode",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text =
              if (globalPrivacyEnabled) "Forced hidden: all widgets stay masked even if tapped."
              else "Allowed: each widget can reveal or hide independently via its eye icon.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        AppSwitch(
          checked = globalPrivacyEnabled,
          onCheckedChange = onGlobalPrivacyChange,
          modifier = Modifier.testTag("global_widget_privacy_switch"),
        )
      }

      AppCard(
        materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        materialShape = RoundedCornerShape(14.dp),
        fluentCornerRadius = 6.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "Available System Picker Widgets",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text =
              "• Total Holdings (1×2)  • Unrealized P/L (1×2)\n• Total Equity (1×2)  • Portfolio Graph (3×2)  • Holdings List (2×2)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      AppOutlinedButton(
        onClick = onResetWidgetsHidden,
        materialShape = RoundedCornerShape(100.dp),
        modifier = Modifier.fillMaxWidth().testTag("mask_all_widgets_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.VisibilityOff,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Mask All Widgets Immediately")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsHiddenOptionsCard(
  selectedThemeStyle: AppThemeStyle,
  onThemeStyleChange: (AppThemeStyle) -> Unit,
  settings: UserPortfolioSettings,
  onNavbarStyleChange: (NavbarStyle) -> Unit,
  selectedLauncherIcon: String,
  customAppName: String,
  onApplyLauncherIcon: (String) -> Unit,
  onApplyIdentity: (id: String, inAppName: String) -> Unit,
  onRestoreOriginal: () -> Unit,
  onLockHiddenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val normalizedCurrentIcon = remember(selectedLauncherIcon) {
    LauncherIconManager.normalizePresetId(selectedLauncherIcon)
  }
  var pendingStockIcon by remember(normalizedCurrentIcon) {
    mutableStateOf(normalizedCurrentIcon)
  }
  var iconAppliedFeedback by remember { mutableStateOf<String?>(null) }

  val normalizedId = remember(selectedLauncherIcon) {
    LauncherIconManager.normalizePresetId(selectedLauncherIcon)
  }
  var pendingIdentityId by remember(normalizedId) {
    mutableStateOf(
      if (LauncherIconManager.disguiseOptions.any { it.id == normalizedId }) normalizedId
      else LauncherIconManager.disguiseOptions.first().id
    )
  }
  val chosenDisguise = remember(pendingIdentityId) {
    LauncherIconManager.findOption(pendingIdentityId)
  }
  var editingInAppName by remember(customAppName) { mutableStateOf(customAppName) }
  var disguiseFeedback by remember { mutableStateOf<String?>(null) }

  AppCard(
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    materialShape = RoundedCornerShape(24.dp),
    materialBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    modifier = modifier.fillMaxWidth().testTag("settings_hidden_options_card"),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "Unlocked Developer & Customization Options",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Secret options discovered: Interface Themes, Navigation Bar Styles, Icon Themes, and App Disguise.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant)

      // 1. Interface Theme Selector
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Interface Theme Style",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Switch between Material 3, Windows 11 Fluent, and Komi Retro.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          AppThemeStyle.entries.forEach { style ->
            val isSelected = selectedThemeStyle == style
            val optionTint =
              if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
              else MaterialTheme.colorScheme.surfaceContainerHigh
            val optionContent =
              if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurface
            val previewCorner =
              when (style) {
                AppThemeStyle.MATERIAL -> 12.dp
                AppThemeStyle.FLUENT -> 5.dp
                AppThemeStyle.KOMI -> 2.dp
              }
            val previewBorder =
              when (style) {
                AppThemeStyle.MATERIAL -> null
                AppThemeStyle.FLUENT -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                AppThemeStyle.KOMI -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
              }
            AppCard(
              onClick = { onThemeStyleChange(style) },
              selected = isSelected,
              materialContainerColor = optionTint,
              materialContentColor = optionContent,
              materialShape = RoundedCornerShape(16.dp),
              materialBorder =
                BorderStroke(
                  width = if (isSelected) 1.5.dp else 1.dp,
                  color =
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                ),
              tintColor = optionTint,
              fluentCornerRadius = 6.dp,
              modifier = Modifier.fillMaxWidth().testTag("theme_style_${style.name.lowercase()}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                RadioButton(
                  selected = isSelected,
                  onClick = { onThemeStyleChange(style) },
                )
                Surface(
                  color =
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                  shape = RoundedCornerShape(previewCorner),
                  border = previewBorder,
                  modifier = Modifier.size(30.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text =
                        when (style) {
                          AppThemeStyle.MATERIAL -> "M3"
                          AppThemeStyle.FLUENT -> "W11"
                          AppThemeStyle.KOMI -> "KR"
                        },
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color =
                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = style.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                  )
                  Text(
                    text = style.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant)

      // 2. Navigation Bar Style (including Horizontal Right Pill)
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Navigation Bar Style",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Pick a docked bar, centered floating pill, or horizontal right pill.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          NavbarStyle.entries.forEach { style ->
            val selected = settings.resolvedNavbarStyle == style
            val cardBg by
              animateColorAsState(
                targetValue =
                  if (selected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceContainerHigh,
                label = "navbarCardBg",
              )
            val contentColor =
              if (selected) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurface

            val shortTitle =
              when (style) {
                NavbarStyle.NORMAL -> "Normal"
                NavbarStyle.FLOATING_PILL -> "Center Pill"
                NavbarStyle.VERTICAL_PILL -> "Right Pill"
              }
            val shortSubtitle =
              when (style) {
                NavbarStyle.NORMAL -> "Docked bar"
                NavbarStyle.FLOATING_PILL -> "Floating row"
                NavbarStyle.VERTICAL_PILL -> "Horizontal pill"
              }

            val isMaterial = LocalDesignTokens.current.style == AppThemeStyle.MATERIAL
            AppCard(
              onClick = { onNavbarStyleChange(style) },
              selected = selected,
              materialContainerColor = cardBg,
              materialContentColor = contentColor,
              materialShape = RoundedCornerShape(18.dp),
              materialBorder =
                if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
              tintColor = cardBg,
              fluentCornerRadius = 6.dp,
              modifier = Modifier.weight(1f).testTag("navbar_style_${style.name.lowercase()}"),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth()
                      .height(48.dp)
                      .clip(adaptiveShape(12.dp, fluentCorner = 4.dp))
                      .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f)),
                  contentAlignment = Alignment.Center,
                ) {
                  when (style) {
                    NavbarStyle.NORMAL -> {
                      Row(
                        modifier =
                          Modifier.fillMaxWidth()
                            .height(14.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        repeat(4) { idx ->
                          Box(
                            modifier =
                              Modifier.size(if (idx == 0) 7.dp else 4.dp)
                                .clip(CircleShape)
                                .background(
                                  if (idx == 0) MaterialTheme.colorScheme.primary
                                  else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                          )
                        }
                      }
                    }
                    NavbarStyle.FLOATING_PILL -> {
                      Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = adaptivePillShape(),
                        shadowElevation = if (isMaterial) 2.dp else 0.dp,
                        modifier =
                          Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            .height(14.dp)
                            .fillMaxWidth(),
                      ) {
                        Row(
                          horizontalArrangement = Arrangement.SpaceEvenly,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          repeat(4) { idx ->
                            Box(
                              modifier =
                                Modifier.width(if (idx == 0) 11.dp else 5.dp)
                                  .height(5.dp)
                                  .clip(CircleShape)
                                  .background(
                                    if (idx == 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                  )
                            )
                          }
                        }
                      }
                    }
                    NavbarStyle.VERTICAL_PILL -> {
                      Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = adaptivePillShape(),
                        shadowElevation = if (isMaterial) 2.dp else 0.dp,
                        modifier = Modifier.padding(horizontal = 6.dp).height(14.dp).fillMaxWidth(),
                      ) {
                        Row(
                          horizontalArrangement = Arrangement.SpaceEvenly,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          repeat(4) { idx ->
                            Box(
                              modifier =
                                Modifier.width(if (idx == 0) 9.dp else 4.dp)
                                  .height(5.dp)
                                  .clip(CircleShape)
                                  .background(
                                    if (idx == 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                  )
                            )
                          }
                        }
                      }
                    }
                  }
                }

                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  if (selected) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      modifier = Modifier.size(13.dp),
                    )
                  }
                  Text(
                    text = shortTitle,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                Text(
                  text = shortSubtitle,
                  style = MaterialTheme.typography.labelSmall,
                  color =
                    if (selected) contentColor.copy(alpha = 0.85f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }

      AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant)

      // 3. Launcher Icon Theme Switcher
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Launcher Icon Theme",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Switch your Android home-screen app icon between custom stock-market emblems.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val previewOption: LauncherIdentityOption =
          remember(pendingStockIcon) { LauncherIconManager.findOption(pendingStockIcon) }

        AppCard(
          materialContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
          materialShape = RoundedCornerShape(20.dp),
          materialBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
          tintColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth().testTag("launcher_icon_live_preview"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            LauncherIconPreviewBadge(option = previewOption, sizeDp = 52)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = previewOption.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  if (previewOption.isDisguise) "Disguise Active (${previewOption.launcherLabel})"
                  else "${previewOption.subtitle} • App label: ${customAppName.ifBlank { "LedgeX" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LauncherIconManager.stockIconOptions.forEach { opt ->
            val isSelected = pendingStockIcon == opt.id
            val optTint =
              if (isSelected) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceContainerHigh
            val optContent =
              if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurface
            AppCard(
              onClick = {
                pendingStockIcon = opt.id
                iconAppliedFeedback = null
              },
              selected = isSelected,
              materialContainerColor = optTint,
              materialContentColor = optContent,
              materialShape = RoundedCornerShape(16.dp),
              materialBorder =
                if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
              tintColor = optTint,
              fluentCornerRadius = 6.dp,
              modifier = Modifier.width(106.dp).testTag("launcher_icon_preset_${opt.id}"),
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                LauncherIconPreviewBadge(option = opt, sizeDp = 40)
                Text(
                  text = opt.title,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = opt.subtitle,
                  style = MaterialTheme.typography.labelSmall,
                  color =
                    if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        AppButton(
          onClick = {
            onApplyLauncherIcon(pendingStockIcon)
            val chosen = LauncherIconManager.findOption(pendingStockIcon)
            iconAppliedFeedback =
              "Applied '${chosen.title}' launcher icon. Some launchers take a few seconds to refresh their icon cache."
          },
          materialShape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("apply_launcher_icon_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Apply Launcher Icon", fontWeight = FontWeight.Bold)
        }

        AnimatedVisibility(visible = iconAppliedFeedback != null) {
          iconAppliedFeedback?.let { feedbackMsg ->
            AppCard(
              materialContainerColor = MaterialTheme.colorScheme.primaryContainer,
              materialShape = RoundedCornerShape(12.dp),
              tintColor = MaterialTheme.colorScheme.primaryContainer,
              fluentCornerRadius = 6.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = feedbackMsg,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              )
            }
          }
        }
      }

      AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant)

      // 4. App Disguise & Custom Title
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "App Disguise & Custom Title",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Disguise LedgeX on your home screen using an alternative utility icon & launcher name.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AppCard(
          materialContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
          materialShape = RoundedCornerShape(18.dp),
          tintColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            LauncherIconPreviewBadge(option = chosenDisguise, sizeDp = 52)
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = chosenDisguise.launcherLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "${chosenDisguise.subtitle} • Launcher Alias Active on Apply",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LauncherIconManager.disguiseOptions.forEach { option ->
            val selected = pendingIdentityId == option.id
            val optTint =
              if (selected) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceContainerHigh
            val optContent =
              if (selected) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurface
            AppCard(
              onClick = {
                pendingIdentityId = option.id
                editingInAppName = option.launcherLabel
                disguiseFeedback = null
              },
              selected = selected,
              materialContainerColor = optTint,
              materialContentColor = optContent,
              materialShape = RoundedCornerShape(16.dp),
              materialBorder =
                if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
              tintColor = optTint,
              fluentCornerRadius = 6.dp,
              modifier = Modifier.width(106.dp).testTag("disguise_preset_${option.id}"),
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                LauncherIconPreviewBadge(option = option, sizeDp = 40)
                Text(
                  text = option.title,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = option.subtitle,
                  style = MaterialTheme.typography.labelSmall,
                  color =
                    if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = editingInAppName,
          onValueChange = {
            editingInAppName = it.take(24)
            disguiseFeedback = null
          },
          label = { Text("In-App Top Bar Title") },
          singleLine = true,
          shape = adaptiveFieldShape(),
          modifier = Modifier.fillMaxWidth().testTag("disguise_inapp_name_input"),
        )

        AppButton(
          onClick = {
            val resolvedName = editingInAppName.trim().ifBlank { chosenDisguise.launcherLabel }
            onApplyIdentity(pendingIdentityId, resolvedName)
            disguiseFeedback = "Applied '${chosenDisguise.launcherLabel}' disguise identity."
          },
          materialShape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("apply_disguise_identity_button"),
        ) {
          Text("Apply Disguise Identity", fontWeight = FontWeight.Bold)
        }

        AppOutlinedButton(
          onClick = {
            editingInAppName = "LedgeX"
            onRestoreOriginal()
            disguiseFeedback = "Restored original LedgeX launcher icon & title."
          },
          materialShape = RoundedCornerShape(100.dp),
          modifier = Modifier.fillMaxWidth().testTag("restore_original_identity_button"),
        ) {
          Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Restore LedgeX", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        AnimatedVisibility(visible = disguiseFeedback != null) {
          disguiseFeedback?.let { msg ->
            AppCard(
              materialContainerColor = MaterialTheme.colorScheme.primaryContainer,
              materialShape = RoundedCornerShape(12.dp),
              tintColor = MaterialTheme.colorScheme.primaryContainer,
              fluentCornerRadius = 6.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              )
            }
          }
        }
      }

      AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

      AppTextButton(
        onClick = onLockHiddenSettings,
        modifier = Modifier.fillMaxWidth().testTag("lock_hidden_settings_button"),
      ) {
        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Hide Unlocked Developer Options", fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@Composable
fun LauncherIconPreviewBadge(
  option: LauncherIdentityOption,
  sizeDp: Int = 48,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = adaptiveShape((sizeDp * 0.28f).dp, fluentCorner = 6.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border =
      adaptiveContainerBorder(
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
      ),
    modifier = modifier.size(sizeDp.dp),
  ) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
      option.backgroundRes?.let { bgRes ->
        androidx.compose.foundation.Image(
          painter = androidx.compose.ui.res.painterResource(id = bgRes),
          contentDescription = null,
          contentScale = androidx.compose.ui.layout.ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      androidx.compose.foundation.Image(
        painter = androidx.compose.ui.res.painterResource(id = option.foregroundRes),
        contentDescription = option.title,
        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
        modifier = Modifier.size((sizeDp * 0.78f).dp),
      )
    }
  }
}

