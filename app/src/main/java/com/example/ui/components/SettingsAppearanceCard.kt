package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.launcher.LauncherIconManager
import com.example.launcher.LauncherIdentityOption
import com.example.model.AppThemeStyle
import com.example.model.ColorThemePreset
import com.example.model.FontPreset
import com.example.model.NavbarStyle
import com.example.model.ThemeMode
import com.example.model.UserPortfolioSettings
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.displayFontForPreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAppearanceCard(
  settings: UserPortfolioSettings,
  selectedLauncherIcon: String = LauncherIconManager.DEFAULT_ID,
  customAppName: String = "LedgeX",
  isDevUnlocked: Boolean = false,
  onApplyLauncherIcon: (String) -> Unit = {},
  hideBarsOnScroll: Boolean = false,
  onHideBarsOnScrollChange: (Boolean) -> Unit = {},
  onThemeModeChange: (ThemeMode) -> Unit,
  onColorThemeChange: (ColorThemePreset) -> Unit,
  onFontPresetChange: (FontPreset) -> Unit,
  onNavbarStyleChange: (NavbarStyle) -> Unit,
  modifier: Modifier = Modifier,
) {
  val normalizedCurrentIcon = remember(selectedLauncherIcon) {
    LauncherIconManager.normalizePresetId(selectedLauncherIcon)
  }
  var pendingStockIcon by remember(normalizedCurrentIcon) {
    mutableStateOf(normalizedCurrentIcon)
  }
  var iconAppliedFeedback by remember { mutableStateOf<String?>(null) }

  AppCard(
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    materialShape = RoundedCornerShape(24.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Appearance & Theme Sync",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Sync automatically with your device theme or force Light / Dark Material 3 mode.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        ThemeMode.entries.forEachIndexed { idx, mode ->
          val icon =
            when (mode) {
              ThemeMode.SYSTEM -> Icons.Rounded.PhoneAndroid
              ThemeMode.LIGHT -> Icons.Rounded.LightMode
              ThemeMode.DARK -> Icons.Rounded.DarkMode
            }
          SegmentedButton(
            selected = settings.resolvedThemeMode == mode,
            onClick = { onThemeModeChange(mode) },
            shape =
              SegmentedButtonDefaults.itemShape(
                index = idx,
                count = ThemeMode.entries.size,
              ),
            icon = {
              Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
          ) {
            Text(mode.label, maxLines = 1)
          }
        }
      }

      AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant)

      Text(
        text = "Color Theme",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = "Choose Dynamic (Material You wallpaper colors) or a curated accent palette.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ColorThemePreset.entries.forEach { preset ->
          val selected = settings.resolvedColorTheme == preset
          val isDynamic = preset == ColorThemePreset.DYNAMIC
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier =
              Modifier.clip(adaptiveShape(14.dp, fluentCorner = 6.dp))
                .adaptiveClickable { onColorThemeChange(preset) }
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .testTag("color_theme_${preset.name.lowercase()}"),
          ) {
            Surface(
              shape = CircleShape,
              color = if (isDynamic) MaterialTheme.colorScheme.primary else Color(preset.previewHex),
              border =
                if (selected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.size(46.dp),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  if (isDynamic) {
                    Modifier.background(
                      Brush.sweepGradient(
                        colors =
                          listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary,
                            MaterialTheme.colorScheme.secondary,
                            MaterialTheme.colorScheme.primary,
                          )
                      )
                    )
                  } else Modifier,
              ) {
                if (selected) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "${preset.label} selected",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                  )
                } else if (isDynamic) {
                  Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Material You Dynamic",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
            Text(
              text = preset.label,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
              color =
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant)

      Text(
        text = "Expressive Font Style",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FontPreset.entries.forEach { preset ->
          val selected = settings.resolvedFontPreset == preset
          val previewFamily = displayFontForPreset(preset)
          val presetTint =
            if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHigh
          val presetContent =
            if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface
          AppCard(
            onClick = { onFontPresetChange(preset) },
            selected = selected,
            materialContainerColor = presetTint,
            materialContentColor = presetContent,
            materialBorder =
              if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
              else null,
            materialShape = RoundedCornerShape(18.dp),
            tintColor = presetTint,
            fluentCornerRadius = 6.dp,
            modifier = Modifier.testTag("font_preset_${preset.name.lowercase()}"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = "Aa 123",
                style =
                  MaterialTheme.typography.titleLarge.copy(
                    fontFamily = previewFamily,
                    fontWeight = FontWeight.Bold,
                  ),
              )
              Text(
                text = preset.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              )
              Text(
                text = preset.tagline,
                style = MaterialTheme.typography.labelSmall,
                color =
                  if (selected)
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant)

      Text(
        text = "Navigation Bar Style",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
      val availableNavbarStyles = remember { NavbarStyle.entries }

      Text(
        text = "Pick a docked bar or centered floating pill.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        availableNavbarStyles.forEach { style ->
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
            }
          val shortSubtitle =
            when (style) {
              NavbarStyle.NORMAL -> "Docked bar"
              NavbarStyle.FLOATING_PILL -> "Floating row"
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
            modifier =
              Modifier.weight(1f)
                .testTag("navbar_style_${style.name.lowercase()}"),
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
                contentAlignment = Alignment.BottomCenter,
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

      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Hide Navigation Bars While Scrolling",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = "Auto-hides top & bottom bars when scrolling down and restores on upward scroll or tab change.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        AppSwitch(
          checked = hideBarsOnScroll,
          onCheckedChange = onHideBarsOnScrollChange,
          modifier = Modifier.testTag("hide_bars_on_scroll_switch"),
        )
      }

      AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant)

      // Stock-Market Launcher Icon Switcher (Real Android Activity Aliases)
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "Launcher Icon Theme",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "Switch your Android home-screen app icon between custom stock-market emblems.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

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
          LauncherIconPreviewBadge(option = previewOption, sizeDp = 56)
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
              LauncherIconPreviewBadge(option = opt, sizeDp = 42)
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
          iconAppliedFeedback?.let { feedback ->
            AppCard(
              materialContainerColor = MaterialTheme.colorScheme.primaryContainer,
              materialShape = RoundedCornerShape(12.dp),
              tintColor = MaterialTheme.colorScheme.primaryContainer,
              fluentCornerRadius = 6.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = feedback,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              )
            }
          }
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
        Image(
          painter = painterResource(id = bgRes),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
      Image(
        painter = painterResource(id = option.foregroundRes),
        contentDescription = option.title,
        contentScale = ContentScale.Fit,
        modifier = Modifier.size((sizeDp * 0.78f).dp),
      )
    }
  }
}
