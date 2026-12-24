package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AiClient
import com.example.ai.AiConnectionTestResult
import com.example.ai.AiKeyStore
import com.example.ai.AiModelEntry
import com.example.ai.AiProviderConfig
import com.example.ai.AiProviderType
import com.example.ai.OPENAI_COMPATIBLE_PRESETS
import java.util.UUID
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiProviderEditorDialog(
  existing: AiProviderConfig?,
  initialProviderType: AiProviderType = AiProviderType.OPENROUTER,
  onSave: (config: AiProviderConfig, newApiKeyOrNull: String?) -> Unit,
  onDelete: ((String) -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  var selectedType by remember(existing?.id, initialProviderType) {
    mutableStateOf(existing?.providerType ?: initialProviderType)
  }
  var displayName by remember(existing?.id, initialProviderType) {
    mutableStateOf(existing?.displayName ?: selectedType.shortLabel)
  }
  var modelId by remember(existing?.id, initialProviderType) {
    mutableStateOf(existing?.modelId ?: selectedType.defaultModel)
  }
  var customBaseUrl by remember(existing?.id, initialProviderType) {
    mutableStateOf(existing?.customBaseUrl ?: if (selectedType == AiProviderType.CUSTOM_OPENAI) selectedType.defaultBaseUrl else "")
  }
  val hasStoredKey = remember(existing?.id) {
    existing != null && AiKeyStore.hasApiKey(context, existing.id)
  }
  var apiKeyInput by remember(existing?.id) { mutableStateOf("") }
  var showKey by remember { mutableStateOf(false) }
  var isTesting by remember { mutableStateOf(false) }
  var testResult by remember { mutableStateOf<AiConnectionTestResult?>(null) }
  var validationError by remember { mutableStateOf<String?>(null) }

  var openRouterModels by remember { mutableStateOf<List<AiModelEntry>>(AiClient.fallbackOpenRouterModels()) }
  var modelSearchQuery by remember { mutableStateOf("") }
  var freeOnlyModels by remember { mutableStateOf(true) }
  var isLoadingModels by remember { mutableStateOf(false) }
  var modelLoadError by remember { mutableStateOf<String?>(null) }
  var isUsingFallbackModels by remember { mutableStateOf(true) }

  val loadOpenRouterModels: (Boolean) -> Unit = { forceRefresh ->
    if (!isLoadingModels) {
      isLoadingModels = true
      modelLoadError = null
      coroutineScope.launch {
        AiClient.fetchOpenRouterModels(forceRefresh = forceRefresh).fold(
          onSuccess = { loaded ->
            openRouterModels = loaded
            isUsingFallbackModels = false
            modelLoadError = null
          },
          onFailure = { err ->
            if (isUsingFallbackModels) {
              openRouterModels = AiClient.fallbackOpenRouterModels()
            }
            modelLoadError = err.localizedMessage ?: "Network unavailable"
          },
        )
        isLoadingModels = false
      }
    }
  }

  LaunchedEffect(selectedType) {
    if (selectedType == AiProviderType.OPENROUTER && isUsingFallbackModels && !isLoadingModels) {
      loadOpenRouterModels(false)
    }
  }

  val effectiveId = remember(existing?.id) { existing?.id ?: UUID.randomUUID().toString() }

  val buildDraftConfig: () -> AiProviderConfig = {
    AiProviderConfig(
      id = effectiveId,
      providerType = selectedType,
      displayName = displayName.trim().ifBlank { selectedType.shortLabel },
      modelId = modelId.trim().ifBlank { selectedType.defaultModel },
      customBaseUrl =
        if (selectedType == AiProviderType.CUSTOM_OPENAI) customBaseUrl.trim() else "",
      isActive = existing?.isActive ?: true,
      createdAtMillis = existing?.createdAtMillis?.takeIf { it > 0L } ?: System.currentTimeMillis(),
    )
  }

  AppAlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("ai_provider_editor_dialog"),
    icon = {
      Icon(
        imageVector = Icons.Rounded.AutoAwesome,
        contentDescription = "AI provider setup",
        tint = MaterialTheme.colorScheme.primary,
      )
    },
    title = {
      Text(
        text = if (existing == null) "Add AI Provider" else "Edit AI Provider",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(max = 460.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "Provider",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          AiProviderType.entries.forEach { type ->
            AppFilterChip(
              selected = selectedType == type,
              onClick = {
                if (selectedType != type) {
                  selectedType = type
                  if (existing == null) {
                    displayName = type.shortLabel
                  }
                  modelId = type.defaultModel
                  customBaseUrl =
                    if (type == AiProviderType.CUSTOM_OPENAI) type.defaultBaseUrl else ""
                  testResult = null
                  validationError = null
                }
              },
              label = {
                Text(
                  text = if (type == AiProviderType.OPENROUTER) "OpenRouter Free" else type.shortLabel,
                  style = MaterialTheme.typography.labelMedium,
                  maxLines = 1,
                  softWrap = false,
                )
              },
              modifier = Modifier.testTag("ai_provider_type_${type.name.lowercase()}"),
            )
          }
        }

        if (selectedType == AiProviderType.OPENROUTER) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            shape = adaptiveShape(12.dp, fluentCorner = 6.dp, komiCorner = 2.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Defaults to 'openrouter/free' (auto-routes free models). Search or filter the live Model Index below, and get a free key at openrouter.ai/keys.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        } else if (selectedType == AiProviderType.GEMINI) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            shape = adaptiveShape(12.dp, fluentCorner = 6.dp, komiCorner = 2.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "API Key mode enabled (sent securely via x-goog-api-key header). Paste your key from aistudio.google.com/apikey — encrypted locally with Android Keystore.",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        } else if (selectedType == AiProviderType.CUSTOM_OPENAI) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            shape = adaptiveShape(12.dp, fluentCorner = 6.dp, komiCorner = 2.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "API Key mode for Groq, Gemini OpenAI-Compat, DeepSeek, Mistral, or any OpenAI-compatible URL. Tap a quick preset below (Ollama Local works without a key).",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OPENAI_COMPATIBLE_PRESETS.forEach { preset ->
              val isMatched =
                customBaseUrl.trim().trimEnd('/').equals(preset.baseUrl.trimEnd('/'), ignoreCase = true)
              AppFilterChip(
                selected = isMatched,
                onClick = {
                  customBaseUrl = preset.baseUrl
                  modelId = preset.defaultModel
                  if (existing == null) displayName = preset.label
                  testResult = null
                  validationError = null
                },
                label = {
                  Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false,
                  )
                },
                modifier = Modifier.testTag("ai_compat_preset_${preset.label.lowercase().replace(' ', '_')}"),
              )
            }
          }
        }

        OutlinedTextField(
          value = displayName,
          onValueChange = { displayName = it },
          label = { Text("Label", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          singleLine = true,
          shape = adaptiveFieldShape(12.dp),
          modifier = Modifier.fillMaxWidth().testTag("ai_provider_name_input"),
        )

        OutlinedTextField(
          value = modelId,
          onValueChange = {
            modelId = it
            testResult = null
          },
          label = { Text("Model ID", maxLines = 1, overflow = TextOverflow.Ellipsis) },
          singleLine = true,
          shape = adaptiveFieldShape(12.dp),
          supportingText = {
            Text(
              if (selectedType == AiProviderType.OPENROUTER)
                "Defaults to 'openrouter/free' — pick from Model Index or enter any ID"
              else "Tap a preset below or enter any supported model ID"
            )
          },
          modifier = Modifier.fillMaxWidth().testTag("ai_provider_model_input"),
        )

        if (selectedType == AiProviderType.OPENROUTER) {
          OpenRouterModelBrowser(
            models = openRouterModels,
            selectedModelId = modelId,
            searchQuery = modelSearchQuery,
            freeOnly = freeOnlyModels,
            isLoading = isLoadingModels,
            loadError = modelLoadError,
            isUsingFallback = isUsingFallbackModels,
            onSearchQueryChange = { modelSearchQuery = it },
            onFreeOnlyChange = { freeOnlyModels = it },
            onSelectModel = { entry ->
              modelId = entry.id
              testResult = null
            },
            onRefresh = { loadOpenRouterModels(true) },
          )
        } else {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            selectedType.presetModels.forEach { preset ->
              val shortPreset = preset.substringAfterLast('/')
              AppFilterChip(
                selected = modelId.trim() == preset,
                onClick = {
                  modelId = preset
                  testResult = null
                },
                label = {
                  Text(
                    text = shortPreset,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
              )
            }
          }
        }

        if (selectedType == AiProviderType.CUSTOM_OPENAI) {
          OutlinedTextField(
            value = customBaseUrl,
            onValueChange = {
              customBaseUrl = it
              testResult = null
              validationError = null
            },
            label = { Text("Base URL", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            placeholder = { Text("https://api.groq.com/openai/v1") },
            singleLine = true,
            shape = adaptiveFieldShape(12.dp),
            supportingText = {
              Text("HTTPS required for remote APIs; localhost allowed for Ollama / LM Studio")
            },
            modifier = Modifier.fillMaxWidth().testTag("ai_provider_baseurl_input"),
          )
        }

        OutlinedTextField(
          value = apiKeyInput,
          onValueChange = {
            apiKeyInput = it
            validationError = null
            testResult = null
          },
          label = {
            Text(
              text = if (hasStoredKey) "API Key (optional)" else "API Key",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          placeholder = {
            Text(
              text =
                if (hasStoredKey) "Leave blank to keep saved key"
                else selectedType.keyHint,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          singleLine = true,
          shape = adaptiveFieldShape(12.dp),
          visualTransformation =
            if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(
              onClick = { showKey = !showKey },
              modifier = Modifier.testTag("ai_provider_toggle_key_visibility"),
            ) {
              Icon(
                imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                contentDescription = if (showKey) "Hide API key" else "Show API key",
              )
            }
          },
          supportingText = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = "Encrypted locally with Android Keystore AES-256-GCM",
                style = MaterialTheme.typography.labelSmall,
              )
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("ai_provider_key_input"),
        )

        val draft = buildDraftConfig()
        val keyForTest =
          apiKeyInput.trim().ifBlank {
            if (existing != null) AiKeyStore.readApiKey(context, existing.id) else ""
          }

        AppOutlinedButton(
          onClick = {
            validationError = null
            val urlCheck = AiClient.validateEndpointUrl(draft.effectiveBaseUrl)
            if (urlCheck.isFailure) {
              validationError = urlCheck.exceptionOrNull()?.localizedMessage
              return@AppOutlinedButton
            }
            isTesting = true
            testResult = null
            coroutineScope.launch {
              val res = AiClient.testConnection(draft, keyForTest)
              testResult = res
              isTesting = false
            }
          },
          enabled = !isTesting,
          materialShape = adaptivePillShape(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_provider_test_button"),
        ) {
          if (isTesting) {
            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
          } else {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          }
          Spacer(modifier = Modifier.size(6.dp))
          Text(
            text = if (isTesting) "Testing connection…" else "Test Connection",
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            softWrap = false,
          )
        }

        if (validationError != null) {
          Text(
            text = validationError.orEmpty(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }

        testResult?.let { result ->
          Surface(
            color =
              if (result.ok) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
              else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
            border =
              BorderStroke(
                1.dp,
                if (result.ok) MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
              ),
            shape = adaptiveShape(12.dp, fluentCorner = 6.dp, komiCorner = 2.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = if (result.ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint =
                  if (result.ok) MaterialTheme.colorScheme.onSecondaryContainer
                  else MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = result.message,
                style = MaterialTheme.typography.bodySmall,
                color =
                  if (result.ok) MaterialTheme.colorScheme.onSecondaryContainer
                  else MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        if (existing != null && onDelete != null) {
          AppTextButton(
            onClick = { onDelete(existing.id) },
            modifier = Modifier.heightIn(min = 48.dp).testTag("ai_provider_delete_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = "Delete provider",
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
              text = "Delete Provider",
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }
    },
    confirmButton = {
      AppButton(
        onClick = {
          val draft = buildDraftConfig()
          val urlCheck = AiClient.validateEndpointUrl(draft.effectiveBaseUrl)
          if (urlCheck.isFailure) {
            validationError = urlCheck.exceptionOrNull()?.localizedMessage
            return@AppButton
          }
          val isLocal =
            draft.providerType == AiProviderType.CUSTOM_OPENAI &&
              AiClient.isLocalHostUrl(draft.effectiveBaseUrl)
          val typedKey = apiKeyInput.trim()
          if (!isLocal && typedKey.isEmpty() && !hasStoredKey) {
            validationError = "Please enter an API key (or use a local Ollama/LM Studio URL)."
            return@AppButton
          }
          onSave(draft, if (typedKey.isNotEmpty()) typedKey else null)
        },
        materialShape = adaptivePillShape(),
        modifier = Modifier.heightIn(min = 48.dp).testTag("ai_provider_save_button"),
      ) {
        Text("Save Provider", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
      }
    },
    dismissButton = {
      AppOutlinedButton(
        onClick = onDismiss,
        materialShape = adaptivePillShape(),
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text("Cancel", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
      }
    },
  )
}
