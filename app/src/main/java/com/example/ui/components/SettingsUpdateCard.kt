package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.update.ApkUpdateState
import com.example.update.AppUpdateCheckResult
import com.example.update.GitHubUpdateManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun SettingsGitHubUpdateCard(
  autoUpdateEnabled: Boolean,
  includePrereleases: Boolean,
  isCheckingUpdate: Boolean,
  updateResult: AppUpdateCheckResult?,
  onAutoUpdateToggle: (Boolean) -> Unit,
  onIncludePrereleasesToggle: (Boolean) -> Unit,
  onCheckForUpdatesNow: () -> Unit,
  onBeforeExternalAction: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val coroutineScope = rememberCoroutineScope()
  var expandNotes by remember { mutableStateOf(false) }

  val release = updateResult?.release
  val hasUpdate = updateResult?.isUpdateAvailable == true && release != null
  val errorMessage = updateResult?.errorMessage
  val lastCheckedMillis = updateResult?.checkedAtMillis ?: 0L

  var apkUpdateState by remember(release?.tagName) { mutableStateOf<ApkUpdateState>(ApkUpdateState.Idle) }
  var downloadJob by remember(release?.tagName) { mutableStateOf<Job?>(null) }

  DisposableEffect(release?.tagName) {
    onDispose { downloadJob?.cancel() }
  }

  DisposableEffect(lifecycleOwner, apkUpdateState) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        val pending = apkUpdateState as? ApkUpdateState.NeedsInstallPermission
        if (pending != null && GitHubUpdateManager.canInstallUnknownApps(context)) {
          apkUpdateState = ApkUpdateState.ReadyToInstall(pending.apkFile)
          onBeforeExternalAction()
          GitHubUpdateManager.launchApkInstaller(context, pending.apkFile).onFailure { err ->
            apkUpdateState =
              ApkUpdateState.Failed(
                message = err.localizedMessage ?: "Unable to open Android package installer.",
                fallbackUrl = release?.htmlUrl,
              )
          }
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val lastCheckedLabel =
    remember(lastCheckedMillis) {
      if (lastCheckedMillis <= 0L) {
        "Not checked yet"
      } else {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(lastCheckedMillis))
      }
    }

  val statusBadgeText =
    when {
      isCheckingUpdate -> "Checking…"
      hasUpdate -> "v${release.versionName} Available"
      errorMessage != null -> "Check Failed"
      lastCheckedMillis > 0L -> "Up to Date"
      else -> "GitHub Sync"
    }

  val statusContainerColor =
    when {
      hasUpdate -> MaterialTheme.colorScheme.primaryContainer
      errorMessage != null -> MaterialTheme.colorScheme.errorContainer
      lastCheckedMillis > 0L -> MaterialTheme.colorScheme.secondaryContainer
      else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

  val statusContentColor =
    when {
      hasUpdate -> MaterialTheme.colorScheme.onPrimaryContainer
      errorMessage != null -> MaterialTheme.colorScheme.onErrorContainer
      lastCheckedMillis > 0L -> MaterialTheme.colorScheme.onSecondaryContainer
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  val openSafeUrl: (String) -> Unit = { url ->
    val targetUrl =
      if (GitHubUpdateManager.isSafeGitHubUrl(url)) url else GitHubUpdateManager.RELEASES_PAGE_URL
    onBeforeExternalAction()
    runCatching {
      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
    }
  }

  AppCard(
    materialContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    materialShape = RoundedCornerShape(18.dp),
    materialBorder =
      BorderStroke(
        width = 1.dp,
        color =
          if (hasUpdate) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
          } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
          },
      ),
    modifier = modifier.fillMaxWidth().testTag("settings_github_update_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = statusContainerColor,
          shape = adaptiveShape(12.dp, fluentCorner = 6.dp),
          modifier = Modifier.size(36.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector =
                when {
                  hasUpdate -> Icons.Rounded.NewReleases
                  errorMessage != null -> Icons.Rounded.ErrorOutline
                  lastCheckedMillis > 0L -> Icons.Rounded.CheckCircle
                  else -> Icons.Rounded.SystemUpdate
                },
              contentDescription = "GitHub update status",
              tint = statusContentColor,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "GitHub Auto-Update",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${GitHubUpdateManager.GITHUB_OWNER}/${GitHubUpdateManager.GITHUB_REPO}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          color = statusContainerColor,
          shape = adaptivePillShape(),
        ) {
          Text(
            text = statusBadgeText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = statusContentColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text = "Installed: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Last check: $lastCheckedLabel",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
          Text(
            text = "Auto-check GitHub releases",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = "Checks daily in background & on launch when connected",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        AppSwitch(
          checked = autoUpdateEnabled,
          onCheckedChange = onAutoUpdateToggle,
          modifier = Modifier.testTag("settings_auto_update_switch"),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AppFilterChip(
          selected = includePrereleases,
          onClick = { onIncludePrereleasesToggle(!includePrereleases) },
          label = {
            Text(
              text = "Pre-releases",
              style = MaterialTheme.typography.labelMedium,
            )
          },
          modifier = Modifier.testTag("settings_prerelease_chip"),
        )
        Spacer(modifier = Modifier.weight(1f))
        AppFilledTonalButton(
          onClick = onCheckForUpdatesNow,
          enabled = !isCheckingUpdate,
          materialShape = RoundedCornerShape(100.dp),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          modifier = Modifier.heightIn(min = 48.dp).testTag("settings_check_update_button"),
        ) {
          if (isCheckingUpdate) {
            CircularProgressIndicator(
              strokeWidth = 2.dp,
              modifier = Modifier.size(16.dp),
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          }
          Spacer(modifier = Modifier.size(6.dp))
          Text(
            text = if (isCheckingUpdate) "Checking…" else "Check Now",
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }

      AnimatedVisibility(
        visible = hasUpdate,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        if (release != null) {
          val sizeLabel = GitHubUpdateManager.formatByteSize(release.apkSizeBytes)
          val metaParts = buildList {
            add(release.tagName)
            if (release.publishedAt.isNotBlank()) add(release.publishedAt)
            if (sizeLabel.isNotBlank()) add(sizeLabel)
            if (release.isPrerelease) add("Pre-release")
          }
          AppCard(
            materialContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            materialShape = RoundedCornerShape(14.dp),
            materialBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            tintColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            fluentCornerRadius = 6.dp,
            modifier = Modifier.fillMaxWidth().testTag("settings_update_available_banner"),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "New Version Ready: ${release.releaseTitle}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text(
                text = metaParts.joinToString(" • "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
              )
              if (release.releaseNotes.isNotBlank()) {
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .clip(adaptiveShape(8.dp, fluentCorner = 4.dp))
                      .adaptiveClickable { expandNotes = !expandNotes }
                      .padding(vertical = 4.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "Release Notes",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                  Icon(
                    imageVector =
                      if (expandNotes) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expandNotes) "Collapse notes" else "Expand notes",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                  )
                }
                if (expandNotes) {
                  Text(
                    text = release.releaseNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                } else {
                  Text(
                    text = release.releaseNotes.lineSequence().firstOrNull().orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                  )
                }
              }

              val launchPermissionOrInstall: (java.io.File) -> Unit = { file ->
                if (GitHubUpdateManager.canInstallUnknownApps(context)) {
                  apkUpdateState = ApkUpdateState.ReadyToInstall(file)
                  onBeforeExternalAction()
                  GitHubUpdateManager.launchApkInstaller(context, file).onFailure { err ->
                    apkUpdateState =
                      ApkUpdateState.Failed(
                        message = err.localizedMessage ?: "Unable to launch Android installer.",
                        fallbackUrl = release.htmlUrl,
                      )
                  }
                } else {
                  apkUpdateState = ApkUpdateState.NeedsInstallPermission(file)
                  onBeforeExternalAction()
                  val launched =
                    runCatching {
                      context.startActivity(
                        GitHubUpdateManager.createManageUnknownSourcesIntent(context)
                      )
                    }.isSuccess
                  if (!launched) {
                    apkUpdateState =
                      ApkUpdateState.Failed(
                        message =
                          "Could not open Android's Install Unknown Apps setting. Open Releases to install manually.",
                        fallbackUrl = release.htmlUrl,
                      )
                  }
                }
              }

              val startOneTapUpdate: () -> Unit = {
                if (release.apkDownloadUrl != null) {
                  downloadJob?.cancel()
                  downloadJob =
                    coroutineScope.launch {
                      val finalState =
                        GitHubUpdateManager.downloadAndPrepareApk(context, release) { progress ->
                          apkUpdateState = progress
                        }
                      when (finalState) {
                        is ApkUpdateState.ReadyToInstall -> {
                          onBeforeExternalAction()
                          GitHubUpdateManager.launchApkInstaller(context, finalState.apkFile)
                            .onFailure { err ->
                              apkUpdateState =
                                ApkUpdateState.Failed(
                                  message =
                                    err.localizedMessage
                                      ?: "Unable to launch Android package installer.",
                                  fallbackUrl = release.htmlUrl,
                                )
                            }
                        }

                        is ApkUpdateState.NeedsInstallPermission -> {
                          onBeforeExternalAction()
                          runCatching {
                            context.startActivity(
                              GitHubUpdateManager.createManageUnknownSourcesIntent(context)
                            )
                          }
                        }

                        else -> Unit
                      }
                    }
                } else {
                  openSafeUrl(release.htmlUrl)
                }
              }

              when (val state = apkUpdateState) {
                is ApkUpdateState.Downloading -> {
                  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (state.progressPercent != null) {
                      AppLinearProgressIndicator(
                        progress = { state.progressPercent / 100f },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                      )
                    } else {
                      LinearProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                      )
                    }
                    val downloadedLabel =
                      GitHubUpdateManager.formatByteSize(state.downloadedBytes).ifBlank { "0 KB" }
                    val totalLabel = GitHubUpdateManager.formatByteSize(state.totalBytes)
                    val pctPrefix = state.progressPercent?.let { "$it% • " } ?: ""
                    val sizeText =
                      if (totalLabel.isNotBlank()) "$downloadedLabel / $totalLabel"
                      else downloadedLabel
                    Text(
                      text = "Downloading update… $pctPrefix$sizeText",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Medium,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                  }
                }

                ApkUpdateState.Verifying -> {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    CircularProgressIndicator(
                      strokeWidth = 2.dp,
                      modifier = Modifier.size(16.dp),
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                      text = "Verifying APK integrity & signature…",
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = FontWeight.Medium,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                  }
                }

                is ApkUpdateState.NeedsInstallPermission -> {
                  Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    shape = adaptiveShape(10.dp, fluentCorner = 4.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(
                      modifier = Modifier.padding(10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                      )
                      Text(
                        text =
                          "Allow LedgeX to install app updates in Android Settings, then return — the installer will open automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                      )
                    }
                  }
                }

                is ApkUpdateState.ReadyToInstall -> {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = "Update downloaded & verified. Tap Install if the prompt didn't open.",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                  }
                }

                is ApkUpdateState.Failed -> {
                  Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                    shape = adaptiveShape(10.dp, fluentCorner = 4.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = state.message,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                      modifier = Modifier.padding(10.dp),
                    )
                  }
                }

                ApkUpdateState.Idle -> Unit
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                when (val state = apkUpdateState) {
                  is ApkUpdateState.Downloading,
                  ApkUpdateState.Verifying -> {
                    AppOutlinedButton(
                      onClick = {
                        downloadJob?.cancel()
                        downloadJob = null
                        apkUpdateState = ApkUpdateState.Idle
                      },
                      materialShape = RoundedCornerShape(100.dp),
                      modifier =
                        Modifier.weight(1f)
                          .heightIn(min = 48.dp)
                          .testTag("settings_download_update_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(modifier = Modifier.size(6.dp))
                      Text(
                        text = if (state is ApkUpdateState.Downloading) "Cancel Download" else "Verifying…",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                      )
                    }
                  }

                  is ApkUpdateState.NeedsInstallPermission -> {
                    AppButton(
                      onClick = { launchPermissionOrInstall(state.apkFile) },
                      materialShape = RoundedCornerShape(100.dp),
                      modifier =
                        Modifier.weight(1f)
                          .heightIn(min = 48.dp)
                          .testTag("settings_download_update_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(modifier = Modifier.size(6.dp))
                      Text(
                        text = "Allow & Install",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                      )
                    }
                  }

                  is ApkUpdateState.ReadyToInstall -> {
                    AppButton(
                      onClick = { launchPermissionOrInstall(state.apkFile) },
                      materialShape = RoundedCornerShape(100.dp),
                      modifier =
                        Modifier.weight(1f)
                          .heightIn(min = 48.dp)
                          .testTag("settings_download_update_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.InstallMobile,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(modifier = Modifier.size(6.dp))
                      Text(
                        text = "Install v${release.versionName}",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                      )
                    }
                  }

                  is ApkUpdateState.Failed -> {
                    AppButton(
                      onClick = startOneTapUpdate,
                      materialShape = RoundedCornerShape(100.dp),
                      modifier =
                        Modifier.weight(1f)
                          .heightIn(min = 48.dp)
                          .testTag("settings_download_update_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(modifier = Modifier.size(6.dp))
                      Text(
                        text = "Retry Update",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                      )
                    }
                  }

                  ApkUpdateState.Idle -> {
                    AppButton(
                      onClick = startOneTapUpdate,
                      materialShape = RoundedCornerShape(100.dp),
                      modifier =
                        Modifier.weight(1f)
                          .heightIn(min = 48.dp)
                          .testTag("settings_download_update_button"),
                    ) {
                      Icon(
                        imageVector =
                          if (release.apkDownloadUrl != null) Icons.Rounded.InstallMobile
                          else Icons.Rounded.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(modifier = Modifier.size(6.dp))
                      Text(
                        text = if (release.apkDownloadUrl != null) "Update Now" else "Get Update",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                      )
                    }
                  }
                }
                AppOutlinedButton(
                  onClick = { openSafeUrl(release.htmlUrl) },
                  materialShape = RoundedCornerShape(100.dp),
                  modifier = Modifier.heightIn(min = 48.dp),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open GitHub release page",
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(modifier = Modifier.size(4.dp))
                  Text("Notes", style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }
        }
      }

      AnimatedVisibility(
        visible = errorMessage != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        if (errorMessage != null) {
          AppCard(
            materialContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
            materialShape = RoundedCornerShape(12.dp),
            tintColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
            fluentCornerRadius = 6.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                AppFilledTonalButton(
                  onClick = onCheckForUpdatesNow,
                  enabled = !isCheckingUpdate,
                  materialShape = RoundedCornerShape(100.dp),
                  modifier = Modifier.heightIn(min = 48.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(modifier = Modifier.size(6.dp))
                  Text("Retry", style = MaterialTheme.typography.labelMedium)
                }
                AppOutlinedButton(
                  onClick = { openSafeUrl(GitHubUpdateManager.RELEASES_PAGE_URL) },
                  materialShape = RoundedCornerShape(100.dp),
                  modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                  )
                  Spacer(modifier = Modifier.size(6.dp))
                  Text("Open Releases", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
              }
            }
          }
        }
      }

      AnimatedVisibility(
        visible = !hasUpdate && errorMessage == null && lastCheckedMillis > 0L,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        AppCard(
          materialContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
          materialShape = RoundedCornerShape(12.dp),
          tintColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
          fluentCornerRadius = 6.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(16.dp),
              )
              val dateSuffix =
                if (release != null && release.publishedAt.isNotBlank()) " • ${release.publishedAt}"
                else ""
              Text(
                text =
                  if (release != null) {
                    "You're on the latest release: v${release.versionName}$dateSuffix"
                  } else {
                    "Connected to GitHub • No newer release published yet."
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f),
              )
            }
            AppOutlinedButton(
              onClick = { openSafeUrl(release?.htmlUrl ?: GitHubUpdateManager.RELEASES_PAGE_URL) },
              materialShape = RoundedCornerShape(100.dp),
              modifier = Modifier.heightIn(min = 48.dp).fillMaxWidth(),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text(
                text =
                  if (release != null) "View ${release.tagName} on GitHub"
                  else "View Releases on GitHub",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}
