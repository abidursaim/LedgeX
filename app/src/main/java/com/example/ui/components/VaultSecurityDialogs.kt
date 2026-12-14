package com.example.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.security.VaultCryptoEngine
import com.example.security.VaultLockType
import java.util.Locale

private val NUMBERED_WORD_PREFIX_REGEX = Regex("^\\d+[.):\\-]+$")
private val INLINE_INDEX_REGEX = Regex("^\\d+[.):\\-]+")

internal fun parsePhraseWordsIntoBoxes(
  raw: String,
  startIndex: Int,
  currentWords: List<String>,
): Pair<List<String>, Int> {
  val sanitized = currentWords.toMutableList()
  while (sanitized.size < 12) sanitized.add("")

  val tokens =
    raw.trim()
      .lowercase(Locale.US)
      .split(Regex("[\\s,;]+"))
      .map { token ->
        if (NUMBERED_WORD_PREFIX_REGEX.matches(token)) ""
        else token.replace(INLINE_INDEX_REGEX, "").filter { it.isLetter() }
      }
      .filter { it.isNotEmpty() }

  if (tokens.isEmpty()) return sanitized to startIndex
  var cursor = startIndex.coerceIn(0, 11)
  for (token in tokens) {
    if (cursor >= 12) break
    sanitized[cursor] = token
    cursor++
  }
  val nextFocus = cursor.coerceAtMost(11)
  return sanitized to nextFocus
}

internal fun parseHexIntoBlocks(
  raw: String,
  startIndex: Int,
  currentBlocks: List<String>,
): Pair<List<String>, Int> {
  val sanitized = currentBlocks.toMutableList()
  while (sanitized.size < 16) sanitized.add("")

  val hexChars =
    raw.uppercase(Locale.US).filter { ch ->
      ch in '0'..'9' || ch in 'A'..'F'
    }
  if (hexChars.isEmpty()) {
    sanitized[startIndex.coerceIn(0, 15)] = ""
    return sanitized to startIndex.coerceIn(0, 15)
  }

  var cursor = startIndex.coerceIn(0, 15)
  val chunks = hexChars.chunked(4)
  for (chunk in chunks) {
    if (cursor >= 16) break
    sanitized[cursor] = chunk
    cursor++
  }
  val lastFilledIdx = (cursor - 1).coerceIn(0, 15)
  val nextFocus =
    if (sanitized[lastFilledIdx].length == 4 && lastFilledIdx < 15) lastFilledIdx + 1
    else lastFilledIdx
  return sanitized to nextFocus
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeedPhrase12BoxGrid(
  words: List<String>,
  onWordsChange: (List<String>) -> Unit,
  onDone: () -> Unit,
  modifier: Modifier = Modifier,
) {
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current
  val normalizedWords = remember(words) { List(12) { idx -> words.getOrElse(idx) { "" } } }
  val focusRequesters = remember { List(12) { FocusRequester() } }
  var focusedIndex by remember { mutableIntStateOf(0) }

  val filledCount = normalizedWords.count { it.isNotBlank() }
  val currentFocusedWord = normalizedWords[focusedIndex].trim().lowercase(Locale.US)
  val suggestions =
    remember(currentFocusedWord) {
      if (currentFocusedWord.isEmpty()) emptyList()
      else {
        VaultCryptoEngine.RECOVERY_WORDLIST.filter {
          it.startsWith(currentFocusedWord) && it != currentFocusedWord
        }.take(5)
      }
    }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Recovery Words ($filledCount / 12)",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        AppTextButton(
          onClick = {
            val clip = clipboardManager.getText()?.text.orEmpty()
            if (clip.isNotBlank()) {
              val (updated, nextIdx) = parsePhraseWordsIntoBoxes(clip, 0, List(12) { "" })
              onWordsChange(updated)
              runCatching { focusRequesters[nextIdx].requestFocus() }
            }
          },
          modifier = Modifier.heightIn(min = 36.dp).testTag("seed_grid_paste_button"),
        ) {
          Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(14.dp))
          Spacer(modifier = Modifier.size(4.dp))
          Text("Paste", style = MaterialTheme.typography.labelSmall)
        }
        if (filledCount > 0) {
          AppTextButton(
            onClick = {
              onWordsChange(List(12) { "" })
              runCatching { focusRequesters[0].requestFocus() }
            },
            modifier = Modifier.heightIn(min = 36.dp).testTag("seed_grid_clear_button"),
          ) {
            Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.size(4.dp))
            Text("Clear", style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
      for (row in 0 until 4) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          for (col in 0 until 3) {
            val idx = row * 3 + col
            val wordValue = normalizedWords[idx]
            val isFocused = focusedIndex == idx
            val isKnownWord = wordValue.isNotBlank() && wordValue in VaultCryptoEngine.RECOVERY_WORDLIST
            val borderColor =
              when {
                isFocused -> MaterialTheme.colorScheme.primary
                isKnownWord -> MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                wordValue.isNotBlank() -> MaterialTheme.colorScheme.outline
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
              }
            val containerColor =
              when {
                isFocused -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
                wordValue.isNotBlank() -> MaterialTheme.colorScheme.surfaceContainerHigh
                else -> MaterialTheme.colorScheme.surfaceContainerLow
              }

            Surface(
              color = containerColor,
              shape = adaptiveFieldShape(10.dp),
              border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor),
              modifier =
                Modifier.weight(1f)
                  .heightIn(min = 52.dp)
                  .clickable { runCatching { focusRequesters[idx].requestFocus() } },
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "${idx + 1}.",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color =
                      if (isFocused) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  if (isKnownWord) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(11.dp),
                    )
                  }
                }
                BasicTextField(
                  value = wordValue,
                  onValueChange = { incoming ->
                    val hasSeparator =
                      incoming.contains(' ') || incoming.contains('\n') || incoming.contains(',')
                    val tokenCount =
                      incoming.trim().split(Regex("[\\s,;]+")).count { it.isNotBlank() }
                    if (tokenCount > 1) {
                      val (updated, nextIdx) =
                        parsePhraseWordsIntoBoxes(incoming, idx, normalizedWords)
                      onWordsChange(updated)
                      if (nextIdx != idx) {
                        runCatching { focusRequesters[nextIdx].requestFocus() }
                      }
                    } else if (hasSeparator && incoming.trim().isNotEmpty()) {
                      val cleaned =
                        incoming.trim().lowercase(Locale.US).filter { it.isLetter() }
                      val next = normalizedWords.toMutableList()
                      next[idx] = cleaned
                      onWordsChange(next)
                      if (idx < 11) {
                        runCatching { focusRequesters[idx + 1].requestFocus() }
                      } else {
                        onDone()
                      }
                    } else {
                      val cleaned = incoming.lowercase(Locale.US).filter { it.isLetter() }
                      val next = normalizedWords.toMutableList()
                      next[idx] = cleaned
                      onWordsChange(next)
                    }
                  },
                  singleLine = true,
                  textStyle =
                    TextStyle(
                      fontFamily = FontFamily.Monospace,
                      fontSize = 12.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onSurface,
                    ),
                  cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                  keyboardOptions =
                    KeyboardOptions(
                      capitalization = KeyboardCapitalization.None,
                      autoCorrectEnabled = false,
                      keyboardType = KeyboardType.Ascii,
                      imeAction = if (idx < 11) ImeAction.Next else ImeAction.Done,
                    ),
                  keyboardActions =
                    KeyboardActions(
                      onNext = {
                        if (idx < 11) runCatching { focusRequesters[idx + 1].requestFocus() }
                      },
                      onDone = { onDone() },
                    ),
                  decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                      if (wordValue.isEmpty()) {
                        Text(
                          text = "word",
                          style = MaterialTheme.typography.bodySmall,
                          fontSize = 11.sp,
                          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        )
                      }
                      innerTextField()
                    }
                  },
                  modifier =
                    Modifier.fillMaxWidth()
                      .focusRequester(focusRequesters[idx])
                      .onFocusChanged { state ->
                        if (state.isFocused) focusedIndex = idx
                      }
                      .onPreviewKeyEvent { keyEvent ->
                        if (
                          keyEvent.type == KeyEventType.KeyDown &&
                            keyEvent.key == Key.Backspace &&
                            wordValue.isEmpty() &&
                            idx > 0
                        ) {
                          runCatching { focusRequesters[idx - 1].requestFocus() }
                          true
                        } else {
                          false
                        }
                      }
                      .testTag("seed_word_box_$idx"),
                )
              }
            }
          }
        }
      }
    }

    if (suggestions.isNotEmpty()) {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        suggestions.forEach { candidate ->
          AppAssistChip(
            onClick = {
              val next = normalizedWords.toMutableList()
              next[focusedIndex] = candidate
              onWordsChange(next)
              if (focusedIndex < 11) {
                runCatching { focusRequesters[focusedIndex + 1].requestFocus() }
              }
            },
            label = {
              Text(
                text = candidate,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
              )
            },
            modifier = Modifier.testTag("seed_suggestion_$candidate"),
          )
        }
      }
    }
  }
}

@Composable
fun WhatsApp64KeyGrid(
  blocks: List<String>,
  onBlocksChange: (List<String>) -> Unit,
  onDone: () -> Unit,
  modifier: Modifier = Modifier,
) {
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current
  val normalizedBlocks = remember(blocks) { List(16) { idx -> blocks.getOrElse(idx) { "" } } }
  val focusRequesters = remember { List(16) { FocusRequester() } }
  var focusedIndex by remember { mutableIntStateOf(0) }

  val totalChars = normalizedBlocks.sumOf { it.length }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "64-Char Key ($totalChars / 64 hex)",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color =
          if (totalChars == 64) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        AppTextButton(
          onClick = {
            val clip = clipboardManager.getText()?.text.orEmpty()
            if (clip.isNotBlank()) {
              val (updated, nextIdx) = parseHexIntoBlocks(clip, 0, List(16) { "" })
              onBlocksChange(updated)
              runCatching { focusRequesters[nextIdx].requestFocus() }
            }
          },
          modifier = Modifier.heightIn(min = 36.dp).testTag("whatsapp_grid_paste_button"),
        ) {
          Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(14.dp))
          Spacer(modifier = Modifier.size(4.dp))
          Text("Paste Key", style = MaterialTheme.typography.labelSmall)
        }
        if (totalChars > 0) {
          AppTextButton(
            onClick = {
              onBlocksChange(List(16) { "" })
              runCatching { focusRequesters[0].requestFocus() }
            },
            modifier = Modifier.heightIn(min = 36.dp).testTag("whatsapp_grid_clear_button"),
          ) {
            Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.size(4.dp))
            Text("Clear", style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
      for (row in 0 until 4) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          for (col in 0 until 4) {
            val idx = row * 4 + col
            val blockValue = normalizedBlocks[idx]
            val isFocused = focusedIndex == idx
            val isComplete = blockValue.length == 4
            val borderColor =
              when {
                isFocused -> MaterialTheme.colorScheme.primary
                isComplete -> MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                blockValue.isNotEmpty() -> MaterialTheme.colorScheme.outline
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
              }
            val containerColor =
              when {
                isFocused -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
                isComplete -> MaterialTheme.colorScheme.surfaceContainerHigh
                else -> MaterialTheme.colorScheme.surfaceContainerLow
              }

            Surface(
              color = containerColor,
              shape = adaptiveFieldShape(10.dp),
              border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor),
              modifier =
                Modifier.weight(1f)
                  .heightIn(min = 48.dp)
                  .clickable { runCatching { focusRequesters[idx].requestFocus() } },
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp),
              ) {
                BasicTextField(
                  value = blockValue,
                  onValueChange = { incoming ->
                    val filtered =
                      incoming.uppercase(Locale.US).filter { ch ->
                        ch in '0'..'9' || ch in 'A'..'F'
                      }
                    if (filtered.length > 4) {
                      val (updated, nextIdx) =
                        parseHexIntoBlocks(filtered, idx, normalizedBlocks)
                      onBlocksChange(updated)
                      runCatching { focusRequesters[nextIdx].requestFocus() }
                    } else {
                      val next = normalizedBlocks.toMutableList()
                      next[idx] = filtered
                      onBlocksChange(next)
                      if (filtered.length == 4 && idx < 15) {
                        runCatching { focusRequesters[idx + 1].requestFocus() }
                      }
                    }
                  },
                  singleLine = true,
                  textStyle =
                    TextStyle(
                      fontFamily = FontFamily.Monospace,
                      fontSize = 13.sp,
                      fontWeight = FontWeight.Bold,
                      letterSpacing = 1.sp,
                      textAlign = TextAlign.Center,
                      color = MaterialTheme.colorScheme.onSurface,
                    ),
                  cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                  keyboardOptions =
                    KeyboardOptions(
                      capitalization = KeyboardCapitalization.Characters,
                      autoCorrectEnabled = false,
                      keyboardType = KeyboardType.Ascii,
                      imeAction = if (idx < 15) ImeAction.Next else ImeAction.Done,
                    ),
                  keyboardActions =
                    KeyboardActions(
                      onNext = {
                        if (idx < 15) runCatching { focusRequesters[idx + 1].requestFocus() }
                      },
                      onDone = { onDone() },
                    ),
                  decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.Center) {
                      if (blockValue.isEmpty()) {
                        Text(
                          text = "••••",
                          style = MaterialTheme.typography.bodySmall,
                          fontFamily = FontFamily.Monospace,
                          fontSize = 12.sp,
                          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                          textAlign = TextAlign.Center,
                        )
                      }
                      innerTextField()
                    }
                  },
                  modifier =
                    Modifier.fillMaxWidth()
                      .focusRequester(focusRequesters[idx])
                      .onFocusChanged { state ->
                        if (state.isFocused) focusedIndex = idx
                      }
                      .onPreviewKeyEvent { keyEvent ->
                        if (
                          keyEvent.type == KeyEventType.KeyDown &&
                            keyEvent.key == Key.Backspace &&
                            blockValue.isEmpty() &&
                            idx > 0
                        ) {
                          val next = normalizedBlocks.toMutableList()
                          if (next[idx - 1].isNotEmpty()) {
                            next[idx - 1] = next[idx - 1].dropLast(1)
                            onBlocksChange(next)
                          }
                          runCatching { focusRequesters[idx - 1].requestFocus() }
                          true
                        } else {
                          false
                        }
                      }
                      .testTag("hex_block_box_$idx"),
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EncryptionLockSetupOverlay(
  isRotateMode: Boolean,
  isBusy: Boolean,
  errorMessage: String?,
  onSaveBackupKey: (VaultLockType, String) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current

  var selectedType by remember { mutableStateOf(VaultLockType.PASSCODE) }
  var passcodeInput by remember { mutableStateOf("") }
  var passcodeConfirm by remember { mutableStateOf("") }
  var showPasscode by remember { mutableStateOf(false) }

  var generatedWords by remember { mutableStateOf(VaultCryptoEngine.generateRecoveryPhrase(12)) }
  var customPhraseMode by remember { mutableStateOf(false) }
  var customPhraseWords by remember { mutableStateOf(List(12) { "" }) }

  var generatedCode by remember { mutableStateOf(VaultCryptoEngine.generateRecoveryCode()) }
  var customCodeMode by remember { mutableStateOf(false) }
  var customCodeBlocks by remember { mutableStateOf(List(16) { "" }) }

  var confirmedSaved by remember { mutableStateOf(false) }
  var copiedHint by remember { mutableStateOf<String?>(null) }

  val effectivePhraseString =
    remember(generatedWords, customPhraseMode, customPhraseWords) {
      if (customPhraseMode) customPhraseWords.joinToString(" ") { it.trim().lowercase(Locale.US) }
      else generatedWords.joinToString(" ")
    }
  val effectiveCodeString =
    remember(generatedCode, customCodeMode, customCodeBlocks) {
      if (customCodeMode) customCodeBlocks.joinToString("")
      else generatedCode
    }
  val groupedGeneratedCode =
    remember(generatedCode) { VaultCryptoEngine.formatRecoveryCodeGrouped(generatedCode) }

  val localValidationError: String? =
    when (selectedType) {
      VaultLockType.PASSCODE -> {
        val err = VaultCryptoEngine.validateCredential(passcodeInput, VaultLockType.PASSCODE)
        when {
          passcodeInput.isEmpty() -> "Enter a passcode or passphrase (min 6 characters)."
          err != null -> err
          passcodeInput != passcodeConfirm -> "Passcodes do not match."
          else -> null
        }
      }
      VaultLockType.PHRASE -> {
        val err = VaultCryptoEngine.validateCredential(effectivePhraseString, VaultLockType.PHRASE)
        when {
          err != null -> err
          !customPhraseMode && !confirmedSaved ->
            "Confirm that you saved your 12-word recovery phrase."
          else -> null
        }
      }
      VaultLockType.CODE -> {
        val err = VaultCryptoEngine.validateCredential(effectiveCodeString, VaultLockType.CODE)
        when {
          err != null -> err
          !customCodeMode && !confirmedSaved ->
            "Confirm that you saved your 64-character encryption key."
          else -> null
        }
      }
    }

  val canSubmit = !isBusy && localValidationError == null

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        )
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding()
        .testTag("vault_setup_overlay"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 560.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = adaptiveShape(16.dp, fluentCorner = 8.dp),
          modifier = Modifier.size(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.EnhancedEncryption,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(26.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isRotateMode) "Change Backup Encryption Key" else "Set Backup Encryption Key",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              "Encrypts exported JSON, CSV, TSV, ZIP, scheduled folder & cloud backups with AES-256-GCM. App Lock stays separate; you only enter this key once to restore.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      AppCard(
        materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        materialShape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth().animateContentSize(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Text(
            text = "Choose Backup Encryption Method",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )

          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            VaultLockType.entries.forEach { lockType ->
              val selected = selectedType == lockType
              AppFilterChip(
                selected = selected,
                onClick = {
                  selectedType = lockType
                  confirmedSaved = false
                  copiedHint = null
                },
                leadingIcon =
                  if (selected) {
                    {
                      Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  } else null,
                label = { Text(lockType.label) },
                materialShape = RoundedCornerShape(100.dp),
                modifier = Modifier.testTag("vault_type_chip_${lockType.name.lowercase()}"),
              )
            }
          }

          Text(
            text = selectedType.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          when (selectedType) {
            VaultLockType.PASSCODE -> {
              OutlinedTextField(
                value = passcodeInput,
                onValueChange = { passcodeInput = it },
                label = { Text("Passcode or Passphrase") },
                placeholder = { Text("At least 6 characters") },
                singleLine = true,
                visualTransformation =
                  if (showPasscode) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                  IconButton(onClick = { showPasscode = !showPasscode }) {
                    Icon(
                      imageVector =
                        if (showPasscode) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                      contentDescription = if (showPasscode) "Hide passcode" else "Show passcode",
                    )
                  }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = adaptiveFieldShape(),
                modifier = Modifier.fillMaxWidth().testTag("vault_passcode_input"),
              )
              OutlinedTextField(
                value = passcodeConfirm,
                onValueChange = { passcodeConfirm = it },
                label = { Text("Confirm Passcode / Passphrase") },
                singleLine = true,
                visualTransformation =
                  if (showPasscode) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = adaptiveFieldShape(),
                modifier = Modifier.fillMaxWidth().testTag("vault_passcode_confirm_input"),
              )
            }

            VaultLockType.PHRASE -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                AppFilterChip(
                  selected = !customPhraseMode,
                  onClick = {
                    customPhraseMode = false
                    copiedHint = null
                  },
                  label = { Text("Generate 12 Words") },
                  materialShape = RoundedCornerShape(100.dp),
                )
                AppFilterChip(
                  selected = customPhraseMode,
                  onClick = {
                    customPhraseMode = true
                    confirmedSaved = true
                    copiedHint = null
                  },
                  leadingIcon = {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                  },
                  label = { Text("Enter Own Words") },
                  materialShape = RoundedCornerShape(100.dp),
                )
              }

              if (customPhraseMode) {
                SeedPhrase12BoxGrid(
                  words = customPhraseWords,
                  onWordsChange = { customPhraseWords = it },
                  onDone = {},
                )
              } else {
                // Seedvault-style 3 x 4 numbered boxes preview
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                  for (row in 0 until 4) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                      for (col in 0 until 3) {
                        val idx = row * 3 + col
                        val word = generatedWords.getOrElse(idx) { "" }
                        Surface(
                          color = MaterialTheme.colorScheme.surfaceContainerHigh,
                          shape = adaptiveShape(10.dp, fluentCorner = 4.dp),
                          border =
                            BorderStroke(
                              1.dp,
                              MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            ),
                          modifier = Modifier.weight(1f),
                        ) {
                          Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                          ) {
                            Text(
                              text = "${idx + 1}.",
                              style = MaterialTheme.typography.labelSmall,
                              fontWeight = FontWeight.Bold,
                              color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                              text = word,
                              style = MaterialTheme.typography.labelMedium,
                              fontFamily = FontFamily.Monospace,
                              fontWeight = FontWeight.SemiBold,
                              maxLines = 1,
                              overflow = TextOverflow.Ellipsis,
                            )
                          }
                        }
                      }
                    }
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  AppOutlinedButton(
                    onClick = {
                      generatedWords = VaultCryptoEngine.generateRecoveryPhrase(12)
                      confirmedSaved = false
                      copiedHint = null
                    },
                    materialShape = RoundedCornerShape(100.dp),
                    modifier = Modifier.weight(1f).testTag("vault_regen_phrase_button"),
                  ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Regenerate")
                  }
                  AppFilledTonalButton(
                    onClick = {
                      clipboardManager.setText(AnnotatedString(generatedWords.joinToString(" ")))
                      copiedHint = "12-word recovery phrase copied"
                    },
                    materialShape = RoundedCornerShape(100.dp),
                    modifier = Modifier.weight(1f).testTag("vault_copy_phrase_button"),
                  ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Copy Words")
                  }
                }
              }
            }

            VaultLockType.CODE -> {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                AppFilterChip(
                  selected = !customCodeMode,
                  onClick = {
                    customCodeMode = false
                    copiedHint = null
                  },
                  label = { Text("Generate 64-Char Key") },
                  materialShape = RoundedCornerShape(100.dp),
                )
                AppFilterChip(
                  selected = customCodeMode,
                  onClick = {
                    customCodeMode = true
                    confirmedSaved = true
                    copiedHint = null
                  },
                  leadingIcon = {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                  },
                  label = { Text("Enter Own Key") },
                  materialShape = RoundedCornerShape(100.dp),
                )
              }

              if (customCodeMode) {
                WhatsApp64KeyGrid(
                  blocks = customCodeBlocks,
                  onBlocksChange = { customCodeBlocks = it },
                  onDone = {},
                )
              } else {
                // WhatsApp-style 4 x 4 grid of 16 4-character hex blocks
                val hexChunks = remember(generatedCode) { generatedCode.chunked(4) }
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                  for (row in 0 until 4) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                      for (col in 0 until 4) {
                        val idx = row * 4 + col
                        Surface(
                          color = MaterialTheme.colorScheme.surfaceContainerHigh,
                          shape = adaptiveShape(10.dp, fluentCorner = 4.dp),
                          border =
                            BorderStroke(
                              1.dp,
                              MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            ),
                          modifier = Modifier.weight(1f),
                        ) {
                          Text(
                            text = hexChunks.getOrElse(idx) { "" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                          )
                        }
                      }
                    }
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  AppOutlinedButton(
                    onClick = {
                      generatedCode = VaultCryptoEngine.generateRecoveryCode()
                      confirmedSaved = false
                      copiedHint = null
                    },
                    materialShape = RoundedCornerShape(100.dp),
                    modifier = Modifier.weight(1f).testTag("vault_regen_code_button"),
                  ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("New Code")
                  }
                  AppFilledTonalButton(
                    onClick = {
                      clipboardManager.setText(AnnotatedString(groupedGeneratedCode))
                      copiedHint = "64-character encryption key copied"
                    },
                    materialShape = RoundedCornerShape(100.dp),
                    modifier = Modifier.weight(1f).testTag("vault_copy_code_button"),
                  ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Copy Key")
                  }
                }
              }
            }
          }

          if (copiedHint != null) {
            Text(
              text = copiedHint!!,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
          }

          val showConfirmSaveCheckbox =
            (selectedType == VaultLockType.PHRASE && !customPhraseMode) ||
              (selectedType == VaultLockType.CODE && !customCodeMode)
          if (showConfirmSaveCheckbox) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable { confirmedSaved = !confirmedSaved }
                  .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Checkbox(
                checked = confirmedSaved,
                onCheckedChange = { confirmedSaved = it },
                modifier = Modifier.testTag("vault_confirm_saved_checkbox"),
              )
              Text(
                text =
                  if (selectedType == VaultLockType.PHRASE)
                    "I wrote down or stored these 12 recovery words safely. Lost keys cannot decrypt backups."
                  else
                    "I saved this 64-character encryption key safely. Lost keys cannot decrypt backups.",
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }
      }

      val bannerErr =
        errorMessage
          ?: localValidationError?.takeIf {
            when (selectedType) {
              VaultLockType.PASSCODE ->
                passcodeInput.isNotEmpty() || passcodeConfirm.isNotEmpty()
              VaultLockType.PHRASE ->
                !customPhraseMode || customPhraseWords.any { it.isNotBlank() }
              VaultLockType.CODE ->
                !customCodeMode || customCodeBlocks.any { it.isNotBlank() }
            }
          }
      if (!bannerErr.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = adaptiveShape(12.dp, fluentCorner = 6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = bannerErr,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AppOutlinedButton(
          onClick = onDismiss,
          enabled = !isBusy,
          materialShape = RoundedCornerShape(100.dp),
          modifier = Modifier.weight(1f).height(52.dp).testTag("vault_setup_cancel_button"),
        ) {
          Text("Cancel")
        }

        AppButton(
          onClick = {
            val credential =
              when (selectedType) {
                VaultLockType.PASSCODE -> passcodeInput
                VaultLockType.PHRASE -> effectivePhraseString
                VaultLockType.CODE -> effectiveCodeString
              }
            onSaveBackupKey(selectedType, credential)
          },
          enabled = canSubmit,
          materialShape = RoundedCornerShape(100.dp),
          modifier = Modifier.weight(1.4f).height(52.dp).testTag("vault_setup_submit_button"),
        ) {
          if (isBusy) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text("Saving...")
          } else {
            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text(if (isRotateMode) "Save Encryption Key" else "Save & Encrypt Backups")
          }
        }
      }
    }
  }
}

@Composable
fun DecryptBackupDialog(
  initialLockType: VaultLockType,
  isBusy: Boolean,
  errorMessage: String?,
  offerSaveKey: Boolean = false,
  onDecryptSubmit: (VaultLockType, String, Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current
  var selectedType by remember(initialLockType) { mutableStateOf(initialLockType) }
  var passcodeInput by remember { mutableStateOf("") }
  var showPasscode by remember { mutableStateOf(false) }
  var phraseWords by remember { mutableStateOf(List(12) { "" }) }
  var hexBlocks by remember { mutableStateOf(List(16) { "" }) }
  var saveForFuture by remember(offerSaveKey) { mutableStateOf(offerSaveKey) }

  val assembledCredential =
    when (selectedType) {
      VaultLockType.PASSCODE -> passcodeInput
      VaultLockType.PHRASE -> phraseWords.joinToString(" ") { it.trim().lowercase(Locale.US) }
      VaultLockType.CODE -> hexBlocks.joinToString("")
    }

  val isCredentialReady =
    when (selectedType) {
      VaultLockType.PASSCODE -> passcodeInput.isNotBlank()
      VaultLockType.PHRASE -> phraseWords.all { it.isNotBlank() }
      VaultLockType.CODE -> hexBlocks.sumOf { it.length } == 64
    }

  val submitAction = {
    if (!isBusy && isCredentialReady) {
      onDecryptSubmit(selectedType, assembledCredential, offerSaveKey && saveForFuture)
    }
  }

  AppAlertDialog(
    onDismissRequest = { if (!isBusy) onDismiss() },
    materialShape = RoundedCornerShape(24.dp),
    properties = DialogProperties(usePlatformDefaultWidth = false),
    modifier = Modifier.fillMaxWidth(0.94f).widthIn(max = 520.dp),
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Key,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text("Decrypt Encrypted Backup", fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text =
            "This backup file is encrypted (${selectedType.label}). Enter the encryption key once to decrypt and restore your portfolio.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          VaultLockType.entries.forEach { t ->
            AppFilterChip(
              selected = selectedType == t,
              onClick = { selectedType = t },
              label = { Text(t.label.substringBefore(" /"), style = MaterialTheme.typography.labelSmall) },
              materialShape = RoundedCornerShape(100.dp),
              modifier = Modifier.testTag("decrypt_type_chip_${t.name.lowercase()}"),
            )
          }
        }

        when (selectedType) {
          VaultLockType.PASSCODE -> {
            OutlinedTextField(
              value = passcodeInput,
              onValueChange = { passcodeInput = it },
              label = { Text(selectedType.label) },
              placeholder = { Text(selectedType.inputHint) },
              singleLine = true,
              visualTransformation =
                if (showPasscode) VisualTransformation.None else PasswordVisualTransformation(),
              trailingIcon = {
                Row {
                  IconButton(
                    onClick = {
                      val clip = clipboardManager.getText()?.text.orEmpty()
                      if (clip.isNotBlank()) passcodeInput = clip
                    }
                  ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste key")
                  }
                  IconButton(onClick = { showPasscode = !showPasscode }) {
                    Icon(
                      imageVector =
                        if (showPasscode) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                      contentDescription = if (showPasscode) "Hide key" else "Show key",
                    )
                  }
                }
              },
              keyboardOptions =
                KeyboardOptions(
                  keyboardType = KeyboardType.Password,
                  imeAction = ImeAction.Done,
                ),
              keyboardActions = KeyboardActions(onDone = { submitAction() }),
              shape = adaptiveFieldShape(),
              modifier = Modifier.fillMaxWidth().testTag("decrypt_backup_input"),
            )
          }

          VaultLockType.PHRASE -> {
            SeedPhrase12BoxGrid(
              words = phraseWords,
              onWordsChange = { phraseWords = it },
              onDone = { submitAction() },
            )
          }

          VaultLockType.CODE -> {
            WhatsApp64KeyGrid(
              blocks = hexBlocks,
              onBlocksChange = { hexBlocks = it },
              onDone = { submitAction() },
            )
          }
        }

        if (offerSaveKey) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clickable { saveForFuture = !saveForFuture }
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = saveForFuture,
              onCheckedChange = { saveForFuture = it },
              modifier = Modifier.testTag("decrypt_save_key_checkbox"),
            )
            Text(
              text = "Remember this key for future encrypted backups & cloud syncs (asked once)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (!errorMessage.isNullOrBlank()) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      AppButton(
        onClick = { submitAction() },
        enabled = !isBusy && isCredentialReady,
        materialShape = RoundedCornerShape(100.dp),
        modifier = Modifier.testTag("decrypt_backup_confirm_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(modifier = Modifier.size(6.dp))
        }
        Text("Decrypt & Restore")
      }
    },
    dismissButton = {
      AppTextButton(
        onClick = onDismiss,
        enabled = !isBusy,
      ) {
        Text("Cancel")
      }
    },
  )
}
