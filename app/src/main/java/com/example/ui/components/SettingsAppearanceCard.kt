package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ColorThemePreset
import com.example.model.FontPreset
import com.example.model.NavbarStyle
import com.example.model.ThemeMode
import com.example.model.UserPortfolioSettings
import com.example.ui.theme.displayFontForPreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAppearanceCard(
  settings: UserPortfolioSettings,
  showDevOptions: Boolean = false,
  selectedLauncherIcon: String = "default",
  onSelectLauncherIcon: (String) -> Unit = {},
  customAppName: String = "Ledgex",
  onCustomAppNameChange: (String) -> Unit = {},
  onApplyCustomIconAndName: (String, String) -> Unit = { _, _ -> },
  onThemeModeChange: (ThemeMode) -> Unit,
  onColorThemeChange: (ColorThemePreset) -> Unit,
  onFontPresetChange: (FontPreset) -> Unit,
  onNavbarStyleChange: (NavbarStyle) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(24.dp),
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
        text = "Sync automatically with your device theme or force Light / Dark Material 3 Expressive mode.",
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

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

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
              Modifier.clip(RoundedCornerShape(14.dp))
                .clickable { onColorThemeChange(preset) }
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

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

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
          Surface(
            color =
              if (selected) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor =
              if (selected) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurface,
            border =
              if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
              else null,
            shape = RoundedCornerShape(18.dp),
            modifier =
              Modifier.clip(RoundedCornerShape(18.dp))
                .clickable { onFontPresetChange(preset) }
                .testTag("font_preset_${preset.name.lowercase()}"),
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

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Text(
        text = "Navigation Bar Style",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = "Pick a docked bar, a bottom floating pill, or a right-hand vertical pill.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

       Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val visibleNavbarStyles =
          NavbarStyle.entries.filter { style ->
            style != NavbarStyle.VERTICAL_PILL || showDevOptions
          }
        visibleNavbarStyles.forEach { style ->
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
              NavbarStyle.FLOATING_PILL -> "Bottom Pill"
              NavbarStyle.VERTICAL_PILL -> "Right Pill"
            }
          val shortSubtitle =
            when (style) {
              NavbarStyle.NORMAL -> "Docked bar"
              NavbarStyle.FLOATING_PILL -> "Floating row"
              NavbarStyle.VERTICAL_PILL -> "Vertical edge"
            }

          Surface(
            color = cardBg,
            contentColor = contentColor,
            shape = RoundedCornerShape(18.dp),
            border =
              if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
              else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .clickable { onNavbarStyleChange(style) }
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
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f)),
                contentAlignment =
                  if (style == NavbarStyle.VERTICAL_PILL) Alignment.BottomEnd
                  else Alignment.BottomCenter,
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
                      shape = RoundedCornerShape(100.dp),
                      shadowElevation = 2.dp,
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
                      shape = RoundedCornerShape(100.dp),
                      shadowElevation = 2.dp,
                      modifier =
                        Modifier.padding(end = 5.dp, bottom = 4.dp, top = 4.dp)
                          .width(13.dp)
                          .height(38.dp),
                    ) {
                      Column(
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                      ) {
                        repeat(4) { idx ->
                          Box(
                            modifier =
                              Modifier.size(if (idx == 0) 6.dp else 4.dp)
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

      if (showDevOptions) {
        var editingIcon by remember(selectedLauncherIcon) { mutableStateOf(selectedLauncherIcon) }
        var editingName by remember(customAppName) { mutableStateOf(customAppName) }
        var isSavedFeedback by remember { mutableStateOf(false) }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Developer Options: Explosive Icons & Name",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "Customize your launcher theme icon and application display name.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(100.dp),
          ) {
            Text(
              text = "UNLOCKED",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }

        // Live Launcher Icon Preview Card
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
          modifier = Modifier.fillMaxWidth().testTag("launcher_icon_live_preview"),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "LAUNCHER ICON & NAME PREVIEW",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )

            val previewIconRes =
              when (editingIcon.lowercase().trim()) {
                "bull" -> R.drawable.ic_explosive_bull
                "rocket" -> R.drawable.ic_explosive_rocket
                "star" -> R.drawable.ic_explosive_star
                else -> R.drawable.ic_ledgex_monogram
              }

            Surface(
              shape = RoundedCornerShape(22.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
              shadowElevation = 6.dp,
              modifier = Modifier.size(80.dp),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.fillMaxSize()
                    .background(
                      Brush.linearGradient(
                        colors =
                          listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.secondaryContainer,
                          )
                      )
                    ),
              ) {
                Icon(
                  painter = painterResource(id = previewIconRes),
                  contentDescription = "Selected launcher icon preview",
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(52.dp),
                )
              }
            }

            Text(
              text = editingName.ifBlank { "Ledgex" },
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("launcher_preview_app_name"),
            )
          }
        }

        Text(
          text = "Select Explosive Launcher Icon",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )

        data class IconOption(val id: String, val title: String, val subtitle: String, val resId: Int)
        val iconOptions =
          listOf(
            IconOption("default", "Ledgex", "Monogram", R.drawable.ic_ledgex_monogram),
            IconOption("bull", "Neon Bull", "Explosive", R.drawable.ic_explosive_bull),
            IconOption("rocket", "Rocket", "Growth", R.drawable.ic_explosive_rocket),
            IconOption("star", "Golden Star", "Top Tier", R.drawable.ic_explosive_star),
          )

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          iconOptions.forEach { opt ->
            val isSelected = editingIcon.equals(opt.id, ignoreCase = true)
            Surface(
              color =
                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh,
              contentColor =
                if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurface,
              shape = RoundedCornerShape(16.dp),
              border =
                if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
              modifier =
                Modifier.width(108.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .clickable {
                    editingIcon = opt.id
                    isSavedFeedback = false
                  }
                  .testTag("launcher_icon_preset_${opt.id}"),
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Surface(
                  shape = CircleShape,
                  color =
                    if (isSelected) MaterialTheme.colorScheme.surface
                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                  modifier = Modifier.size(38.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      painter = painterResource(id = opt.resId),
                      contentDescription = opt.title,
                      tint =
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(24.dp),
                    )
                  }
                }
                Text(
                  text = opt.title,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = opt.subtitle,
                  style = MaterialTheme.typography.labelSmall,
                  color =
                    if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = editingName,
          onValueChange = {
            editingName = it.take(24)
            isSavedFeedback = false
          },
          label = { Text("App Display Name") },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("dev_app_name_input"),
        )

        Button(
          onClick = {
            val finalName = editingName.trim().ifBlank { "Ledgex" }
            editingName = finalName
            onApplyCustomIconAndName(editingIcon, finalName)
            onSelectLauncherIcon(editingIcon)
            onCustomAppNameChange(finalName)
            isSavedFeedback = true
          },
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("set_custom_icon_and_name_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Set App Name & Icon", fontWeight = FontWeight.Bold)
        }

        AnimatedVisibility(visible = isSavedFeedback) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Applied! Launcher icon set to '${editingIcon.uppercase()}' & name to '$editingName'.",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }
      }
    }
  }
}
