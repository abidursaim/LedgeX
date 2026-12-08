package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.PortfolioAnalytics
import com.example.notification.MarketBriefNotificationManager
import java.util.Locale

@Composable
fun SettingsMarketBriefCard(
  analytics: PortfolioAnalytics,
  currencySymbol: String,
  customAppName: String,
  marketBriefEnabled: Boolean,
  marketBriefHour: Int,
  marketBriefMinute: Int,
  onScheduleChange: (Boolean, Int, Int) -> Unit,
  onPullMarketAndSendBriefNow: (onFinished: (Boolean, String) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var isPullingNow by remember { mutableStateOf(false) }
  var statusMessage by remember { mutableStateOf<String?>(null) }

  var currentHour by remember(marketBriefHour) { mutableIntStateOf(marketBriefHour.coerceIn(0, 23)) }
  var currentMinute by remember(marketBriefMinute) { mutableIntStateOf(marketBriefMinute.coerceIn(0, 59)) }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
      if (isGranted) {
        onScheduleChange(true, currentHour, currentMinute)
        statusMessage = "Notification permission granted. Daily brief active!"
      } else {
        onScheduleChange(false, currentHour, currentMinute)
        statusMessage = "Notification permission denied. Enable in Settings."
      }
    }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(24.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = CircleShape,
            modifier = Modifier.size(40.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
              )
            }
          }
          Column {
            Text(
              text = "Market Sync & P/L Brief",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Pulls web market DB & notifies your holdings P/L",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Switch(
          checked = marketBriefEnabled,
          onCheckedChange = { enabled ->
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              val hasPerm =
                ContextCompat.checkSelfPermission(
                  context,
                  Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
              if (!hasPerm) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return@Switch
              }
            }
            onScheduleChange(enabled, currentHour, currentMinute)
            statusMessage =
              if (enabled) "Scheduled to pull market DB daily at ${String.format(Locale.US, "%02d:%02d", currentHour, currentMinute)}."
              else "Daily market brief disabled."
          },
          modifier = Modifier.testTag("market_brief_toggle"),
        )
      }

      Text(
        text = "Set a custom time. At that exact time each day, Ledgex connects to market web servers, pulls the latest exchange database and quotes, calculates your net profit/loss, and delivers a holdings brief notification.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      // Custom Time Selector
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AccessTime,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Scheduled Sync Time",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
          }

          // Formatted Time Display Box
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
          ) {
            val formattedTime = String.format(Locale.US, "%02d:%02d", currentHour, currentMinute)
            val amPm = if (currentHour >= 12) "PM" else "AM"
            val displayHour = if (currentHour % 12 == 0) 12 else currentHour % 12
            Text(
              text = "$formattedTime ($displayHour:${String.format(Locale.US, "%02d", currentMinute)} $amPm)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }

        // Stepper for Hour & Minute
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Hour Stepper
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = {
                  currentHour = if (currentHour <= 0) 23 else currentHour - 1
                  if (marketBriefEnabled) onScheduleChange(true, currentHour, currentMinute)
                },
                modifier = Modifier.size(36.dp),
              ) {
                Text("-", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              Text(
                text = "${String.format(Locale.US, "%02d", currentHour)} hr",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
              )
              IconButton(
                onClick = {
                  currentHour = if (currentHour >= 23) 0 else currentHour + 1
                  if (marketBriefEnabled) onScheduleChange(true, currentHour, currentMinute)
                },
                modifier = Modifier.size(36.dp),
              ) {
                Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
            }
          }

          // Minute Stepper
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = {
                  currentMinute = if (currentMinute <= 0) 55 else (currentMinute - 5) / 5 * 5
                  if (marketBriefEnabled) onScheduleChange(true, currentHour, currentMinute)
                },
                modifier = Modifier.size(36.dp),
              ) {
                Text("-", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              Text(
                text = "${String.format(Locale.US, "%02d", currentMinute)} min",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
              )
              IconButton(
                onClick = {
                  currentMinute = if (currentMinute >= 55) 0 else (currentMinute / 5 + 1) * 5
                  if (marketBriefEnabled) onScheduleChange(true, currentHour, currentMinute)
                },
                modifier = Modifier.size(36.dp),
              ) {
                Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        // Quick Preset Chips
        Text(
          text = "Quick Presets",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val presets =
          listOf(
            Triple("Market Close", 14, 30),
            Triple("Evening Wrap", 17, 0),
            Triple("Morning Bell", 10, 0),
            Triple("Post-Market", 19, 30),
          )

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          presets.forEach { (label, h, m) ->
            val isCurrent = currentHour == h && currentMinute == m
            FilterChip(
              selected = isCurrent,
              onClick = {
                currentHour = h
                currentMinute = m
                if (marketBriefEnabled) onScheduleChange(true, h, m)
                statusMessage = "Time set to $label (${String.format(Locale.US, "%02d:%02d", h, m)})"
              },
              label = { Text("$label (${String.format(Locale.US, "%02d:%02d", h, m)})") },
              shape = RoundedCornerShape(100.dp),
            )
          }
        }
      }

      // Live Brief Mockup Preview
      OutlinedCard(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            val isProfit = analytics.totalNetPnL >= 0.0
            Icon(
              imageVector = if (isProfit) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
              contentDescription = null,
              tint = if (isProfit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Live Brief Notification Preview",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          val (previewTitle, previewBody) =
            MarketBriefNotificationManager.formatProfitLossBrief(
              analytics = analytics,
              currencySymbol = currencySymbol,
              appName = customAppName.ifBlank { "Ledgex" },
            )

          Text(
            text = previewTitle,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = previewBody,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Pull & Send Now Button
      FilledTonalButton(
        onClick = {
          isPullingNow = true
          statusMessage = "Connecting to market web servers & pulling database..."
          onPullMarketAndSendBriefNow { success, message ->
            isPullingNow = false
            statusMessage =
              if (success) "✓ Market database pulled from web servers! Brief notification sent."
              else "Failed to sync: $message"
          }
        },
        enabled = !isPullingNow,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().testTag("send_test_market_brief_button"),
      ) {
        if (isPullingNow) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Pulling Market DB from Web...")
        } else {
          Icon(
            imageVector = Icons.Rounded.CloudDownload,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Pull Market DB & Send Brief Now", fontWeight = FontWeight.Bold)
        }
      }

      AnimatedVisibility(visible = statusMessage != null) {
        statusMessage?.let { msg ->
          Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color =
              if (msg.startsWith("✓")) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
          )
        }
      }
    }
  }
}
