package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.unit.dp
import com.example.domain.CountrySuggestionsCatalog
import com.example.domain.CurrencyCatalog
import com.example.model.BackupFileFormat
import com.example.model.BackupProviderType
import com.example.model.BrokerageAccount
import com.example.model.ColorThemePreset
import com.example.model.DEFAULT_ACCOUNT_TYPES
import com.example.model.FontPreset
import com.example.model.LocalBackupFrequency
import com.example.model.NavbarStyle
import com.example.model.ThemeMode
import com.example.model.TradeFeeMode
import com.example.security.BiometricLockManager
import com.example.ui.PortfolioDashboardState
import com.example.ui.components.AboutDeveloperCreditsCard
import com.example.ui.components.SettingsAppearanceCard
import com.example.ui.components.SettingsBackupCard
import com.example.ui.components.SettingsMarketBriefCard
import com.example.ui.components.SettingsSectionHeader
import com.example.ui.components.WorldCurrencyPickerDialog

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  state: PortfolioDashboardState,
  isDriveBusy: Boolean,
  isRemoteBusy: Boolean,
  onThemeModeChange: (ThemeMode) -> Unit,
  onColorThemeChange: (ColorThemePreset) -> Unit,
  onFontPresetChange: (FontPreset) -> Unit,
  onNavbarStyleChange: (NavbarStyle) -> Unit = {},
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
  onOpenWelcomeGuide: () -> Unit = {},
  onOpenMarketTerms: () -> Unit = {},
  marketBriefEnabled: Boolean = false,
  marketBriefHour: Int = 14,
  marketBriefMinute: Int = 30,
  onMarketBriefScheduleChange: (Boolean, Int, Int) -> Unit = { _, _, _ -> },
  onPullMarketAndSendBriefNow: (onFinished: (Boolean, String) -> Unit) -> Unit = {},
  showDevOptions: Boolean = false,
  selectedLauncherIcon: String = "default",
  onSelectLauncherIcon: (String) -> Unit = {},
  customAppName: String = "Ledgex",
  onCustomAppNameChange: (String) -> Unit = {},
  onApplyCustomIconAndName: (String, String) -> Unit = { _, _ -> },
  onDevUnlocked: () -> Unit = {},
  isFloatingNavbar: Boolean = false,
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

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
      contentPadding =
        PaddingValues(
          start = 16.dp,
          end = 16.dp,
          top = 12.dp,
          bottom = if (isFloatingNavbar) 144.dp else 128.dp,
        ),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // =========================================================================
      // SECTION 1: MARKETS & TRADING (Brought Upward)
      // =========================================================================
      item(key = "header_markets") {
        SettingsSectionHeader(
          title = "Markets & Trading",
          subtitle = "Exchanges, brokerage accounts, fees, currency & boards",
          icon = Icons.Rounded.Storefront,
        )
      }

      // Stock Exchange Databases Quick Entry
      item(key = "card_exchange_db") {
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

      // Daily Market DB Web Sync & Profit/Loss Brief Notification
      item(key = "card_market_brief") {
        SettingsMarketBriefCard(
          analytics = state.analytics,
          currencySymbol = settings.currencySymbol,
          customAppName = customAppName,
          marketBriefEnabled = marketBriefEnabled,
          marketBriefHour = marketBriefHour,
          marketBriefMinute = marketBriefMinute,
          onScheduleChange = onMarketBriefScheduleChange,
          onPullMarketAndSendBriefNow = onPullMarketAndSendBriefNow,
        )
      }

      // Brokerage & Investment Accounts Manager
      item(key = "card_brokerage_accounts") {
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

      // Default Brokerage Commission (% on Buy & Sell)
      item(key = "card_commission") {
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
                      onTradeFeeSettingsChange(
                        TradeFeeMode.FIXED,
                        defaultFeePctText.toDoubleOrNull() ?: 0.0,
                      )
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

      // Currency Selector
      item(key = "card_currency") {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth().animateContentSize(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column {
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

      // Saved Share Market Types
      item(key = "card_market_types") {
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

      // Market Execution / Board Types
      item(key = "card_market_boards") {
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

      // Share Categories Manager
      item(key = "card_share_categories") {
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

      // =========================================================================
      // SECTION 2: SECURITY & PRIVACY
      // =========================================================================
      item(key = "header_security") {
        Spacer(modifier = Modifier.size(4.dp))
        SettingsSectionHeader(
          title = "Security & Privacy",
          subtitle = "Biometric app lock and screen protection",
          icon = Icons.Rounded.Shield,
        )
      }

      item(key = "card_security_lock") {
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

      // =========================================================================
      // SECTION 3: APPEARANCE & NAVIGATION
      // =========================================================================
      item(key = "header_appearance") {
        Spacer(modifier = Modifier.size(4.dp))
        SettingsSectionHeader(
          title = "Appearance & Navigation",
          subtitle = "Theme sync, color palette, typography & bottom navbar style",
          icon = Icons.Rounded.Palette,
        )
      }

      item(key = "card_appearance") {
        SettingsAppearanceCard(
          settings = settings,
          showDevOptions = showDevOptions,
          selectedLauncherIcon = selectedLauncherIcon,
          onSelectLauncherIcon = onSelectLauncherIcon,
          customAppName = customAppName,
          onCustomAppNameChange = onCustomAppNameChange,
          onApplyCustomIconAndName = onApplyCustomIconAndName,
          onThemeModeChange = onThemeModeChange,
          onColorThemeChange = onColorThemeChange,
          onFontPresetChange = onFontPresetChange,
          onNavbarStyleChange = onNavbarStyleChange,
        )
      }

      // =========================================================================
      // SECTION 4: BACKUP & CLOUD SYNC
      // =========================================================================
      item(key = "header_backup") {
        Spacer(modifier = Modifier.size(4.dp))
        SettingsSectionHeader(
          title = "Backup & Cloud Sync",
          subtitle = "Google Drive, Nextcloud, WebDAV & local auto-backups",
          icon = Icons.Rounded.CloudDone,
        )
      }

      item(key = "card_backup_sync") {
        SettingsBackupCard(
          settings = settings,
          isDriveBusy = isDriveBusy,
          isRemoteBusy = isRemoteBusy,
          onSelectBackupProvider = onSelectBackupProvider,
          onConnectGoogle = onConnectGoogle,
          onDisconnectGoogle = onDisconnectGoogle,
          onBackupToDrive = onBackupToDrive,
          onRestoreFromDrive = onRestoreFromDrive,
          onAutoDriveSyncChange = onAutoDriveSyncChange,
          onSaveAndTestRemote = onSaveAndTestRemote,
          onBackupToRemote = onBackupToRemote,
          onRestoreFromRemote = onRestoreFromRemote,
          onAutoRemoteSyncChange = onAutoRemoteSyncChange,
          onClearRemoteConfig = onClearRemoteConfig,
          onExportBackupFile = onExportBackupFile,
          onImportBackupFile = onImportBackupFile,
          onSelectLocalAutoBackupFolder = onSelectLocalAutoBackupFolder,
          onLocalAutoBackupFrequencyChange = onLocalAutoBackupFrequencyChange,
          onRunLocalAutoBackupNow = onRunLocalAutoBackupNow,
          onClearLocalAutoBackupFolder = onClearLocalAutoBackupFolder,
          onBeforeExternalPicker = onBeforeExternalPicker,
        )
      }

      // =========================================================================
      // SECTION 5: ABOUT & DEVELOPER CREDITS (At the Very Last, Animated)
      // =========================================================================
      item(key = "header_about") {
        Spacer(modifier = Modifier.size(4.dp))
        SettingsSectionHeader(
          title = "About & Developer",
          subtitle = "Creator details, contact email & repository",
          icon = Icons.Rounded.Info,
        )
      }

      item(key = "card_about_credits") {
        AboutDeveloperCreditsCard(
          onOpenWelcomeGuide = onOpenWelcomeGuide,
          onOpenMarketTerms = onOpenMarketTerms,
          onDevUnlocked = onDevUnlocked,
        )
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

  val dialogContext = LocalContext.current
  var selectedCountryCode by remember {
    mutableStateOf(CountrySuggestionsCatalog.detectBestRegion(dialogContext).countryCode)
  }
  val countryProfile =
    remember(selectedCountryCode) { CountrySuggestionsCatalog.resolveProfile(selectedCountryCode) }
  val supportedCountries = remember { CountrySuggestionsCatalog.supportedCountries() }
  var lastSuggestedShortName by remember { mutableStateOf("") }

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
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Suggested Brokers (${countryProfile.countryName})",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          supportedCountries.forEach { country ->
            FilterChip(
              selected = selectedCountryCode == country.countryCode,
              onClick = { selectedCountryCode = country.countryCode },
              label = { Text(country.countryCode, style = MaterialTheme.typography.labelSmall) },
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.testTag("broker_country_chip_${country.countryCode}"),
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          countryProfile.suggestedBrokers.forEach { preset ->
            val picked = brokerName.equals(preset.name, ignoreCase = true)
            FilterChip(
              selected = picked,
              onClick = {
                if (name.isBlank() || name == lastSuggestedShortName) {
                  name = preset.shortName
                }
                lastSuggestedShortName = preset.shortName
                brokerName = preset.name
                accountType = preset.accountType
                feePercentText =
                  if (preset.defaultFeePercent > 0.0) preset.defaultFeePercent.toString() else ""
                selectedColorHex = preset.colorHex
              },
              label = { Text(preset.shortName, style = MaterialTheme.typography.labelSmall) },
              shape = RoundedCornerShape(100.dp),
              modifier = Modifier.testTag("broker_suggestion_${preset.shortName}"),
            )
          }
        }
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
