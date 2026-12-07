package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.HoldingPosition
import com.example.ui.FormatUtils
import com.example.ui.theme.tabularMono

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryManagerDialog(
  categories: List<String>,
  onAddCategory: (String) -> Unit,
  onRemoveCategory: (String) -> Unit,
  onRestoreDefaults: () -> Unit,
  onDismiss: () -> Unit,
) {
  var newCategory by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    title = {
      Text(
        text = "Manage Share Categories",
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
          text = "Tap the × on any category to remove it, or add custom tiers (e.g. A, B, C, N, Z, SME, ETF).",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = newCategory,
            onValueChange = { newCategory = it.take(20) },
            label = { Text("New category") },
            singleLine = true,
            keyboardOptions =
              KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.weight(1f).testTag("new_category_input"),
          )
          IconButton(
            onClick = {
              if (newCategory.isNotBlank()) {
                onAddCategory(newCategory)
                newCategory = ""
              }
            },
            modifier = Modifier.size(48.dp).testTag("add_category_confirm_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = "Add category",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }

        if (categories.isEmpty()) {
          Text(
            text = "No categories configured. Add one above or restore A, B, C, N, Z.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            categories.forEach { cat ->
              InputChip(
                selected = false,
                onClick = { onRemoveCategory(cat) },
                label = { Text(cat, fontWeight = FontWeight.SemiBold) },
                trailingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove category $cat",
                    modifier = Modifier.size(16.dp),
                  )
                },
                shape = RoundedCornerShape(100.dp),
              )
            }
          }
        }

        OutlinedButton(
          onClick = onRestoreDefaults,
          shape = RoundedCornerShape(100.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(
            imageVector = Icons.Rounded.RestartAlt,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(6.dp))
          Text("Restore Default (A, B, C, N, Z)")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onDismiss,
        shape = RoundedCornerShape(100.dp),
      ) {
        Text("Done")
      }
    },
  )
}

@Composable
fun UpdatePriceDialog(
  holding: HoldingPosition,
  currencySymbol: String,
  onSavePrice: (Double) -> Unit,
  onDismiss: () -> Unit,
) {
  var priceText by remember(holding.key) {
    mutableStateOf(
      if (holding.effectivePrice > 0.0) holding.effectivePrice.toString() else ""
    )
  }
  val parsedPrice = priceText.toDoubleOrNull()
  val isValid = parsedPrice != null && parsedPrice > 0.0

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    title = {
      Text(
        text = "Update ${holding.symbol} Price",
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text =
            "${holding.marketType} • Cat ${holding.shareCategory} • Avg Cost ${
              FormatUtils.formatCurrency(holding.avgBuyPrice, currencySymbol)
            }",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = priceText,
          onValueChange = { input ->
            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
              priceText = input
            }
          },
          label = { Text("Current Market Price ($currencySymbol)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("update_price_input"),
        )
        if (parsedPrice != null && parsedPrice > 0.0) {
          val projectedVal = holding.sharesHeld * parsedPrice
          val projectedPnL = projectedVal - holding.totalCostBasis
          Text(
            text =
              "Projected Value: ${FormatUtils.formatCurrency(projectedVal, currencySymbol)} (${
                FormatUtils.formatCurrency(projectedPnL, currencySymbol, showSign = true)
              })",
            style = MaterialTheme.typography.labelMedium.tabularMono(),
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { if (parsedPrice != null && parsedPrice > 0.0) onSavePrice(parsedPrice) },
        enabled = isValid,
        shape = RoundedCornerShape(100.dp),
        modifier = Modifier.testTag("save_price_button"),
      ) {
        Text("Update Price")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}
