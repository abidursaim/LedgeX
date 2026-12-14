package com.example

import com.example.data.backup.DecodedBackupPayload
import com.example.data.backup.PortfolioBackupCodec
import com.example.data.local.BrokerageAccountEntity
import com.example.data.local.LedgerRecordEntity
import com.example.data.local.PortfolioSettingsEntity
import com.example.model.BackupFileFormat
import com.example.model.RecordType
import com.example.security.VaultCryptoEngine
import com.example.security.VaultLockType
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VaultCryptoEngineTest {

  @Test
  fun recoveryWordlist_has256UniqueLowercaseWords() {
    assertEquals(256, VaultCryptoEngine.RECOVERY_WORDLIST.size)
    assertEquals(256, VaultCryptoEngine.RECOVERY_WORDLIST.toSet().size)
    VaultCryptoEngine.RECOVERY_WORDLIST.forEach { word ->
      assertTrue(word.isNotBlank())
      assertEquals(word.lowercase(), word)
    }
  }

  @Test
  fun generatedCredentials_normalizeAndValidateCorrectly() {
    val phrase = VaultCryptoEngine.generateRecoveryPhrase(12)
    assertEquals(12, phrase.size)
    val spacedUpper = phrase.joinToString("   ") { it.uppercase() }
    assertNull(VaultCryptoEngine.validateCredential(spacedUpper, VaultLockType.PHRASE))
    assertEquals(
      phrase.joinToString(" "),
      VaultCryptoEngine.normalizeCredential(spacedUpper, VaultLockType.PHRASE),
    )

    val code = VaultCryptoEngine.generateRecoveryCode()
    assertEquals(64, code.length)
    val grouped = VaultCryptoEngine.formatRecoveryCodeGrouped(code)
    assertNull(VaultCryptoEngine.validateCredential(grouped.lowercase(), VaultLockType.CODE))
    assertEquals(
      code,
      VaultCryptoEngine.normalizeCredential(grouped.lowercase(), VaultLockType.CODE),
    )

    assertNotNull(VaultCryptoEngine.validateCredential("12345", VaultLockType.PASSCODE))
    assertNull(VaultCryptoEngine.validateCredential("my-strong-passcode", VaultLockType.PASSCODE))
  }

  @Test
  fun pbkdf2HmacSha256_isDeterministicAndSaltSensitive() {
    val saltA = ByteArray(16) { it.toByte() }
    val saltB = ByteArray(16) { (it + 1).toByte() }
    val key1 = VaultCryptoEngine.pbkdf2HmacSha256("secret-pass".toCharArray(), saltA, 1000, 32)
    val key2 = VaultCryptoEngine.pbkdf2HmacSha256("secret-pass".toCharArray(), saltA, 1000, 32)
    val key3 = VaultCryptoEngine.pbkdf2HmacSha256("secret-pass".toCharArray(), saltB, 1000, 32)

    assertArrayEquals(key1, key2)
    assertEquals(32, key1.size)
    assertFalse(key1.contentEquals(key3))
  }

  @Test
  fun encryptFieldAndDecryptField_roundTripsAndRejectsWrongKey() {
    val key = VaultCryptoEngine.generateRandomBytes(32)
    val wrongKey = VaultCryptoEngine.generateRandomBytes(32)
    val secretText = "GP • 100 shares @ 332.80 ৳"

    val sealed = VaultCryptoEngine.encryptField(key, secretText)
    assertTrue(sealed.startsWith(VaultCryptoEngine.FIELD_PREFIX_V1))
    assertFalse(sealed.contains("332.80"))
    assertEquals(secretText, VaultCryptoEngine.decryptField(key, sealed))

    val wrongResult = runCatching { VaultCryptoEngine.decryptField(wrongKey, sealed) }
    assertTrue(wrongResult.isFailure)
  }

  @Test
  fun encryptedBackupEnvelope_roundTripsAllThreeLockTypesAndRejectsWrongSecret() {
    val plainSnapshot =
      """{"version":2,"app":"LedgeX","accounts":[{"id":"acc_1","name":"Main DSE"}],"records":[]}"""

    val phrase = VaultCryptoEngine.generateRecoveryPhrase(12).joinToString(" ")
    val hexCode = VaultCryptoEngine.generateRecoveryCode()
    val testCases =
      listOf(
        VaultLockType.PASSCODE to "AlphaBeta!2026",
        VaultLockType.PHRASE to phrase,
        VaultLockType.CODE to VaultCryptoEngine.formatRecoveryCodeGrouped(hexCode),
      )

    for ((lockType, credential) in testCases) {
      val salt = VaultCryptoEngine.generateRandomBytes(16)
      val norm = VaultCryptoEngine.normalizeCredential(credential, lockType)
      val key = VaultCryptoEngine.pbkdf2HmacSha256(norm.toCharArray(), salt, 2000, 32)
      val envelope =
        VaultCryptoEngine.encryptBackupEnvelope(
          plainJson = plainSnapshot,
          keyBytes = key,
          saltBytes = salt,
          iterations = 2000,
          lockType = lockType,
        )

      assertTrue(VaultCryptoEngine.isEncryptedBackupEnvelope(envelope))
      assertFalse(envelope.contains("Main DSE"))
      val header = VaultCryptoEngine.parseEnvelopeHeader(envelope)
      assertNotNull(header)
      assertEquals(lockType, header!!.lockType)

      val decrypted = VaultCryptoEngine.decryptBackupEnvelope(envelope, credential, lockType)
      assertTrue(decrypted.isSuccess)
      assertEquals(plainSnapshot, decrypted.getOrThrow())

      val wrong = VaultCryptoEngine.decryptBackupEnvelope(envelope, "wrong-credential-value", lockType)
      assertTrue(wrong.isFailure)
    }
  }

  @Test
  fun zipBackupWithEncryptedJsonOverride_hidesPlaintextCsvAndDecodesAsEnvelope() {
    val sampleAccount = BrokerageAccountEntity(id = "acc_1", name = "Secret BO")
    val sampleRecord =
      LedgerRecordEntity(
        id = "rec_1",
        accountId = "acc_1",
        type = RecordType.BUY.name,
        amount = 50000.0,
        fee = 200.0,
        marketType = "DSE",
        shareCategory = "A",
        symbol = "GP",
        quantity = 100.0,
        pricePerShare = 500.0,
        note = "Private trade",
        tradeTimestampMillis = 1715774400000L,
        createdAtMillis = 1715774400000L,
        updatedAtMillis = 1715774400000L,
      )
    val plainJson =
      PortfolioBackupCodec.encodeJson(
        settings = PortfolioSettingsEntity(),
        accounts = listOf(sampleAccount),
        records = listOf(sampleRecord),
        quotes = emptyList(),
      )
    val salt = VaultCryptoEngine.generateRandomBytes(16)
    val pass = "MyVaultKey99"
    val key = VaultCryptoEngine.pbkdf2HmacSha256(pass.toCharArray(), salt, 1500, 32)
    val envelope =
      VaultCryptoEngine.encryptBackupEnvelope(
        plainJson = plainJson,
        keyBytes = key,
        saltBytes = salt,
        iterations = 1500,
        lockType = VaultLockType.PASSCODE,
      )

    val zipBytes =
      PortfolioBackupCodec.encodeBackupBytes(
        format = BackupFileFormat.ZIP,
        settings = PortfolioSettingsEntity(),
        accounts = listOf(sampleAccount),
        records = listOf(sampleRecord),
        quotes = emptyList(),
        encryptedJsonOverride = envelope,
        encryptionNoteLockType = VaultLockType.PASSCODE,
      )

    val decoded = PortfolioBackupCodec.decodeBackupBytes(zipBytes)
    assertTrue(decoded is DecodedBackupPayload.EncryptedEnvelope)
    val envPayload = decoded as DecodedBackupPayload.EncryptedEnvelope
    assertNotEquals("", envPayload.envelopeJson)
    val restored = VaultCryptoEngine.decryptBackupEnvelope(envPayload.envelopeJson, pass, VaultLockType.PASSCODE)
    assertTrue(restored.isSuccess)
    val inner = PortfolioBackupCodec.decodeBackupBytes(restored.getOrThrow().toByteArray(Charsets.UTF_8))
    assertTrue(inner is DecodedBackupPayload.FullJsonSnapshot)
  }

  @Test
  fun encryptedCsvAndTsvBackups_hidePlaintextAndDecodeToTabularRecords() {
    val sampleAccount = BrokerageAccountEntity(id = "acc_2", name = "Hidden Brokerage")
    val sampleRecord =
      LedgerRecordEntity(
        id = "rec_99",
        accountId = "acc_2",
        type = RecordType.BUY.name,
        amount = 12500.0,
        fee = 50.0,
        marketType = "NASDAQ",
        shareCategory = "Tech",
        symbol = "NVDA",
        quantity = 10.0,
        pricePerShare = 1250.0,
        note = "Confidential position",
        tradeTimestampMillis = 1715774400000L,
        createdAtMillis = 1715774400000L,
        updatedAtMillis = 1715774400000L,
      )

    val salt = VaultCryptoEngine.generateRandomBytes(16)
    val phrase = VaultCryptoEngine.generateRecoveryPhrase(12).joinToString(" ")
    val key = VaultCryptoEngine.pbkdf2HmacSha256(phrase.toCharArray(), salt, 1500, 32)

    for (fmt in listOf(BackupFileFormat.CSV, BackupFileFormat.TSV)) {
      val plainDelimited =
        PortfolioBackupCodec.encodeLedgerDelimited(
          accounts = listOf(sampleAccount),
          records = listOf(sampleRecord),
          delimiter = if (fmt == BackupFileFormat.CSV) ',' else '\t',
        )

      val envelope =
        VaultCryptoEngine.encryptBackupEnvelope(
          plainJson = plainDelimited,
          keyBytes = key,
          saltBytes = salt,
          iterations = 1500,
          lockType = VaultLockType.PHRASE,
          payloadFormat = fmt.name,
        )

      val fileBytes =
        PortfolioBackupCodec.encodeBackupBytes(
          format = fmt,
          settings = PortfolioSettingsEntity(),
          accounts = listOf(sampleAccount),
          records = listOf(sampleRecord),
          quotes = emptyList(),
          encryptedJsonOverride = envelope,
          encryptionNoteLockType = VaultLockType.PHRASE,
        )

      val rawText = fileBytes.toString(Charsets.UTF_8)
      assertFalse(rawText.contains("NVDA"))
      assertFalse(rawText.contains("Confidential position"))
      assertFalse(rawText.contains("Hidden Brokerage"))

      val decoded = PortfolioBackupCodec.decodeBackupBytes(fileBytes)
      assertTrue(decoded is DecodedBackupPayload.EncryptedEnvelope)
      val env = (decoded as DecodedBackupPayload.EncryptedEnvelope).envelopeJson
      val decrypted = VaultCryptoEngine.decryptBackupEnvelope(env, phrase, VaultLockType.PHRASE)
      assertTrue(decrypted.isSuccess)
      val tabular = PortfolioBackupCodec.decodeBackupBytes(decrypted.getOrThrow().toByteArray(Charsets.UTF_8))
      assertTrue(tabular is DecodedBackupPayload.TabularRecords)
      val rows = (tabular as DecodedBackupPayload.TabularRecords).records
      assertEquals(1, rows.size)
      assertEquals("NVDA", rows.first().symbol)
      assertEquals("Confidential position", rows.first().note)
    }
  }

  @Test
  fun seedPhraseAndHexGridParsers_distributeNumberedAndGroupedClipboards() {
    val phrase = VaultCryptoEngine.generateRecoveryPhrase(12)
    val numberedPaste = phrase.mapIndexed { idx, w -> "${idx + 1}. ${w.uppercase()}" }.joinToString("  ")
    val (boxes, nextPhraseIdx) =
      com.example.ui.components.parsePhraseWordsIntoBoxes(numberedPaste, 0, List(12) { "" })
    assertEquals(phrase, boxes)
    assertEquals(11, nextPhraseIdx)

    val hex = VaultCryptoEngine.generateRecoveryCode()
    val grouped = VaultCryptoEngine.formatRecoveryCodeGrouped(hex).lowercase()
    val (blocks, nextHexIdx) =
      com.example.ui.components.parseHexIntoBlocks(grouped, 0, List(16) { "" })
    assertEquals(16, blocks.size)
    assertTrue(blocks.all { it.length == 4 })
    assertEquals(hex, blocks.joinToString(""))
    assertEquals(15, nextHexIdx)
  }
}
