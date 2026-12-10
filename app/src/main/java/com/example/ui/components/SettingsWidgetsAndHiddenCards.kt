package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.launcher.LauncherIconManager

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
            text = "All 4 LedgeX widgets hide balances by default until you tap their corner eye toggle.",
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
              "• Total Holdings (1×2)  • Unrealized P/L (1×2)\n• Total Equity (1×2)  • Holdings List (2×2)",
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

@Composable
fun SettingsHiddenOptionsCard(
  selectedIdentityId: String,
  customAppName: String,
  onApplyIdentity: (id: String, inAppName: String) -> Unit,
  onRestoreOriginal: () -> Unit,
  onLockHiddenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val normalizedId = remember(selectedIdentityId) {
    LauncherIconManager.normalizePresetId(selectedIdentityId)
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
  var feedback by remember { mutableStateOf<String?>(null) }

  AppCard(
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    materialShape = RoundedCornerShape(24.dp),
    materialBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    modifier = modifier.fillMaxWidth().testTag("settings_hidden_options_card"),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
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
      }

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
              feedback = null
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
          feedback = null
        },
        label = { Text("In-App Top Bar Title") },
        singleLine = true,
        shape = adaptiveFieldShape(),
        modifier = Modifier.fillMaxWidth().testTag("disguise_inapp_name_input"),
      )

      Text(
        text =
          "Android launcher note: home-screen app names must be predefined in app metadata (CalcPro, QuickNotes, SkyCast, StepTrack). Custom text here updates the in-app header only, and your phone launcher may take a few seconds to refresh.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      AppButton(
        onClick = {
          val resolvedName = editingInAppName.trim().ifBlank { chosenDisguise.launcherLabel }
          onApplyIdentity(pendingIdentityId, resolvedName)
          feedback = "Applied '${chosenDisguise.launcherLabel}' disguise identity."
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
          feedback = "Restored original LedgeX launcher icon & title."
        },
        materialShape = RoundedCornerShape(100.dp),
        modifier = Modifier.fillMaxWidth().testTag("restore_original_identity_button"),
      ) {
        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Restore LedgeX", maxLines = 1, overflow = TextOverflow.Ellipsis)
      }

      AnimatedVisibility(visible = feedback != null) {
        feedback?.let { msg ->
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

      AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    }
  }
}
