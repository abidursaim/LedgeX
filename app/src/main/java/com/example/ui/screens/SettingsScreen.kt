package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.backup.SecureBackupCredentialStore
import com.example.domain.CurrencyCatalog
import com.example.model.BackupFileFormat
import com.example.model.BackupProviderType
import com.example.model.BrokerageAccount
import com.example.model.ColorThemePreset
import com.example.model.DEFAULT_ACCOUNT_TYPES
import com.example.model.FontPreset
import com.example.model.LocalBackupFrequency
import com.example.model.ThemeMode
import com.example.model.TradeFeeMode
import com.example.security.BiometricLockManager
import com.example.ui.FormatUtils
import com.example.ui.PortfolioDashboardState
import com.example.ui.components.WorldCurrencyPickerDialog
import com.example.ui.theme.displayFontForPreset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  state: PortfolioDashboardState,
  isDriveBusy: Boolean,
  isRemoteBusy: Boolean,
  onThemeModeChange: (ThemeMode) -> Unit,
  onColorThemeChange: (ColorThemePreset) -> Unit,
  onFontPresetChange: (FontPreset) -> Unit,
  onCurrencyChange: (String) -> Unit,
  onAddCategory: (String) -> Unit,
  onRemoveCategory: (String) -> Unit,
  onRestoreDefaultCategories: () -> Unit,
  onAddMarket: (String) -> Unit,
  onRemoveMarket: (String) -> Unit,
  onAddMarketBoard: (String) -> Unit,
  onRemoveMarketBoard: (String) -> Unit,
  onRestoreDefaultMarketBoards: () -> Unit,
  onOpenMarketsDb: () -> Unit,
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
  onSelectLocalAutoBackupFolder: (Uri) -> Unit = {},
  onLocalAutoBackupFrequencyChange: (LocalBackupFrequency) -> Unit = {},
  onRunLocalAutoBackupNow: () -> Unit = {},
  onClearLocalAutoBackupFolder: () -> Unit = {},
  onSaveBrokerageAccount: (BrokerageAccount) -> Unit = {},
  onDeleteBrokerageAccount: (String) -> Unit = {},
  onTradeFeeSettingsChange: (TradeFeeMode, Double) -> Unit = { _, _ -> },
  onAppLockToggleRequest: (Boolean) -> Unit,
  onLockOnBackgroundChange: (Boolean) -> Unit,
  onTestAppLockPrompt: () -> Unit,
  onBeforeExternalPicker: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val settings = state.settings
  var newCategory by remember { mutableStateOf("") }
  var newMarket by remember { mutableStateOf("") }
  var newBoardType by remember { mutableStateOf("") }
  var showWorldCurrencyPicker by remember { mutableStateOf(false) }
  var editingAccountDialog by remember { mutableStateOf<BrokerageAccount?>(null) }
  var showAddAccountDialog by remember { mutableStateOf(false) }
  var defaultFeeModeState by remember(settings.tradeFeeMode) {
    mutableStateOf(settings.resolvedTradeFeeMode)
  }
  var defaultFeePctText by remember(settings.defaultTradeFeePercent) {
    mutableStateOf(
      if (settings.defaultTradeFeePercent > 0.0) settings.defaultTradeFeePercent.toString()
      else ""
    )
  }
  val quickCurrencies = remember { CurrencyCatalog.quickPresetCurrencies() }
  val localCurrency = remember { CurrencyCatalog.resolveLocaleCurrency() }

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

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Brokerage & Investment Accounts Manager (Pinned at Top)
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth().animateContentSize().testTag("brokerage_accounts_card"),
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
                  imageVector = Icons.Rounded.AccountBalance,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                  Text(
                    text = "Brokerage & Investment Accounts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${state.accounts.size} account(s) configured for separate or combined tracking",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              FilledTonalButton(
                onClick = { showAddAccountDialog = true },
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.testTag("add_brokerage_account_button"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("Add")
              }
            }

            state.accounts.forEach { acc ->
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Box(
                      modifier =
                        Modifier.size(12.dp).clip(CircleShape).background(Color(acc.colorHex))
                    )
                    Column {
                      Text(
                        text = acc.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                      )
                      val details = buildString {
                        append(acc.accountType)
                        if (acc.brokerName.isNotBlank()) append(" • ${acc.brokerName}")
                        if (acc.defaultFeePercent > 0.0) append(" • ${acc.defaultFeePercent}% fee")
                      }
                      Text(
                        text = details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                  Row {
                    IconButton(
                      onClick = { editingAccountDialog = acc },
                      modifier = Modifier.size(40.dp).testTag("edit_account_${acc.id}"),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit ${acc.name}",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                    if (state.accounts.size > 1) {
                      IconButton(
                        onClick = { onDeleteBrokerageAccount(acc.id) },
                        modifier = Modifier.size(40.dp).testTag("delete_account_${acc.id}"),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.DeleteOutline,
                          contentDescription = "Delete ${acc.name}",
                          tint = MaterialTheme.colorScheme.error,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Multi-Provider Backup & Sync
      item {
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
          modifier = Modifier.fillMaxWidth().animateContentSize().testTag("drive_sync_card"),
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

            // Provider Selector Chips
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

            // Automatic Scheduled Local Storage Backup Section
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

      // Security & App Lock (Face Unlock, Fingerprint & Screen Privacy)
      item {
        val biometricSupport = remember(context) { BiometricLockManager.checkSupport(context) }
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth().animateContentSize().testTag("app_lock_settings_card"),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "App Lock & Privacy",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = biometricSupport.label,
                  style = MaterialTheme.typography.bodySmall,
                  color =
                    if (biometricSupport.canUseLock) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                  imageVector = Icons.Rounded.Face,
                  contentDescription = "Face Unlock",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
                Icon(
                  imageVector = Icons.Rounded.Fingerprint,
                  contentDescription = "Fingerprint",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Biometric App Lock",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                )
                Text(
                  text =
                    "Protect balances with Face Unlock, Fingerprint, or PIN and hide recent app preview",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = settings.appLockEnabled,
                onCheckedChange = { wantEnable -> onAppLockToggleRequest(wantEnable) },
                enabled = biometricSupport.canUseLock || settings.appLockEnabled,
                modifier = Modifier.testTag("app_lock_toggle_switch"),
              )
            }

            if (settings.appLockEnabled) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Auto-lock when leaving app",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                  )
                  Text(
                    text = "Requires Face / Fingerprint again when reopening",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = settings.lockOnBackground,
                  onCheckedChange = onLockOnBackgroundChange,
                  modifier = Modifier.testTag("lock_on_background_switch"),
                )
              }

              OutlinedButton(
                onClick = onTestAppLockPrompt,
                shape = RoundedCornerShape(100.dp),
                modifier = Modifier.testTag("lock_now_test_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Lock,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text("Lock App Now")
              }
            }
          }
        }
      }

      // Stock Exchange Databases Quick Entry
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Rounded.Storage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Column {
                Text(
                  text = "Stock Exchange Databases",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    "${state.totalCatalogCount} offline stocks across ${state.exchanges.size} markets",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            FilledTonalButton(
              onClick = onOpenMarketsDb,
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.testTag("settings_open_markets_button"),
            ) {
              Text("Manage")
              Spacer(modifier = Modifier.size(4.dp))
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }

      // Theme Sync Selector
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Appearance & Theme Sync",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Sync automatically with your device theme or force Light / Dark Material 3 Expressive mode.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              ThemeMode.entries.forEachIndexed { idx, mode ->
                val icon =
                  when (mode) {
                    ThemeMode.SYSTEM -> Icons.Rounded.PhoneAndroid
                    ThemeMode.LIGHT -> Icons.Rounded.LightMode
                    ThemeMode.DARK -> Icons.Rounded.DarkMode
                  }
                SegmentedButton(
                  selected = settings.resolvedThemeMode == mode,
                  onClick = { onThemeModeChange(mode) },
                  shape =
                    SegmentedButtonDefaults.itemShape(
                      index = idx,
                      count = ThemeMode.entries.size,
                    ),
                  icon = {
                    Icon(
                      imageVector = icon,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                ) {
                  Text(mode.label, maxLines = 1)
                }
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
              text = "Color Theme",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              ColorThemePreset.entries.forEach { preset ->
                val selected = settings.resolvedColorTheme == preset
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                  modifier =
                    Modifier.clip(RoundedCornerShape(14.dp))
                      .clickable { onColorThemeChange(preset) }
                      .padding(horizontal = 4.dp, vertical = 4.dp)
                      .testTag("color_theme_${preset.name.lowercase()}"),
                ) {
                  Surface(
                    shape = CircleShape,
                    color = Color(preset.previewHex),
                    border =
                      if (selected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface)
                      else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(44.dp),
                  ) {
                    if (selected) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = Icons.Rounded.Check,
                          contentDescription = "${preset.label} selected",
                          tint = Color.White,
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }
                  }
                  Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color =
                      if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
              text = "Expressive Font Style",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )

            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              FontPreset.entries.forEach { preset ->
                val selected = settings.resolvedFontPreset == preset
                val previewFamily = displayFontForPreset(preset)
                Surface(
                  color =
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                  contentColor =
                    if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurface,
                  border =
                    if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    else null,
                  shape = RoundedCornerShape(18.dp),
                  modifier =
                    Modifier.clip(RoundedCornerShape(18.dp))
                      .clickable { onFontPresetChange(preset) }
                      .testTag("font_preset_${preset.name.lowercase()}"),
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Text(
                      text = "Aa 123",
                      style =
                        MaterialTheme.typography.titleLarge.copy(
                          fontFamily = previewFamily,
                          fontWeight = FontWeight.Bold,
                        ),
                    )
                    Text(
                      text = preset.label,
                      style = MaterialTheme.typography.labelMedium,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                    Text(
                      text = preset.tagline,
                      style = MaterialTheme.typography.labelSmall,
                      color =
                        if (selected)
                          MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Currency Selector (All World Currencies + Locale/BDT Primary)
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth().animateContentSize(),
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
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Display Currency",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    "Active: ${settings.currencySymbol} • Auto-defaults to local (${localCurrency.code}) or BDT (৳)",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              quickCurrencies.forEach { item ->
                val isSelected =
                  settings.currencySymbol == item.symbol ||
                    settings.currencySymbol.equals(item.code, ignoreCase = true)
                FilterChip(
                  selected = isSelected,
                  onClick = { onCurrencyChange(item.symbol) },
                  label = {
                    Text(
                      text =
                        if (item.isLocalOrDefault) "${item.symbol} ${item.code} (Local)"
                        else "${item.symbol} ${item.code}",
                      fontWeight = FontWeight.SemiBold,
                    )
                  },
                  shape = RoundedCornerShape(100.dp),
                  modifier = Modifier.testTag("quick_currency_${item.code.lowercase()}"),
                )
              }
              if (
                quickCurrencies.none {
                  settings.currencySymbol == it.symbol ||
                    settings.currencySymbol.equals(it.code, ignoreCase = true)
                }
              ) {
                FilterChip(
                  selected = true,
                  onClick = { showWorldCurrencyPicker = true },
                  label = { Text(settings.currencySymbol, fontWeight = FontWeight.Bold) },
                  shape = RoundedCornerShape(100.dp),
                )
              }
            }

            FilledTonalButton(
              onClick = { showWorldCurrencyPicker = true },
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.fillMaxWidth().testTag("open_world_currency_picker_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.size(8.dp))
              Text("Browse All World Currencies")
            }
          }
        }
      }

      // Share Categories Manager (A, B, C, N, Z + Custom)
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Share Categories",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Add custom categories or tap × to remove existing ones.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = newCategory,
                onValueChange = { newCategory = it.take(20) },
                label = { Text("Add category (e.g. SME, ETF)") },
                singleLine = true,
                keyboardOptions =
                  KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).testTag("settings_new_category_input"),
              )
              IconButton(
                onClick = {
                  if (newCategory.isNotBlank()) {
                    onAddCategory(newCategory)
                    newCategory = ""
                  }
                },
                modifier = Modifier.size(48.dp).testTag("settings_add_category_button"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add category")
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              settings.categories.forEach { cat ->
                InputChip(
                  selected = false,
                  onClick = { onRemoveCategory(cat) },
                  label = { Text(cat, fontWeight = FontWeight.SemiBold) },
                  trailingIcon = {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = "Remove category $cat",
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  shape = RoundedCornerShape(100.dp),
                )
              }
            }

            OutlinedButton(
              onClick = onRestoreDefaultCategories,
              shape = RoundedCornerShape(100.dp),
            ) {
              Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.size(6.dp))
              Text("Restore A, B, C, N, Z")
            }
          }
        }
      }

      // Saved Share Market Types
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Saved Market Types",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = newMarket,
                onValueChange = { newMarket = it.uppercase().take(40) },
                label = { Text("Add market (e.g. DSE, LSE)") },
                singleLine = true,
                keyboardOptions =
                  KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).testTag("settings_new_market_input"),
              )
              IconButton(
                onClick = {
                  if (newMarket.isNotBlank()) {
                    onAddMarket(newMarket)
                    newMarket = ""
                  }
                },
                modifier = Modifier.size(48.dp).testTag("settings_add_market_button"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add market")
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              settings.markets.forEach { mkt ->
                InputChip(
                  selected = false,
                  onClick = { onRemoveMarket(mkt) },
                  label = { Text(mkt, fontWeight = FontWeight.SemiBold) },
                  trailingIcon = {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = "Remove market $mkt",
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  shape = RoundedCornerShape(100.dp),
                )
              }
            }
          }
        }
      }

      // Market Execution / Board Types (Public, Spot, Block, SME, ATB, OTC)
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth().animateContentSize(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "Market Execution Types",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Manage trade board options such as Public, Spot, Block, SME, ATB, or OTC.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = newBoardType,
                onValueChange = { newBoardType = it.take(24) },
                label = { Text("Add type (e.g. Odd Lot, G-Sec)") },
                singleLine = true,
                keyboardOptions =
                  KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).testTag("settings_new_board_input"),
              )
              IconButton(
                onClick = {
                  if (newBoardType.isNotBlank()) {
                    onAddMarketBoard(newBoardType)
                    newBoardType = ""
                  }
                },
                modifier = Modifier.size(48.dp).testTag("settings_add_board_button"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add market execution type")
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              settings.marketBoards.forEach { board ->
                InputChip(
                  selected = false,
                  onClick = { onRemoveMarketBoard(board) },
                  label = { Text(board, fontWeight = FontWeight.SemiBold) },
                  trailingIcon = {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = "Remove $board",
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  shape = RoundedCornerShape(100.dp),
                )
              }
            }

            OutlinedButton(
              onClick = onRestoreDefaultMarketBoards,
              shape = RoundedCornerShape(100.dp),
            ) {
              Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.size(6.dp))
              Text("Restore Public, Spot, Block...")
            }
          }
        }
      }

      // Default Brokerage Commission (% on Buy & Sell)
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth().animateContentSize().testTag("commission_settings_card"),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Percent,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Column {
                Text(
                  text = "Trade Fee & Commission Method",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    "Set a default Fixed amount or Percentage (%) automatically deducted from Buy & Sell trades.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              TradeFeeMode.entries.forEachIndexed { idx, mode ->
                SegmentedButton(
                  selected = defaultFeeModeState == mode,
                  onClick = {
                    defaultFeeModeState = mode
                    if (mode == TradeFeeMode.FIXED) {
                      onTradeFeeSettingsChange(TradeFeeMode.FIXED, defaultFeePctText.toDoubleOrNull() ?: 0.0)
                    }
                  },
                  shape =
                    SegmentedButtonDefaults.itemShape(
                      index = idx,
                      count = TradeFeeMode.entries.size,
                    ),
                  modifier = Modifier.testTag("settings_fee_mode_${mode.name.lowercase()}"),
                ) {
                  Text(mode.label, maxLines = 1)
                }
              }
            }

            if (defaultFeeModeState == TradeFeeMode.PERCENTAGE) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                OutlinedTextField(
                  value = defaultFeePctText,
                  onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                      defaultFeePctText = input
                    }
                  },
                  label = { Text("Default Fee Percentage (%)") },
                  placeholder = { Text("e.g. 0.40") },
                  suffix = { Text("%") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.weight(1f).testTag("settings_fee_percent_input"),
                )
                Button(
                  onClick = {
                    val pct = (defaultFeePctText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 25.0)
                    onTradeFeeSettingsChange(TradeFeeMode.PERCENTAGE, pct)
                  },
                  shape = RoundedCornerShape(100.dp),
                  modifier = Modifier.testTag("settings_save_fee_percent_button"),
                ) {
                  Text("Apply")
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf("0.25", "0.40", "0.50", "1.00").forEach { pctPreset ->
                  FilterChip(
                    selected = defaultFeePctText == pctPreset,
                    onClick = {
                      defaultFeePctText = pctPreset
                      onTradeFeeSettingsChange(TradeFeeMode.PERCENTAGE, pctPreset.toDouble())
                    },
                    label = { Text("$pctPreset%") },
                    shape = RoundedCornerShape(100.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Credits & About Developer Card
      item {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth().testTag("settings_credits_card"),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              coil.compose.AsyncImage(
                model = com.example.R.drawable.developer_avatar,
                contentDescription = "Abidur Saim",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.size(64.dp).clip(CircleShape),
              )
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "Abidur Saim",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Lead Android Developer & Creator",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Medium,
                )
                Text(
                  text = "Ledgex • Offline-First Stock Portfolio Tracker",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Text(
              text = "Passionate about building robust Android applications with Jetpack Compose, local Room databases, and real-time exchange integrations (DSE & CSE).",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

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
                  val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/abidursaim/ledgex"))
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

  if (showWorldCurrencyPicker) {
    WorldCurrencyPickerDialog(
      currentSymbol = settings.currencySymbol,
      onSelectCurrency = { chosen -> onCurrencyChange(chosen.symbol) },
      onDismiss = { showWorldCurrencyPicker = false },
    )
  }

  if (showAddAccountDialog || editingAccountDialog != null) {
    BrokerageAccountEditorDialog(
      existing = editingAccountDialog,
      onSave = { account ->
        onSaveBrokerageAccount(account)
        showAddAccountDialog = false
        editingAccountDialog = null
      },
      onDismiss = {
        showAddAccountDialog = false
        editingAccountDialog = null
      },
    )
  }
}

@Composable
private fun BrokerageAccountEditorDialog(
  existing: BrokerageAccount?,
  onSave: (BrokerageAccount) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
  var brokerName by remember(existing) { mutableStateOf(existing?.brokerName ?: "") }
  var accountType by remember(existing) {
    mutableStateOf(existing?.accountType ?: DEFAULT_ACCOUNT_TYPES.first())
  }
  var feePercentText by remember(existing) {
    mutableStateOf(
      if (existing != null && existing.defaultFeePercent > 0.0) existing.defaultFeePercent.toString()
      else ""
    )
  }
  val swatchHexes =
    listOf(0xFF0A6847L, 0xFF0284C7L, 0xFF4F46E5L, 0xFFB45309L, 0xFFBE123CL, 0xFF0F766EL)
  var selectedColorHex by remember(existing) {
    mutableLongStateOf(existing?.colorHex ?: swatchHexes.first())
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    shape = RoundedCornerShape(28.dp),
    title = {
      Text(
        text = if (existing == null) "Add Brokerage Account" else "Edit Brokerage Account",
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it.take(40) },
          label = { Text("Account Name") },
          placeholder = { Text("e.g. Fidelity IRA, IDLC BO") },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("account_dialog_name_input"),
        )
        OutlinedTextField(
          value = brokerName,
          onValueChange = { brokerName = it.take(48) },
          label = { Text("Broker / Institution (optional)") },
          placeholder = { Text("e.g. Interactive Brokers, LankaBangla") },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("account_dialog_broker_input"),
        )
        Text(
          text = "Account Type",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          DEFAULT_ACCOUNT_TYPES.forEach { t ->
            FilterChip(
              selected = accountType == t,
              onClick = { accountType = t },
              label = { Text(t) },
              shape = RoundedCornerShape(100.dp),
            )
          }
        }
        OutlinedTextField(
          value = feePercentText,
          onValueChange = { input ->
            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
              feePercentText = input
            }
          },
          label = { Text("Account Commission % (optional)") },
          placeholder = { Text("e.g. 0.40") },
          suffix = { Text("%") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("account_dialog_fee_input"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          swatchHexes.forEach { hex ->
            val picked = selectedColorHex == hex
            Surface(
              shape = CircleShape,
              color = Color(hex),
              border =
                if (picked) BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface) else null,
              modifier =
                Modifier.size(30.dp)
                  .clip(CircleShape)
                  .clickable { selectedColorHex = hex },
            ) {}
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            BrokerageAccount(
              id = existing?.id ?: "",
              name = name.trim(),
              brokerName = brokerName.trim(),
              accountType = accountType,
              defaultFeePercent = (feePercentText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 25.0),
              colorHex = selectedColorHex,
              createdAtMillis = existing?.createdAtMillis ?: 0L,
            )
          )
        },
        enabled = name.trim().isNotEmpty(),
        shape = RoundedCornerShape(100.dp),
        modifier = Modifier.testTag("account_dialog_save_button"),
      ) {
        Text(if (existing == null) "Create" else "Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
