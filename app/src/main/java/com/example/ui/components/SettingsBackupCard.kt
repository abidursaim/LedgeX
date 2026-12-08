package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.backup.SecureBackupCredentialStore
import com.example.model.BackupFileFormat
import com.example.model.BackupProviderType
import com.example.model.LocalBackupFrequency
import com.example.model.UserPortfolioSettings
import com.example.ui.FormatUtils

@Composable
fun SettingsBackupCard(
  settings: UserPortfolioSettings,
  isDriveBusy: Boolean,
  isRemoteBusy: Boolean,
  onSelectBackupProvider: (BackupProviderType) -> Unit,
  onConnectGoogle: () -> Unit,
  onDisconnectGoogle: () -> Unit,
  onBackupToDrive: () -> Unit,
  onRestoreFromDrive: () -> Unit,
  onAutoDriveSyncChange: (Boolean) -> Unit,
  onSaveAndTestRemote: (BackupProviderType, String, String, String, String) -> Unit,
  onBackupToRemote: (BackupProviderType, String, String, String, String) -> Unit,
  onRestoreFromRemote: (BackupProviderType, String, String, String, String) -> Unit,
  onAutoRemoteSyncChange: (Boolean) -> Unit,
  onClearRemoteConfig: () -> Unit,
  onExportBackupFile: (Uri, BackupFileFormat) -> Unit,
  onImportBackupFile: (Uri) -> Unit,
  onSelectLocalAutoBackupFolder: (Uri) -> Unit,
  onLocalAutoBackupFrequencyChange: (LocalBackupFrequency) -> Unit,
  onRunLocalAutoBackupNow: () -> Unit,
  onClearLocalAutoBackupFolder: () -> Unit,
  onBeforeExternalPicker: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var remoteUrl by remember(settings.remoteServerUrl) { mutableStateOf(settings.remoteServerUrl) }
  var remoteUser by remember(settings.remoteUsername) { mutableStateOf(settings.remoteUsername) }
  var remoteFolder by remember(settings.remoteFolder) { mutableStateOf(settings.remoteFolder) }
  var remoteSecret by remember { mutableStateOf("") }
  var showSecret by remember { mutableStateOf(false) }

  val hasSavedRemoteSecret =
    remember(settings.remoteServerUrl, settings.lastRemoteSyncMillis, isRemoteBusy) {
      SecureBackupCredentialStore(context).hasSecret()
    }

  LaunchedEffect(settings.remoteServerUrl) {
    if (settings.remoteServerUrl.isEmpty()) {
      remoteSecret = ""
    }
  }

  var selectedExportFormat by remember { mutableStateOf(BackupFileFormat.JSON) }

  val exportJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) onExportBackupFile(uri, BackupFileFormat.JSON)
    }
  val exportCsvLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      if (uri != null) onExportBackupFile(uri, BackupFileFormat.CSV)
    }
  val exportTsvLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/tab-separated-values")) { uri ->
      if (uri != null) onExportBackupFile(uri, BackupFileFormat.TSV)
    }
  val exportZipLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
      if (uri != null) onExportBackupFile(uri, BackupFileFormat.ZIP)
    }

  val importBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) onImportBackupFile(uri)
    }

  val localFolderTreeLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
      if (uri != null) onSelectLocalAutoBackupFolder(uri)
    }

  val activeProvider = settings.resolvedBackupProvider
  val isBackupBusy = isDriveBusy || isRemoteBusy
  val providerOrder =
    listOf(
      BackupProviderType.GOOGLE_DRIVE,
      BackupProviderType.NEXTCLOUD,
      BackupProviderType.WEBDAV,
      BackupProviderType.CUSTOM_HTTP,
      BackupProviderType.LOCAL_FILE,
    )

  val isCloudConnected =
    when (activeProvider) {
      BackupProviderType.GOOGLE_DRIVE -> settings.isGoogleConnected
      BackupProviderType.NEXTCLOUD,
      BackupProviderType.WEBDAV,
      BackupProviderType.CUSTOM_HTTP -> settings.isRemoteConfigured
      BackupProviderType.LOCAL_FILE -> false
    }

  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape = RoundedCornerShape(24.dp),
    modifier = modifier.fillMaxWidth().animateContentSize().testTag("drive_sync_card"),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector =
              if (isCloudConnected) Icons.Rounded.CloudDone else Icons.Rounded.OfflinePin,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column {
            Text(
              text = "Backup & Cloud Sync",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            val statusText =
              when (activeProvider) {
                BackupProviderType.GOOGLE_DRIVE ->
                  if (settings.isGoogleConnected)
                    "Google Drive • ${settings.googleEmail}"
                  else "Anonymous Local Mode • Drive optional"
                BackupProviderType.NEXTCLOUD,
                BackupProviderType.WEBDAV,
                BackupProviderType.CUSTOM_HTTP ->
                  if (settings.isRemoteConfigured)
                    "${activeProvider.label} • Configured"
                  else "${activeProvider.label} • Not configured"
                BackupProviderType.LOCAL_FILE ->
                  "Device & External Cloud Document Export"
              }
            Text(
              text = statusText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (isBackupBusy) {
          CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        providerOrder.forEach { provider ->
          FilterChip(
            selected = activeProvider == provider,
            onClick = { onSelectBackupProvider(provider) },
            label = { Text(provider.label) },
            leadingIcon =
              if (activeProvider == provider) {
                {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              } else null,
            shape = RoundedCornerShape(100.dp),
            modifier = Modifier.testTag("backup_provider_${provider.name.lowercase()}"),
          )
        }
      }

      when (activeProvider) {
        BackupProviderType.GOOGLE_DRIVE -> {
          if (!settings.isGoogleConnected) {
            Text(
              text =
                "Your ledger, quotes, and exchange databases stay local on your device. Optionally sign in with Google for encrypted App Folder sync.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
              onClick = onConnectGoogle,
              enabled = !isBackupBusy,
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.fillMaxWidth().testTag("connect_google_drive_button"),
            ) {
              Text("Connect Google for Drive Sync")
            }
          } else {
            Text(
              text =
                if (settings.lastDriveSyncMillis > 0L)
                  "Last Drive backup: ${FormatUtils.formatDateTime(settings.lastDriveSyncMillis)}"
                else "Connected • No Drive backup uploaded yet",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = onBackupToDrive,
                enabled = !isBackupBusy,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.weight(1f).testTag("drive_backup_now_button"),
              ) {
                Icon(
                  Icons.Rounded.CloudUpload,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("Backup Now")
              }

              OutlinedButton(
                onClick = onRestoreFromDrive,
                enabled = !isBackupBusy,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.weight(1f).testTag("drive_restore_button"),
              ) {
                Icon(
                  Icons.Rounded.CloudDownload,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("Restore")
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Auto-sync changes to Drive",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                )
                Text(
                  text = "Quietly backs up when online after saving records",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = settings.autoDriveSync,
                onCheckedChange = onAutoDriveSyncChange,
                modifier = Modifier.testTag("auto_drive_sync_switch"),
              )
            }

            OutlinedButton(
              onClick = onDisconnectGoogle,
              enabled = !isBackupBusy,
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.testTag("disconnect_google_button"),
            ) {
              Icon(
                Icons.Rounded.LinkOff,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text("Disconnect Google (Keep Local Data)")
            }
          }
        }

        BackupProviderType.NEXTCLOUD,
        BackupProviderType.WEBDAV,
        BackupProviderType.CUSTOM_HTTP -> {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text =
                "${activeProvider.subtitle} • Credentials encrypted locally in Android Keystore",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          val urlLabel =
            when (activeProvider) {
              BackupProviderType.NEXTCLOUD -> "Nextcloud Server URL"
              BackupProviderType.WEBDAV -> "WebDAV Endpoint URL"
              else -> "Backup JSON URL (PUT / GET)"
            }
          val urlPlaceholder =
            when (activeProvider) {
              BackupProviderType.NEXTCLOUD -> "https://cloud.example.com"
              BackupProviderType.WEBDAV -> "https://nas.example.com/dav"
              else -> "https://api.example.com/stockfolio_backup.json"
            }

          OutlinedTextField(
            value = remoteUrl,
            onValueChange = { remoteUrl = it },
            label = { Text(urlLabel) },
            placeholder = { Text(urlPlaceholder) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("remote_server_url_input"),
          )

          if (activeProvider != BackupProviderType.CUSTOM_HTTP) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = remoteUser,
                onValueChange = { remoteUser = it },
                label = { Text("Username") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).testTag("remote_username_input"),
              )
              OutlinedTextField(
                value = remoteFolder,
                onValueChange = { remoteFolder = it },
                label = { Text("Remote Folder") },
                placeholder = { Text("StockFolio") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).testTag("remote_folder_input"),
              )
            }
          }

          OutlinedTextField(
            value = remoteSecret,
            onValueChange = { remoteSecret = it },
            label = {
              Text(
                if (activeProvider == BackupProviderType.CUSTOM_HTTP)
                  "Bearer Token (optional)"
                else "Password / App Password"
              )
            },
            placeholder = {
              Text(
                if (hasSavedRemoteSecret) "Saved encrypted (leave blank to keep)"
                else "Enter secret or app password"
              )
            },
            singleLine = true,
            visualTransformation =
              if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { showSecret = !showSecret }) {
                Icon(
                  imageVector =
                    if (showSecret) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                  contentDescription = if (showSecret) "Hide secret" else "Show secret",
                )
              }
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("remote_secret_input"),
          )

          if (settings.lastRemoteSyncMillis > 0L) {
            Text(
              text =
                "Last ${activeProvider.label} sync: ${FormatUtils.formatDateTime(settings.lastRemoteSyncMillis)}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                onSaveAndTestRemote(
                  activeProvider,
                  remoteUrl,
                  remoteUser,
                  remoteSecret,
                  remoteFolder,
                )
                remoteSecret = ""
              },
              enabled = !isBackupBusy && remoteUrl.isNotBlank(),
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.weight(1f).testTag("remote_test_button"),
            ) {
              Icon(
                Icons.Rounded.NetworkCheck,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text("Save & Test")
            }

            FilledTonalButton(
              onClick = {
                onBackupToRemote(
                  activeProvider,
                  remoteUrl,
                  remoteUser,
                  remoteSecret,
                  remoteFolder,
                )
                remoteSecret = ""
              },
              enabled = !isBackupBusy && remoteUrl.isNotBlank(),
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.weight(1f).testTag("remote_backup_now_button"),
            ) {
              Icon(
                Icons.Rounded.CloudUpload,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text("Backup Now")
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = {
                onRestoreFromRemote(
                  activeProvider,
                  remoteUrl,
                  remoteUser,
                  remoteSecret,
                  remoteFolder,
                )
                remoteSecret = ""
              },
              enabled = !isBackupBusy && remoteUrl.isNotBlank(),
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.weight(1f).testTag("remote_restore_button"),
            ) {
              Icon(
                Icons.Rounded.CloudDownload,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text("Restore")
            }

            if (settings.isRemoteConfigured || hasSavedRemoteSecret) {
              OutlinedButton(
                onClick = {
                  remoteUrl = ""
                  remoteUser = ""
                  remoteFolder = "StockFolio"
                  remoteSecret = ""
                  onClearRemoteConfig()
                },
                enabled = !isBackupBusy,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.weight(1f).testTag("remote_clear_button"),
              ) {
                Icon(
                  Icons.Rounded.DeleteOutline,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("Clear Config")
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Auto-sync changes to ${activeProvider.label}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
              )
              Text(
                text = "Quietly uploads backup after saving or deleting records",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = settings.autoRemoteSync,
              onCheckedChange = onAutoRemoteSyncChange,
              enabled = settings.isRemoteConfigured,
              modifier = Modifier.testTag("auto_remote_sync_switch"),
            )
          }
        }

        BackupProviderType.LOCAL_FILE -> {
          Text(
            text =
              "Export portable portfolio backups in JSON, CSV (Excel/Sheets), TSV, or full ZIP Bundle. Import auto-detects JSON, CSV, TSV, and ZIP files.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            BackupFileFormat.entries.forEach { fmt ->
              FilterChip(
                selected = selectedExportFormat == fmt,
                onClick = { selectedExportFormat = fmt },
                label = { Text(fmt.label) },
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.testTag("export_format_${fmt.name.lowercase()}"),
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilledTonalButton(
              onClick = {
                onBeforeExternalPicker()
                val fileName = "ledgex_backup${selectedExportFormat.extension}"
                when (selectedExportFormat) {
                  BackupFileFormat.JSON -> exportJsonLauncher.launch(fileName)
                  BackupFileFormat.CSV -> exportCsvLauncher.launch(fileName)
                  BackupFileFormat.TSV -> exportTsvLauncher.launch(fileName)
                  BackupFileFormat.ZIP -> exportZipLauncher.launch(fileName)
                }
              },
              enabled = !isBackupBusy,
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.weight(1f).testTag("export_json_backup_button"),
            ) {
              Icon(
                Icons.Rounded.FileUpload,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text("Export ${selectedExportFormat.label}")
            }

            OutlinedButton(
              onClick = {
                onBeforeExternalPicker()
                importBackupLauncher.launch(
                  arrayOf(
                    "application/json",
                    "text/csv",
                    "text/comma-separated-values",
                    "text/tab-separated-values",
                    "application/zip",
                    "text/*",
                    "*/*",
                  )
                )
              },
              enabled = !isBackupBusy,
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.weight(1f).testTag("import_json_backup_button"),
            ) {
              Icon(
                Icons.Rounded.FileDownload,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text("Restore File")
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Automatic Local Storage Backup",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text =
                if (settings.localAutoBackupUri.isNotBlank())
                  "Folder: ${settings.localAutoBackupFolderName.ifBlank { "Selected Storage" }}"
                else "Pick a folder on your device / SD card for automatic JSON snapshots",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (settings.lastLocalBackupMillis > 0L) {
          Text(
            text = "Last local auto-backup: ${FormatUtils.formatDateTime(settings.lastLocalBackupMillis)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilledTonalButton(
            onClick = {
              onBeforeExternalPicker()
              localFolderTreeLauncher.launch(null)
            },
            enabled = !isBackupBusy,
            shape = RoundedCornerShape(100.dp),
            modifier = Modifier.weight(1f).testTag("pick_local_backup_folder_button"),
          ) {
            Icon(
              imageVector =
                if (settings.localAutoBackupUri.isBlank()) Icons.Rounded.CreateNewFolder
                else Icons.Rounded.FolderOpen,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
              if (settings.localAutoBackupUri.isBlank()) "Choose Folder" else "Change Folder"
            )
          }

          if (settings.localAutoBackupUri.isNotBlank()) {
            OutlinedButton(
              onClick = onRunLocalAutoBackupNow,
              enabled = !isBackupBusy,
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.weight(1f).testTag("run_local_backup_now_button"),
            ) {
              Text("Backup Now")
            }
          }
        }

        if (settings.localAutoBackupUri.isNotBlank()) {
          Text(
            text = "Backup Frequency",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            LocalBackupFrequency.entries.forEach { freq ->
              val selected = settings.resolvedLocalBackupFrequency == freq
              FilterChip(
                selected = selected,
                onClick = { onLocalAutoBackupFrequencyChange(freq) },
                label = { Text(freq.label) },
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.testTag("local_backup_freq_${freq.name.lowercase()}"),
              )
            }
          }

          TextButton(
            onClick = onClearLocalAutoBackupFolder,
            modifier = Modifier.testTag("clear_local_backup_folder_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text("Remove Local Auto-Backup Folder")
          }
        }
      }
    }
  }
}
