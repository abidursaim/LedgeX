package com.example.ui.components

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
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ColorThemePreset.entries.forEach { preset ->
          val selected = settings.resolvedColorTheme == preset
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
              color = Color(preset.previewHex),
              border =
                if (selected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface)
                else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier.size(44.dp),
            ) {
              if (selected) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "${preset.label} selected",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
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
        text = "Bottom Navigation Bar Style",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = "Pick a classic docked bar or a modern Google Photos-style floating pill.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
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
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              // Mini visual preview of Normal Dock vs Floating Pill
              Box(
                modifier =
                  Modifier.fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.7f)),
                contentAlignment = Alignment.BottomCenter,
              ) {
                if (style == NavbarStyle.NORMAL) {
                  Row(
                    modifier =
                      Modifier.fillMaxWidth()
                        .height(16.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    repeat(4) { idx ->
                      Box(
                        modifier =
                          Modifier.size(if (idx == 0) 8.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                              if (idx == 0) MaterialTheme.colorScheme.primary
                              else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                      )
                    }
                  }
                } else {
                  Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(100.dp),
                    shadowElevation = 2.dp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp).height(16.dp).fillMaxWidth(),
                  ) {
                    Row(
                      horizontalArrangement = Arrangement.SpaceEvenly,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      repeat(4) { idx ->
                        Box(
                          modifier =
                            Modifier.width(if (idx == 0) 14.dp else 6.dp)
                              .height(6.dp)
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

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                if (selected) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                  )
                }
                Text(
                  text = if (style == NavbarStyle.NORMAL) "Normal Dock" else "Modern Pill",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text =
                  if (style == NavbarStyle.NORMAL) "Classic full-width bar"
                  else "Google Photos floating capsule",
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
  }
}
