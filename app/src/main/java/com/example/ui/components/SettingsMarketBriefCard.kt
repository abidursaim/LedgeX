package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.PortfolioAnalytics
import com.example.notification.BriefScheduleTime
import com.example.notification.MarketBriefNotificationManager

private data class TimePickerTarget(
  val slotIndex: Int?,
  val initialHour: Int,
  val initialMinute: Int,
  val title: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsMarketBriefCard(
  analytics: PortfolioAnalytics,
  currencySymbol: String,
  customAppName: String,
  marketBriefEnabled: Boolean,
  marketBriefTimes: List<BriefScheduleTime> = MarketBriefNotificationManager.DEFAULT_MANUAL_BRIEF_TIMES,
  useCustomTimes: Boolean = true,
  marketSyncIntervalHours: Int = MarketBriefNotificationManager.DEFAULT_INTERVAL_HOURS,
  onScheduleChange: (
    enabled: Boolean,
    times: List<BriefScheduleTime>,
    useCustomTimes: Boolean,
    intervalHours: Int,
  ) -> Unit,
  onPullMarketAndSendBriefNow: (onFinished: (Boolean, String) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var isPullingNow by remember { mutableStateOf(false) }
  var statusMessage by remember { mutableStateOf<String?>(null) }

  var currentTimes by
    remember(marketBriefTimes) {
      mutableStateOf(
        MarketBriefNotificationManager.normalizeBriefTimes(marketBriefTimes)
          .ifEmpty { MarketBriefNotificationManager.DEFAULT_MANUAL_BRIEF_TIMES }
      )
    }
  var customMode by remember(useCustomTimes) { mutableStateOf(useCustomTimes) }
  var currentInterval by
    remember(marketSyncIntervalHours) {
      mutableIntStateOf(MarketBriefNotificationManager.normalizeIntervalHours(marketSyncIntervalHours))
    }
  var pickerTarget by remember { mutableStateOf<TimePickerTarget?>(null) }

  val timezoneSummary = remember { MarketBriefNotificationManager.localTimezoneSummary() }

  val pushScheduleUpdate: (Boolean, List<BriefScheduleTime>, Boolean, Int) -> Unit =
    { enabled, nextTimes, nextCustomMode, nextInterval ->
      val normalized =
        MarketBriefNotificationManager.normalizeBriefTimes(nextTimes)
          .ifEmpty { MarketBriefNotificationManager.DEFAULT_MANUAL_BRIEF_TIMES }
      currentTimes = normalized
      customMode = nextCustomMode
      currentInterval = MarketBriefNotificationManager.normalizeIntervalHours(nextInterval)
      onScheduleChange(enabled, normalized, nextCustomMode, currentInterval)
    }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
      if (isGranted) {
        pushScheduleUpdate(true, currentTimes, customMode, currentInterval)
        statusMessage = "Notification permission granted. Regional market brief active."
      } else {
        pushScheduleUpdate(false, currentTimes, customMode, currentInterval)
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
              text = "Syncs market quotes at your scheduled local times and sends your 5-metric brief.",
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
            pushScheduleUpdate(enabled, currentTimes, customMode, currentInterval)
            statusMessage =
              if (enabled) {
                if (customMode) {
                  "Briefs scheduled at ${currentTimes.joinToString(", ") { it.format12h() }}."
                } else {
                  "Scheduled every ${currentInterval}h from ${currentTimes.first().format12h()}."
                }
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

      // Schedule Mode Toggle: Manual Clock Times vs Hourly Interval
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = customMode,
          onClick = {
            pushScheduleUpdate(marketBriefEnabled, currentTimes, true, currentInterval)
            statusMessage = "Manual brief times active. Tap any slot to pick on clock."
          },
          shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          icon = {
            Icon(
              imageVector = Icons.Rounded.AccessTime,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          modifier = Modifier.testTag("brief_mode_custom_times"),
        ) {
          Text("Manual Times", maxLines = 1)
        }
        SegmentedButton(
          selected = !customMode,
          onClick = {
            pushScheduleUpdate(marketBriefEnabled, currentTimes, false, currentInterval)
            statusMessage = "Hourly interval active (${currentInterval}h)."
          },
          shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          icon = {
            Icon(
              imageVector = Icons.Rounded.Repeat,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          modifier = Modifier.testTag("brief_mode_interval"),
        ) {
          Text("Hourly Interval", maxLines = 1)
        }
      }

      if (customMode) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Scheduled Brief Times (Tap to Pick on Clock)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
          )

          currentTimes.forEachIndexed { index, slot ->
            val slotLabel = MarketBriefNotificationManager.ordinalSlotLabel(index)
            Surface(
              color = MaterialTheme.colorScheme.surfaceContainerHigh,
              shape = RoundedCornerShape(18.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(18.dp))
                  .clickable {
                    pickerTarget =
                      TimePickerTarget(
                        slotIndex = index,
                        initialHour = slot.normalizedHour,
                        initialMinute = slot.normalizedMinute,
                        title = "Set $slotLabel Sync Brief Time",
                      )
                  }
                  .testTag("brief_slot_card_$index"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text(
                    text = slotLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  )
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = slot.format12h(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${slot.format24h()} • Tap to change on clock",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                Icon(
                  imageVector = Icons.Rounded.Schedule,
                  contentDescription = "Edit $slotLabel brief time",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )

                if (currentTimes.size > 1) {
                  IconButton(
                    onClick = {
                      val updated = currentTimes.filterIndexed { i, _ -> i != index }
                      pushScheduleUpdate(marketBriefEnabled, updated, true, currentInterval)
                      statusMessage = "Removed $slotLabel brief time."
                    },
                    modifier = Modifier.size(36.dp).testTag("remove_brief_slot_$index"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = "Remove $slotLabel brief time",
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }
          }

          if (currentTimes.size < MarketBriefNotificationManager.MAX_BRIEF_SLOTS) {
            OutlinedButton(
              onClick = {
                val suggestedHour =
                  when (currentTimes.size) {
                    1 -> 14
                    2 -> 18
                    else -> 20
                  }
                pickerTarget =
                  TimePickerTarget(
                    slotIndex = null,
                    initialHour = suggestedHour,
                    initialMinute = 0,
                    title =
                      "Add ${MarketBriefNotificationManager.ordinalSlotLabel(currentTimes.size)} Brief Time",
                  )
              },
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.fillMaxWidth().testTag("add_brief_time_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                "Add Brief Time (${currentTimes.size}/${MarketBriefNotificationManager.MAX_BRIEF_SLOTS})",
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          // Quick Presets
          val presetPairs =
            listOf(
              "10 AM & 2 PM" to listOf(BriefScheduleTime(10, 0), BriefScheduleTime(14, 0)),
              "9:30 AM & 3 PM" to listOf(BriefScheduleTime(9, 30), BriefScheduleTime(15, 0)),
              "10 AM, 1 PM & 4 PM" to
                listOf(
                  BriefScheduleTime(10, 0),
                  BriefScheduleTime(13, 0),
                  BriefScheduleTime(16, 0),
                ),
            )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            presetPairs.forEach { (label, presetList) ->
              FilterChip(
                selected = currentTimes == presetList,
                onClick = {
                  pushScheduleUpdate(marketBriefEnabled, presetList, true, currentInterval)
                  statusMessage = "Brief times set to $label."
                },
                label = { Text(label) },
                shape = RoundedCornerShape(100.dp),
              )
            }
          }
        }
      } else {
        // Hourly Interval Mode
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                  pushScheduleUpdate(marketBriefEnabled, currentTimes, false, hours)
                  statusMessage = "Sync interval set to $label."
                },
                label = { Text(label) },
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.testTag("sync_interval_${hours}h"),
              )
            }
          }

          val anchorSlot = currentTimes.first()
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable {
                  pickerTarget =
                    TimePickerTarget(
                      slotIndex = 0,
                      initialHour = anchorSlot.normalizedHour,
                      initialMinute = anchorSlot.normalizedMinute,
                      title = "Set Sync Start Time",
                    )
                }
                .testTag("interval_anchor_clock_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column {
                Text(
                  text = "Anchor Start Time (Local)",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "${anchorSlot.format12h()} (${anchorSlot.format24h()})",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = "Pick start time on clock",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
              )
            }
          }
        }
      }

      Text(
        text =
          "Android WorkManager schedules background jobs in your local timezone and may adjust delivery slightly for Doze & battery optimization.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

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
              appName = customAppName.ifBlank { "LedgeX" },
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

  pickerTarget?.let { target ->
    GoogleClockTimePickerDialog(
      title = target.title,
      initialHour = target.initialHour,
      initialMinute = target.initialMinute,
      onDismiss = { pickerTarget = null },
      onConfirm = { pickedHour, pickedMinute ->
        val newSlot = BriefScheduleTime(pickedHour, pickedMinute)
        val updatedList =
          if (target.slotIndex != null && target.slotIndex in currentTimes.indices) {
            currentTimes.toMutableList().apply { set(target.slotIndex, newSlot) }
          } else {
            currentTimes + newSlot
          }
        pushScheduleUpdate(marketBriefEnabled, updatedList, customMode, currentInterval)
        statusMessage =
          if (target.slotIndex != null) {
            "${MarketBriefNotificationManager.ordinalSlotLabel(target.slotIndex)} brief set to ${newSlot.format12h()}."
          } else {
            "Added brief at ${newSlot.format12h()}."
          }
        pickerTarget = null
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoogleClockTimePickerDialog(
  title: String,
  initialHour: Int,
  initialMinute: Int,
  onDismiss: () -> Unit,
  onConfirm: (hour: Int, minute: Int) -> Unit,
) {
  val context = LocalContext.current
  val timePickerState =
    rememberTimePickerState(
      initialHour = initialHour.coerceIn(0, 23),
      initialMinute = initialMinute.coerceIn(0, 59),
      is24Hour = DateFormat.is24HourFormat(context),
    )
  var showDial by remember { mutableStateOf(true) }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    title = {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        if (showDial) {
          TimePicker(state = timePickerState)
        } else {
          TimeInput(state = timePickerState)
        }
      }
    },
    confirmButton = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = { showDial = !showDial },
          modifier = Modifier.testTag("toggle_clock_input_mode"),
        ) {
          Icon(
            imageVector = if (showDial) Icons.Rounded.Keyboard else Icons.Rounded.Schedule,
            contentDescription = if (showDial) "Switch to text input" else "Switch to clock dial",
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(onClick = onDismiss) {
            Text("Cancel")
          }
          TextButton(
            onClick = { onConfirm(timePickerState.hour, timePickerState.minute) },
            modifier = Modifier.testTag("confirm_clock_time_button"),
          ) {
            Text("OK", fontWeight = FontWeight.Bold)
          }
        }
      }
    },
  )
}
