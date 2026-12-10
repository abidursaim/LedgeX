package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.CurrencyCatalog
import com.example.domain.CurrencyInfo
import com.example.model.AppThemeStyle
import com.example.ui.theme.LocalDesignTokens

@Composable
fun WorldCurrencyPickerDialog(
  currentSymbol: String,
  onSelectCurrency: (CurrencyInfo) -> Unit,
  onDismiss: () -> Unit,
) {
  val allCurrencies = remember { CurrencyCatalog.allCurrencies() }
  val detectedLocal = remember { CurrencyCatalog.resolveLocaleCurrency() }
  var query by remember { mutableStateOf("") }

  val filteredCurrencies by
    remember(allCurrencies) {
      derivedStateOf {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allCurrencies
        else
          allCurrencies.filter { item ->
            item.code.lowercase().contains(q) ||
              item.displayName.lowercase().contains(q) ||
              item.symbol.lowercase().contains(q)
          }
      }
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    AnimatedVisibility(
      visible = true,
      enter =
        fadeIn() +
          scaleIn(
            initialScale = 0.92f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
          ),
      exit = fadeOut() + scaleOut(targetScale = 0.94f),
    ) {
      val tokens = LocalDesignTokens.current
      Surface(
        shape = adaptiveShape(28.dp, fluentCorner = 8.dp, komiCorner = 2.dp),
        color =
          when (tokens.style) {
            AppThemeStyle.MATERIAL -> MaterialTheme.colorScheme.surfaceContainerLowest
            AppThemeStyle.FLUENT -> MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
            AppThemeStyle.KOMI -> MaterialTheme.colorScheme.surface
          },
        border = adaptiveContainerBorder(),
        tonalElevation = if (tokens.style == AppThemeStyle.MATERIAL) 6.dp else 0.dp,
        modifier =
          Modifier.fillMaxWidth(0.92f)
            .heightIn(max = 620.dp)
            .let { base ->
              if (tokens.style == AppThemeStyle.KOMI) {
                base.komiHardShadow(offsetDp = tokens.hardShadowOffsetDp, cornerRadius = 2.dp)
              } else base
            },
      ) {
        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Column {
                Text(
                  text = "World Currencies (${allCurrencies.size})",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Local default: ${detectedLocal.code} (${detectedLocal.symbol})",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            IconButton(onClick = onDismiss) {
              Icon(Icons.Rounded.Close, contentDescription = "Close")
            }
          }

          OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search BDT, USD, Euro, Taka...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
              if (query.isNotEmpty()) {
                IconButton(onClick = { query = "" }) {
                  Icon(Icons.Rounded.Close, contentDescription = "Clear")
                }
              }
            },
            singleLine = true,
            shape = adaptivePillShape(),
            modifier = Modifier.fillMaxWidth().testTag("world_currency_search_input"),
          )

          LazyColumn(
            modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(filteredCurrencies, key = { it.code }) { item ->
              val isSelected =
                currentSymbol == item.symbol || currentSymbol.equals(item.code, ignoreCase = true)
              AppCard(
                onClick = {
                  onSelectCurrency(item)
                  onDismiss()
                },
                selected = isSelected,
                materialContainerColor =
                  if (isSelected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceContainerLow,
                materialBorder =
                  if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                  else null,
                materialShape = RoundedCornerShape(16.dp),
                tintColor =
                  if (isSelected) MaterialTheme.colorScheme.primaryContainer else null,
                fluentCornerRadius = 6.dp,
                modifier = Modifier.fillMaxWidth().testTag("currency_row_${item.code.lowercase()}"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Surface(
                      shape = adaptiveShape(10.dp, fluentCorner = 4.dp),
                      color =
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                      Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(width = 48.dp, height = 34.dp),
                      ) {
                        Text(
                          text = item.symbol,
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.Bold,
                          color =
                            if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSecondaryContainer,
                          maxLines = 1,
                        )
                      }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Text(
                          text = item.code,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                        )
                        if (item.isLocalOrDefault) {
                          Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = adaptivePillShape(),
                          ) {
                            Text(
                              text = "Local",
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onTertiaryContainer,
                              modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                          }
                        }
                      }
                      Text(
                        text = item.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }

                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = "Selected",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
            }
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            AppTextButton(onClick = onDismiss) {
              Text("Close")
            }
          }
        }
      }
    }
  }
}
