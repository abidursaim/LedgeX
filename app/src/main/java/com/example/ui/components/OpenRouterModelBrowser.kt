package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiClient
import com.example.ai.AiModelEntry

private const val MAX_VISIBLE_MODEL_ROWS = 40

@Composable
fun OpenRouterModelBrowser(
  models: List<AiModelEntry>,
  selectedModelId: String,
  searchQuery: String,
  freeOnly: Boolean,
  isLoading: Boolean,
  loadError: String?,
  isUsingFallback: Boolean,
  onSearchQueryChange: (String) -> Unit,
  onFreeOnlyChange: (Boolean) -> Unit,
  onSelectModel: (AiModelEntry) -> Unit,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val freeCount = remember(models) { models.count { it.isFree } }
  val filteredModels = remember(models, searchQuery, freeOnly) {
    AiClient.filterOpenRouterModels(models, searchQuery, freeOnly)
  }
  val visibleModels = remember(filteredModels) { filteredModels.take(MAX_VISIBLE_MODEL_ROWS) }
  val containerShape = adaptiveShape(14.dp, fluentCorner = 6.dp, komiCorner = 2.dp)

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = containerShape,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    modifier = modifier.fillMaxWidth().testTag("ai_openrouter_model_browser"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "Model Index",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Surface(
          color =
            if (freeOnly) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.secondaryContainer,
          shape = adaptivePillShape(),
        ) {
          Text(
            text =
              if (freeOnly) "$freeCount free"
              else "${models.size} total",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color =
              if (freeOnly) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
        IconButton(
          onClick = onRefresh,
          enabled = !isLoading,
          modifier = Modifier.testTag("ai_openrouter_refresh_models_button"),
        ) {
          if (isLoading) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
          } else {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "Refresh OpenRouter model index",
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AppFilterChip(
          selected = freeOnly,
          onClick = { onFreeOnlyChange(true) },
          label = { Text("Free Only", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
          modifier = Modifier.testTag("ai_openrouter_free_only_chip"),
        )
        AppFilterChip(
          selected = !freeOnly,
          onClick = { onFreeOnlyChange(false) },
          label = { Text("All Models", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
          modifier = Modifier.testTag("ai_openrouter_all_models_chip"),
        )
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = {
          Text(
            text = "Search llama, deepseek, qwen, gemini…",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        },
        trailingIcon =
          if (searchQuery.isNotEmpty()) {
            {
              IconButton(onClick = { onSearchQueryChange("") }) {
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Clear search",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          } else null,
        singleLine = true,
        shape = adaptiveFieldShape(12.dp),
        modifier = Modifier.fillMaxWidth().testTag("ai_openrouter_search_input"),
      )

      if (isUsingFallback && loadError != null) {
        Text(
          text = "Offline presets shown ($loadError)",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (isLoading && models.isEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.size(8.dp))
          Text(
            text = "Loading OpenRouter model index…",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else if (visibleModels.isEmpty()) {
        Text(
          text =
            if (freeOnly) "No free models match \"$searchQuery\". Try \"All Models\" or another keyword."
            else "No models match \"$searchQuery\".",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 8.dp),
        )
      } else {
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .heightIn(max = 216.dp)
              .verticalScroll(rememberScrollState()),
        ) {
          visibleModels.forEachIndexed { index, entry ->
            val isSelected = selectedModelId.trim().equals(entry.id, ignoreCase = true)
            val rowShape = adaptiveShape(10.dp, fluentCorner = 4.dp, komiCorner = 2.dp)
            Surface(
              color =
                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                else MaterialTheme.colorScheme.surfaceContainerLow,
              shape = rowShape,
              modifier =
                Modifier.fillMaxWidth()
                  .clip(rowShape)
                  .clickable { onSelectModel(entry) }
                  .testTag("ai_openrouter_model_item_$index"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                  Text(
                    text = entry.name,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color =
                      if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                      else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val ctx = entry.formattedContextLength()
                  Text(
                    text = if (ctx.isNotEmpty()) "${entry.id} • $ctx" else entry.id,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (entry.isFree) {
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = adaptivePillShape(),
                  ) {
                    Text(
                      text = "FREE",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      maxLines = 1,
                      softWrap = false,
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                  }
                }
                if (isSelected) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected model",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
            if (index < visibleModels.lastIndex) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            }
          }
          if (filteredModels.size > MAX_VISIBLE_MODEL_ROWS) {
            Text(
              text = "Showing top $MAX_VISIBLE_MODEL_ROWS of ${filteredModels.size} — search to narrow further.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
            )
          }
        }
      }
    }
  }
}
