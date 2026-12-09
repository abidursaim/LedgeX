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
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Repeat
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
  marketSyncIntervalHours: Int = MarketBriefNotificationManager.DEFAULT_INTERVAL_HOURS,
  onScheduleChange: (Boolean, Int, Int, Int) -> Unit,
  onPullMarketAndSendBriefNow: (onFinished: (Boolean, String) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var isPullingNow by remember { mutableStateOf(false) }
  var statusMessage by remember { mutableStateOf<String?>(null) }

  var currentHour by remember(marketBriefHour) { mutableIntStateOf(marketBriefHour.coerceIn(0, 23)) }
  var currentMinute by remember(marketBriefMinute) { mutableIntStateOf(marketBriefMinute.coerceIn(0, 59)) }
  var currentInterval by
    remember(marketSyncIntervalHours) {
      mutableIntStateOf(MarketBriefNotificationManager.normalizeIntervalHours(marketSyncIntervalHours))
    }
  val timezoneSummary = remember { MarketBriefNotificationManager.localTimezoneSummary() }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
      if (isGranted) {
        onScheduleChange(true, currentHour, currentMinute, currentInterval)
        statusMessage = "Notification permission granted. Regional market sync active."
      } else {
        onScheduleChange(false, currentHour, currentMinute, currentInterval)
        statusMessage = "Notification permission denied. Enable notifications in Android Settings."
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
              text = "Regional Market Sync & Brief",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Syncs held exchange quotes in your local time zone & prepares your 5-metric brief.",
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
            onScheduleChange(enabled, currentHour, currentMinute, currentInterval)
            statusMessage =
              if (enabled) {
                "Scheduled every ${currentInterval}h starting ${String.format(Locale.US, "%02d:%02d", currentHour, currentMinute)} ($timezoneSummary)."
              } else {
                "Background market sync & brief paused."
              }
          },
          modifier = Modifier.testTag("market_brief_toggle"),
        )
      }

      // Active Local Timezone Badge
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Public,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Device Regional Time Zone",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = timezoneSummary,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      // Sync Frequency Selector
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Repeat,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Sync Frequency",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )
        }

        val intervalOptions =
          listOf(
            6 to "Every 6h (4x/day)",
            8 to "Every 8h (3x/day)",
            12 to "Every 12h (2x/day)",
            24 to "Every 24h (1x/day)",
          )

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          intervalOptions.forEach { (hours, label) ->
            FilterChip(
              selected = currentInterval == hours,
              onClick = {
                currentInterval = hours
                if (marketBriefEnabled) {
                  onScheduleChange(true, currentHour, currentMinute, hours)
                }
                statusMessage = "Sync interval set to $label."
              },
              label = { Text(label) },
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.testTag("sync_interval_${hours}h"),
            )
          }
        }

        val intervalDescription =
          when (currentInterval) {
            6 -> "Checks configured exchanges roughly every 6 hours when network is available."
            8 -> "Checks configured exchanges roughly every 8 hours (3 times daily)."
            12 -> "Runs twice daily (every 12 hours) anchored to your preferred start time."
            else -> "Runs once every 24 hours near your preferred local start time."
          }

        Text(
          text = "$intervalDescription Android WorkManager schedules a single background job and may defer delivery slightly to respect Doze & battery optimization.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      // Preferred Start Time Selector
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
              text = "Preferred Start Time (Local)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
          }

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

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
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
                  if (marketBriefEnabled) {
                    onScheduleChange(true, currentHour, currentMinute, currentInterval)
                  }
                },
                modifier = Modifier.size(48.dp),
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
                  if (marketBriefEnabled) {
                    onScheduleChange(true, currentHour, currentMinute, currentInterval)
                  }
                },
                modifier = Modifier.size(48.dp),
              ) {
                Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
            }
          }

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
                  currentMinute = if (currentMinute <= 0) 55 else ((currentMinute - 5).coerceAtLeast(0) / 5) * 5
                  if (marketBriefEnabled) {
                    onScheduleChange(true, currentHour, currentMinute, currentInterval)
                  }
                },
                modifier = Modifier.size(48.dp),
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
                  if (marketBriefEnabled) {
                    onScheduleChange(true, currentHour, currentMinute, currentInterval)
                  }
                },
                modifier = Modifier.size(48.dp),
              ) {
                Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
            }
          }
        }

        val presets =
          listOf(
            Triple("Morning Open", 9, 30),
            Triple("Midday Check", 12, 30),
            Triple("Market Close", 15, 0),
            Triple("Evening Wrap", 18, 30),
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
                if (marketBriefEnabled) {
                  onScheduleChange(true, h, m, currentInterval)
                }
                statusMessage = "Start time set to $label (${String.format(Locale.US, "%02d:%02d", h, m)})."
              },
              label = { Text("$label (${String.format(Locale.US, "%02d:%02d", h, m)})") },
              shape = RoundedCornerShape(100.dp),
            )
          }
        }
      }

      // Live 5-Metric Brief Notification Preview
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
              imageVector =
                if (isProfit) Icons.AutoMirrored.Rounded.TrendingUp
                else Icons.AutoMirrored.Rounded.TrendingDown,
              contentDescription = null,
              tint = if (isProfit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Live 5-Metric Brief Preview",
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

      FilledTonalButton(
        onClick = {
          isPullingNow = true
          statusMessage = "Syncing active holdings from exchange sources..."
          onPullMarketAndSendBriefNow { success, message ->
            isPullingNow = false
            statusMessage =
              if (success) "✓ Market prices synced & 5-metric brief notification sent."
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
          Text("Syncing Market Quotes...")
        } else {
          Icon(
            imageVector = Icons.Rounded.CloudDownload,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Sync Market & Send Brief Now", fontWeight = FontWeight.Bold)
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
