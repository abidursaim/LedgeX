package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.launcher.LauncherIconManager
import com.example.model.AppThemeStyle
import com.example.ui.theme.LocalDesignTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RoundStockFolioLogo(
  size: Dp = 40.dp,
  borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
  iconPreset: String = "default",
  modifier: Modifier = Modifier,
) {
  val colorScheme = MaterialTheme.colorScheme
  val tokens = LocalDesignTokens.current
  val option = remember(iconPreset) { LauncherIconManager.findOption(iconPreset) }
  val resolvedBorder =
    if (tokens.style == AppThemeStyle.KOMI) BorderStroke(1.5.dp, tokens.solidBorderColor)
    else BorderStroke(1.25.dp, borderColor)

  Surface(
    shape = CircleShape,
    color = colorScheme.primaryContainer,
    border = resolvedBorder,
    shadowElevation = if (tokens.style == AppThemeStyle.MATERIAL) 3.dp else 0.dp,
    modifier = modifier.size(size),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.fillMaxSize().clip(CircleShape),
    ) {
      if (option.id != LauncherIconManager.DEFAULT_ID && option.backgroundRes != null) {
        Image(
          painter = painterResource(id = option.backgroundRes),
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Image(
          painter = painterResource(id = option.foregroundRes),
          contentDescription = "${option.title} logo",
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(size * 0.92f),
        )
      } else {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.linearGradient(
                  colors =
                    listOf(
                      colorScheme.primaryContainer,
                      colorScheme.secondaryContainer,
                    )
                )
              ),
        ) {
          Icon(
            painter = painterResource(id = option.foregroundRes),
            contentDescription = "LedgeX logo",
            tint = colorScheme.onPrimaryContainer,
            modifier = Modifier.size(size * 0.68f),
          )
        }
      }
    }
  }
}

@Composable
fun AppOpeningSplashOverlay(
  visible: Boolean,
  onFinished: () -> Unit,
  iconPreset: String = "default",
  appName: String = "LedgeX",
  modifier: Modifier = Modifier,
) {
  val logoScale = remember { Animatable(0.72f) }
  val logoAlpha = remember { Animatable(0f) }
  val haloScale = remember { Animatable(0.82f) }
  val textAlpha = remember { Animatable(0f) }
  val textOffsetY = remember { Animatable(18f) }
  val progressAnim = remember { Animatable(0f) }
  val identity = remember(iconPreset) { LauncherIconManager.findOption(iconPreset) }

  LaunchedEffect(Unit) {
    launch {
      logoAlpha.animateTo(1f, animationSpec = tween(220))
    }
    launch {
      logoScale.animateTo(
        1f,
        animationSpec =
          spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
          ),
      )
    }
    launch {
      haloScale.animateTo(
        1f,
        animationSpec = tween(520, easing = FastOutSlowInEasing),
      )
    }
    launch {
      delay(90L)
      textAlpha.animateTo(1f, animationSpec = tween(240))
    }
    launch {
      delay(90L)
      textOffsetY.animateTo(0f, animationSpec = tween(280, easing = FastOutSlowInEasing))
    }
    launch {
      progressAnim.animateTo(1f, animationSpec = tween(680, easing = FastOutSlowInEasing))
    }
    delay(780L)
    onFinished()
  }

  AnimatedVisibility(
    visible = visible,
    exit =
      fadeOut(tween(240)) +
        scaleOut(targetScale = 1.04f, animationSpec = tween(240, easing = FastOutSlowInEasing)),
    modifier = modifier.fillMaxSize().testTag("app_opening_splash"),
  ) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(colorScheme.surface)
          .background(
            Brush.radialGradient(
              colors =
                listOf(
                  colorScheme.primaryContainer.copy(alpha = 0.42f),
                  colorScheme.surface.copy(alpha = 0f),
                )
            )
          ),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(32.dp),
      ) {
        Surface(
          shape = CircleShape,
          color = colorScheme.surfaceContainerLow,
          tonalElevation = 6.dp,
          shadowElevation = 6.dp,
          border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
          modifier =
            Modifier.size(136.dp)
              .graphicsLayer {
                scaleX = haloScale.value
                scaleY = haloScale.value
              },
        ) {
          Box(contentAlignment = Alignment.Center) {
            RoundStockFolioLogo(
              size = 104.dp,
              borderColor = colorScheme.primary.copy(alpha = 0.45f),
              iconPreset = iconPreset,
              modifier =
                Modifier.graphicsLayer {
                  scaleX = logoScale.value
                  scaleY = logoScale.value
                  alpha = logoAlpha.value
                },
            )
          }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier =
            Modifier.graphicsLayer {
              alpha = textAlpha.value
              translationY = textOffsetY.value
            },
        ) {
          Text(
            text = appName.ifBlank { identity.launcherLabel },
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = if (identity.isDisguise) identity.subtitle else "Portfolio & Market Ledger",
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(24.dp))

          AppLinearProgressIndicator(
            progress = { progressAnim.value },
            color = colorScheme.primary,
            trackColor = colorScheme.surfaceContainerHighest,
            modifier = Modifier.width(156.dp).height(8.dp),
          )
        }
      }
    }
  }
}
