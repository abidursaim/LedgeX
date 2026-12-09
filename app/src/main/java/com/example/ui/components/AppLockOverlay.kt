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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.StockFolioThemeTokens

@Composable
fun AppLockOverlay(
  visible: Boolean,
  errorMessage: String?,
  onRequestUnlock: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val financial = StockFolioThemeTokens.financial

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
              listOf(Color(0xFF071510), financial.heroStart, financial.heroEnd)
            )
          )
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          ),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.widthIn(max = 380.dp).padding(28.dp),
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(136.dp)) {
          Box(
            modifier =
              Modifier.size(124.dp)
                .graphicsLayer {
                  scaleX = haloScale
                  scaleY = haloScale
                }
                .clip(CircleShape)
                .background(Color(0xFFF4C86A).copy(alpha = 0.14f))
          )
          RoundStockFolioLogo(
            size = 96.dp,
            borderColor = Color(0xFFF4C86A).copy(alpha = 0.85f),
          )
        }

        Surface(
          color = Color.White.copy(alpha = 0.12f),
          shape = RoundedCornerShape(100.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = Color(0xFFF4C86A),
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = "Vault Protected",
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
            text = "Verify with Face Unlock, Fingerprint, or Device PIN to view balances and trades.",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.78f),
            textAlign = TextAlign.Center,
          )
        }

        if (!errorMessage.isNullOrBlank()) {
          Surface(
            color = Color(0xFFEF4444).copy(alpha = 0.22f),
            shape = RoundedCornerShape(14.dp),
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

        Spacer(modifier = Modifier.height(4.dp))

        Button(
          onClick = onRequestUnlock,
          shape = RoundedCornerShape(100.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color(0xFFF4C86A),
              contentColor = Color(0xFF0A1D16),
            ),
          modifier = Modifier.fillMaxWidth().height(54.dp).testTag("unlock_biometrics_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Fingerprint,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.size(8.dp))
          Icon(
            imageVector = Icons.Rounded.Face,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.size(10.dp))
          Text(
            text = "Unlock Portfolio",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}
