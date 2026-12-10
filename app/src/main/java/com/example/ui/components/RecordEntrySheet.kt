package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeStyle
import com.example.model.BrokerageAccount
import com.example.model.DEFAULT_ACCOUNT_ID
import com.example.model.HoldingPosition
import com.example.model.LedgerRecord
import com.example.model.RecordType
import com.example.model.StockCatalogItem
import com.example.model.TradeFeeMode
import com.example.model.UserPortfolioSettings
import com.example.ui.FormatUtils
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.StockFolioThemeTokens
import com.example.ui.theme.tabularMono
import java.math.BigDecimal
import java.math.RoundingMode

private fun formatPlainNumber(value: Double): String {
  if (value <= 0.0 || value.isNaN() || value.isInfinite()) return ""
  return BigDecimal.valueOf(value)
    .setScale(4, RoundingMode.HALF_UP)
    .stripTrailingZeros()
    .toPlainString()
}

private fun isCleanCategoryLabel(raw: String): Boolean {
  val t = raw.trim()
  if (t.isEmpty() || t.length > 20) return false
  if (t.any { it in charArrayOf('<', '>', '{', '}', ';', ':', '=', '/', '\\', '"', '\'', '(', ')') }) {
    return false
  }
  if (t.toDoubleOrNull() != null) return false
  return t.any { it.isLetter() }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordEntrySheet(
  initialType: RecordType,
  editingRecord: LedgerRecord?,
  prefilledHolding: HoldingPosition?,
  prefilledCatalogItem: StockCatalogItem? = null,
  catalogResults: List<StockCatalogItem> = emptyList(),
  isEnrichingSecurity: Boolean = false,
  onSearchCatalog: (query: String, preferredExchange: String) -> Unit = { _, _ -> },
  onEnrichSecurity: (exchangeCode: String, symbol: String) -> Unit = { _, _ -> },
  settings: UserPortfolioSettings,
  availableExchangeCodes: List<String> = emptyList(),
  accounts: List<BrokerageAccount> = listOf(BrokerageAccount()),
  selectedAccountId: String = "",
  cashBalance: Double,
  holdings: List<HoldingPosition>,
  isSaving: Boolean,
  onSave: (LedgerRecord) -> Unit,
  onOpenCategoryManager: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val currency = settings.currencySymbol
  val financial = StockFolioThemeTokens.financial

  var chosenAccountId by remember(editingRecord, selectedAccountId, accounts) {
    mutableStateOf(
      editingRecord?.accountId?.takeIf { id -> accounts.any { it.id == id } }
        ?: selectedAccountId.takeIf { id -> id.isNotBlank() && accounts.any { it.id == id } }
        ?: accounts.firstOrNull()?.id
        ?: DEFAULT_ACCOUNT_ID
    )
  }
  val activeAccount =
    remember(chosenAccountId, accounts) {
      accounts.firstOrNull { it.id == chosenAccountId } ?: accounts.firstOrNull()
    }

  var selectedType by remember(editingRecord, initialType) {
    mutableStateOf(editingRecord?.recordType ?: initialType)
  }
  var cashAmountText by remember(editingRecord) {
    mutableStateOf(
      if (editingRecord != null &&
          (editingRecord.recordType == RecordType.DEPOSIT ||
            editingRecord.recordType == RecordType.WITHDRAWAL)
      ) {
        editingRecord.amount.toString()
      } else {
        ""
      }
    )
  }
  var symbolText by remember(editingRecord, prefilledHolding, prefilledCatalogItem) {
    mutableStateOf(
      editingRecord?.symbol ?: prefilledHolding?.symbol ?: prefilledCatalogItem?.symbol ?: ""
    )
  }
  val quickMarketOptions =
    remember(availableExchangeCodes, settings.markets) {
      (availableExchangeCodes + settings.markets)
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinctBy { it.uppercase() }
    }
  var marketText by remember(editingRecord, prefilledHolding, prefilledCatalogItem, quickMarketOptions) {
    mutableStateOf(
      editingRecord?.marketType
        ?: prefilledHolding?.marketType
        ?: prefilledCatalogItem?.exchangeCode
        ?: quickMarketOptions.firstOrNull()
        ?: ""
    )
  }
  var boardTypeText by remember(editingRecord, settings.marketBoards) {
    mutableStateOf(
      editingRecord?.tradeMarketBoard?.takeIf { it.isNotBlank() }
        ?: settings.marketBoards.firstOrNull()
        ?: "Public"
    )
  }
  var selectedCategory by remember(editingRecord, prefilledHolding, prefilledCatalogItem, settings.categories) {
    mutableStateOf(
      editingRecord?.shareCategory?.takeIf { it.isNotBlank() }
        ?: prefilledHolding?.shareCategory
        ?: prefilledCatalogItem?.shareCategory?.takeIf { it.isNotBlank() }
        ?: settings.categories.firstOrNull()
        ?: "A"
    )
  }
  var quantityText by remember(editingRecord, prefilledHolding, initialType) {
    mutableStateOf(
      when {
        editingRecord != null && editingRecord.quantity > 0.0 ->
          formatPlainNumber(editingRecord.quantity)
        editingRecord == null &&
          initialType == RecordType.SELL &&
          prefilledHolding != null &&
          prefilledHolding.sharesHeld > 0.0 ->
          formatPlainNumber(prefilledHolding.sharesHeld)
        else -> ""
      }
    )
  }
  var priceText by remember(editingRecord, prefilledHolding, prefilledCatalogItem, initialType) {
    mutableStateOf(
      when {
        editingRecord != null && editingRecord.pricePerShare > 0.0 ->
          formatPlainNumber(editingRecord.pricePerShare)
        editingRecord == null && initialType == RecordType.SELL -> {
          val latestSellPrice =
            prefilledCatalogItem?.resolvedPrice?.takeIf { it > 0.0 }
              ?: prefilledHolding?.effectivePrice?.takeIf { it > 0.0 }
          latestSellPrice?.let { formatPlainNumber(it) } ?: ""
        }
        else -> ""
      }
    )
  }
  var feeText by remember(editingRecord) {
    mutableStateOf(
      if (editingRecord != null && editingRecord.fee > 0.0 && editingRecord.feePercent <= 0.0) {
        editingRecord.fee.toString()
      } else if (editingRecord != null && editingRecord.fee > 0.0) {
        editingRecord.fee.toString()
      } else {
        ""
      }
    )
  }
  val initialFeePct =
    remember(editingRecord, settings.defaultTradeFeePercent, activeAccount?.defaultFeePercent) {
      when {
        editingRecord != null && editingRecord.feePercent > 0.0 -> editingRecord.feePercent
        editingRecord == null && (activeAccount?.defaultFeePercent ?: 0.0) > 0.0 ->
          activeAccount!!.defaultFeePercent
        editingRecord == null && settings.defaultTradeFeePercent > 0.0 ->
          settings.defaultTradeFeePercent
        else -> 0.0
      }
    }
  var feeMode by remember(editingRecord, settings.tradeFeeMode, activeAccount?.id) {
    mutableStateOf(
      when {
        editingRecord != null && editingRecord.feePercent > 0.0 -> TradeFeeMode.PERCENTAGE
        editingRecord != null -> TradeFeeMode.FIXED
        (activeAccount?.defaultFeePercent ?: 0.0) > 0.0 -> TradeFeeMode.PERCENTAGE
        else -> settings.resolvedTradeFeeMode
      }
    )
  }
  var feePercentText by remember(editingRecord, initialFeePct) {
    mutableStateOf(
      if (initialFeePct > 0.0) initialFeePct.toString() else ""
    )
  }
  var noteText by remember(editingRecord) { mutableStateOf(editingRecord?.note ?: "") }
  var tradeTimestampMillis by remember(editingRecord) {
    mutableLongStateOf(
      editingRecord?.tradeTimestampMillis?.takeIf { it > 0L } ?: System.currentTimeMillis()
    )
  }
  var showDatePicker by remember { mutableStateOf(false) }
  var priceEditedForCatalogId by remember { mutableStateOf<String?>(null) }
  var categoryEditedManually by remember(editingRecord, prefilledHolding) {
    mutableStateOf(editingRecord != null || prefilledHolding != null)
  }
  var lastAutoPulledSignature by remember { mutableStateOf("") }
  var suppressSuggestions by remember { mutableStateOf(false) }
  val keyboardController = LocalSoftwareKeyboardController.current
  val focusManager = LocalFocusManager.current

  val isCashEntry =
    selectedType == RecordType.DEPOSIT || selectedType == RecordType.WITHDRAWAL
  val parsedCashAmount = cashAmountText.toDoubleOrNull() ?: 0.0
  val parsedQty = quantityText.toDoubleOrNull() ?: 0.0
  val parsedPrice = priceText.toDoubleOrNull() ?: 0.0
  val parsedFixedFee = feeText.toDoubleOrNull() ?: 0.0
  val parsedFeePercent = (feePercentText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 25.0)

  val shareSubtotal = parsedQty * parsedPrice
  val effectiveFee =
    if (!isCashEntry && feeMode == TradeFeeMode.PERCENTAGE) {
      shareSubtotal * (parsedFeePercent / 100.0)
    } else {
      parsedFixedFee
    }
  val netCashImpact =
    when (selectedType) {
      RecordType.DEPOSIT -> parsedCashAmount - effectiveFee
      RecordType.WITHDRAWAL -> -(parsedCashAmount + effectiveFee)
      RecordType.BUY -> -(shareSubtotal + effectiveFee)
      RecordType.SELL -> shareSubtotal - effectiveFee
    }

  val matchingHeld =
    remember(holdings, symbolText, marketText) {
      holdings.firstOrNull {
        it.symbol.equals(symbolText.trim(), ignoreCase = true) &&
          (marketText.isBlank() || it.marketType.equals(marketText.trim(), ignoreCase = true))
      }
    }

  val cleanTypedSymbol = symbolText.trim()
  val cleanTypedMarket = marketText.trim()
  val exactCatalogMatch =
    remember(catalogResults, prefilledCatalogItem, cleanTypedSymbol, cleanTypedMarket) {
      if (cleanTypedSymbol.isBlank()) {
        null
      } else {
        val fromResults =
          catalogResults
            .filter { it.symbol.equals(cleanTypedSymbol, ignoreCase = true) }
            .let { matches ->
              matches.firstOrNull { it.exchangeCode.equals(cleanTypedMarket, ignoreCase = true) }
                ?: matches.firstOrNull()
            }
        fromResults
          ?: prefilledCatalogItem?.takeIf { it.symbol.equals(cleanTypedSymbol, ignoreCase = true) }
      }
    }

  LaunchedEffect(isCashEntry, symbolText, marketText) {
    if (!isCashEntry) {
      onSearchCatalog(symbolText.trim(), marketText.trim())
    }
  }

  // Automatically pull company details, market type, and category on Buy; on Sell also fill held qty & latest price
  LaunchedEffect(exactCatalogMatch, selectedType, editingRecord) {
    val match = exactCatalogMatch ?: return@LaunchedEffect
    if (editingRecord != null) return@LaunchedEffect
    val sig =
      "${match.catalogId}|${match.companyName}|${match.shareCategory}|${match.resolvedPrice ?: 0.0}|${match.board.orEmpty()}|${selectedType.name}"
    if (sig == lastAutoPulledSignature) return@LaunchedEffect
    lastAutoPulledSignature = sig

    if (cleanTypedMarket.isBlank() ||
        catalogResults.none {
          it.symbol.equals(cleanTypedSymbol, ignoreCase = true) &&
            it.exchangeCode.equals(cleanTypedMarket, ignoreCase = true)
        }
    ) {
      marketText = match.exchangeCode
    }
    if (!categoryEditedManually && isCleanCategoryLabel(match.shareCategory)) {
      selectedCategory = match.shareCategory
    }
    if (!match.board.isNullOrBlank()) {
      boardTypeText = match.board
    }
    if (selectedType == RecordType.SELL) {
      val held =
        holdings.firstOrNull {
          it.symbol.equals(match.symbol, ignoreCase = true) &&
            it.marketType.equals(match.exchangeCode, ignoreCase = true)
        }
      if (held != null && held.sharesHeld > 0.0 && quantityText.isBlank()) {
        quantityText = formatPlainNumber(held.sharesHeld)
      }
      val latestPrice =
        match.resolvedPrice?.takeIf { it > 0.0 }
          ?: held?.effectivePrice?.takeIf { it > 0.0 }
      val priceWasManuallyEditedForThisStock = priceEditedForCatalogId == match.catalogId
      if (latestPrice != null && (!priceWasManuallyEditedForThisStock || priceText.isBlank())) {
        priceText = formatPlainNumber(latestPrice)
      }
    }
  }

  val canSubmit =
    !isSaving &&
      if (isCashEntry) {
        parsedCashAmount > 0.0 && effectiveFee >= 0.0
      } else {
        symbolText.trim().isNotEmpty() &&
          marketText.trim().isNotEmpty() &&
          selectedCategory.trim().isNotEmpty() &&
          parsedQty > 0.0 &&
          parsedPrice > 0.0 &&
          effectiveFee >= 0.0
      }

  val balanceWarning: String? =
    when {
      selectedType == RecordType.WITHDRAWAL &&
        editingRecord == null &&
        parsedCashAmount + effectiveFee > cashBalance ->
        "Exceeds available cash balance (${FormatUtils.formatCurrency(cashBalance, currency)})"
      selectedType == RecordType.BUY &&
        editingRecord == null &&
        shareSubtotal + effectiveFee > cashBalance ->
        "Exceeds buying power (${FormatUtils.formatCurrency(cashBalance, currency)})"
      selectedType == RecordType.SELL &&
        editingRecord == null &&
        matchingHeld != null &&
        parsedQty > matchingHeld.sharesHeld ->
        "Exceeds held shares (${FormatUtils.formatQuantity(matchingHeld.sharesHeld)} sh)"
      else -> null
    }

  val tokens = LocalDesignTokens.current
  val sheetShape =
    when (tokens.style) {
      AppThemeStyle.MATERIAL -> RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
      AppThemeStyle.FLUENT -> RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
      AppThemeStyle.KOMI -> RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)
    }
  val sheetContainerColor =
    if (tokens.style == AppThemeStyle.MATERIAL) MaterialTheme.colorScheme.surfaceContainerLowest
    else MaterialTheme.colorScheme.surface

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = sheetShape,
    containerColor = sheetContainerColor,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp)
          .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = if (editingRecord != null) "Edit Record" else "New Portfolio Record",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Cash Balance: ${FormatUtils.formatCurrency(cashBalance, currency)}",
            style = MaterialTheme.typography.labelMedium.tabularMono(),
            color = MaterialTheme.colorScheme.primary,
          )
        }
        AppOutlinedButton(
          onClick = { showDatePicker = true },
          materialShape = RoundedCornerShape(100.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = "Select date",
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.size(6.dp))
          Text(
            text = FormatUtils.formatDate(tradeTimestampMillis),
            style = MaterialTheme.typography.labelMedium,
          )
        }
      }

      // Brokerage Account Selector
      if (accounts.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Brokerage / Investment Account",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            accounts.forEach { acc ->
              AppFilterChip(
                selected = chosenAccountId == acc.id,
                onClick = {
                  chosenAccountId = acc.id
                  if (editingRecord == null) {
                    if (acc.defaultFeePercent > 0.0) {
                      feeMode = TradeFeeMode.PERCENTAGE
                      feePercentText = acc.defaultFeePercent.toString()
                    } else if (settings.resolvedTradeFeeMode == TradeFeeMode.PERCENTAGE &&
                        settings.defaultTradeFeePercent > 0.0
                    ) {
                      feeMode = TradeFeeMode.PERCENTAGE
                      feePercentText = settings.defaultTradeFeePercent.toString()
                    }
                  }
                },
                label = {
                  val suffix =
                    if (acc.defaultFeePercent > 0.0) " (${acc.defaultFeePercent}%)" else ""
                  Text("${acc.name}$suffix", fontWeight = FontWeight.Medium)
                },
                materialShape = RoundedCornerShape(100.dp),
                modifier = Modifier.testTag("sheet_account_${acc.id}"),
              )
            }
          }
        }
      }

      // Expressive Type Switcher
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        RecordType.entries.forEachIndexed { index, type ->
          SegmentedButton(
            selected = selectedType == type,
            onClick = {
              selectedType = type
              if (editingRecord == null) {
                lastAutoPulledSignature = ""
                if (type == RecordType.SELL) {
                  val matched =
                    holdings.firstOrNull { h ->
                      h.symbol.equals(symbolText.trim(), ignoreCase = true) &&
                        (marketText.isBlank() || h.marketType.equals(marketText.trim(), ignoreCase = true))
                    }
                  if (matched != null && matched.sharesHeld > 0.0) {
                    if (marketText.isBlank()) marketText = matched.marketType
                    if (matched.shareCategory.isNotBlank()) selectedCategory = matched.shareCategory
                    quantityText = formatPlainNumber(matched.sharesHeld)
                  }
                  val latestSellPrice =
                    exactCatalogMatch?.resolvedPrice?.takeIf { it > 0.0 }
                      ?: matched?.effectivePrice?.takeIf { it > 0.0 }
                  priceEditedForCatalogId = null
                  priceText = latestSellPrice?.let { formatPlainNumber(it) } ?: ""
                } else if (type == RecordType.BUY && priceEditedForCatalogId == null) {
                  priceText = ""
                }
              }
            },
            shape = SegmentedButtonDefaults.itemShape(index = index, count = RecordType.entries.size),
            modifier = Modifier.testTag("record_type_${type.name.lowercase()}"),
          ) {
            Text(
              text = type.label,
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
            )
          }
        }
      }

      if (isCashEntry) {
        OutlinedTextField(
          value = cashAmountText,
          onValueChange = { input ->
            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
              cashAmountText = input
            }
          },
          label = {
            Text(
              if (selectedType == RecordType.DEPOSIT) "Deposit Amount ($currency)"
              else "Withdrawal Amount ($currency)"
            )
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = adaptiveFieldShape(),
          modifier = Modifier.fillMaxWidth().testTag("cash_amount_input"),
        )

        if (selectedType == RecordType.WITHDRAWAL && cashBalance > 0.0) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0.25, 0.5, 1.0).forEach { pct ->
              AppFilterChip(
                selected = false,
                onClick = {
                  cashAmountText = String.format("%.2f", cashBalance * pct)
                },
                label = { Text(if (pct == 1.0) "Max" else "${(pct * 100).toInt()}%") },
                materialShape = RoundedCornerShape(100.dp),
              )
            }
          }
        }

        OutlinedTextField(
          value = feeText,
          onValueChange = { input ->
            if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
              feeText = input
            }
          },
          label = { Text("Transfer / Bank Fee ($currency, optional)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = adaptiveFieldShape(),
          modifier = Modifier.fillMaxWidth().testTag("cash_fee_input"),
        )
      } else {
        // Quick pick from held positions on SELL
        if (selectedType == RecordType.SELL && holdings.isNotEmpty()) {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Quick Select Held Position",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              holdings.forEach { pos ->
                val isSelected =
                  symbolText.equals(pos.symbol, ignoreCase = true) &&
                    marketText.equals(pos.marketType, ignoreCase = true)
                AppFilterChip(
                  selected = isSelected,
                  onClick = {
                    symbolText = pos.symbol
                    marketText = pos.marketType
                    if (pos.shareCategory.isNotBlank()) {
                      selectedCategory = pos.shareCategory
                    }
                    quantityText = formatPlainNumber(pos.sharesHeld)
                    priceEditedForCatalogId = null
                    lastAutoPulledSignature = ""
                    val catalogMatchPrice =
                      catalogResults
                        .firstOrNull {
                          it.symbol.equals(pos.symbol, ignoreCase = true) &&
                            it.exchangeCode.equals(pos.marketType, ignoreCase = true)
                        }
                        ?.resolvedPrice
                        ?.takeIf { it > 0.0 }
                    val latestPrice = catalogMatchPrice ?: pos.effectivePrice.takeIf { it > 0.0 }
                    priceText = latestPrice?.let { formatPlainNumber(it) } ?: ""
                  },
                  label = {
                    Text(
                      "${pos.symbol} (${FormatUtils.formatQuantity(pos.sharesHeld)} sh)",
                      style = MaterialTheme.typography.labelMedium,
                    )
                  },
                  materialShape = RoundedCornerShape(100.dp),
                  modifier = Modifier.testTag("quick_sell_holding_${pos.symbol}"),
                )
              }
            }
          }
        }

        // Symbol + Manual Market Type
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = symbolText,
            onValueChange = { input ->
              val clean = input.uppercase().take(40)
              symbolText = clean
              suppressSuggestions = false
              priceEditedForCatalogId = null
              categoryEditedManually = false
              onSearchCatalog(clean.trim(), marketText.trim())
            },
            label = { Text("Share Symbol") },
            placeholder = { Text("e.g. BEXIMCO, GP") },
            singleLine = true,
            keyboardOptions =
              KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            shape = adaptiveFieldShape(),
            modifier = Modifier.weight(1f).testTag("share_symbol_input"),
          )

          OutlinedTextField(
            value = marketText,
            onValueChange = { input ->
              val cleanMkt = input.uppercase().take(40)
              marketText = cleanMkt
              onSearchCatalog(symbolText.trim(), cleanMkt.trim())
            },
            label = { Text("Market Type") },
            placeholder = { Text("DSE, CSE...") },
            singleLine = true,
            keyboardOptions =
              KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            shape = adaptiveFieldShape(),
            modifier = Modifier.weight(1f).testTag("share_market_input"),
          )
        }

        // Matched Security Info Card (Company Name, Category, DB Current Price)
        AnimatedVisibility(
          visible = exactCatalogMatch != null,
          enter = fadeIn() + expandVertically(),
          exit = fadeOut() + shrinkVertically(),
        ) {
          val match = exactCatalogMatch
          if (match != null) {
            val dbPrice = match.resolvedPrice
            val hasFullName = !match.companyName.equals(match.symbol, ignoreCase = true)
            val needsEnrichment =
              (match.exchangeCode == "DSE" || match.exchangeCode == "CSE") &&
                (!hasFullName || dbPrice == null || dbPrice <= 0.0 || match.shareCategory.isBlank())
            val matchedBg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            AppCard(
              materialContainerColor = matchedBg,
              materialShape = RoundedCornerShape(18.dp),
              tintColor = matchedBg,
              modifier = Modifier.fillMaxWidth().testTag("matched_stock_card"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Text(
                    text =
                      if (hasFullName) match.companyName
                      else "${match.symbol} (${match.exchangeCode})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  val metaParts =
                    listOfNotNull(
                      match.exchangeCode,
                      match.shareCategory.takeIf { isCleanCategoryLabel(it) }?.let { "Cat $it" },
                      match.sector?.takeIf { it.isNotBlank() },
                    )
                  Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Column(horizontalAlignment = Alignment.End) {
                    Text(
                      text =
                        if (dbPrice != null && dbPrice > 0.0)
                          FormatUtils.formatCurrency(dbPrice, currency)
                        else "Price N/A",
                      style = MaterialTheme.typography.titleSmall.tabularMono(),
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = "${match.exchangeCode} DB",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                    )
                  }
                  if (needsEnrichment || match.exchangeCode == "DSE" || match.exchangeCode == "CSE") {
                    IconButton(
                      onClick = { onEnrichSecurity(match.exchangeCode, match.symbol) },
                      enabled = !isEnrichingSecurity,
                      modifier = Modifier.size(48.dp).testTag("enrich_matched_stock_button"),
                    ) {
                      if (isEnrichingSecurity) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                      } else {
                        Icon(
                          imageVector = Icons.Rounded.CloudDownload,
                          contentDescription = "Fetch latest ${match.symbol} details & price online",
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // Offline Catalog Search Suggestions (Shows Symbol, Company Name, Category & Current Price)
        val suggestionList =
          remember(catalogResults, exactCatalogMatch, symbolText, suppressSuggestions) {
            if (symbolText.isBlank() || suppressSuggestions) {
              emptyList()
            } else {
              catalogResults
                .filterNot {
                  exactCatalogMatch != null &&
                    it.catalogId == exactCatalogMatch.catalogId &&
                    catalogResults.size == 1
                }
                .take(6)
            }
          }
        AnimatedVisibility(
          visible = suggestionList.isNotEmpty(),
          enter = fadeIn() + expandVertically(),
          exit = fadeOut() + shrinkVertically(),
        ) {
          AppCard(
            materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            materialShape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("offline_stock_suggestions"),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
              Text(
                text = "Offline Database Matches (${suggestionList.size})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
              )
              suggestionList.forEachIndexed { idx, item ->
                val resolved = item.resolvedPrice
                val hasFullName = !item.companyName.equals(item.symbol, ignoreCase = true)
                val isChosen =
                  symbolText.trim().equals(item.symbol, ignoreCase = true) &&
                    marketText.trim().equals(item.exchangeCode, ignoreCase = true)
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .adaptiveClickable {
                        suppressSuggestions = true
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        symbolText = item.symbol
                        marketText = item.exchangeCode
                        priceEditedForCatalogId = null
                        categoryEditedManually = false
                        lastAutoPulledSignature = ""
                        if (isCleanCategoryLabel(item.shareCategory)) {
                          selectedCategory = item.shareCategory
                        }
                        if (!item.board.isNullOrBlank()) {
                          boardTypeText = item.board
                        }
                        if (selectedType == RecordType.SELL) {
                          val matched =
                            holdings.firstOrNull {
                              it.symbol.equals(item.symbol, ignoreCase = true) &&
                                it.marketType.equals(item.exchangeCode, ignoreCase = true)
                            }
                          if (matched != null && matched.sharesHeld > 0.0) {
                            quantityText = formatPlainNumber(matched.sharesHeld)
                          }
                          val latestPrice =
                            resolved?.takeIf { it > 0.0 }
                              ?: matched?.effectivePrice?.takeIf { it > 0.0 }
                          priceText = latestPrice?.let { formatPlainNumber(it) } ?: ""
                        } else {
                          // Buy autofills only name, market type, and category; leave buy price blank for manual entry
                          priceText = ""
                        }
                      }
                      .padding(horizontal = 14.dp, vertical = 10.dp)
                      .testTag("sheet_catalog_match_${item.symbol}"),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    val subtitle =
                      listOfNotNull(
                        item.exchangeCode,
                        item.shareCategory.takeIf { isCleanCategoryLabel(it) }?.let { "Cat $it" },
                        item.securityType.label.takeIf { item.securityType.name != "EQUITY" },
                      ).joinToString(" • ")
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(
                        text = item.symbol,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isChosen) FontWeight.ExtraBold else FontWeight.Bold,
                        color =
                          if (isChosen) MaterialTheme.colorScheme.primary
                          else MaterialTheme.colorScheme.onSurface,
                      )
                      Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    if (hasFullName) {
                      Text(
                        text = item.companyName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }

                  Text(
                    text =
                      if (resolved != null && resolved > 0.0)
                        FormatUtils.formatCurrency(resolved, currency)
                      else "--",
                    style = MaterialTheme.typography.labelLarge.tabularMono(),
                    fontWeight = FontWeight.SemiBold,
                    color =
                      if (resolved != null && resolved > 0.0) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (idx < suggestionList.lastIndex) {
                  AppHorizontalDivider(
                    materialColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(horizontal = 14.dp),
                  )
                }
              }
            }
          }
        }

        // Quick Market Suggestions
        if (quickMarketOptions.isNotEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            quickMarketOptions.forEach { mkt ->
              AppFilterChip(
                selected = marketText.equals(mkt, ignoreCase = true),
                onClick = { marketText = mkt },
                label = { Text(mkt) },
                materialShape = RoundedCornerShape(100.dp),
              )
            }
          }
        }

        // Trading Market Board Option (Public, Spot, Block, SME, etc.)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Market Execution Type (Public, Spot, Block...)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            val allBoards =
              if (
                boardTypeText.isNotBlank() &&
                  settings.marketBoards.none { it.equals(boardTypeText, ignoreCase = true) }
              ) {
                settings.marketBoards + boardTypeText
              } else {
                settings.marketBoards
              }
            allBoards.forEach { board ->
              AppFilterChip(
                selected = boardTypeText.equals(board, ignoreCase = true),
                onClick = { boardTypeText = board },
                label = { Text(board, fontWeight = FontWeight.Medium) },
                materialShape = RoundedCornerShape(100.dp),
                modifier = Modifier.testTag("board_type_${board.lowercase().replace(" ", "_")}"),
              )
            }
          }
          OutlinedTextField(
            value = boardTypeText,
            onValueChange = { boardTypeText = it.take(24) },
            label = { Text("Selected / Custom Execution Type") },
            placeholder = { Text("Public, Spot, Block, SME, OTC...") },
            singleLine = true,
            shape = adaptiveFieldShape(),
            modifier = Modifier.fillMaxWidth().testTag("share_board_type_input"),
          )
        }

        // Share Category Selector + Manage/Add button
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Share Category",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AppTextButton(
              onClick = onOpenCategoryManager,
              modifier = Modifier.testTag("manage_categories_inline_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Manage categories",
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.size(4.dp))
              Text("Add / Remove")
            }
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            val cleanSettingsCats = settings.categories.filter { isCleanCategoryLabel(it) }
            val allCats =
              if (isCleanCategoryLabel(selectedCategory) && selectedCategory !in cleanSettingsCats) {
                cleanSettingsCats + selectedCategory
              } else {
                cleanSettingsCats
              }
            allCats.forEach { cat ->
              AppFilterChip(
                selected = selectedCategory == cat,
                onClick = {
                  categoryEditedManually = true
                  selectedCategory = cat
                },
                label = { Text(cat, fontWeight = FontWeight.SemiBold) },
                materialShape = RoundedCornerShape(100.dp),
              )
            }
            AppFilterChip(
              selected = false,
              onClick = onOpenCategoryManager,
              label = { Text("+ New") },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              materialShape = RoundedCornerShape(100.dp),
            )
          }
        }

        // Quantity & Share Price
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = quantityText,
            onValueChange = { input ->
              if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                quantityText = input
              }
            },
            label = { Text("Share Qty") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = adaptiveFieldShape(),
            modifier = Modifier.weight(1f).testTag("share_quantity_input"),
          )

          OutlinedTextField(
            value = priceText,
            onValueChange = { input ->
              if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                priceText = input
                priceEditedForCatalogId = exactCatalogMatch?.catalogId ?: "__manual__"
              }
            },
            label = {
              Text(
                if (selectedType == RecordType.SELL) "Sell Price ($currency)"
                else "Buy Price ($currency)"
              )
            },
            placeholder = {
              Text(
                if (selectedType == RecordType.SELL) "Latest or sell price"
                else "Enter buy price"
              )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = adaptiveFieldShape(),
            modifier = Modifier.weight(1f).testTag("share_price_input"),
          )
        }

        if (selectedType == RecordType.SELL && matchingHeld != null && matchingHeld.sharesHeld > 0.0) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text =
                "Held: ${FormatUtils.formatQuantity(matchingHeld.sharesHeld)} sh • Select portion to sell",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(0.25 to "25%", 0.50 to "50%", 0.75 to "75%", 1.0 to "100% Max").forEach {
                (pct, label) ->
                val targetVal =
                  if (pct == 1.0) matchingHeld.sharesHeld else matchingHeld.sharesHeld * pct
                val formattedTarget = formatPlainNumber(targetVal)
                AppFilterChip(
                  selected = quantityText == formattedTarget && formattedTarget.isNotEmpty(),
                  onClick = { quantityText = formattedTarget },
                  label = { Text(label, fontWeight = FontWeight.Medium) },
                  materialShape = RoundedCornerShape(100.dp),
                  modifier = Modifier.testTag("sell_pct_${(pct * 100).toInt()}"),
                )
              }
            }
          }
        }

        // Brokerage / Trade Fee Method (Fixed Amount vs % on Buy & Sell)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text =
                if (selectedType == RecordType.BUY) "Buying Fee / Commission"
                else "Selling Fee / Commission",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (feeMode == TradeFeeMode.PERCENTAGE && shareSubtotal > 0.0 && parsedFeePercent > 0.0) {
              Text(
                text = "= ${FormatUtils.formatCurrency(effectiveFee, currency)}",
                style = MaterialTheme.typography.labelMedium.tabularMono(),
                color = financial.feeAccent,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            TradeFeeMode.entries.forEachIndexed { index, mode ->
              SegmentedButton(
                selected = feeMode == mode,
                onClick = { feeMode = mode },
                shape =
                  SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = TradeFeeMode.entries.size,
                  ),
                modifier = Modifier.testTag("fee_mode_${mode.name.lowercase()}"),
              ) {
                Text(
                  text = if (mode == TradeFeeMode.FIXED) "Fixed ($currency)" else "Percent (%)",
                  style = MaterialTheme.typography.labelMedium,
                  maxLines = 1,
                )
              }
            }
          }

          if (feeMode == TradeFeeMode.PERCENTAGE) {
            OutlinedTextField(
              value = feePercentText,
              onValueChange = { input ->
                if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                  feePercentText = input
                }
              },
              label = {
                Text(
                  if (selectedType == RecordType.BUY) "Brokerage Fee (% added to Buy cost)"
                  else "Brokerage Fee (% deducted from Sell proceeds)"
                )
              },
              placeholder = { Text("e.g. 0.40") },
              suffix = { Text("%") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = adaptiveFieldShape(),
              modifier = Modifier.fillMaxWidth().testTag("share_fee_percent_input"),
            )
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf("0.25", "0.40", "0.50", "1.00").forEach { pctPreset ->
                AppFilterChip(
                  selected = feePercentText == pctPreset,
                  onClick = { feePercentText = pctPreset },
                  label = { Text("$pctPreset%") },
                  materialShape = RoundedCornerShape(100.dp),
                )
              }
            }
          } else {
            OutlinedTextField(
              value = feeText,
              onValueChange = { input ->
                if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d*$"))) {
                  feeText = input
                }
              },
              label = {
                Text(
                  if (selectedType == RecordType.BUY) "Buying Fee ($currency)"
                  else "Selling Fee ($currency)"
                )
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = adaptiveFieldShape(),
              modifier = Modifier.fillMaxWidth().testTag("share_fee_input"),
            )
          }
        }
      }

      // Note
      OutlinedTextField(
        value = noteText,
        onValueChange = { noteText = it.take(200) },
        label = { Text("Note (optional)") },
        singleLine = true,
        shape = adaptiveFieldShape(),
        modifier = Modifier.fillMaxWidth().testTag("record_note_input"),
      )

      // Live Calculation Summary Card
      AppCard(
        materialContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        materialShape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (!isCashEntry) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text =
                  "Subtotal (${FormatUtils.formatQuantity(parsedQty)} × ${
                    FormatUtils.formatCurrency(parsedPrice, currency)
                  })",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = FormatUtils.formatCurrency(shareSubtotal, currency),
                style = MaterialTheme.typography.titleSmall.tabularMono(),
                fontWeight = FontWeight.SemiBold,
              )
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Principal Amount",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = FormatUtils.formatCurrency(parsedCashAmount, currency),
                style = MaterialTheme.typography.titleSmall.tabularMono(),
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          if (effectiveFee > 0.0) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text =
                  if (!isCashEntry && feeMode == TradeFeeMode.PERCENTAGE && parsedFeePercent > 0.0)
                    "Fee (${FormatUtils.formatQuantity(parsedFeePercent)}%)"
                  else "Fee",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = FormatUtils.formatCurrency(effectiveFee, currency),
                style = MaterialTheme.typography.bodyMedium.tabularMono(),
                color = financial.feeAccent,
              )
            }
          }

          AppHorizontalDivider(materialColor = MaterialTheme.colorScheme.outlineVariant)

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Net Balance Impact",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = FormatUtils.formatCurrency(netCashImpact, currency, showSign = true),
              style = MaterialTheme.typography.titleMedium.tabularMono(),
              fontWeight = FontWeight.Bold,
              color = if (netCashImpact >= 0.0) financial.gain else financial.loss,
            )
          }

          if (!isCashEntry && shareSubtotal > 0.0) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Asset / Investment Impact",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text =
                  if (selectedType == RecordType.BUY)
                    "+${FormatUtils.formatCurrency(shareSubtotal, currency)}"
                  else "-${FormatUtils.formatQuantity(parsedQty)} sh",
                style = MaterialTheme.typography.labelLarge.tabularMono(),
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          if (balanceWarning != null) {
            Text(
              text = balanceWarning,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      AppButton(
        onClick = {
          val record =
            LedgerRecord(
              id = editingRecord?.id ?: "",
              accountId = chosenAccountId,
              type = selectedType.name,
              amount = if (isCashEntry) parsedCashAmount else shareSubtotal,
              fee = effectiveFee,
              feePercent =
                if (!isCashEntry && feeMode == TradeFeeMode.PERCENTAGE) parsedFeePercent else 0.0,
              marketType = if (isCashEntry) "" else marketText.trim().uppercase(),
              tradeMarketBoard =
                if (isCashEntry) "" else boardTypeText.trim().ifBlank { "Public" },
              shareCategory = if (isCashEntry) "" else selectedCategory.trim(),
              symbol = if (isCashEntry) "" else symbolText.trim().uppercase(),
              quantity = if (isCashEntry) 0.0 else parsedQty,
              pricePerShare = if (isCashEntry) 0.0 else parsedPrice,
              note = noteText.trim(),
              tradeTimestampMillis = tradeTimestampMillis,
              createdAtMillis = editingRecord?.createdAtMillis ?: 0L,
            )
          onSave(record)
        },
        enabled = canSubmit,
        materialShape = RoundedCornerShape(100.dp),
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("save_record_button"),
      ) {
        Text(
          text =
            if (editingRecord != null) "Update ${selectedType.label}"
            else "Save ${selectedType.label}",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }

  if (showDatePicker) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = tradeTimestampMillis)
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      shape = adaptiveShape(28.dp, fluentCorner = 8.dp),
      confirmButton = {
        AppTextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { tradeTimestampMillis = it }
            showDatePicker = false
          }
        ) {
          Text("OK")
        }
      },
      dismissButton = {
        AppTextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}
