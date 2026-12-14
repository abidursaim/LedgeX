package com.example.data.backup

import com.example.data.local.BrokerageAccountEntity
import com.example.data.local.LedgerRecordEntity
import com.example.data.local.PortfolioSettingsEntity
import com.example.data.local.StockQuoteEntity
import com.example.domain.PortfolioCalculator
import com.example.model.BackupFileFormat
import com.example.model.BrokerageAccount
import com.example.model.DEFAULT_ACCOUNT_ID
import com.example.model.LedgerRecord
import com.example.model.RecordType
import com.example.security.VaultCryptoEngine
import com.example.security.VaultLockType
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.json.JSONArray
import org.json.JSONObject

sealed interface DecodedBackupPayload {
  data class FullJsonSnapshot(val json: String) : DecodedBackupPayload

  data class EncryptedEnvelope(
    val envelopeJson: String,
    val lockType: VaultLockType,
  ) : DecodedBackupPayload

  data class TabularRecords(
    val records: List<LedgerRecordEntity>,
    val accountNamesById: Map<String, String>,
  ) : DecodedBackupPayload
}

object PortfolioBackupCodec {

  fun encodeJson(
    settings: PortfolioSettingsEntity,
    accounts: List<BrokerageAccountEntity>,
    records: List<LedgerRecordEntity>,
    quotes: List<StockQuoteEntity>,
    nowMillis: Long = System.currentTimeMillis(),
  ): String {
    val root = JSONObject()
    root.put("version", 2)
    root.put("app", "LedgeX")
    root.put("exportedAtMillis", nowMillis)

    root.put(
      "settings",
      JSONObject().apply {
        put("currencySymbol", settings.currencySymbol)
        put("themeMode", settings.themeMode)
        put("colorTheme", settings.colorTheme)
        put("fontPreset", settings.fontPreset)
        put("categoriesCsv", settings.categoriesCsv)
        put("marketsCsv", settings.marketsCsv)
        put("marketBoardsCsv", settings.marketBoardsCsv)
        put("tradeFeeMode", settings.tradeFeeMode)
        put("defaultTradeFeePercent", settings.defaultTradeFeePercent)
        put("marketProxyUrl", settings.marketProxyUrl)
      },
    )

    val accArr = JSONArray()
    accounts.forEach { a ->
      accArr.put(
        JSONObject().apply {
          put("id", a.id)
          put("name", a.name)
          put("brokerName", a.brokerName)
          put("accountType", a.accountType)
          put("defaultFeePercent", a.defaultFeePercent)
          put("colorHex", a.colorHex)
          put("createdAtMillis", a.createdAtMillis)
        }
      )
    }
    root.put("accounts", accArr)

    val recArr = JSONArray()
    records.forEach { r ->
      recArr.put(
        JSONObject().apply {
          put("id", r.id)
          put("accountId", r.accountId)
          put("type", r.type)
          put("amount", r.amount)
          put("fee", r.fee)
          put("feePercent", r.feePercent)
          put("marketType", r.marketType)
          put("tradeMarketBoard", r.tradeMarketBoard)
          put("shareCategory", r.shareCategory)
          put("symbol", r.symbol)
          put("quantity", r.quantity)
          put("pricePerShare", r.pricePerShare)
          put("note", r.note)
          put("tradeTimestampMillis", r.tradeTimestampMillis)
          put("createdAtMillis", r.createdAtMillis)
          put("updatedAtMillis", r.updatedAtMillis)
        }
      )
    }
    root.put("records", recArr)

    val quoteArr = JSONArray()
    quotes.forEach { q ->
      quoteArr.put(
        JSONObject().apply {
          put("holdingKey", q.holdingKey)
          put("symbol", q.symbol)
          put("marketType", q.marketType)
          put("currentPrice", q.currentPrice)
          put("updatedAtMillis", q.updatedAtMillis)
        }
      )
    }
    root.put("quotes", quoteArr)
    return root.toString()
  }

  fun encodeLedgerDelimited(
    accounts: List<BrokerageAccountEntity>,
    records: List<LedgerRecordEntity>,
    delimiter: Char,
  ): String {
    val accountMap = accounts.associateBy { it.id }
    val headers =
      listOf(
        "id",
        "accountName",
        "accountId",
        "type",
        "symbol",
        "marketType",
        "tradeMarketBoard",
        "shareCategory",
        "quantity",
        "pricePerShare",
        "fee",
        "feePercent",
        "amount",
        "note",
        "tradeDateIso",
        "tradeTimestampMillis",
      )
    val sb = StringBuilder()
    sb.append(headers.joinToString(delimiter.toString()) { escapeCell(it, delimiter) }).append('\n')

    for (r in records) {
      val accName = accountMap[r.accountId]?.name ?: "Main Brokerage"
      val row =
        listOf(
          r.id,
          accName,
          r.accountId,
          r.type,
          r.symbol,
          r.marketType,
          r.tradeMarketBoard,
          r.shareCategory,
          formatNumberPlain(r.quantity),
          formatNumberPlain(r.pricePerShare),
          formatNumberPlain(r.fee),
          formatNumberPlain(r.feePercent),
          formatNumberPlain(r.amount),
          r.note,
          formatIsoDateTime(r.tradeTimestampMillis),
          r.tradeTimestampMillis.toString(),
        )
      sb.append(row.joinToString(delimiter.toString()) { escapeCell(it, delimiter) }).append('\n')
    }
    return sb.toString()
  }

  fun encodeHoldingsCsv(
    accounts: List<BrokerageAccountEntity>,
    records: List<LedgerRecordEntity>,
    quotes: List<StockQuoteEntity>,
  ): String {
    val domainRecords =
      records.map {
        LedgerRecord(
          id = it.id,
          accountId = it.accountId,
          type = it.type,
          amount = it.amount,
          fee = it.fee,
          feePercent = it.feePercent,
          marketType = it.marketType,
          tradeMarketBoard = it.tradeMarketBoard,
          shareCategory = it.shareCategory,
          symbol = it.symbol,
          quantity = it.quantity,
          pricePerShare = it.pricePerShare,
          note = it.note,
          tradeTimestampMillis = it.tradeTimestampMillis,
          createdAtMillis = it.createdAtMillis,
          updatedAtMillis = it.updatedAtMillis,
        )
      }
    val domainQuotes =
      quotes.map {
        com.example.model.StockQuote(
          id = it.holdingKey,
          symbol = it.symbol,
          marketType = it.marketType,
          currentPrice = it.currentPrice,
          updatedAtMillis = it.updatedAtMillis,
        )
      }
    val analytics = PortfolioCalculator.compute(domainRecords, domainQuotes)
    val headers =
      listOf(
        "symbol",
        "marketType",
        "shareCategory",
        "sharesHeld",
        "avgBuyPrice",
        "effectivePrice",
        "marketValue",
        "unrealizedPnL",
        "realizedPnL",
      )
    val sb = StringBuilder()
    sb.append(headers.joinToString(",")).append('\n')
    for (h in analytics.holdings) {
      val row =
        listOf(
          h.symbol,
          h.marketType,
          h.shareCategory,
          formatNumberPlain(h.sharesHeld),
          formatNumberPlain(h.avgBuyPrice),
          formatNumberPlain(h.effectivePrice),
          formatNumberPlain(h.marketValue),
          formatNumberPlain(h.unrealizedPnL),
          formatNumberPlain(h.realizedPnL),
        )
      sb.append(row.joinToString(",") { escapeCell(it, ',') }).append('\n')
    }
    return sb.toString()
  }

  fun encodeAccountsCsv(accounts: List<BrokerageAccountEntity>): String {
    val headers = listOf("id", "name", "brokerName", "accountType", "defaultFeePercent")
    val sb = StringBuilder()
    sb.append(headers.joinToString(",")).append('\n')
    for (a in accounts) {
      val row =
        listOf(
          a.id,
          a.name,
          a.brokerName,
          a.accountType,
          formatNumberPlain(a.defaultFeePercent),
        )
      sb.append(row.joinToString(",") { escapeCell(it, ',') }).append('\n')
    }
    return sb.toString()
  }

  fun encodeBackupBytes(
    format: BackupFileFormat,
    settings: PortfolioSettingsEntity,
    accounts: List<BrokerageAccountEntity>,
    records: List<LedgerRecordEntity>,
    quotes: List<StockQuoteEntity>,
    nowMillis: Long = System.currentTimeMillis(),
    encryptedJsonOverride: String? = null,
    encryptionNoteLockType: VaultLockType? = null,
  ): ByteArray {
    return when (format) {
      BackupFileFormat.JSON ->
        (encryptedJsonOverride ?: encodeJson(settings, accounts, records, quotes, nowMillis))
          .toByteArray(Charsets.UTF_8)
      BackupFileFormat.CSV ->
        (encryptedJsonOverride ?: encodeLedgerDelimited(accounts, records, ','))
          .toByteArray(Charsets.UTF_8)
      BackupFileFormat.TSV ->
        (encryptedJsonOverride ?: encodeLedgerDelimited(accounts, records, '\t'))
          .toByteArray(Charsets.UTF_8)
      BackupFileFormat.ZIP -> {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
          fun writeEntry(name: String, content: String) {
            zos.putNextEntry(ZipEntry(name))
            zos.write(content.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
          }
          if (encryptedJsonOverride != null) {
            writeEntry("portfolio.enc.json", encryptedJsonOverride)
            val manifest =
              """
              app=LedgeX
              format=ZIP_ENCRYPTED_BUNDLE_V1
              encrypted=true
              cipher=AES-256-GCM
              lockType=${encryptionNoteLockType?.name ?: VaultLockType.PASSCODE.name}
              exportedAtIso=${formatIsoDateTime(nowMillis)}
              exportedAtMillis=$nowMillis
              """.trimIndent()
            writeEntry("manifest.txt", manifest)
          } else {
            writeEntry("portfolio.json", encodeJson(settings, accounts, records, quotes, nowMillis))
            writeEntry("ledger.csv", encodeLedgerDelimited(accounts, records, ','))
            writeEntry("ledger.tsv", encodeLedgerDelimited(accounts, records, '\t'))
            writeEntry("holdings_summary.csv", encodeHoldingsCsv(accounts, records, quotes))
            writeEntry("accounts.csv", encodeAccountsCsv(accounts))
            val manifest =
              """
              app=LedgeX
              format=ZIP_BUNDLE_V1
              encrypted=false
              exportedAtIso=${formatIsoDateTime(nowMillis)}
              exportedAtMillis=$nowMillis
              currency=${settings.currencySymbol}
              accountsCount=${accounts.size}
              recordsCount=${records.size}
              quotesCount=${quotes.size}
              """.trimIndent()
            writeEntry("manifest.txt", manifest)
          }
        }
        baos.toByteArray()
      }
    }
  }

  fun decodeBackupBytes(bytes: ByteArray): DecodedBackupPayload {
    require(bytes.isNotEmpty()) { "Selected backup file is empty." }
    // ZIP magic bytes: 'P', 'K'
    if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
      return decodeZipBundle(bytes)
    }
    val text = bytes.toString(Charsets.UTF_8).trim().removePrefix("\uFEFF")
    require(text.isNotEmpty()) { "Backup file contains no readable data." }
    return if (text.startsWith("{")) {
      if (VaultCryptoEngine.isEncryptedBackupEnvelope(text)) {
        val lockType =
          VaultCryptoEngine.parseEnvelopeHeader(text)?.lockType ?: VaultLockType.PASSCODE
        DecodedBackupPayload.EncryptedEnvelope(text, lockType)
      } else {
        DecodedBackupPayload.FullJsonSnapshot(text)
      }
    } else {
      decodeDelimitedRecords(text)
    }
  }

  private fun decodeZipBundle(bytes: ByteArray): DecodedBackupPayload {
    var encryptedJsonContent: String? = null
    var jsonContent: String? = null
    var csvContent: String? = null
    var tsvContent: String? = null

    ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
      while (true) {
        val entry = zis.nextEntry ?: break
        if (!entry.isDirectory) {
          val name = entry.name.substringAfterLast('/').lowercase(Locale.US)
          val data = zis.readBytes().toString(Charsets.UTF_8).trim().removePrefix("\uFEFF")
          when {
            name == "portfolio.enc.json" || name == "portfolio.json" || name.endsWith(".json") -> {
              if (data.startsWith("{")) {
                if (VaultCryptoEngine.isEncryptedBackupEnvelope(data)) {
                  if (encryptedJsonContent == null) encryptedJsonContent = data
                } else if (jsonContent == null) {
                  jsonContent = data
                }
              }
            }
            name == "ledger.csv" || (name.endsWith(".csv") && !name.contains("holdings") && !name.contains("accounts")) ->
              if (csvContent == null) csvContent = data
            name == "ledger.tsv" || name.endsWith(".tsv") ->
              if (tsvContent == null) tsvContent = data
          }
        }
        zis.closeEntry()
      }
    }

    encryptedJsonContent?.let { env ->
      val lockType = VaultCryptoEngine.parseEnvelopeHeader(env)?.lockType ?: VaultLockType.PASSCODE
      return DecodedBackupPayload.EncryptedEnvelope(env, lockType)
    }
    jsonContent?.let { return DecodedBackupPayload.FullJsonSnapshot(it) }
    csvContent?.let { return decodeDelimitedRecords(it) }
    tsvContent?.let { return decodeDelimitedRecords(it) }
    throw IllegalArgumentException("ZIP archive does not contain portfolio.enc.json, portfolio.json, ledger.csv, or ledger.tsv.")
  }

  fun decodeDelimitedRecords(text: String): DecodedBackupPayload.TabularRecords {
    val rows = parseDelimitedLines(text)
    require(rows.size >= 2) { "Spreadsheet backup must include a header row and at least one transaction." }

    val headers = rows.first().map { it.trim().lowercase(Locale.US) }
    fun findCol(vararg candidates: String): Int =
      headers.indexOfFirst { h -> candidates.any { c -> h == c || h.contains(c) } }

    val idIdx = headers.indexOfFirst { it == "id" || it == "recordid" }
    val accIdIdx = headers.indexOfFirst { it == "accountid" || it == "account_id" }
    val accNameIdx = headers.indexOfFirst { it == "accountname" || it == "account" || it == "brokerage" }
    val typeIdx = findCol("type", "action", "side")
    val symIdx = findCol("symbol", "ticker", "scrip", "trading code")
    val mktIdx = findCol("markettype", "market", "exchange")
    val boardIdx = findCol("trademarketboard", "board")
    val catIdx = findCol("sharecategory", "category", "group")
    val qtyIdx = findCol("quantity", "qty", "shares")
    val priceIdx = findCol("pricepershare", "price", "rate")
    val feeIdx = headers.indexOfFirst { it == "fee" || it == "commission" || it == "brokerage fee" }
    val feePctIdx = findCol("feepercent", "fee_pct", "fee%")
    val amountIdx = findCol("amount", "total", "subtotal", "value")
    val noteIdx = findCol("note", "memo", "remarks")
    val tsMillisIdx = headers.indexOfFirst { it == "tradetimestampmillis" || it == "timestamp" }
    val dateIsoIdx = findCol("tradedateiso", "date", "tradedate")

    require(typeIdx >= 0) { "Missing required 'type' column in CSV/TSV backup." }

    val now = System.currentTimeMillis()
    val parsedRecords = ArrayList<LedgerRecordEntity>(rows.size - 1)
    val accountNames = LinkedHashMap<String, String>()

    for (rIdx in 1 until rows.size) {
      val cols = rows[rIdx]
      if (cols.all { it.isBlank() }) continue

      val rawType = cols.getOrNull(typeIdx)?.trim()?.uppercase(Locale.US) ?: continue
      val type =
        when (rawType) {
          "BUY", "BOUGHT", "PURCHASE" -> RecordType.BUY
          "SELL", "SOLD" -> RecordType.SELL
          "DEPOSIT", "CASH IN", "CREDIT" -> RecordType.DEPOSIT
          "WITHDRAWAL", "WITHDRAW", "CASH OUT", "DEBIT" -> RecordType.WITHDRAWAL
          else -> continue
        }

      val id =
        if (idIdx >= 0) cols.getOrNull(idIdx)?.trim()?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        else UUID.randomUUID().toString()
      val accId =
        if (accIdIdx >= 0) cols.getOrNull(accIdIdx)?.trim()?.takeIf { it.isNotBlank() } ?: DEFAULT_ACCOUNT_ID
        else DEFAULT_ACCOUNT_ID
      if (accNameIdx >= 0) {
        cols.getOrNull(accNameIdx)?.trim()?.takeIf { it.isNotBlank() }?.let { name ->
          accountNames[accId] = name
        }
      }

      val qty = if (qtyIdx >= 0) cols.getOrNull(qtyIdx)?.toDoubleOrNull() ?: 0.0 else 0.0
      val price = if (priceIdx >= 0) cols.getOrNull(priceIdx)?.toDoubleOrNull() ?: 0.0 else 0.0
      val fee = if (feeIdx >= 0) cols.getOrNull(feeIdx)?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 else 0.0
      val feePct = if (feePctIdx >= 0) cols.getOrNull(feePctIdx)?.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: 0.0 else 0.0
      var amount = if (amountIdx >= 0) cols.getOrNull(amountIdx)?.toDoubleOrNull() ?: 0.0 else 0.0
      if (amount <= 0.0 && (type == RecordType.BUY || type == RecordType.SELL) && qty > 0.0 && price > 0.0) {
        amount = qty * price
      }
      if (amount <= 0.0) continue

      val sym = if (symIdx >= 0) cols.getOrNull(symIdx)?.trim()?.uppercase(Locale.US).orEmpty() else ""
      val mkt = if (mktIdx >= 0) cols.getOrNull(mktIdx)?.trim()?.uppercase(Locale.US).orEmpty() else ""
      val board =
        if (boardIdx >= 0) cols.getOrNull(boardIdx)?.trim()?.ifBlank { "Public" }.orEmpty().ifBlank { "Public" }
        else "Public"
      val cat = if (catIdx >= 0) cols.getOrNull(catIdx)?.trim().orEmpty() else ""
      val note = if (noteIdx >= 0) cols.getOrNull(noteIdx)?.trim().orEmpty() else ""
      val tsMillis =
        (if (tsMillisIdx >= 0) cols.getOrNull(tsMillisIdx)?.trim()?.toLongOrNull() else null)
          ?: (if (dateIsoIdx >= 0) parseIsoDateToMillis(cols.getOrNull(dateIsoIdx).orEmpty()) else null)
          ?: now

      parsedRecords +=
        LedgerRecordEntity(
          id = id,
          accountId = accId,
          type = type.name,
          amount = amount,
          fee = fee,
          feePercent = feePct,
          marketType = if (type == RecordType.BUY || type == RecordType.SELL) mkt.ifBlank { "DSE" } else "",
          tradeMarketBoard = if (type == RecordType.BUY || type == RecordType.SELL) board else "",
          shareCategory = if (type == RecordType.BUY || type == RecordType.SELL) cat.ifBlank { "A" } else "",
          symbol = if (type == RecordType.BUY || type == RecordType.SELL) sym else "",
          quantity = if (type == RecordType.BUY || type == RecordType.SELL) qty else 0.0,
          pricePerShare = if (type == RecordType.BUY || type == RecordType.SELL) price else 0.0,
          note = note.take(200),
          tradeTimestampMillis = tsMillis,
          createdAtMillis = tsMillis,
          updatedAtMillis = now,
        )
    }

    require(parsedRecords.isNotEmpty()) { "No valid portfolio records found in tabular file." }
    return DecodedBackupPayload.TabularRecords(parsedRecords, accountNames)
  }

  private fun parseDelimitedLines(text: String): List<List<String>> {
    val normalized = text.replace("\r\n", "\n").replace('\r', '\n')
    val firstLine = normalized.substringBefore('\n')
    val delimiter =
      when {
        firstLine.count { it == '\t' } >= 2 -> '\t'
        firstLine.count { it == ';' } >= 2 && !firstLine.contains(',') -> ';'
        else -> ','
      }

    val rows = ArrayList<List<String>>()
    val currentRow = ArrayList<String>()
    val cell = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < normalized.length) {
      val ch = normalized[i]
      when {
        ch == '"' -> {
          if (inQuotes && i + 1 < normalized.length && normalized[i + 1] == '"') {
            cell.append('"')
            i++
          } else {
            inQuotes = !inQuotes
          }
        }
        ch == delimiter && !inQuotes -> {
          currentRow += cell.toString()
          cell.clear()
        }
        ch == '\n' && !inQuotes -> {
          currentRow += cell.toString()
          cell.clear()
          if (currentRow.any { it.isNotBlank() }) rows += currentRow.toList()
          currentRow.clear()
        }
        else -> cell.append(ch)
      }
      i++
    }
    if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
      currentRow += cell.toString()
      if (currentRow.any { it.isNotBlank() }) rows += currentRow.toList()
    }
    return rows
  }

  private fun escapeCell(value: String, delimiter: Char): String {
    val clean = value.replace("\r", " ").replace("\n", " ")
    val needsQuotes =
      clean.contains(delimiter) || clean.contains('"') || clean.startsWith(" ") || clean.endsWith(" ")
    return if (!needsQuotes) clean else "\"${clean.replace("\"", "\"\"")}\""
  }

  private fun formatNumberPlain(v: Double): String {
    if (v == 0.0) return "0"
    val asLong = v.toLong()
    return if (v == asLong.toDouble()) asLong.toString()
    else String.format(Locale.US, "%.6f", v).trimEnd('0').trimEnd('.')
  }

  private fun formatIsoDateTime(millis: Long): String {
    if (millis <= 0L) return ""
    val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone("UTC")
    return fmt.format(Date(millis))
  }

  private fun parseIsoDateToMillis(raw: String): Long? {
    val t = raw.trim()
    if (t.isBlank()) return null
    val patterns =
      listOf(
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd",
        "MM/dd/yyyy",
        "dd/MM/yyyy",
      )
    for (p in patterns) {
      val parsed =
        runCatching {
          SimpleDateFormat(p, Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
          }.parse(t)
        }.getOrNull()
      if (parsed != null) return parsed.time
    }
    return null
  }
}
