package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.HistoricalPriceBar
import com.example.model.StockCatalogItem
import com.example.ui.FormatUtils
import com.example.ui.theme.StockFolioThemeTokens
import com.example.ui.theme.tabularMono

@Composable
fun StockDetailInspectDialog(
  item: StockCatalogItem,
  currencySymbol: String,
  inspectedHistory: List<HistoricalPriceBar>,
  isLoadingSecurityDetail: Boolean,
  securityDetailNote: String?,
  onFetchDetailsAndHistory: () -> Unit,
  onBuy: (StockCatalogItem) -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    title = {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "${item.symbol} • ${item.exchangeCode}",
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = item.companyName,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    text = {
      val financial = StockFolioThemeTokens.financial
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MetricDetailRow("Security Type", item.securityType.label)
        MetricDetailRow("Category", item.shareCategory.ifBlank { "Unavailable" })
        MetricDetailRow("Sector", item.sector?.takeIf { it.isNotBlank() } ?: "Unavailable")
        MetricDetailRow("Board", item.board?.takeIf { it.isNotBlank() } ?: "Unavailable")
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        MetricDetailRow(
          "Last Traded (LTP)",
          item.ltp?.let { FormatUtils.formatCurrency(it, currencySymbol) } ?: "Unavailable",
          bold = true,
        )
        MetricDetailRow(
          "Prev Close (YCP)",
          item.ycp?.let { FormatUtils.formatCurrency(it, currencySymbol) } ?: "Unavailable",
        )
        MetricDetailRow(
          "Open / Close",
          "${item.openPrice?.let { FormatUtils.formatCurrency(it, currencySymbol) } ?: "--"} / ${item.closePrice?.let { FormatUtils.formatCurrency(it, currencySymbol) } ?: "--"}",
        )
        MetricDetailRow(
          "Day High / Low",
          "${item.highPrice?.let { FormatUtils.formatCurrency(it, currencySymbol) } ?: "--"} / ${item.lowPrice?.let { FormatUtils.formatCurrency(it, currencySymbol) } ?: "--"}",
        )
        val chg = item.changePctNullable
        MetricDetailRow(
          "% Change",
          chg?.let { FormatUtils.formatPercent(it) } ?: "Unavailable",
          valueColor =
            when {
              chg == null -> MaterialTheme.colorScheme.onSurface
              chg >= 0.0 -> financial.gain
              else -> financial.loss
            },
        )
        MetricDetailRow(
          "Volume",
          item.volume?.let { FormatUtils.formatQuantity(it.toDouble()) } ?: "Unavailable",
        )
        MetricDetailRow(
          "Turnover",
          item.turnover?.let { FormatUtils.formatCurrency(it, currencySymbol) } ?: "Unavailable",
        )
        MetricDetailRow(
          "Trades",
          item.tradeCount?.toString() ?: "Unavailable",
        )
        MetricDetailRow(
          "Last Updated",
          FormatUtils.formatDateTime(item.quoteTimestampMillis ?: item.updatedAtMillis),
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        FilledTonalButton(
          onClick = onFetchDetailsAndHistory,
          enabled = !isLoadingSecurityDetail,
          shape = RoundedCornerShape(100.dp),
          modifier = Modifier.fillMaxWidth().testTag("fetch_security_history_button"),
        ) {
          if (isLoadingSecurityDetail) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
          } else {
            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
          }
          Spacer(modifier = Modifier.size(6.dp))
          Text(if (isLoadingSecurityDetail) "Fetching Archive..." else "Fetch Details & History")
        }

        if (!securityDetailNote.isNullOrBlank()) {
          Text(
            text = securityDetailNote,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        if (inspectedHistory.isNotEmpty()) {
          Text(
            text = "Historical Prices (${inspectedHistory.size})",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          inspectedHistory.take(10).forEach { bar ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = bar.tradeDateIso,
                style = MaterialTheme.typography.labelSmall.tabularMono(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              val barClose = bar.closePrice ?: bar.ltp
              Text(
                text =
                  "${barClose?.let { FormatUtils.formatCurrency(it, currencySymbol) } ?: "--"} (H:${bar.highPrice?.let { FormatUtils.formatQuantity(it) } ?: "--"} L:${bar.lowPrice?.let { FormatUtils.formatQuantity(it) } ?: "--"})",
                style = MaterialTheme.typography.labelSmall.tabularMono(),
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onBuy(item) },
        shape = RoundedCornerShape(100.dp),
      ) {
        Text("Buy ${item.symbol}")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
private fun MetricDetailRow(
  label: String,
  value: String,
  bold: Boolean = false,
  valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall.tabularMono(),
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
      color = valueColor,
    )
  }
}
