package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.update.AppUpdateCheckResult

@Composable
fun SettingsSectionHeader(
  title: String,
  subtitle: String,
  icon: ImageVector,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Surface(
      color = MaterialTheme.colorScheme.primaryContainer,
      shape = RoundedCornerShape(10.dp),
      modifier = Modifier.size(30.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.size(17.dp),
        )
      }
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutDeveloperCreditsCard(
  onOpenWelcomeGuide: () -> Unit = {},
  onOpenMarketTerms: () -> Unit = {},
  onDevUnlocked: () -> Unit = {},
  isDevUnlocked: Boolean = false,
  autoUpdateEnabled: Boolean = true,
  includePrereleases: Boolean = false,
  isCheckingUpdate: Boolean = false,
  updateResult: AppUpdateCheckResult? = null,
  onAutoUpdateToggle: (Boolean) -> Unit = {},
  onIncludePrereleasesToggle: (Boolean) -> Unit = {},
  onCheckForUpdatesNow: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var isVisible by remember { mutableStateOf(false) }
  var showHighlights by remember { mutableStateOf(false) }
  var avatarBoosted by remember { mutableStateOf(false) }
  var aboutCardTapCount by remember { mutableIntStateOf(0) }

  LaunchedEffect(Unit) { isVisible = true }

  val infiniteTransition = rememberInfiniteTransition(label = "aboutHaloTransition")
  val haloAngle by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 7000, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "haloRotation",
    )
  val pulseScale by
    infiniteTransition.animateFloat(
      initialValue = 0.98f,
      targetValue = 1.045f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "haloPulse",
    )
  val shimmerShift by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "shimmerShift",
    )

  val tapScale by
    animateFloatAsState(
      targetValue = if (avatarBoosted) 1.09f else 1f,
      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
      label = "avatarTapScale",
    )

  val primaryColor = MaterialTheme.colorScheme.primary
  val tertiaryColor = MaterialTheme.colorScheme.tertiary
  val secondaryColor = MaterialTheme.colorScheme.secondary

  AnimatedVisibility(
    visible = isVisible,
    enter =
      fadeIn(animationSpec = tween(450)) +
        expandVertically(animationSpec = spring(stiffness = Spring.StiffnessLow)),
  ) {
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      shape = RoundedCornerShape(26.dp),
      border =
        BorderStroke(
          1.dp,
          MaterialTheme.colorScheme.primary.copy(alpha = 0.16f + (0.12f * shimmerShift)),
        ),
      modifier =
        modifier
          .fillMaxWidth()
          .animateContentSize()
          .clickable {
            aboutCardTapCount++
            if (aboutCardTapCount >= 7) {
              aboutCardTapCount = 0
              onDevUnlocked()
            }
          }
          .testTag("settings_credits_card"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Animated gradient accent strip
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(5.dp)
              .background(
                Brush.horizontalGradient(
                  colors =
                    listOf(
                      primaryColor.copy(alpha = 0.45f + 0.45f * shimmerShift),
                      tertiaryColor,
                      secondaryColor.copy(alpha = 0.85f - 0.35f * shimmerShift),
                    )
                )
              )
        )

        Column(
          modifier = Modifier.padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            // Animated rotating halo ring around developer photo
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(76.dp)
                  .scale(tapScale)
                  .clip(CircleShape)
                  .clickable { avatarBoosted = !avatarBoosted }
                  .drawBehind {
                    val ringScale = pulseScale
                    rotate(haloAngle) {
                      drawCircle(
                        brush =
                          Brush.sweepGradient(
                            colors = listOf(primaryColor, tertiaryColor, secondaryColor, primaryColor)
                          ),
                        radius = (size.minDimension / 2f) * ringScale,
                      )
                    }
                  }
                  .padding(4.dp),
            ) {
              AsyncImage(
                model = R.drawable.developer_avatar,
                contentDescription = "Abidur Saim",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(66.dp).clip(CircleShape),
              )
            }

            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "Abidur Saim",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                  imageVector = Icons.Rounded.Verified,
                  contentDescription = "Creator",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
              }
              Text(
                text = "Lead Android Developer & Creator",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "LedgeX v${BuildConfig.VERSION_NAME} • Offline-First Portfolio Tracker",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 4.dp),
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  shape = RoundedCornerShape(100.dp),
                  modifier =
                    Modifier.clip(RoundedCornerShape(100.dp))
                      .clickable {
                        val intent =
                          Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/abidursaim/LedgeX-/releases"),
                          )
                        runCatching { context.startActivity(intent) }
                      }
                      .testTag("settings_about_version_badge"),
                ) {
                  Text(
                    text = "v${BuildConfig.VERSION_NAME} • Releases",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
                if (isDevUnlocked) {
                  Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(100.dp),
                  ) {
                    Text(
                      text = "Hidden Unlocked",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                      maxLines = 1,
                      softWrap = false,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
              }
            }
          }

          Text(
            text =
              "Passionate about building robust Android applications with Jetpack Compose, local Room databases, and real-time exchange integrations (DSE & CSE).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          // Clickable Email Pill
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable {
                  val intent =
                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:abidursaim@gmail.com")).apply {
                      putExtra(Intent.EXTRA_SUBJECT, "LedgeX App Feedback")
                    }
                  runCatching { context.startActivity(intent) }
                }
                .testTag("settings_email_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Email,
                contentDescription = "Email Abidur Saim",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Developer Email",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "abidursaim@gmail.com",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(16.dp),
              )
            }
          }

          SettingsGitHubUpdateCard(
            autoUpdateEnabled = autoUpdateEnabled,
            includePrereleases = includePrereleases,
            isCheckingUpdate = isCheckingUpdate,
            updateResult = updateResult,
            onAutoUpdateToggle = onAutoUpdateToggle,
            onIncludePrereleasesToggle = onIncludePrereleasesToggle,
            onCheckForUpdatesNow = onCheckForUpdatesNow,
          )

          // Interactive expandable Tech Stack & Highlights
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(16.dp),
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { showHighlights = !showHighlights }
                .testTag("settings_about_highlights_toggle"),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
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
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "App Architecture & Stack",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                Icon(
                  imageVector =
                    if (showHighlights) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                  contentDescription = if (showHighlights) "Collapse" else "Expand",
                  modifier = Modifier.size(20.dp),
                )
              }

              AnimatedVisibility(
                visible = showHighlights,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
              ) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.padding(top = 4.dp),
                ) {
                  listOf(
                    "Kotlin + Compose",
                    "Material 3 Expressive",
                    "Room Offline DB",
                    "DSE & CSE Sync",
                    "Biometric Lock",
                    "Google Drive / WebDAV",
                  ).forEach { chip ->
                    Surface(
                      color = MaterialTheme.colorScheme.secondaryContainer,
                      shape = RoundedCornerShape(100.dp),
                    ) {
                      Text(
                        text = chip,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                      )
                    }
                  }
                }
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            FilledTonalButton(
              onClick = onOpenWelcomeGuide,
              shape = RoundedCornerShape(100.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_welcome_guide_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Explore,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text(
                text = "Welcome Guide",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }

            FilledTonalButton(
              onClick = onOpenMarketTerms,
              shape = RoundedCornerShape(100.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
              modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_market_terms_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text(
                text = "Market Terms",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/abidursaim"))
                runCatching { context.startActivity(intent) }
              },
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.weight(1f).testTag("settings_github_profile_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Face,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text("GitHub Profile", style = MaterialTheme.typography.labelMedium)
            }

            Button(
              onClick = {
                val intent =
                  Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/abidursaim/LedgeX-"))
                runCatching { context.startActivity(intent) }
              },
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.weight(1f).testTag("settings_github_repo_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text("Repository", style = MaterialTheme.typography.labelMedium)
            }
          }
        }
      }
    }
  }
}
