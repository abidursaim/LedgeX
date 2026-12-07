package com.example.data.backup

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts remote backup secrets (Nextcloud app passwords, WebDAV passwords, bearer tokens)
 * using Android Keystore AES-256-GCM before storing in private SharedPreferences.
 */
class SecureBackupCredentialStore(context: Context) {

  private val prefs =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun saveSecret(secret: String) {
    if (secret.isEmpty()) {
      clearSecret()
      return
    }
    val key = getOrCreateSecretKey()
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, key)
    val iv = cipher.iv
    val encrypted = cipher.doFinal(secret.toByteArray(Charsets.UTF_8))
    val payload =
      Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(encrypted, Base64.NO_WRAP)
    prefs.edit().putString(KEY_REMOTE_SECRET, payload).apply()
  }

  fun readSecret(): String {
    val payload = prefs.getString(KEY_REMOTE_SECRET, null) ?: return ""
    val parts = payload.split(":")
    if (parts.size != 2) return ""
    return try {
      val iv = Base64.decode(parts[0], Base64.NO_WRAP)
      val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
      val key = getOrCreateSecretKey()
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
      String(cipher.doFinal(encrypted), Charsets.UTF_8)
    } catch (_: Exception) {
      ""
    }
  }

  fun hasSecret(): Boolean = !prefs.getString(KEY_REMOTE_SECRET, null).isNullOrBlank()

  fun clearSecret() {
    prefs.edit().remove(KEY_REMOTE_SECRET).apply()
  }

  private fun getOrCreateSecretKey(): SecretKey {
    val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
    val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    if (existing != null) return existing

    val keyGenerator =
      KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
    val spec =
      KeyGenParameterSpec.Builder(
          KEY_ALIAS,
          KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        .build()
    keyGenerator.init(spec)
    return keyGenerator.generateKey()
  }

  private companion object {
    const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    const val KEY_ALIAS = "stockfolio_backup_secret_key"
    const val TRANSFORMATION = "AES/GCM/NoPadding"
    const val PREFS_NAME = "stockfolio_secure_backup"
    const val KEY_REMOTE_SECRET = "remote_secret_v1"
  }
}
