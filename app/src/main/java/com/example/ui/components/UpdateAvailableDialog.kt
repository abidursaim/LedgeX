package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.update.ApkUpdateState
import com.example.update.GitHubReleaseInfo
import com.example.update.GitHubUpdateManager
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun UpdateAvailableDialog(
  release: GitHubReleaseInfo,
  onDismiss: () -> Unit,
  onNavigateToBackup: () -> Unit,
  onBeforeExternalAction: () -> Unit = {},
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val apkUpdateState by GitHubUpdateManager.apkUpdateState.collectAsStateWithLifecycle()
  var expandNotes by remember(release.tagName) { mutableStateOf(false) }
  var awaitingUserInstallLaunch by remember(release.tagName) { mutableStateOf(false) }

  LaunchedEffect(release.tagName) {
    GitHubUpdateManager.restoreCachedApkState(context, release)
  }

  val openSafeUrl: (String) -> Unit = { url ->
    val targetUrl =
      if (GitHubUpdateManager.isSafeGitHubUrl(url)) url else GitHubUpdateManager.RELEASES_PAGE_URL
    onBeforeExternalAction()
    runCatching {
      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
    }
  }

  val launchPermissionOrInstall: (File) -> Unit = { file ->
    if (GitHubUpdateManager.canInstallUnknownApps(context)) {
      onBeforeExternalAction()
      GitHubUpdateManager.launchApkInstaller(context, file).onFailure { err ->
        Toast.makeText(
          context,
          err.localizedMessage ?: "Unable to launch Android installer.",
          Toast.LENGTH_LONG,
        ).show()
      }
    } else {
      onBeforeExternalAction()
      val launched =
        runCatching {
          context.startActivity(
            GitHubUpdateManager.createManageUnknownSourcesIntent(context)
          )
        }.isSuccess
      if (!launched) {
        Toast.makeText(
          context,
          "Could not open Android's Install Unknown Apps setting.",
          Toast.LENGTH_LONG,
        ).show()
      }
    }
  }

  DisposableEffect(lifecycleOwner, apkUpdateState) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        val pending = apkUpdateState as? ApkUpdateState.NeedsInstallPermission
        if (pending != null && GitHubUpdateManager.canInstallUnknownApps(context)) {
          GitHubUpdateManager.restoreCachedApkState(context, release)
          if (awaitingUserInstallLaunch) {
            awaitingUserInstallLaunch = false
            launchPermissionOrInstall(pending.apkFile)
          }
        }
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val startInteractiveDownload: (Boolean) -> Unit = { force ->
    awaitingUserInstallLaunch = true
    GitHubUpdateManager.startDownload(context, release, force = force) { finalState ->
      if (awaitingUserInstallLaunch) {
        when (finalState) {
          is ApkUpdateState.ReadyToInstall -> {
            awaitingUserInstallLaunch = false
            launchPermissionOrInstall(finalState.apkFile)
          }

          is ApkUpdateState.NeedsInstallPermission -> {
            launchPermissionOrInstall(finalState.apkFile)
          }

          else -> awaitingUserInstallLaunch = false
        }
      }
    }
  }

  val isSignatureMismatch =
    (apkUpdateState as? ApkUpdateState.Failed)?.isSignatureMismatch == true
  val sizeLabel = GitHubUpdateManager.formatByteSize(release.apkSizeBytes)
  val metaParts = buildList {
    add(release.tagName)
    if (release.publishedAt.isNotBlank()) add(release.publishedAt)
    if (sizeLabel.isNotBlank()) add(sizeLabel)
    if (release.isPrerelease) add("Pre-release")
  }

  AppAlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("update_available_dialog"),
    icon = {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = adaptiveShape(14.dp, fluentCorner = 8.dp),
        modifier = Modifier.size(44.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector =
              if (isSignatureMismatch) Icons.Rounded.WarningAmber else Icons.Rounded.SystemUpdate,
            contentDescription = "Update available",
            tint =
              if (isSignatureMismatch) MaterialTheme.colorScheme.error
              else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(24.dp),
          )
        }
      }
    },
    title = {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = if (isSignatureMismatch) "Update Needs Clean Reinstall" else "Update Available",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = adaptivePillShape(),
        ) {
          Text(
            text = "v${BuildConfig.VERSION_NAME} → v${release.versionName}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
          )
        }
      }
    },
    text = {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .heightIn(max = 420.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = release.releaseTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = metaParts.joinToString(" • "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        if (release.releaseNotes.isNotBlank() && !isSignatureMismatch) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = adaptiveShape(12.dp, fluentCorner = 6.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(adaptiveShape(8.dp, fluentCorner = 4.dp))
                    .adaptiveClickable { expandNotes = !expandNotes }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Release Notes",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                  imageVector =
                    if (expandNotes) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                  contentDescription = if (expandNotes) "Collapse notes" else "Expand notes",
                  modifier = Modifier.size(18.dp),
                )
              }
              Text(
                text = release.releaseNotes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expandNotes) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        ApkUpdateStatusSection(
          apkUpdateState = apkUpdateState,
          releaseTagName = release.tagName,
          showReleasesInConflictPanel = false,
          onOpenReleases = { openSafeUrl(release.htmlUrl) },
          onNavigateToBackup = {
            onDismiss()
            onNavigateToBackup()
          },
          onBeforeExternalAction = onBeforeExternalAction,
        )
      }
    },
    confirmButton = {
      when (val state = apkUpdateState) {
        is ApkUpdateState.Downloading,
        ApkUpdateState.Verifying -> {
          AppOutlinedButton(
            onClick = {
              awaitingUserInstallLaunch = false
              GitHubUpdateManager.cancelDownload()
            },
            materialShape = RoundedCornerShape(100.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("update_dialog_cancel_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
              text = if (state is ApkUpdateState.Downloading) "Cancel" else "Verifying…",
              style = MaterialTheme.typography.labelMedium,
            )
          }
        }

        is ApkUpdateState.NeedsInstallPermission -> {
          AppButton(
            onClick = {
              awaitingUserInstallLaunch = true
              launchPermissionOrInstall(state.apkFile)
            },
            materialShape = RoundedCornerShape(100.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("update_dialog_primary_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Security,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text("Allow & Install", style = MaterialTheme.typography.labelMedium)
          }
        }

        is ApkUpdateState.ReadyToInstall -> {
          AppButton(
            onClick = { launchPermissionOrInstall(state.apkFile) },
            materialShape = RoundedCornerShape(100.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("update_dialog_primary_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.InstallMobile,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text("Install Now", style = MaterialTheme.typography.labelMedium)
          }
        }

        is ApkUpdateState.Failed -> {
          if (state.isSignatureMismatch) {
            AppButton(
              onClick = { openSafeUrl(state.fallbackUrl ?: release.htmlUrl) },
              materialShape = RoundedCornerShape(100.dp),
              modifier = Modifier.heightIn(min = 48.dp).testTag("update_dialog_releases_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text("Open Releases", style = MaterialTheme.typography.labelMedium)
            }
          } else {
            AppButton(
              onClick = { startInteractiveDownload(true) },
              materialShape = RoundedCornerShape(100.dp),
              modifier = Modifier.heightIn(min = 48.dp).testTag("update_dialog_primary_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text("Retry Download", style = MaterialTheme.typography.labelMedium)
            }
          }
        }

        ApkUpdateState.Idle -> {
          AppButton(
            onClick = { startInteractiveDownload(false) },
            materialShape = RoundedCornerShape(100.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("update_dialog_primary_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Download,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text("Download & Install", style = MaterialTheme.typography.labelMedium)
          }
        }
      }
    },
    dismissButton = {
      AppOutlinedButton(
        onClick = onDismiss,
        materialShape = RoundedCornerShape(100.dp),
        modifier = Modifier.heightIn(min = 48.dp).testTag("update_dialog_later_button"),
      ) {
        Text(
          text = if (isSignatureMismatch) "Close" else "Later",
          style = MaterialTheme.typography.labelMedium,
        )
      }
    },
  )
}

@Composable
fun ApkUpdateStatusSection(
  apkUpdateState: ApkUpdateState,
  releaseTagName: String,
  onOpenReleases: () -> Unit,
  onNavigateToBackup: () -> Unit,
  onBeforeExternalAction: () -> Unit = {},
  showReleasesInConflictPanel: Boolean = true,
) {
  when (apkUpdateState) {
    is ApkUpdateState.Downloading -> {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (apkUpdateState.progressPercent != null) {
          AppLinearProgressIndicator(
            progress = { apkUpdateState.progressPercent / 100f },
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
          GitHubUpdateManager.formatByteSize(apkUpdateState.downloadedBytes).ifBlank { "0 KB" }
        val totalLabel = GitHubUpdateManager.formatByteSize(apkUpdateState.totalBytes)
        val pctPrefix = apkUpdateState.progressPercent?.let { "$it% • " } ?: ""
        val sizeText =
          if (totalLabel.isNotBlank()) "$downloadedLabel / $totalLabel" else downloadedLabel
        Text(
          text = "Downloading update… $pctPrefix$sizeText",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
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
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "Verifying APK integrity & signature…",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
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
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "Update downloaded & verified. Tap Install Now to upgrade.",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }

    is ApkUpdateState.Failed -> {
      if (apkUpdateState.isSignatureMismatch) {
        ApkSignatureMismatchPanel(
          state = apkUpdateState,
          releaseTagName = releaseTagName,
          showReleasesButton = showReleasesInConflictPanel,
          onOpenReleases = onOpenReleases,
          onNavigateToBackup = onNavigateToBackup,
          onBeforeExternalAction = onBeforeExternalAction,
        )
      } else {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
          shape = adaptiveShape(10.dp, fluentCorner = 4.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = apkUpdateState.message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(10.dp),
          )
        }
      }
    }

    ApkUpdateState.Idle -> Unit
  }
}

@Composable
fun ApkSignatureMismatchPanel(
  state: ApkUpdateState.Failed,
  releaseTagName: String,
  showReleasesButton: Boolean = true,
  onOpenReleases: () -> Unit,
  onNavigateToBackup: () -> Unit,
  onBeforeExternalAction: () -> Unit = {},
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  var isSavingApk by remember { mutableStateOf(false) }
  var savedMessage by remember { mutableStateOf<String?>(null) }

  val saveApkLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { destinationUri ->
      val sourceApk = state.cachedApkFile
      if (destinationUri != null && sourceApk != null) {
        isSavingApk = true
        savedMessage = null
        coroutineScope.launch {
          val result = GitHubUpdateManager.copyApkToUri(context, sourceApk, destinationUri)
          isSavingApk = false
          result.fold(
            onSuccess = {
              savedMessage = "APK saved. Back up your data, uninstall the old app, then install it."
              Toast.makeText(context, "APK saved successfully", Toast.LENGTH_SHORT).show()
            },
            onFailure = { err ->
              savedMessage = err.localizedMessage ?: "Failed to save APK file."
            },
          )
        }
      }
    }

  Surface(
    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
    shape = adaptiveShape(12.dp, fluentCorner = 6.dp),
    modifier = Modifier.fillMaxWidth().testTag("signature_mismatch_panel"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.WarningAmber,
          contentDescription = "Signing key conflict",
          tint = MaterialTheme.colorScheme.error,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = "Signing Key Conflict Detected",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onErrorContainer,
        )
      }

      Text(
        text =
          "Your installed build was signed with a different certificate than this GitHub release, so Android blocks an in-place update.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onErrorContainer,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FingerprintChip(
          label = "Installed Key",
          fingerprint = state.installedKeyFingerprint ?: "Unknown",
          modifier = Modifier.weight(1f),
        )
        FingerprintChip(
          label = "Release Key",
          fingerprint = state.archiveKeyFingerprint ?: "Unknown",
          modifier = Modifier.weight(1f),
        )
      }

      Text(
        text =
          "1. Save the APK outside app cache (uninstalling clears it).\n" +
            "2. Back up your portfolio in Settings → Backup.\n" +
            "3. Uninstall this old build once, then install the saved APK.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.92f),
      )

      AnimatedVisibility(
        visible = savedMessage != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        if (savedMessage != null) {
          Text(
            text = savedMessage.orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      val cachedFile = state.cachedApkFile
      val suggestedName =
        cachedFile?.name ?: GitHubUpdateManager.sanitizeApkFileName(null, releaseTagName)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (cachedFile != null && cachedFile.exists()) {
          AppButton(
            onClick = {
              onBeforeExternalAction()
              saveApkLauncher.launch(suggestedName)
            },
            enabled = !isSavingApk,
            materialShape = RoundedCornerShape(100.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("conflict_save_apk_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SaveAlt,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
              text = if (isSavingApk) "Saving…" else "Save APK",
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
            )
          }
        }
        AppFilledTonalButton(
          onClick = onNavigateToBackup,
          materialShape = RoundedCornerShape(100.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("conflict_backup_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Backup,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.size(6.dp))
          Text("Back Up", style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AppOutlinedButton(
          onClick = {
            onBeforeExternalAction()
            runCatching {
              context.startActivity(GitHubUpdateManager.createAppInfoIntent(context))
            }
          },
          materialShape = RoundedCornerShape(100.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("conflict_app_info_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.size(6.dp))
          Text("App Info", style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
        if (showReleasesButton) {
          AppOutlinedButton(
            onClick = onOpenReleases,
            materialShape = RoundedCornerShape(100.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("conflict_releases_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text("Releases", style = MaterialTheme.typography.labelMedium, maxLines = 1)
          }
        }
      }
    }
  }
}

@Composable
private fun FingerprintChip(
  label: String,
  fingerprint: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
    shape = adaptiveShape(8.dp, fluentCorner = 4.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = fingerprint,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
