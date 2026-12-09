package com.example.easteregg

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun EasterEggDialog(
  egg: EasterEggState?,
  onDismiss: () -> Unit,
) {
  if (egg == null) return

  val infiniteTransition = rememberInfiniteTransition(label = "easterEggAnim")
  val bounceScale by
    infiniteTransition.animateFloat(
      initialValue = 0.95f,
      targetValue = 1.05f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(900, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "bounceScale",
    )
  val wobbleAngle by
    infiniteTransition.animateFloat(
      initialValue = -8f,
      targetValue = 8f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(600, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "wobbleAngle",
    )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(Color.Black.copy(alpha = 0.65f))
          .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        border =
          BorderStroke(
            width = 2.dp,
            brush =
              Brush.linearGradient(
                colors =
                  listOf(
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.tertiary,
                    MaterialTheme.colorScheme.primary,
                  )
              ),
          ),
        shadowElevation = 16.dp,
        modifier =
          Modifier.widthIn(max = 420.dp).fillMaxWidth().testTag("easter_egg_dialog"),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          when (egg) {
            is EasterEggState.BullRun -> {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.size(72.dp)
                    .scale(bounceScale)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
              ) {
                Icon(
                  imageVector = Icons.Rounded.RocketLaunch,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(38.dp).rotate(wobbleAngle),
                )
              }

              Text(
                text = egg.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.primary,
              )

              Text(
                text = egg.message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
              )

              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
              ) {
                Text("📈 +99.9%", fontWeight = FontWeight.Bold, color = Color(0xFF00C853))
                Text("🐂 BULLISH", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("💎 HANDS", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
              }
            }

            is EasterEggState.WarrenBuffettQuote -> {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
              ) {
                Icon(
                  imageVector = Icons.Rounded.FormatQuote,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.size(34.dp),
                )
              }

              Text(
                text = "Wisdom of the Oracle",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary,
              )

              Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "“${egg.quote}”",
                    style = MaterialTheme.typography.bodyLarge,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  Text(
                    text = "— ${egg.author}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                  Text(
                    text = egg.rule,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }
            }

            is EasterEggState.FloorTradingBell -> {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.size(72.dp)
                    .rotate(wobbleAngle)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
              ) {
                Icon(
                  imageVector = Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(38.dp),
                )
              }

              Text(
                text = "🔔 Ringing The Opening Bell!",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.secondary,
              )

              Text(
                text = egg.message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
              )

              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "Trading Floor Status: REGULAR MARKET SESSION OPEN\nOrder Matching: ACTIVE",
                  style = MaterialTheme.typography.labelSmall,
                  fontFamily = FontFamily.Monospace,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }

            is EasterEggState.MatrixTerminalMode -> {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.size(64.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF003B00)),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Terminal,
                  contentDescription = null,
                  tint = Color(0xFF00FF66),
                  modifier = Modifier.size(34.dp),
                )
              }

              Text(
                text = if (egg.active) "Retro Terminal Active" else "Terminal Mode Disabled",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF00FF66),
              )

              Text(
                text =
                  if (egg.active)
                    "LedgeX cyber-trader matrix link established. All systems nominal. 💻🟢"
                  else "Restored standard financial theme.",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
              )
            }
          }

          Button(
            onClick = onDismiss,
            shape = RoundedCornerShape(100.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("easter_egg_dismiss_button"),
          ) {
            Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text("Awesome!", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
