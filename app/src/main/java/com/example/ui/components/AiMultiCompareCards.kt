package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiMultiProviderBatch
import com.example.ai.AiProviderRunResult
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiConsensusBanner(
  batch: AiMultiProviderBatch,
  onViewFullAdvice: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val totalOk = batch.successfulResults.size
  if (totalOk < 2) return
  val consensusBuys = batch.consensusBuySymbols
  val consensusSells = batch.consensusSellSymbols

  AppCard(
    materialContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
    materialShape = adaptiveShape(18.dp),
    materialBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
    modifier = modifier.fillMaxWidth().testTag("ai_consensus_banner"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Groups,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Multi-AI Consensus ($totalOk providers)",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (consensusBuys.isEmpty() && consensusSells.isEmpty()) {
        Text(
          text = "Each AI chose different symbols this run — compare their reasoning below.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f),
        )
      } else {
        if (consensusBuys.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Agreed buy ideas",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f),
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              consensusBuys.entries.sortedByDescending { it.value }.forEach { (sym, count) ->
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = adaptivePillShape(),
                ) {
                  Text(
                    text = "$sym ($count/$totalOk)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  )
                }
              }
            }
          }
        }
        if (consensusSells.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Agreed sell / trim alerts",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f),
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              consensusSells.entries.sortedByDescending { it.value }.forEach { (sym, count) ->
                Surface(
                  color = MaterialTheme.colorScheme.errorContainer,
                  shape = adaptivePillShape(),
                ) {
                  Text(
                    text = "$sym ($count/$totalOk)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  )
                }
              }
            }
          }
        }
      }

      if (onViewFullAdvice != null) {
        AppFilledTonalButton(
          onClick = onViewFullAdvice,
          materialShape = adaptivePillShape(),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_view_full_advice_button"),
        ) {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.size(6.dp))
          Text(
            text = "Open Full Suggestions & Holdings Plan",
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiProviderComparisonCard(
  run: AiProviderRunResult,
  currencySymbol: String,
  onOpenFullReport: () -> Unit,
  onRetryProvider: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val report = run.report
  val cardShape = adaptiveShape(18.dp)
  val latencyLabel =
    if (run.latencyMillis > 0L) String.format(Locale.US, "%.1fs", run.latencyMillis / 1000.0)
    else ""

  AppCard(
    onClick = if (report != null) onOpenFullReport else null,
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    materialShape = cardShape,
    materialBorder =
      if (report == null) BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
      else null,
    modifier = modifier.fillMaxWidth().testTag("ai_compare_card_${run.providerId}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = if (report != null) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
          contentDescription = if (report != null) "Succeeded" else "Failed",
          tint = if (report != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
          modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
          Text(
            text = run.providerLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              buildString {
                append(run.modelId.substringAfterLast('/'))
                if (latencyLabel.isNotEmpty()) append(" • $latencyLabel")
              },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (report != null) {
          Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = adaptivePillShape()) {
            Text(
              text = "${report.buySuggestions.size} buys",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        } else {
          Surface(color = MaterialTheme.colorScheme.errorContainer, shape = adaptivePillShape()) {
            Text(
              text = "Failed",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onErrorContainer,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      if (report == null) {
        Text(
          text = run.errorMessage ?: "Provider request failed.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
        AppOutlinedButton(
          onClick = onRetryProvider,
          materialShape = adaptivePillShape(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.size(6.dp))
          Text(
            text = "Retry ${run.providerLabel}",
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      } else {
        if (report.briefHeadline.isNotBlank()) {
          Text(
            text = report.briefHeadline,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (report.buySuggestions.isNotEmpty()) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            report.buySuggestions.take(5).forEach { pick ->
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = adaptiveShape(8.dp, fluentCorner = 4.dp, komiCorner = 2.dp),
              ) {
                Text(
                  text =
                    if (pick.currentPrice > 0.0) {
                      "${pick.symbol} ${formatSharePrice(pick.currentPrice, currencySymbol)}"
                    } else {
                      pick.symbol
                    },
                  style = MaterialTheme.typography.labelSmall,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                )
              }
            }
          }
        }
        val sells = report.holdingAdvice.filter { it.isSellSignal }
        if (sells.isNotEmpty()) {
          Text(
            text = "Sell watch: ${sells.joinToString(", ") { "${it.recommendation} ${it.symbol}" }}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
          )
        } else if (report.holdingAdvice.isNotEmpty()) {
          Text(
            text = "Holdings: ${report.holdingAdvice.take(4).joinToString(", ") { "${it.recommendation} ${it.symbol}" }}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.End,
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.size(6.dp))
          Text(
            text = "Inspect full report",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            softWrap = false,
          )
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}
