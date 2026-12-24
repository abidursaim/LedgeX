package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiAnalysisReport
import com.example.ai.AiBuySuggestion
import com.example.ai.AiHoldingAdvice
import com.example.ai.AiHorizon
import com.example.ai.AiPreferences
import com.example.ai.AiProviderType
import com.example.ai.AiRiskProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FOCUS_PRESETS = listOf(
  "Dividend",
  "Low Risk",
  "Blue Chip",
  "Growth",
  "Undervalued",
  "Banking",
  "Pharma",
)

fun formatSharePrice(price: Double, currencySymbol: String): String {
  if (price <= 0.0) return "N/A"
  val formatted =
    if (price % 1.0 == 0.0) String.format(Locale.US, "%.0f", price)
    else String.format(Locale.US, "%.2f", price)
  return "$currencySymbol$formatted"
}

private fun formatQty(qty: Double): String =
  if (qty % 1.0 == 0.0) String.format(Locale.US, "%.0f", qty)
  else String.format(Locale.US, "%.2f", qty)

@Composable
fun AiConnectedProviderChip(
  displayName: String,
  selected: Boolean,
  isReady: Boolean,
  onToggleSelect: () -> Unit,
  onEdit: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val shape = adaptiveShape(materialCorner = 14.dp, fluentCorner = 6.dp, komiCorner = 2.dp)
  val bgColor =
    when {
      !isReady -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
      selected -> MaterialTheme.colorScheme.secondaryContainer
      else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
  val borderColor =
    when {
      !isReady -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
      selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
      else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }
  val fgColor =
    when {
      !isReady -> MaterialTheme.colorScheme.onErrorContainer
      selected -> MaterialTheme.colorScheme.onSecondaryContainer
      else -> MaterialTheme.colorScheme.onSurface
    }

  Surface(
    color = bgColor,
    shape = shape,
    border = BorderStroke(1.dp, borderColor),
    modifier = modifier.heightIn(min = 48.dp).clip(shape),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier =
          Modifier.heightIn(min = 48.dp)
            .clickable(onClick = onToggleSelect)
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (selected && isReady) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = "Selected",
            tint = fgColor,
            modifier = Modifier.size(16.dp),
          )
        } else if (!isReady) {
          Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = "API key missing",
            tint = fgColor,
            modifier = Modifier.size(16.dp),
          )
        }
        Column {
          Text(
            text = displayName,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fgColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
          if (!isReady) {
            Text(
              text = "Key missing",
              style = MaterialTheme.typography.labelSmall,
              color = fgColor.copy(alpha = 0.85f),
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
      Box(
        modifier =
          Modifier.width(1.dp)
            .height(24.dp)
            .background(borderColor)
      )
      IconButton(onClick = onEdit) {
        Icon(
          imageVector = Icons.Rounded.Edit,
          contentDescription = "Edit $displayName",
          tint = fgColor,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
fun AiSetupStepper(
  currentStep: Int,
  modifier: Modifier = Modifier,
) {
  val steps = listOf("Provider", "Strategy", "Insights")
  Row(
    modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    steps.forEachIndexed { index, label ->
      val stepNum = index + 1
      val isDone = stepNum < currentStep
      val isActive = stepNum == currentStep
      val circleBg =
        when {
          isDone -> MaterialTheme.colorScheme.primary
          isActive -> MaterialTheme.colorScheme.primaryContainer
          else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }
      val circleFg =
        when {
          isDone -> MaterialTheme.colorScheme.onPrimary
          isActive -> MaterialTheme.colorScheme.primary
          else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Box(
          modifier = Modifier.size(24.dp).clip(CircleShape).background(circleBg),
          contentAlignment = Alignment.Center,
        ) {
          if (isDone) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = "$label complete",
              tint = circleFg,
              modifier = Modifier.size(14.dp),
            )
          } else {
            Text(
              text = stepNum.toString(),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = circleFg,
            )
          }
        }
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = if (isActive || isDone) FontWeight.Bold else FontWeight.Normal,
          color =
            if (isActive || isDone) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (index < steps.lastIndex) {
        Box(
          modifier =
            Modifier.weight(1f)
              .height(2.dp)
              .clip(CircleShape)
              .background(
                if (isDone) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
              )
        )
      }
    }
  }
}

@Composable
fun AiProviderQuickStartCard(
  type: AiProviderType,
  subtitle: String,
  badge: String?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cardShape = adaptiveShape(18.dp)
  AppCard(
    onClick = onClick,
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    materialShape = cardShape,
    materialBorder =
      if (type == AiProviderType.OPENROUTER) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
      } else null,
    modifier = modifier.fillMaxWidth().testTag("ai_quickstart_${type.name.lowercase()}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(CircleShape)
            .background(
              if (type == AiProviderType.OPENROUTER) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.surfaceContainerHigh
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.AutoAwesome,
          contentDescription = null,
          tint =
            if (type == AiProviderType.OPENROUTER) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = type.label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (!badge.isNullOrBlank()) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = adaptivePillShape(),
            ) {
              Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
          }
        }
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = "Select ${type.shortLabel}",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiScannerSettingsCard(
  title: String,
  subtitle: String?,
  prefs: AiPreferences,
  currencySymbol: String,
  marketOptions: List<String>,
  minPriceText: String,
  maxPriceText: String,
  goalNoteText: String,
  onMinPriceChange: (String) -> Unit,
  onMaxPriceChange: (String) -> Unit,
  onGoalNoteChange: (String) -> Unit,
  onPrefsChange: (AiPreferences) -> Unit,
  onOpenMarketsDb: () -> Unit = {},
  showDailyBriefToggle: Boolean = true,
  flatContainer: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val parsedMin = minPriceText.trim().toDoubleOrNull()
  val parsedMax = maxPriceText.trim().toDoubleOrNull()
  val isRangeInvalid =
    parsedMin != null && parsedMax != null && parsedMax > 0.0 && parsedMax < parsedMin

  val settingsBody: @Composable () -> Unit = {
    Column(
      modifier =
        Modifier.fillMaxWidth().let { if (flatContainer) it else it.padding(16.dp) },
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Market exchange",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        if (marketOptions.isEmpty()) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            shape = adaptiveShape(12.dp, fluentCorner = 6.dp, komiCorner = 2.dp),
            modifier = Modifier.fillMaxWidth().testTag("ai_no_markets_banner"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "No markets added yet. Add exchanges in Settings to select one here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f),
              )
              AppTextButton(
                onClick = onOpenMarketsDb,
                modifier = Modifier.heightIn(min = 48.dp).testTag("ai_open_markets_button"),
              ) {
                Text("Add", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
              }
            }
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            marketOptions.forEach { code ->
              AppFilterChip(
                selected = prefs.selectedMarketCode.equals(code, ignoreCase = true),
                onClick = { onPrefsChange(prefs.copy(selectedMarketCode = code)) },
                label = { Text(code, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) },
                modifier = Modifier.testTag("ai_market_chip_${code.lowercase()}"),
              )
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Desired price range per share ($currencySymbol)",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = minPriceText,
            onValueChange = onMinPriceChange,
            label = { Text("Min ($currencySymbol)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            singleLine = true,
            isError = isRangeInvalid,
            shape = adaptiveFieldShape(12.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f).testTag("ai_min_price_input"),
          )
          OutlinedTextField(
            value = maxPriceText,
            onValueChange = onMaxPriceChange,
            label = { Text("Max ($currencySymbol)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = { Text("No cap", maxLines = 1) },
            singleLine = true,
            isError = isRangeInvalid,
            shape = adaptiveFieldShape(12.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f).testTag("ai_max_price_input"),
          )
        }
        if (isRangeInvalid) {
          Text(
            text = "Max price must be greater than or equal to Min price.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        val quickRanges =
          listOf(
            "10–50" to (10.0 to 50.0),
            "50–150" to (50.0 to 150.0),
            "150–500" to (150.0 to 500.0),
            "500+" to (500.0 to 0.0),
          )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          quickRanges.forEach { (label, range) ->
            AppFilterChip(
              selected = prefs.minPricePerShare == range.first && prefs.maxPricePerShare == range.second,
              onClick = {
                onMinPriceChange(String.format(Locale.US, "%.0f", range.first))
                onMaxPriceChange(
                  if (range.second <= 0.0) "" else String.format(Locale.US, "%.0f", range.second)
                )
                onPrefsChange(
                  prefs.copy(minPricePerShare = range.first, maxPricePerShare = range.second)
                )
              },
              label = { Text("$currencySymbol$label", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Risk profile",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AiRiskProfile.entries.forEach { risk ->
            AppFilterChip(
              selected = prefs.riskProfile == risk,
              onClick = { onPrefsChange(prefs.copy(riskProfile = risk)) },
              label = { Text(risk.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
            )
          }
        }
        Text(
          text = prefs.riskProfile.guidance,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Investment horizon",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AiHorizon.entries.forEach { h ->
            AppFilterChip(
              selected = prefs.horizon == h,
              onClick = { onPrefsChange(prefs.copy(horizon = h)) },
              label = { Text(h.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
            )
          }
        }
        Text(
          text = prefs.horizon.guidance,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Pick count",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(3, 5, 7).forEach { count ->
            AppFilterChip(
              selected = prefs.maxBuySuggestions == count,
              onClick = { onPrefsChange(prefs.copy(maxBuySuggestions = count)) },
              label = { Text("$count picks", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
              modifier = Modifier.testTag("ai_max_picks_$count"),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = goalNoteText,
          onValueChange = { onGoalNoteChange(it.take(300)) },
          label = { Text("Focus & preferences", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          placeholder = { Text("e.g. dividend, banking, low debt") },
          singleLine = true,
          shape = adaptiveFieldShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("ai_goal_note_input"),
        )
        val tokens = remember(goalNoteText) {
          goalNoteText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FOCUS_PRESETS.forEach { preset ->
            val isActive = tokens.any { it.equals(preset, ignoreCase = true) }
            AppFilterChip(
              selected = isActive,
              onClick = {
                val updated =
                  if (isActive) {
                    tokens
                      .filterNot { it.equals(preset, ignoreCase = true) }
                      .joinToString(", ")
                  } else {
                    (tokens + preset).joinToString(", ")
                  }
                onGoalNoteChange(updated.take(300))
              },
              label = { Text(preset, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
            )
          }
        }
      }

      if (showDailyBriefToggle) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "Sync with Daily Brief notification",
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Refreshes buy picks & sell watch inside your daily alert",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
            )
          }
          AppSwitch(
            checked = prefs.syncWithDailyBrief,
            onCheckedChange = { checked ->
              onPrefsChange(
                prefs.copy(
                  enabled = if (checked) true else prefs.enabled,
                  syncWithDailyBrief = checked,
                )
              )
            },
            modifier = Modifier.testTag("ai_sync_daily_brief_switch"),
          )
        }
      }
    }
  }

  if (flatContainer) {
    Box(modifier = modifier.fillMaxWidth()) {
      settingsBody()
    }
  } else {
    AppCard(
      materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
      materialShape = adaptiveShape(18.dp),
      modifier = modifier.fillMaxWidth(),
    ) {
      settingsBody()
    }
  }
}

@Composable
fun AiReportMetricsStrip(
  report: AiAnalysisReport,
  modifier: Modifier = Modifier,
) {
  val sellCount = remember(report.holdingAdvice) { report.holdingAdvice.count { it.isSellSignal } }
  val holdingsMetricLabel = if (report.historyBarsAnalyzed > 0) "Bars" else "Holdings"
  val holdingsMetricValue =
    if (report.historyBarsAnalyzed > 0) report.historyBarsAnalyzed
    else report.analyzedHoldingsCount.takeIf { it > 0 } ?: report.holdingAdvice.size
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    MetricMiniTile(
      label = "Buys",
      value = report.buySuggestions.size.toString(),
      accentPrimary = true,
      modifier = Modifier.weight(1f),
    )
    MetricMiniTile(
      label = "Sell Watch",
      value = sellCount.toString(),
      accentError = sellCount > 0,
      modifier = Modifier.weight(1f),
    )
    MetricMiniTile(
      label = "Screened",
      value = report.analyzedStocksCount.toString(),
      modifier = Modifier.weight(1f),
    )
    MetricMiniTile(
      label = holdingsMetricLabel,
      value = holdingsMetricValue.toString(),
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun MetricMiniTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  accentPrimary: Boolean = false,
  accentError: Boolean = false,
) {
  val bg =
    when {
      accentError -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
      accentPrimary -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
      else -> MaterialTheme.colorScheme.surfaceContainer
    }
  val fg =
    when {
      accentError -> MaterialTheme.colorScheme.onErrorContainer
      accentPrimary -> MaterialTheme.colorScheme.onPrimaryContainer
      else -> MaterialTheme.colorScheme.onSurface
    }
  Surface(
    color = bg,
    shape = adaptiveShape(14.dp, fluentCorner = 6.dp, komiCorner = 2.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = fg,
        maxLines = 1,
        softWrap = false,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = fg.copy(alpha = 0.78f),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun AiDailyBriefBanner(
  report: AiAnalysisReport,
  isBriefSynced: Boolean,
  isSending: Boolean,
  onSendBriefNow: () -> Unit,
  onCopyReport: () -> Unit,
  onShareReport: () -> Unit,
) {
  val dateStr = remember(report.generatedAtMillis) {
    if (report.generatedAtMillis <= 0L) "Just now"
    else SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()).format(Date(report.generatedAtMillis))
  }
  val containerColor =
    if (isBriefSynced) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    else MaterialTheme.colorScheme.surfaceContainerHigh
  val contentColor =
    if (isBriefSynced) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurface
  val borderColor =
    if (isBriefSynced) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
  AppCard(
    materialContainerColor = containerColor,
    materialShape = adaptiveShape(18.dp),
    materialBorder = BorderStroke(1.dp, borderColor),
    modifier = Modifier.fillMaxWidth().testTag("ai_daily_brief_banner"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector =
            if (isBriefSynced) Icons.Rounded.NotificationsActive
            else Icons.Rounded.NotificationsOff,
          contentDescription = null,
          tint = if (isBriefSynced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = if (isBriefSynced) "Synced to Daily Brief" else "Daily Brief Sync Paused",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = contentColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = dateStr,
          style = MaterialTheme.typography.labelSmall,
          color = contentColor.copy(alpha = 0.8f),
          maxLines = 1,
          softWrap = false,
        )
      }
      if ((report.isDseMarketClosed && report.marketCode.equals("DSE", ignoreCase = true)) || report.isCachedMarketData) {
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          if (report.isDseMarketClosed && report.marketCode.equals("DSE", ignoreCase = true)) {
            Surface(
              color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f),
              shape = adaptivePillShape(),
            ) {
              Text(
                text = "DSE Closed",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
          if (report.isCachedMarketData) {
            Surface(
              color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
              shape = adaptivePillShape(),
            ) {
              Text(
                text = "Cached Quotes",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
        }
      }
      if (report.briefHeadline.isNotBlank()) {
        Text(
          text = report.briefHeadline,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = contentColor,
        )
      }
      report.briefBullets.forEach { bullet ->
        Text(
          text = "• $bullet",
          style = MaterialTheme.typography.bodySmall,
          color = contentColor.copy(alpha = 0.9f),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        IconButton(onClick = onCopyReport, modifier = Modifier.testTag("ai_copy_report_button")) {
          Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = "Copy report",
            tint = contentColor,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(onClick = onShareReport, modifier = Modifier.testTag("ai_share_report_button")) {
          Icon(
            imageVector = Icons.Rounded.Share,
            contentDescription = "Share report",
            tint = contentColor,
            modifier = Modifier.size(18.dp),
          )
        }
        Spacer(modifier = Modifier.weight(1f))
        AppFilledTonalButton(
          onClick = onSendBriefNow,
          enabled = !isSending,
          materialShape = adaptivePillShape(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          modifier = Modifier.heightIn(min = 48.dp).testTag("ai_send_brief_now_button"),
        ) {
          Text(
            text = if (isSending) "Sending…" else "Send Brief Now",
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }
  }
}

@Composable
fun AiBuySuggestionCard(
  pick: AiBuySuggestion,
  currencySymbol: String,
  onCopyPick: () -> Unit,
  onQuickBuy: () -> Unit,
  defaultExpanded: Boolean = true,
) {
  var expanded by remember(pick.symbol, pick.exchangeCode, defaultExpanded) { mutableStateOf(defaultExpanded) }
  val convictionFraction = (pick.convictionScore.coerceIn(0, 100)) / 100f
  val cardShape = adaptiveShape(18.dp)

  AppCard(
    onClick = { expanded = !expanded },
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    materialShape = cardShape,
    modifier = Modifier.fillMaxWidth().animateContentSize(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "${pick.symbol} • ${pick.exchangeCode}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              listOf(
                pick.companyName.takeIf { it.isNotBlank() && !it.equals(pick.symbol, ignoreCase = true) },
                pick.category.takeIf { it.isNotBlank() }?.let { "Cat $it" },
                pick.sector,
              )
                .filterNotNull()
                .filter { it.isNotBlank() }
                .joinToString(" • "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = adaptivePillShape(),
          ) {
            Text(
              text = "${pick.confidence} • ${pick.convictionScore.coerceIn(0, 100)}%",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = if (expanded) "Collapse details" else "Expand details",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      LinearProgressIndicator(
        progress = { convictionFraction },
        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
      )

      @OptIn(ExperimentalLayoutApi::class)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        PriceTagPill(
          label = "Now",
          value = formatSharePrice(pick.currentPrice, currencySymbol),
        )
        if (pick.suggestedEntryRange.isNotBlank()) {
          PriceTagPill(label = "Entry", value = pick.suggestedEntryRange)
        }
        if (pick.targetPrice.isNotBlank()) {
          PriceTagPill(label = "Target", value = pick.targetPrice)
        }
        if (pick.stopLoss.isNotBlank()) {
          PriceTagPill(label = "Stop", value = pick.stopLoss, isRisk = true)
        }
      }

      AnimatedVisibility(
        visible = expanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          val hasFundamentals =
            pick.peRatio.isNotBlank() ||
              pick.eps.isNotBlank() ||
              pick.dividendYield.isNotBlank() ||
              pick.growthOutlook.isNotBlank()
          if (hasFundamentals) {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (pick.peRatio.isNotBlank()) {
                PriceTagPill(label = "P/E", value = pick.peRatio)
              }
              if (pick.eps.isNotBlank()) {
                PriceTagPill(label = "EPS", value = pick.eps)
              }
              if (pick.dividendYield.isNotBlank()) {
                PriceTagPill(label = "Div", value = pick.dividendYield)
              }
              if (pick.growthOutlook.isNotBlank()) {
                PriceTagPill(label = "Growth", value = pick.growthOutlook)
              }
            }
          }
          if (pick.whyMatchesPriceRange.isNotBlank()) {
            Text(
              text = pick.whyMatchesPriceRange,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          if (pick.thesis.isNotBlank()) {
            Text(
              text = pick.thesis,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          if (pick.risks.isNotBlank()) {
            Text(
              text = "Risk: ${pick.risks}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        AppOutlinedButton(
          onClick = onQuickBuy,
          materialShape = adaptivePillShape(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.size(6.dp))
          Text("Log Buy Order", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
        }
        IconButton(onClick = onCopyPick) {
          Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = "Copy ${pick.symbol} summary",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
fun AiHoldingAdviceCard(
  advice: AiHoldingAdvice,
  currencySymbol: String,
  onCopyAdvice: () -> Unit,
  onQuickSell: () -> Unit,
  onQuickBuyMore: () -> Unit,
) {
  var expanded by remember(advice.symbol, advice.exchangeCode) { mutableStateOf(advice.isSellSignal) }
  val action = advice.normalizedAction
  val isHighAlert = action.contains("STOP-LOSS") || action.contains("STOP LOSS") || action.contains("TRIM") || action.contains("EXIT") || action.contains("STRONG SELL")
  val isPartialProfit = action.contains("PARTIAL PROFIT")
  val isSell = advice.isSellSignal
  val isAdd = action.contains("ADD")
  val badgeBg =
    when {
      isHighAlert -> MaterialTheme.colorScheme.errorContainer
      isPartialProfit -> MaterialTheme.colorScheme.tertiaryContainer
      isAdd -> MaterialTheme.colorScheme.primaryContainer
      else -> MaterialTheme.colorScheme.secondaryContainer
    }
  val badgeFg =
    when {
      isHighAlert -> MaterialTheme.colorScheme.onErrorContainer
      isPartialProfit -> MaterialTheme.colorScheme.onTertiaryContainer
      isAdd -> MaterialTheme.colorScheme.onPrimaryContainer
      else -> MaterialTheme.colorScheme.onSecondaryContainer
    }
  val cardShape = adaptiveShape(18.dp)

  AppCard(
    onClick = { expanded = !expanded },
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    materialShape = cardShape,
    materialBorder = if (isSell) BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)) else null,
    modifier = Modifier.fillMaxWidth().animateContentSize(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "${advice.symbol} • ${advice.exchangeCode}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val subtitleText =
            if (advice.currentPrice > 0.0) {
              buildString {
                if (advice.sharesHeld > 0.0) append("${formatQty(advice.sharesHeld)} sh • ")
                append("Avg ${formatSharePrice(advice.avgCostPrice, currencySymbol)} → ")
                append("LTP ${formatSharePrice(advice.currentPrice, currencySymbol)} ")
                append(String.format(Locale.US, "(%+.2f%%)", advice.unrealizedPnLPct))
              }
            } else {
              buildString {
                if (advice.sharesHeld > 0.0) append("${formatQty(advice.sharesHeld)} sh • ")
                append("Avg ${formatSharePrice(advice.avgCostPrice, currencySymbol)} • Quote unavailable")
              }
            }
          Text(
            text = subtitleText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          if (advice.urgency.equals("HIGH", ignoreCase = true) && isSell) {
            Surface(color = MaterialTheme.colorScheme.error, shape = adaptivePillShape()) {
              Text(
                text = "HIGH",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onError,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
          Surface(color = badgeBg, shape = adaptivePillShape()) {
            Text(
              text = advice.recommendation,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = badgeFg,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          Icon(
            imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
            contentDescription = if (expanded) "Collapse details" else "Expand details",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      AnimatedVisibility(
        visible = expanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          if (advice.targetExitPrice.isNotBlank() || advice.stopLossPrice.isNotBlank()) {
            Text(
              text = "Exit Target: ${advice.targetExitPrice.ifBlank { "—" }}  •  Stop-loss: ${advice.stopLossPrice.ifBlank { "—" }}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (advice.historicalPattern.isNotBlank()) {
            Row(
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp).padding(top = 2.dp),
              )
              Text(
                text = advice.historicalPattern,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (advice.fundamentalSummary.isNotBlank()) {
            Text(
              text = "Fundamentals: ${advice.fundamentalSummary}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          if (advice.rationale.isNotBlank()) {
            Text(text = advice.rationale, style = MaterialTheme.typography.bodySmall)
          }
          if (advice.keyRisk.isNotBlank()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = advice.keyRisk,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        when {
          isSell -> {
            AppOutlinedButton(
              onClick = onQuickSell,
              materialShape = adaptivePillShape(),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
              modifier = Modifier.heightIn(min = 48.dp),
            ) {
              Icon(Icons.Rounded.Sell, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.size(6.dp))
              Text("Log Sell Order", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
            }
          }
          isAdd -> {
            AppOutlinedButton(
              onClick = onQuickBuyMore,
              materialShape = adaptivePillShape(),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
              modifier = Modifier.heightIn(min = 48.dp),
            ) {
              Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.size(6.dp))
              Text("Log Buy Order", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
            }
          }
          else -> {
            Text(
              text = "Tap card to ${if (expanded) "collapse" else "view details"}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        IconButton(onClick = onCopyAdvice) {
          Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = "Copy ${advice.symbol} note",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
fun AiReportHistoryCard(
  report: AiAnalysisReport,
  isSelected: Boolean,
  onSelect: () -> Unit,
) {
  val dateStr = remember(report.generatedAtMillis) {
    if (report.generatedAtMillis <= 0L) "Unknown date"
    else SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(report.generatedAtMillis))
  }
  val sellCount = remember(report.holdingAdvice) { report.holdingAdvice.count { it.isSellSignal } }
  val cardShape = adaptiveShape(18.dp)

  AppCard(
    onClick = onSelect,
    materialContainerColor =
      if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
      else MaterialTheme.colorScheme.surfaceContainer,
    materialShape = cardShape,
    materialBorder =
      if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
      else null,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "${report.marketCode} • ${report.priceRangeLabel}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (isSelected) {
          Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = adaptivePillShape()) {
            Text(
              text = "Viewing",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
          }
        }
      }
      Text(
        text = report.briefHeadline,
        style = MaterialTheme.typography.bodySmall,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "$dateStr • ${report.buySuggestions.size} buys • $sellCount sell watch • ${report.providerLabel}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun PriceTagPill(
  label: String,
  value: String,
  isRisk: Boolean = false,
) {
  val bg =
    if (isRisk) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
    else MaterialTheme.colorScheme.surfaceContainerHigh
  val labelColor =
    if (isRisk) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.78f)
    else MaterialTheme.colorScheme.onSurfaceVariant
  val valueColor =
    if (isRisk) MaterialTheme.colorScheme.onErrorContainer
    else MaterialTheme.colorScheme.onSurface

  Surface(
    color = bg,
    shape = adaptiveShape(8.dp, fluentCorner = 4.dp, komiCorner = 2.dp),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = "$label:",
        style = MaterialTheme.typography.labelSmall,
        color = labelColor,
        maxLines = 1,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = valueColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun AiMarketStatusBadges(
  isMarketClosed: Boolean,
  marketStatusLabel: String,
  isCachedData: Boolean,
  syncTimestampLabel: String,
  modifier: Modifier = Modifier,
) {
  @OptIn(ExperimentalLayoutApi::class)
  FlowRow(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Surface(
      color =
        if (isMarketClosed) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
      shape = adaptivePillShape(),
      modifier = Modifier.testTag("ai_dse_market_status_badge"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Icon(
          imageVector =
            if (isMarketClosed) Icons.Rounded.WarningAmber else Icons.AutoMirrored.Rounded.TrendingUp,
          contentDescription = null,
          tint =
            if (isMarketClosed) MaterialTheme.colorScheme.onErrorContainer
            else MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = marketStatusLabel,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color =
            if (isMarketClosed) MaterialTheme.colorScheme.onErrorContainer
            else MaterialTheme.colorScheme.onPrimaryContainer,
          maxLines = 1,
          softWrap = false,
        )
      }
    }

    if (isCachedData || syncTimestampLabel.isNotBlank()) {
      Surface(
        color =
          if (isCachedData) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f)
          else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = adaptivePillShape(),
        modifier = Modifier.testTag("ai_dse_sync_status_badge"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          if (isCachedData) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.size(14.dp),
            )
          }
          Text(
            text =
              if (isCachedData) "Cached • $syncTimestampLabel"
              else "Synced $syncTimestampLabel",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color =
              if (isCachedData) MaterialTheme.colorScheme.onTertiaryContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun AiAnalysisProgressCard(
  progressText: String,
  maxPriceLabel: String,
  modifier: Modifier = Modifier,
) {
  val activeStep =
    when {
      progressText.startsWith("3.") -> 3
      progressText.startsWith("2.") -> 2
      else -> 1
    }
  val steps =
    listOf(
      "1. Fetching live DSE prices...",
      "2. Filtering stocks under $maxPriceLabel BDT...",
      "3. Analyzing with AI...",
    )
  Surface(
    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
    shape = adaptiveShape(14.dp, fluentCorner = 6.dp, komiCorner = 2.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    modifier = modifier.fillMaxWidth().testTag("ai_analysis_progress_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      steps.forEachIndexed { index, label ->
        val stepNum = index + 1
        val isDone = stepNum < activeStep
        val isCurrent = stepNum == activeStep
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier =
              Modifier.size(18.dp)
                .clip(CircleShape)
                .background(
                  when {
                    isDone -> MaterialTheme.colorScheme.primary
                    isCurrent -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                  }
                ),
            contentAlignment = Alignment.Center,
          ) {
            if (isDone) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(12.dp),
              )
            } else {
              Text(
                text = stepNum.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color =
                  if (isCurrent) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
            color =
              when {
                isDone -> MaterialTheme.colorScheme.primary
                isCurrent -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

fun formatReportForShare(report: AiAnalysisReport): String = buildString {
  appendLine("LedgeX AI Advisor — ${report.marketCode} (${report.priceRangeLabel})")
  appendLine("Provider: ${report.providerLabel} (${report.modelId})")
  if (report.isCachedMarketData) appendLine("Note: Used cached/offline market data")
  if (report.isDseMarketClosed) appendLine("Note: DSE market closed (Sun–Thu, 10:00 AM – 2:30 PM BST)")
  appendLine()
  if (report.briefHeadline.isNotBlank()) {
    appendLine(report.briefHeadline)
    report.briefBullets.forEach { appendLine("• $it") }
    appendLine()
  }
  val pulseText = report.marketPulse.ifBlank { report.marketOutlook }
  if (pulseText.isNotBlank()) {
    appendLine("Market Pulse:")
    appendLine(pulseText)
    appendLine()
  }
  if (report.buySuggestions.isNotEmpty()) {
    appendLine("Top Suggested Stocks (Under Max Price):")
    report.buySuggestions.forEach { b ->
      val priceLabel = formatSharePrice(b.currentPrice, report.currencySymbol)
      appendLine("• ${b.symbol} — $priceLabel | ${b.whyMatchesPriceRange}")
      if (b.thesis.isNotBlank()) appendLine("  Why: ${b.thesis}")
      if (b.risks.isNotBlank()) appendLine("  Risk: ${b.risks}")
    }
    appendLine()
  }
  if (report.holdingAdvice.isNotEmpty()) {
    appendLine("Daily Holdings Action Plan:")
    report.holdingAdvice.forEach { h ->
      val pnlLabel =
        if (h.currentPrice > 0.0) " (net ${String.format(Locale.US, "%+.2f%%", h.unrealizedPnLPct)} after ~0.70% fee)"
        else " (quote unavailable)"
      appendLine("• ${h.symbol}: ${h.recommendation}$pnlLabel — ${h.rationale}")
      if (h.fundamentalSummary.isNotBlank()) appendLine("  ${h.fundamentalSummary}")
    }
    appendLine()
  }
  appendLine("Disclaimer:")
  append(report.disclaimer)
}
