package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.security.VaultLockType
import com.example.ui.theme.LedgexThemeTokens

@Composable
fun AppLockOverlay(
  visible: Boolean,
  legacyVaultUnlockNeeded: Boolean = false,
  legacyLockType: VaultLockType = VaultLockType.PASSCODE,
  isUnlocking: Boolean = false,
  errorMessage: String?,
  onUnlockLegacyVault: (String) -> Unit = {},
  onRequestBiometricUnlock: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val financial = LedgexThemeTokens.financial
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current

  var credentialInput by remember { mutableStateOf("") }
  var showSecret by remember(legacyLockType) { mutableStateOf(legacyLockType != VaultLockType.PASSCODE) }

  LaunchedEffect(visible) {
    if (!visible) {
      credentialInput = ""
    }
  }

  AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(180)) + scaleIn(initialScale = 1.03f, animationSpec = tween(220)),
    exit =
      fadeOut(tween(260)) +
        scaleOut(targetScale = 1.05f, animationSpec = tween(260, easing = FastOutSlowInEasing)),
    modifier = modifier.fillMaxSize().testTag("app_lock_overlay"),
  ) {
    val infinite = rememberInfiniteTransition(label = "lockHalo")
    val haloScale by
      infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.10f,
        animationSpec =
          infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "haloScale",
      )

    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.linearGradient(
              listOf(Color(0xFF11151E), financial.heroStart, financial.heroEnd)
            )
          )
          .imePadding()
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          ),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier =
          Modifier.widthIn(max = 400.dp)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp)) {
          Box(
            modifier =
              Modifier.size(108.dp)
                .graphicsLayer {
                  scaleX = haloScale
                  scaleY = haloScale
                }
                .clip(CircleShape)
                .background(Color(0xFFECD074).copy(alpha = 0.16f))
          )
          RoundLedgexLogo(
            size = 86.dp,
            borderColor = Color(0xFFECD074).copy(alpha = 0.85f),
          )
        }

        Surface(
          color = Color.White.copy(alpha = 0.12f),
          shape = adaptivePillShape(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = Color(0xFFECD074),
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = if (legacyVaultUnlockNeeded) "Legacy Vault Migration" else "Biometric App Lock",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "LedgeX Locked",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          Text(
            text =
              if (legacyVaultUnlockNeeded) {
                "Enter your previous ${legacyLockType.label} once to unlock & migrate local records (encryption now protects backup files only)."
              } else {
                "Verify with Face Unlock, Fingerprint, or Device PIN to view balances and trades."
              },
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.Center,
          )
        }

        if (legacyVaultUnlockNeeded) {
          OutlinedTextField(
            value = credentialInput,
            onValueChange = { credentialInput = it },
            label = { Text(legacyLockType.label, color = Color.White.copy(alpha = 0.85f)) },
            placeholder = { Text(legacyLockType.inputHint, color = Color.White.copy(alpha = 0.45f)) },
            singleLine = legacyLockType != VaultLockType.PHRASE,
            maxLines = if (legacyLockType == VaultLockType.PHRASE) 3 else 2,
            visualTransformation =
              if (showSecret || legacyLockType != VaultLockType.PASSCODE) VisualTransformation.None
              else PasswordVisualTransformation(),
            trailingIcon = {
              Row {
                IconButton(
                  onClick = {
                    val clip = clipboardManager.getText()?.text.orEmpty()
                    if (clip.isNotBlank()) credentialInput = clip
                  }
                ) {
                  Icon(
                    imageVector = Icons.Rounded.ContentPaste,
                    contentDescription = "Paste encryption key",
                    tint = Color.White.copy(alpha = 0.85f),
                  )
                }
                if (legacyLockType == VaultLockType.PASSCODE) {
                  IconButton(onClick = { showSecret = !showSecret }) {
                    Icon(
                      imageVector =
                        if (showSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                      contentDescription = if (showSecret) "Hide passcode" else "Show passcode",
                      tint = Color.White.copy(alpha = 0.85f),
                    )
                  }
                }
              }
            },
            keyboardOptions =
              KeyboardOptions(
                keyboardType =
                  if (legacyLockType == VaultLockType.PASSCODE) KeyboardType.Password
                  else KeyboardType.Ascii,
                imeAction = ImeAction.Done,
              ),
            keyboardActions =
              KeyboardActions(
                onDone = {
                  if (!isUnlocking && credentialInput.isNotBlank()) {
                    onUnlockLegacyVault(credentialInput)
                  }
                }
              ),
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = Color(0xFFECD074),
                focusedBorderColor = Color(0xFFECD074),
                unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                focusedContainerColor = Color.White.copy(alpha = 0.08f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.06f),
              ),
            shape = adaptiveFieldShape(),
            modifier = Modifier.fillMaxWidth().testTag("vault_unlock_input"),
          )
        }

        if (!errorMessage.isNullOrBlank()) {
          Surface(
            color = Color(0xFFEF4444).copy(alpha = 0.22f),
            shape = adaptiveShape(14.dp, fluentCorner = 6.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = errorMessage,
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFFFECACA),
              textAlign = TextAlign.Center,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
          }
        }

        if (legacyVaultUnlockNeeded) {
          AppButton(
            onClick = { onUnlockLegacyVault(credentialInput) },
            enabled = !isUnlocking && credentialInput.isNotBlank(),
            materialShape = RoundedCornerShape(100.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = Color(0xFFECD074),
                contentColor = Color(0xFF14112B),
              ),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("unlock_vault_credential_button"),
          ) {
            if (isUnlocking) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = Color(0xFF14112B),
              )
              Spacer(modifier = Modifier.size(8.dp))
              Text("Migrating...", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            } else {
              Icon(imageVector = Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.size(8.dp))
              Text("Unlock & Migrate", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
          }
        } else {
          AppButton(
            onClick = onRequestBiometricUnlock,
            materialShape = RoundedCornerShape(100.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = Color(0xFFECD074),
                contentColor = Color(0xFF14112B),
              ),
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("unlock_biometrics_button"),
          ) {
            Icon(imageVector = Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Icon(imageVector = Icons.Rounded.Face, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.size(10.dp))
            Text("Unlock Portfolio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
