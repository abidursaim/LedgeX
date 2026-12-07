package com.example

import com.example.data.backup.DecodedBackupPayload
import com.example.data.backup.PortfolioBackupCodec
import com.example.data.local.BrokerageAccountEntity
import com.example.data.local.LedgerRecordEntity
import com.example.data.local.PortfolioSettingsEntity
import com.example.model.BackupFileFormat
import com.example.model.RecordType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PortfolioBackupCodecTest {

  private val sampleAccounts =
    listOf(
      BrokerageAccountEntity(
        id = "acc_dse",
        name = "DSE BO Account",
        brokerName = "IDLC Securities",
        accountType = "BO Account",
        defaultFeePercent = 0.4,
      )
    )

  private val sampleRecords =
    listOf(
      LedgerRecordEntity(
        id = "r1",
        accountId = "acc_dse",
        type = RecordType.DEPOSIT.name,
        amount = 100000.0,
        fee = 0.0,
        marketType = "",
        shareCategory = "",
        symbol = "",
        quantity = 0.0,
        pricePerShare = 0.0,
        note = "Initial funding, Q2",
        tradeTimestampMillis = 1715688000000L,
        createdAtMillis = 1715688000000L,
        updatedAtMillis = 1715688000000L,
      ),
      LedgerRecordEntity(
        id = "r2",
        accountId = "acc_dse",
        type = RecordType.BUY.name,
        amount = 33280.0,
        fee = 133.12,
        feePercent = 0.4,
        marketType = "DSE",
        tradeMarketBoard = "Public",
        shareCategory = "A",
        symbol = "GP",
        quantity = 100.0,
        pricePerShare = 332.80,
        note = "Dividend \"play\"",
        tradeTimestampMillis = 1715774400000L,
        createdAtMillis = 1715774400000L,
        updatedAtMillis = 1715774400000L,
      ),
    )

  @Test
  fun csvAndTsvRoundTrip_preservesQuotesCommasAndAccountNames() {
    val csv = PortfolioBackupCodec.encodeLedgerDelimited(sampleAccounts, sampleRecords, ',')
    val decodedCsv = PortfolioBackupCodec.decodeBackupBytes(csv.toByteArray(Charsets.UTF_8))
    assertTrue(decodedCsv is DecodedBackupPayload.TabularRecords)
    val csvPayload = decodedCsv as DecodedBackupPayload.TabularRecords
    assertEquals(2, csvPayload.records.size)
    assertEquals("Initial funding, Q2", csvPayload.records[0].note)
    assertEquals("GP", csvPayload.records[1].symbol)
    assertEquals(100.0, csvPayload.records[1].quantity, 0.001)
    assertEquals(332.80, csvPayload.records[1].pricePerShare, 0.001)
    assertEquals("Dividend \"play\"", csvPayload.records[1].note)

    val tsvBytes =
      PortfolioBackupCodec.encodeBackupBytes(
        format = BackupFileFormat.TSV,
        settings = PortfolioSettingsEntity(),
        accounts = sampleAccounts,
        records = sampleRecords,
        quotes = emptyList(),
      )
    val decodedTsv = PortfolioBackupCodec.decodeBackupBytes(tsvBytes)
    assertTrue(decodedTsv is DecodedBackupPayload.TabularRecords)
    val tsvPayload = decodedTsv as DecodedBackupPayload.TabularRecords
    assertEquals(2, tsvPayload.records.size)
    assertEquals(0.4, tsvPayload.records[1].feePercent, 0.001)
  }

  @Test
  fun zipBundleWithoutJsonFallback_restoresFromCsvEntry() {
    val out = java.io.ByteArrayOutputStream()
    java.util.zip.ZipOutputStream(out).use { zip ->
      zip.putNextEntry(java.util.zip.ZipEntry("ledger.csv"))
      zip.write(
        PortfolioBackupCodec.encodeLedgerDelimited(sampleAccounts, sampleRecords, ',')
          .toByteArray(Charsets.UTF_8)
      )
      zip.closeEntry()
    }
    val decoded = PortfolioBackupCodec.decodeBackupBytes(out.toByteArray())
    assertTrue(decoded is DecodedBackupPayload.TabularRecords)
    val tabular = decoded as DecodedBackupPayload.TabularRecords
    assertEquals(2, tabular.records.size)
    assertEquals("DSE BO Account", tabular.accountNamesById["acc_dse"])
  }
}
