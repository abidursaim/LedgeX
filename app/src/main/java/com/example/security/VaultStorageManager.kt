package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object VaultStorageManager {
  private const val PREFS_NAME = "ledgex_vault_prefs"

  // Backup-only encryption preferences (set once, unlocks silent encrypted exports)
  private const val PREF_BACKUP_KEY_ENABLED = "backup_key_enabled"
  private const val PREF_BACKUP_LOCK_TYPE = "backup_lock_type"
  private const val PREF_BACKUP_SALT = "backup_salt_b64"
  private const val PREF_KDF_ITERATIONS = "kdf_iterations"
  private const val PREF_BACKUP_KEYSTORE_BUNDLE = "backup_keystore_wrapped_bek_b64"

  // Legacy v4.0 vault DB keys (kept solely to migrate/unseal existing Room rows on upgrade)
  private const val PREF_VAULT_ENABLED = "vault_enabled"
  private const val PREF_LOCK_TYPE = "vault_lock_type"
  private const val PREF_VAULT_SALT = "vault_salt_b64"
  private const val PREF_WRAPPED_DEK = "wrapped_dek_b64"
  private const val PREF_WRAPPED_BEK = "wrapped_bek_b64"
  private const val PREF_BIOMETRIC_QUICK_UNLOCK = "biometric_quick_unlock"
  private const val PREF_KEYSTORE_BUNDLE = "keystore_wrapped_bundle_b64"

  private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
  private const val KEYSTORE_ALIAS_BACKUP = "ledgex_backup_keystore_master"
  private const val KEYSTORE_ALIAS_LEGACY = "ledgex_vault_keystore_master"
  private const val TRANSFORMATION = "AES/GCM/NoPadding"
  private const val KEY_BYTES = 32
  private const val SALT_BYTES = 16

  private val DEK_WRAP_AAD = "ledgex.vault.dek.wrap.v1".toByteArray(Charsets.UTF_8)
  private val BEK_WRAP_AAD = "ledgex.vault.bek.wrap.v1".toByteArray(Charsets.UTF_8)
  private val BACKUP_BUNDLE_AAD = "ledgex.backup.bek.keystore.v2".toByteArray(Charsets.UTF_8)
  private val LEGACY_BUNDLE_AAD = "ledgex.vault.biometric.bundle.v1".toByteArray(Charsets.UTF_8)

  private val lock = Any()
  @Volatile private var cachedBekBytes: ByteArray? = null
  @Volatile private var legacyDekBytes: ByteArray? = null

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun isBackupKeyConfigured(context: Context): Boolean {
    val p = prefs(context)
    return p.getBoolean(PREF_BACKUP_KEY_ENABLED, false) &&
      !p.getString(PREF_BACKUP_KEYSTORE_BUNDLE, null).isNullOrBlank()
  }

  fun getBackupLockType(context: Context): VaultLockType {
    val p = prefs(context)
    val raw = p.getString(PREF_BACKUP_LOCK_TYPE, null) ?: p.getString(PREF_LOCK_TYPE, null)
    return VaultLockType.fromRaw(raw)
  }

  fun setupOrRotateBackupKey(
    context: Context,
    lockType: VaultLockType,
    rawCredential: String,
  ): Result<Unit> {
    val validationError = VaultCryptoEngine.validateCredential(rawCredential, lockType)
    if (validationError != null) {
      return Result.failure(IllegalArgumentException(validationError))
    }
    val normalized = VaultCryptoEngine.normalizeCredential(rawCredential, lockType)
    val chars = normalized.toCharArray()

    return synchronized(lock) {
      try {
        val backupSalt = VaultCryptoEngine.generateRandomBytes(SALT_BYTES)
        val iterations = VaultCryptoEngine.DEFAULT_KDF_ITERATIONS
        val newBek = VaultCryptoEngine.pbkdf2HmacSha256(chars, backupSalt, iterations, KEY_BYTES)
        val wrappedBek = wrapWithKeystore(KEYSTORE_ALIAS_BACKUP, newBek, BACKUP_BUNDLE_AAD)

        val saved =
          prefs(context)
            .edit()
            .putBoolean(PREF_BACKUP_KEY_ENABLED, true)
            .putString(PREF_BACKUP_LOCK_TYPE, lockType.name)
            .putString(PREF_BACKUP_SALT, VaultCryptoEngine.base64Encode(backupSalt))
            .putInt(PREF_KDF_ITERATIONS, iterations)
            .putString(PREF_BACKUP_KEYSTORE_BUNDLE, wrappedBek)
            .commit()

        if (!saved) {
          newBek.fill(0)
          return@synchronized Result.failure(
            IllegalStateException("Unable to persist backup encryption metadata.")
          )
        }

        cachedBekBytes?.fill(0)
        cachedBekBytes = newBek
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(e)
      } finally {
        chars.fill('\u0000')
      }
    }
  }

  fun encryptBackupPayloadIfConfigured(
    context: Context,
    plainText: String,
    payloadFormat: String = "JSON",
  ): String {
    if (!isBackupKeyConfigured(context)) return plainText
    val bek = loadOrUnwrapBackupKey(context)
      ?: throw IllegalStateException(
        "Backup encryption key could not be loaded from Android Keystore. Re-enter your backup key in Backup & Cloud Sync."
      )
    return try {
      val p = prefs(context)
      val backupSalt = VaultCryptoEngine.base64Decode(p.getString(PREF_BACKUP_SALT, "") ?: "")
      val iterations = p.getInt(PREF_KDF_ITERATIONS, VaultCryptoEngine.DEFAULT_KDF_ITERATIONS)
      val lockType = getBackupLockType(context)
      VaultCryptoEngine.encryptBackupEnvelope(
        plainJson = plainText,
        keyBytes = bek,
        saltBytes = backupSalt,
        iterations = iterations,
        lockType = lockType,
        payloadFormat = payloadFormat,
      )
    } finally {
      bek.fill(0)
    }
  }

  private fun loadOrUnwrapBackupKey(context: Context): ByteArray? {
    return synchronized(lock) {
      cachedBekBytes?.let { return@synchronized it.copyOf() }
      val payload = prefs(context).getString(PREF_BACKUP_KEYSTORE_BUNDLE, null)
        ?: return@synchronized null
      runCatching {
        val unwrapped = unwrapWithKeystore(KEYSTORE_ALIAS_BACKUP, payload, BACKUP_BUNDLE_AAD)
        require(unwrapped.size == KEY_BYTES) { "Invalid backup key size." }
        cachedBekBytes = unwrapped.copyOf()
        unwrapped
      }.getOrNull()
    }
  }

  // =========================================================================
  // Legacy v4.0 Room DB Migration Helpers (transparently unseal & migrate)
  // =========================================================================

  fun hasLegacyVaultDb(context: Context): Boolean {
    val p = prefs(context)
    return p.getBoolean(PREF_VAULT_ENABLED, false) &&
      !p.getString(PREF_WRAPPED_DEK, null).isNullOrBlank()
  }

  fun tryAutoUnsealLegacyDb(context: Context): Boolean {
    if (!hasLegacyVaultDb(context)) return false
    return synchronized(lock) {
      if (legacyDekBytes != null) return@synchronized true
      val p = prefs(context)
      val payload = p.getString(PREF_KEYSTORE_BUNDLE, null) ?: return@synchronized false
      runCatching {
        val bundle = unwrapWithKeystore(KEYSTORE_ALIAS_LEGACY, payload, LEGACY_BUNDLE_AAD)
        require(bundle.size == KEY_BYTES * 2)
        val dek = bundle.copyOfRange(0, KEY_BYTES)
        val bek = bundle.copyOfRange(KEY_BYTES, KEY_BYTES * 2)
        bundle.fill(0)
        legacyDekBytes = dek

        // Also promote legacy backup key into standalone backup key config if none exists yet
        if (!isBackupKeyConfigured(context)) {
          val lockType = VaultLockType.fromRaw(p.getString(PREF_LOCK_TYPE, null))
          val backupSalt = p.getString(PREF_BACKUP_SALT, "") ?: ""
          val iterations = p.getInt(PREF_KDF_ITERATIONS, VaultCryptoEngine.DEFAULT_KDF_ITERATIONS)
          val wrappedBek = wrapWithKeystore(KEYSTORE_ALIAS_BACKUP, bek, BACKUP_BUNDLE_AAD)
          p.edit()
            .putBoolean(PREF_BACKUP_KEY_ENABLED, true)
            .putString(PREF_BACKUP_LOCK_TYPE, lockType.name)
            .putString(PREF_BACKUP_SALT, backupSalt)
            .putInt(PREF_KDF_ITERATIONS, iterations)
            .putString(PREF_BACKUP_KEYSTORE_BUNDLE, wrappedBek)
            .commit()
          cachedBekBytes?.fill(0)
          cachedBekBytes = bek
        } else {
          bek.fill(0)
        }
        true
      }.getOrDefault(false)
    }
  }

  fun unlockLegacyVaultOnce(
    context: Context,
    rawCredential: String,
    overrideLockType: VaultLockType? = null,
  ): Result<Unit> {
    if (!hasLegacyVaultDb(context)) return Result.success(Unit)
    val p = prefs(context)
    val lockType = overrideLockType ?: VaultLockType.fromRaw(p.getString(PREF_LOCK_TYPE, null))
    val normalized = VaultCryptoEngine.normalizeCredential(rawCredential, lockType)
    if (normalized.isEmpty()) {
      return Result.failure(IllegalArgumentException("Enter your ${lockType.label}."))
    }
    val chars = normalized.toCharArray()
    var kek: ByteArray? = null
    return synchronized(lock) {
      try {
        val vaultSalt = VaultCryptoEngine.base64Decode(p.getString(PREF_VAULT_SALT, "") ?: "")
        val backupSaltB64 = p.getString(PREF_BACKUP_SALT, "") ?: ""
        val backupSalt = VaultCryptoEngine.base64Decode(backupSaltB64)
        val iterations = p.getInt(PREF_KDF_ITERATIONS, VaultCryptoEngine.DEFAULT_KDF_ITERATIONS)
        val wrappedDek = VaultCryptoEngine.base64Decode(p.getString(PREF_WRAPPED_DEK, "") ?: "")
        val wrappedBekRaw = p.getString(PREF_WRAPPED_BEK, null)

        kek = VaultCryptoEngine.pbkdf2HmacSha256(chars, vaultSalt, iterations, KEY_BYTES)
        val unwrappedDek =
          try {
            VaultCryptoEngine.decryptAesGcm(kek, wrappedDek, DEK_WRAP_AAD)
          } catch (_: Exception) {
            return@synchronized Result.failure(
              IllegalArgumentException("Incorrect ${lockType.label}. Please check and try again.")
            )
          }

        val unwrappedBek =
          if (!wrappedBekRaw.isNullOrBlank()) {
            runCatching {
              VaultCryptoEngine.decryptAesGcm(
                kek,
                VaultCryptoEngine.base64Decode(wrappedBekRaw),
                BEK_WRAP_AAD,
              )
            }.getOrElse {
              VaultCryptoEngine.pbkdf2HmacSha256(chars, backupSalt, iterations, KEY_BYTES)
            }
          } else {
            VaultCryptoEngine.pbkdf2HmacSha256(chars, backupSalt, iterations, KEY_BYTES)
          }

        legacyDekBytes?.fill(0)
        legacyDekBytes = unwrappedDek

        if (!isBackupKeyConfigured(context)) {
          val wrappedBek = wrapWithKeystore(KEYSTORE_ALIAS_BACKUP, unwrappedBek, BACKUP_BUNDLE_AAD)
          p.edit()
            .putBoolean(PREF_BACKUP_KEY_ENABLED, true)
            .putString(PREF_BACKUP_LOCK_TYPE, lockType.name)
            .putString(PREF_BACKUP_SALT, backupSaltB64)
            .putInt(PREF_KDF_ITERATIONS, iterations)
            .putString(PREF_BACKUP_KEYSTORE_BUNDLE, wrappedBek)
            .commit()
          cachedBekBytes?.fill(0)
          cachedBekBytes = unwrappedBek
        } else {
          unwrappedBek.fill(0)
        }
        Result.success(Unit)
      } catch (e: Exception) {
        Result.failure(IllegalArgumentException(e.localizedMessage ?: "Unable to verify credential."))
      } finally {
        chars.fill('\u0000')
        kek?.fill(0)
      }
    }
  }

  fun canUnsealLegacyRows(): Boolean = synchronized(lock) { legacyDekBytes != null }

  fun unsealLegacyString(encodedOrPlain: String): String {
    if (!encodedOrPlain.startsWith(VaultCryptoEngine.FIELD_PREFIX_V1)) {
      return encodedOrPlain
    }
    val key = synchronized(lock) { legacyDekBytes?.copyOf() }
      ?: return encodedOrPlain
    return try {
      VaultCryptoEngine.decryptField(key, encodedOrPlain)
    } catch (_: Exception) {
      encodedOrPlain
    } finally {
      key.fill(0)
    }
  }

  fun clearLegacyVaultMetadata(context: Context) {
    synchronized(lock) {
      legacyDekBytes?.fill(0)
      legacyDekBytes = null
      prefs(context)
        .edit()
        .putBoolean(PREF_VAULT_ENABLED, false)
        .remove(PREF_WRAPPED_DEK)
        .remove(PREF_WRAPPED_BEK)
        .remove(PREF_VAULT_SALT)
        .remove(PREF_LOCK_TYPE)
        .remove(PREF_BIOMETRIC_QUICK_UNLOCK)
        .remove(PREF_KEYSTORE_BUNDLE)
        .commit()
      runCatching {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        if (ks.containsAlias(KEYSTORE_ALIAS_LEGACY)) {
          ks.deleteEntry(KEYSTORE_ALIAS_LEGACY)
        }
      }
    }
  }

  private fun wrapWithKeystore(alias: String, plain: ByteArray, aad: ByteArray): String {
    val ksKey = getOrCreateKeystoreSecretKey(alias)
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, ksKey)
    cipher.updateAAD(aad)
    val iv = cipher.iv
    val encrypted = cipher.doFinal(plain)
    return VaultCryptoEngine.base64Encode(iv) + ":" + VaultCryptoEngine.base64Encode(encrypted)
  }

  private fun unwrapWithKeystore(alias: String, payload: String, aad: ByteArray): ByteArray {
    val parts = payload.split(":")
    require(parts.size == 2) { "Keystore payload invalid." }
    val iv = VaultCryptoEngine.base64Decode(parts[0])
    val encrypted = VaultCryptoEngine.base64Decode(parts[1])
    val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
    val secretKey =
      ks.getKey(alias, null) as? SecretKey
        ?: throw IllegalStateException("Android Keystore key missing.")
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
    cipher.updateAAD(aad)
    return cipher.doFinal(encrypted)
  }

  private fun getOrCreateKeystoreSecretKey(alias: String): SecretKey {
    val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
    val existing = ks.getKey(alias, null) as? SecretKey
    if (existing != null) return existing

    val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
    val spec =
      KeyGenParameterSpec.Builder(
          alias,
          KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    keyGen.init(spec)
    return keyGen.generateKey()
  }
}
