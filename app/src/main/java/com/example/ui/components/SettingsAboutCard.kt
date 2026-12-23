package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.model.AppThemeStyle
import com.example.model.ChangelogCatalog
import com.example.model.ChangelogEntry
import com.example.ui.theme.KomiDisplayFontFamily
import com.example.ui.theme.KomiMonoFontFamily
import com.example.ui.theme.LocalDesignTokens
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
      shape = adaptiveShape(10.dp, fluentCorner = 6.dp),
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
  autoUpdateEnabled: Boolean = false,
  autoDownloadEnabled: Boolean = true,
  includePrereleases: Boolean = false,
  isCheckingUpdate: Boolean = false,
  updateResult: AppUpdateCheckResult? = null,
  onAutoUpdateToggle: (Boolean) -> Unit = {},
  onAutoDownloadToggle: (Boolean) -> Unit = {},
  onIncludePrereleasesToggle: (Boolean) -> Unit = {},
  onCheckForUpdatesNow: () -> Unit = {},
  onNavigateToBackup: () -> Unit = {},
  onBeforeExternalAction: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var isVisible by remember { mutableStateOf(false) }
  var showHighlights by remember { mutableStateOf(false) }
  var showChangelogDialog by remember { mutableStateOf(false) }
  var avatarBoosted by remember { mutableStateOf(false) }
  var versionTapCount by remember { mutableIntStateOf(0) }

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
    AppCard(
      materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      materialShape = RoundedCornerShape(26.dp),
      materialBorder =
        BorderStroke(
          1.dp,
          MaterialTheme.colorScheme.primary.copy(alpha = 0.16f + (0.12f * shimmerShift)),
        ),
      modifier = modifier.fillMaxWidth().animateContentSize().testTag("settings_credits_card"),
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
                  .adaptiveClickable { avatarBoosted = !avatarBoosted }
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
                  shape = adaptivePillShape(),
                  modifier =
                    Modifier.clip(adaptivePillShape())
                      .adaptiveClickable {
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
              }
            }
          }

          Text(
            text =
              "Passionate about building robust Android applications with Jetpack Compose, local Room databases, and real-time exchange integrations (DSE & CSE).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          // App Version Row (7-tap Easter egg unlock for App Disguise options)
          AppCard(
            onClick = {
              if (!isDevUnlocked) {
                versionTapCount++
                if (versionTapCount in 4..6) {
                  Toast.makeText(
                    context,
                    "Tap ${7 - versionTapCount} more times to unlock App Disguise",
                    Toast.LENGTH_SHORT,
                  ).show()
                } else if (versionTapCount >= 7) {
                  versionTapCount = 0
                  onDevUnlocked()
                }
              }
            },
            materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            materialShape = RoundedCornerShape(16.dp),
            materialBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            fluentCornerRadius = 6.dp,
            modifier = Modifier.fillMaxWidth().testTag("settings_app_version_row"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "App Version",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "App Version",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (isDevUnlocked) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = adaptivePillShape(),
                ) {
                  Text(
                    text = "Disguise Unlocked",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
            }
          }

          // Clickable Email Pill
          AppCard(
            onClick = {
              val intent =
                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:abidursaim@gmail.com")).apply {
                  putExtra(Intent.EXTRA_SUBJECT, "LedgeX App Feedback")
                }
              runCatching { context.startActivity(intent) }
            },
            materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            materialShape = RoundedCornerShape(16.dp),
            materialBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            fluentCornerRadius = 6.dp,
            modifier = Modifier.fillMaxWidth().testTag("settings_email_button"),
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
            autoDownloadEnabled = autoDownloadEnabled,
            includePrereleases = includePrereleases,
            isCheckingUpdate = isCheckingUpdate,
            updateResult = updateResult,
            onAutoUpdateToggle = onAutoUpdateToggle,
            onAutoDownloadToggle = onAutoDownloadToggle,
            onIncludePrereleasesToggle = onIncludePrereleasesToggle,
            onCheckForUpdatesNow = onCheckForUpdatesNow,
            onNavigateToBackup = onNavigateToBackup,
            onBeforeExternalAction = onBeforeExternalAction,
          )

          // Major Release Spotlight Banner (Theme-Aware across Material 3, Fluent, & Komi)
          MajorReleaseSpotlightBanner(
            versionName = ChangelogCatalog.currentVersion,
            versionCode = ChangelogCatalog.currentVersionCode,
            onOpenChangelog = { showChangelogDialog = true },
          )

          // Interactive expandable Tech Stack & Highlights
          AppCard(
            onClick = { showHighlights = !showHighlights },
            materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            materialShape = RoundedCornerShape(16.dp),
            fluentCornerRadius = 6.dp,
            modifier = Modifier.fillMaxWidth().testTag("settings_about_highlights_toggle"),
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
                    text = "Architecture & Highlights (v${BuildConfig.VERSION_NAME})",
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
                Column(
                  modifier = Modifier.padding(top = 4.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text =
                      "• Full-app Adaptive Theme Engine: Material 3 (Default), Windows 11 Fluent Acrylic, & Komi Retro (Chakra Petch & IBM Plex Mono)\n" +
                        "• Offline-first Room DB with zero proprietary cloud/analytics SDKs & opt-in GitHub update checks\n" +
                        "• Theme-matched home-screen widgets with protective auto-cover masking & Right Side Pill nav\n" +
                        "• Local JSON/CSV/TSV/ZIP Storage Access Framework export & optional Nextcloud/WebDAV sync",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    listOf(
                      "Kotlin + Compose",
                      "Material 3 + Fluent + Komi",
                      "Room Offline DB",
                      "DSE & CSE Sync",
                      "Biometric Lock",
                      "Nextcloud / WebDAV",
                    ).forEach { chip ->
                      Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = adaptivePillShape(),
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
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            AppFilledTonalButton(
              onClick = onOpenWelcomeGuide,
              materialShape = RoundedCornerShape(100.dp),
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

            AppFilledTonalButton(
              onClick = onOpenMarketTerms,
              materialShape = RoundedCornerShape(100.dp),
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

          AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            AppOutlinedButton(
              onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/abidursaim"))
                runCatching { context.startActivity(intent) }
              },
              materialShape = RoundedCornerShape(100.dp),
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

            AppButton(
              onClick = {
                val intent =
                  Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/abidursaim/LedgeX-"))
                runCatching { context.startActivity(intent) }
              },
              materialShape = RoundedCornerShape(100.dp),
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

  if (showChangelogDialog) {
    FullChangelogDialog(
      entries = remember { ChangelogCatalog.entries() },
      onDismiss = { showChangelogDialog = false },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MajorReleaseSpotlightBanner(
  versionName: String,
  versionCode: Int,
  onOpenChangelog: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDesignTokens.current
  val isKomi = tokens.style == AppThemeStyle.KOMI
  val latestEntry = remember(versionName) { ChangelogCatalog.entries(versionName).firstOrNull() }
  val bannerTint = MaterialTheme.colorScheme.primaryContainer.copy(
    alpha =
      when (tokens.style) {
        AppThemeStyle.MATERIAL -> 0.55f
        AppThemeStyle.FLUENT -> 0.42f
        AppThemeStyle.KOMI -> 1f
      }
  )

  AppCard(
    materialContainerColor = bannerTint,
    materialShape = RoundedCornerShape(18.dp),
    materialBorder =
      BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
    tintColor = bannerTint,
    fluentCornerRadius = 6.dp,
    modifier = modifier.fillMaxWidth().testTag("major_release_spotlight_banner"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primary,
          shape = adaptivePillShape(),
          border = if (isKomi) BorderStroke(1.5.dp, tokens.solidBorderColor) else null,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.NewReleases,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = "${latestEntry?.badge ?: "RELEASE"} • v$versionName",
              style =
                MaterialTheme.typography.labelSmall.copy(
                  fontFamily = if (isKomi) KomiDisplayFontFamily else FontFamily.Monospace,
                  fontWeight = FontWeight.Bold,
                ),
              color = MaterialTheme.colorScheme.onPrimary,
              maxLines = 1,
              softWrap = false,
            )
          }
        }

        Surface(
          color = MaterialTheme.colorScheme.surface,
          shape = adaptivePillShape(),
          border =
            adaptiveContainerBorder(
              BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ),
          modifier =
            Modifier.clip(adaptivePillShape())
              .adaptiveClickable(onClick = onOpenChangelog)
              .testTag("whats_new_badge_button"),
        ) {
          Text(
            text = "What's New in v$versionName • Build $versionCode",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
          )
        }
      }

      if (latestEntry != null) {
        Text(
          text = latestEntry.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Text(
        text = latestEntry?.summary ?: ChangelogCatalog.majorReleaseSummary,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        listOf(
          "Opt-In Screen Shield",
          "Dynamic Light/Dark LX",
          "Material You Home Icon",
          "AES-256-GCM Vault",
        ).forEach { tag ->
          Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            shape = adaptivePillShape(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
          ) {
            Text(
              text = tag,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              softWrap = false,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
      }

      AppOutlinedButton(
        onClick = onOpenChangelog,
        materialShape = RoundedCornerShape(100.dp),
        modifier = Modifier.fillMaxWidth().testTag("view_full_changelog_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.History,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text("View Full Changelog", fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullChangelogDialog(
  entries: List<ChangelogEntry>,
  onDismiss: () -> Unit,
) {
  val tokens = LocalDesignTokens.current
  val isKomi = tokens.style == AppThemeStyle.KOMI
  val dialogShape =
    when (tokens.style) {
      AppThemeStyle.MATERIAL -> RoundedCornerShape(28.dp)
      AppThemeStyle.FLUENT -> RoundedCornerShape(6.dp)
      AppThemeStyle.KOMI -> RoundedCornerShape(2.dp)
    }
  val dialogBorder =
    when (tokens.style) {
      AppThemeStyle.MATERIAL -> null
      AppThemeStyle.FLUENT -> BorderStroke(1.dp, adaptiveFluentRimBrush())
      AppThemeStyle.KOMI -> BorderStroke(2.dp, tokens.solidBorderColor)
    }
  val dialogColor =
    when (tokens.style) {
      AppThemeStyle.MATERIAL -> MaterialTheme.colorScheme.surfaceContainerHigh
      AppThemeStyle.FLUENT -> MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
      AppThemeStyle.KOMI -> MaterialTheme.colorScheme.surface
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = dialogShape,
      color = dialogColor,
      contentColor = MaterialTheme.colorScheme.onSurface,
      border = dialogBorder,
      shadowElevation = if (tokens.style == AppThemeStyle.MATERIAL) 6.dp else 0.dp,
      tonalElevation = if (tokens.style == AppThemeStyle.MATERIAL) 4.dp else 0.dp,
      modifier =
        Modifier.fillMaxWidth(0.92f)
          .widthIn(max = 560.dp)
          .heightIn(max = 680.dp)
          .let { base ->
            if (isKomi) {
              base.komiHardShadow(offsetDp = 4.dp, cornerRadius = 2.dp)
            } else {
              base
            }
          }
          .testTag("full_changelog_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Release Notes & Changelog",
              style =
                if (isKomi) MaterialTheme.typography.titleLarge.copy(fontFamily = KomiDisplayFontFamily)
                else MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "LedgeX v${ChangelogCatalog.currentVersion} (Build ${ChangelogCatalog.currentVersionCode})",
              style =
                MaterialTheme.typography.bodySmall.copy(
                  fontFamily = if (isKomi) KomiMonoFontFamily else FontFamily.Monospace
                ),
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(48.dp).testTag("close_changelog_dialog_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Close changelog",
            )
          }
        }

        AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

        Column(
          modifier =
            Modifier.weight(1f, fill = false)
              .fillMaxWidth()
              .verticalScroll(rememberScrollState())
              .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          entries.forEachIndexed { idx, entry ->
            val isFeatured = idx == 0 || entry.isMajorRelease || entry.isMinorRelease
            val cardTint =
              when {
                idx == 0 ->
                  if (isKomi) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                entry.isMajorRelease ->
                  if (isKomi) MaterialTheme.colorScheme.secondaryContainer
                  else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.34f)
                else -> MaterialTheme.colorScheme.surfaceContainerLow
              }

            AppCard(
              materialContainerColor = cardTint,
              materialShape = RoundedCornerShape(18.dp),
              materialBorder =
                BorderStroke(
                  width = if (isFeatured) 1.25.dp else 1.dp,
                  color =
                    if (idx == 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    else if (entry.isMajorRelease) MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                ),
              tintColor = cardTint,
              fluentCornerRadius = 6.dp,
              modifier = Modifier.fillMaxWidth().testTag("changelog_entry_${entry.version}"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Surface(
                    color =
                      if (idx == 0 || entry.isMajorRelease) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.secondaryContainer,
                    shape = adaptivePillShape(),
                    border = if (isKomi) BorderStroke(1.5.dp, tokens.solidBorderColor) else null,
                  ) {
                    Text(
                      text = "v${entry.version}",
                      style =
                        MaterialTheme.typography.labelSmall.copy(
                          fontFamily = if (isKomi) KomiDisplayFontFamily else FontFamily.Monospace,
                          fontWeight = FontWeight.Bold,
                        ),
                      color =
                        if (idx == 0 || entry.isMajorRelease) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                  Surface(
                    color =
                      if (idx == 0) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.tertiaryContainer,
                    shape = adaptivePillShape(),
                  ) {
                    Text(
                      text = entry.badge,
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Bold,
                      color =
                        if (idx == 0) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onTertiaryContainer,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                  if (idx == 0) {
                    Surface(
                      color = MaterialTheme.colorScheme.surface,
                      shape = adaptivePillShape(),
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    ) {
                      Text(
                        text = "CURRENT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      )
                    }
                  }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                  Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = entry.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }

                AppHorizontalDivider(
                  materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  entry.highlights.forEach { highlight ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                      verticalAlignment = Alignment.Top,
                    ) {
                      Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = adaptiveShape(8.dp, fluentCorner = 4.dp),
                        border = if (isKomi) BorderStroke(1.5.dp, tokens.solidBorderColor) else null,
                        modifier = Modifier.size(28.dp),
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(
                            imageVector = highlight.category.icon,
                            contentDescription = highlight.category.label,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                          )
                        }
                      }
                      Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                      ) {
                        Text(
                          text = highlight.category.label,
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.Bold,
                          color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                          text = highlight.description,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurface,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }

        AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.End,
        ) {
          AppButton(
            onClick = onDismiss,
            materialShape = RoundedCornerShape(100.dp),
            modifier = Modifier.testTag("changelog_done_button"),
          ) {
            Text("Done", fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }
  }
}
