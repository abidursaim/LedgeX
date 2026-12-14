package com.example.security

import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONObject

enum class VaultLockType(
  val label: String,
  val subtitle: String,
  val inputHint: String,
) {
  PASSCODE(
    label = "Passcode / Passphrase",
    subtitle = "Custom PIN or passphrase (min 6 characters)",
    inputHint = "Enter passcode or passphrase",
  ),
  PHRASE(
    label = "12-Word Phrase",
    subtitle = "12 recovery words in numbered boxes (Seedvault style)",
    inputHint = "Enter all 12 recovery words",
  ),
  CODE(
    label = "64-Char Code",
    subtitle = "64-char 256-bit hex key in 16 blocks (WhatsApp style)",
    inputHint = "Enter or paste 64-character encryption key",
  );

  companion object {
    fun fromRaw(raw: String?): VaultLockType =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PASSCODE
  }
}

data class EncryptedBackupHeader(
  val format: String,
  val magic: String,
  val lockType: VaultLockType,
  val iterations: Int,
  val saltB64: String,
  val ciphertextB64: String,
  val exportedAtMillis: Long,
  val payloadFormat: String = "JSON",
)

object VaultCryptoEngine {
  const val BACKUP_FORMAT_V1 = "LEDGY_ENCRYPTED_BACKUP_V1"
  const val BACKUP_MAGIC_V1 = "LXENC1"
  const val FIELD_PREFIX_V1 = "LXV1:"
  const val DEFAULT_KDF_ITERATIONS = 60_000
  private const val AES_KEY_BYTES = 32
  private const val GCM_IV_BYTES = 12
  private const val GCM_TAG_BITS = 128

  private val FIELD_AAD = "ledgex.vault.field.v1".toByteArray(Charsets.UTF_8)
  private val BACKUP_AAD = "LEDGY_ENCRYPTED_BACKUP_V1".toByteArray(Charsets.UTF_8)
  private val secureRandom = SecureRandom()

  /**
   * 256 distinct, easy-to-read lowercase English words (8 bits of entropy per word).
   */
  val RECOVERY_WORDLIST: List<String> =
    listOf(
      "acorn", "adapt", "amber", "anchor", "angel", "apple", "apron", "arch",
      "arena", "armor", "arrow", "aspen", "atlas", "atom", "audio", "aurora",
      "autumn", "avenue", "badge", "baker", "bamboo", "banjo", "banner", "barley",
      "barrel", "basin", "beacon", "beaver", "berry", "birch", "bison", "blade",
      "blaze", "bloom", "board", "boulder", "branch", "brass", "breeze", "bridge",
      "bright", "bronze", "brook", "brush", "bubble", "bucket", "buffalo", "cabin",
      "cactus", "camel", "campus", "canal", "candle", "cannon", "canoe", "canyon",
      "carbon", "cargo", "carpet", "castle", "cedar", "celery", "chalk", "chart",
      "cherry", "chest", "chime", "cipher", "circle", "citadel", "citrus", "clam",
      "cliff", "climate", "clock", "cloud", "clover", "coach", "cobalt", "cobble",
      "coffee", "coin", "column", "comet", "compass", "copper", "coral", "corner",
      "cotton", "cougar", "cradle", "craft", "crane", "crater", "creek", "crest",
      "cricket", "crown", "crystal", "current", "cypress", "dagger", "daisy", "dancer",
      "dawn", "delta", "desert", "diamond", "dolphin", "domain", "donkey", "dragon",
      "drift", "drum", "dune", "eagle", "echo", "eclipse", "ember", "emerald",
      "empire", "engine", "epoch", "equinox", "falcon", "feather", "fender", "fern",
      "ferry", "fiber", "field", "figure", "filter", "finch", "fjord", "flame",
      "flint", "flora", "flute", "focus", "forest", "forge", "fossil", "fountain",
      "fox", "frost", "galaxy", "garden", "garnet", "gazelle", "geyser", "glacier",
      "glade", "globe", "granite", "grape", "gravel", "gravity", "grove", "guitar",
      "harbor", "harvest", "haven", "hawk", "hazel", "hearth", "helium", "helmet",
      "heron", "horizon", "horn", "hunter", "iceberg", "icon", "indigo", "infant",
      "ingot", "inlet", "island", "ivory", "jacket", "jade", "jaguar", "jasmine",
      "jasper", "jersey", "jigsaw", "journal", "journey", "juniper", "kayak", "kettle",
      "kestrel", "keystone", "kingdom", "kite", "knight", "koala", "lagoon", "lantern",
      "larch", "laser", "laurel", "lava", "ledger", "lemon", "leopard", "liberty",
      "lichen", "light", "lilac", "lily", "linen", "lion", "lizard", "lotus",
      "lumber", "lunar", "magnet", "magpie", "mango", "mantle", "maple", "marble",
      "margin", "mariner", "market", "meadow", "melody", "mercury", "meteor", "mineral",
      "mirage", "monarch", "monolith", "moonlight", "moss", "nebula", "nectar", "needle",
      "nest", "nimbus", "oak", "oasis", "obsidian", "ocean", "olive", "onyx",
      "opal", "orbit", "orchid", "osprey", "otter", "palace", "panther", "pebble",
    )

  fun generateRandomBytes(size: Int = AES_KEY_BYTES): ByteArray {
    return ByteArray(size).also { secureRandom.nextBytes(it) }
  }

  fun generateRecoveryPhrase(wordCount: Int = 12): List<String> {
    val count = wordCount.coerceIn(12, 24)
    val words = ArrayList<String>(count)
    repeat(count) {
      val idx = secureRandom.nextInt(RECOVERY_WORDLIST.size)
      words += RECOVERY_WORDLIST[idx]
    }
    return words
  }

  fun generateRecoveryCode(): String {
    val bytes = generateRandomBytes(AES_KEY_BYTES)
    return bytesToHex(bytes).uppercase(Locale.US)
  }

  fun formatRecoveryCodeGrouped(rawCode: String): String {
    val clean = normalizeCredential(rawCode, VaultLockType.CODE)
    return clean.chunked(4).joinToString("-")
  }

  fun normalizeCredential(raw: String, type: VaultLockType): String {
    return when (type) {
      VaultLockType.PASSCODE -> raw.trim()
      VaultLockType.PHRASE ->
        raw.trim().lowercase(Locale.US).split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")
      VaultLockType.CODE ->
        raw.trim().uppercase(Locale.US).replace(Regex("[\\s-]+"), "")
    }
  }

  fun validateCredential(raw: String, type: VaultLockType): String? {
    val normalized = normalizeCredential(raw, type)
    return when (type) {
      VaultLockType.PASSCODE -> {
        if (normalized.length < 6) "Passcode / passphrase must be at least 6 characters."
        else null
      }
      VaultLockType.PHRASE -> {
        val words = normalized.split(' ').filter { it.isNotBlank() }
        if (words.size < 12) "Enter all 12 recovery words separated by spaces."
        else null
      }
      VaultLockType.CODE -> {
        if (!normalized.matches(Regex("^[0-9A-F]{64}$"))) {
          "Encryption code must be exactly 64 hexadecimal characters (0–9, A–F)."
        } else {
          null
        }
      }
    }
  }

  fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return bytesToHex(digest)
  }

  /**
   * Pure RFC 8018 PBKDF2-HMAC-SHA256 using javax.crypto.Mac("HmacSHA256")
   * so behavior is 100% identical on Android API 24–36 and local JVM unit tests.
   */
  fun pbkdf2HmacSha256(
    password: CharArray,
    salt: ByteArray,
    iterations: Int = DEFAULT_KDF_ITERATIONS,
    keyLengthBytes: Int = AES_KEY_BYTES,
  ): ByteArray {
    require(iterations >= 1) { "PBKDF2 iterations must be positive" }
    require(keyLengthBytes >= 1) { "Key length must be positive" }

    val passwordBytes = String(password).toByteArray(Charsets.UTF_8)
    val mac = Mac.getInstance("HmacSHA256")
    val keySpec = SecretKeySpec(passwordBytes, "HmacSHA256")
    mac.init(keySpec)

    val hLen = mac.macLength
    val blockCount = (keyLengthBytes + hLen - 1) / hLen
    val out = ByteArray(blockCount * hLen)
    val intBlock = ByteArray(4)

    try {
      for (blockIndex in 1..blockCount) {
        ByteBuffer.wrap(intBlock).putInt(blockIndex)
        mac.reset()
        mac.update(salt)
        var u = mac.doFinal(intBlock)
        val t = u.copyOf()

        for (iter in 2..iterations) {
          mac.reset()
          u = mac.doFinal(u)
          for (j in t.indices) {
            t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
          }
        }
        System.arraycopy(t, 0, out, (blockIndex - 1) * hLen, hLen)
      }
      return out.copyOf(keyLengthBytes)
    } finally {
      passwordBytes.fill(0)
    }
  }

  fun encryptAesGcm(
    keyBytes: ByteArray,
    plaintext: ByteArray,
    aad: ByteArray? = null,
  ): ByteArray {
    require(keyBytes.size == AES_KEY_BYTES) { "AES-256 key must be 32 bytes." }
    val iv = generateRandomBytes(GCM_IV_BYTES)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
    if (aad != null) {
      cipher.updateAAD(aad)
    }
    val ciphertext = cipher.doFinal(plaintext)
    val result = ByteArray(iv.size + ciphertext.size)
    System.arraycopy(iv, 0, result, 0, iv.size)
    System.arraycopy(ciphertext, 0, result, iv.size, ciphertext.size)
    return result
  }

  fun decryptAesGcm(
    keyBytes: ByteArray,
    ivAndCiphertext: ByteArray,
    aad: ByteArray? = null,
  ): ByteArray {
    require(keyBytes.size == AES_KEY_BYTES) { "AES-256 key must be 32 bytes." }
    require(ivAndCiphertext.size > GCM_IV_BYTES + 16) { "Encrypted payload is incomplete or corrupted." }
    val iv = ivAndCiphertext.copyOfRange(0, GCM_IV_BYTES)
    val ciphertext = ivAndCiphertext.copyOfRange(GCM_IV_BYTES, ivAndCiphertext.size)
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
    if (aad != null) {
      cipher.updateAAD(aad)
    }
    return cipher.doFinal(ciphertext)
  }

  fun encryptField(keyBytes: ByteArray, plaintext: String): String {
    val encrypted = encryptAesGcm(keyBytes, plaintext.toByteArray(Charsets.UTF_8), FIELD_AAD)
    return FIELD_PREFIX_V1 + base64Encode(encrypted)
  }

  fun decryptField(keyBytes: ByteArray, encoded: String): String {
    require(encoded.startsWith(FIELD_PREFIX_V1)) { "Unsupported vault field encoding." }
    val payload = base64Decode(encoded.removePrefix(FIELD_PREFIX_V1))
    val plain = decryptAesGcm(keyBytes, payload, FIELD_AAD)
    return plain.toString(Charsets.UTF_8)
  }

  fun encryptBackupEnvelope(
    plainJson: String,
    keyBytes: ByteArray,
    saltBytes: ByteArray,
    iterations: Int,
    lockType: VaultLockType,
    nowMillis: Long = System.currentTimeMillis(),
    payloadFormat: String = "JSON",
  ): String {
    val encrypted = encryptAesGcm(keyBytes, plainJson.toByteArray(Charsets.UTF_8), BACKUP_AAD)
    val root = JSONObject()
    root.put("format", BACKUP_FORMAT_V1)
    root.put("magic", BACKUP_MAGIC_V1)
    root.put("cipher", "AES-256-GCM")
    root.put("kdf", "PBKDF2-HMAC-SHA256")
    root.put("iterations", iterations)
    root.put("lockType", lockType.name)
    root.put("payloadFormat", payloadFormat.uppercase(Locale.US))
    root.put("saltB64", base64Encode(saltBytes))
    root.put("ciphertextB64", base64Encode(encrypted))
    root.put("exportedAtMillis", nowMillis)
    return root.toString()
  }

  fun isEncryptedBackupEnvelope(rawText: String): Boolean {
    val trimmed = rawText.trim().removePrefix("\uFEFF")
    if (!trimmed.startsWith("{")) return false
    return runCatching {
      val obj = JSONObject(trimmed)
      obj.optString("format") == BACKUP_FORMAT_V1 || obj.optString("magic") == BACKUP_MAGIC_V1
    }.getOrDefault(false)
  }

  fun parseEnvelopeHeader(envelopeJson: String): EncryptedBackupHeader? {
    return runCatching {
      val trimmed = envelopeJson.trim().removePrefix("\uFEFF")
      val obj = JSONObject(trimmed)
      val format = obj.optString("format")
      val magic = obj.optString("magic")
      if (format != BACKUP_FORMAT_V1 && magic != BACKUP_MAGIC_V1) return@runCatching null
      val saltB64 = obj.optString("saltB64")
      val ciphertextB64 = obj.optString("ciphertextB64")
      if (saltB64.isBlank() || ciphertextB64.isBlank()) return@runCatching null
      EncryptedBackupHeader(
        format = format.ifBlank { BACKUP_FORMAT_V1 },
        magic = magic.ifBlank { BACKUP_MAGIC_V1 },
        lockType = VaultLockType.fromRaw(obj.optString("lockType")),
        iterations = obj.optInt("iterations", DEFAULT_KDF_ITERATIONS).coerceAtLeast(1),
        saltB64 = saltB64,
        ciphertextB64 = ciphertextB64,
        exportedAtMillis = obj.optLong("exportedAtMillis", 0L),
        payloadFormat = obj.optString("payloadFormat", "JSON").ifBlank { "JSON" },
      )
    }.getOrNull()
  }

  fun decryptBackupEnvelope(
    envelopeJson: String,
    credential: String,
    overrideLockType: VaultLockType? = null,
  ): Result<String> {
    val header =
      parseEnvelopeHeader(envelopeJson)
        ?: return Result.failure(IllegalArgumentException("Invalid encrypted backup envelope."))
    val effectiveType = overrideLockType ?: header.lockType
    val normalized = normalizeCredential(credential, effectiveType)
    if (normalized.isEmpty()) {
      return Result.failure(IllegalArgumentException("Enter your backup encryption key."))
    }

    val salt =
      runCatching { base64Decode(header.saltB64) }.getOrNull()
        ?: return Result.failure(IllegalArgumentException("Backup salt header is corrupted."))
    val chars = normalized.toCharArray()
    val derivedKey = pbkdf2HmacSha256(chars, salt, header.iterations, AES_KEY_BYTES)
    chars.fill('\u0000')
    return try {
      decryptBackupEnvelopeWithRawKey(envelopeJson, derivedKey)
    } finally {
      derivedKey.fill(0)
    }
  }

  fun decryptBackupEnvelopeWithRawKey(
    envelopeJson: String,
    bekBytes: ByteArray,
  ): Result<String> {
    return runCatching {
      val header =
        parseEnvelopeHeader(envelopeJson)
          ?: throw IllegalArgumentException("Invalid encrypted backup envelope.")
      val encryptedBytes = base64Decode(header.ciphertextB64)
      val plainBytes = decryptAesGcm(bekBytes, encryptedBytes, BACKUP_AAD)
      val plainText = plainBytes.toString(Charsets.UTF_8)
      val trimmed = plainText.trimStart()
      val isValidJson = trimmed.startsWith("{")
      val isValidTabular =
        trimmed.contains('\n') && (trimmed.contains(',') || trimmed.contains('\t'))
      require(isValidJson || isValidTabular) {
        "Decrypted payload does not contain valid backup data."
      }
      plainText
    }
  }

  private fun bytesToHex(bytes: ByteArray): String {
    val hexChars = "0123456789abcdef"
    val sb = StringBuilder(bytes.size * 2)
    for (b in bytes) {
      val v = b.toInt() and 0xFF
      sb.append(hexChars[v ushr 4])
      sb.append(hexChars[v and 0x0F])
    }
    return sb.toString()
  }

  private const val B64_ALPHABET =
    "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

  private val B64_DECODE_TABLE =
    IntArray(256) { -1 }.apply {
      for (i in B64_ALPHABET.indices) {
        this[B64_ALPHABET[i].code] = i
      }
    }

  fun base64Encode(input: ByteArray): String {
    if (input.isEmpty()) return ""
    val out = StringBuilder(((input.size + 2) / 3) * 4)
    var i = 0
    while (i < input.size) {
      val b0 = input[i].toInt() and 0xFF
      val hasB1 = i + 1 < input.size
      val hasB2 = i + 2 < input.size
      val b1 = if (hasB1) input[i + 1].toInt() and 0xFF else 0
      val b2 = if (hasB2) input[i + 2].toInt() and 0xFF else 0

      out.append(B64_ALPHABET[b0 ushr 2])
      out.append(B64_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
      out.append(if (hasB1) B64_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)] else '=')
      out.append(if (hasB2) B64_ALPHABET[b2 and 0x3F] else '=')
      i += 3
    }
    return out.toString()
  }

  fun base64Decode(raw: String): ByteArray {
    val clean = raw.filterNot { it.isWhitespace() }
    if (clean.isEmpty()) return ByteArray(0)
    require(clean.length % 4 == 0) { "Invalid Base64 length" }
    val padding =
      when {
        clean.endsWith("==") -> 2
        clean.endsWith("=") -> 1
        else -> 0
      }
    val outLen = (clean.length / 4) * 3 - padding
    val out = ByteArray(outLen)
    var outIdx = 0
    var i = 0
    while (i < clean.length) {
      val c0 = B64_DECODE_TABLE.getOrElse(clean[i].code) { -1 }
      val c1 = B64_DECODE_TABLE.getOrElse(clean[i + 1].code) { -1 }
      val c2 = if (clean[i + 2] == '=') 0 else B64_DECODE_TABLE.getOrElse(clean[i + 2].code) { -1 }
      val c3 = if (clean[i + 3] == '=') 0 else B64_DECODE_TABLE.getOrElse(clean[i + 3].code) { -1 }
      require(c0 >= 0 && c1 >= 0 && c2 >= 0 && c3 >= 0) { "Invalid Base64 character" }

      val triple = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
      if (outIdx < outLen) out[outIdx++] = ((triple ushr 16) and 0xFF).toByte()
      if (outIdx < outLen) out[outIdx++] = ((triple ushr 8) and 0xFF).toByte()
      if (outIdx < outLen) out[outIdx++] = (triple and 0xFF).toByte()
      i += 4
    }
    return out
  }
}
