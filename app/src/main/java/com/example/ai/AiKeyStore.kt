package com.example.ai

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
 * Encrypts user-supplied AI provider API keys (OpenRouter, Gemini, OpenAI, Claude, Custom)
 * using Android Keystore AES-256-GCM before storing in private SharedPreferences.
 */
object AiKeyStore {

  private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
  private const val KEY_ALIAS = "ledgex_ai_provider_key_v1"
  private const val TRANSFORMATION = "AES/GCM/NoPadding"
  private const val PREFS_NAME = "ledgex_ai_secure_keys"
  private const val KEY_PREFIX = "ai_key_"

  fun saveApiKey(context: Context, providerId: String, apiKey: String) {
    val cleanId = providerId.trim()
    if (cleanId.isEmpty()) return
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val cleanKey = apiKey.trim()
    if (cleanKey.isEmpty()) {
      prefs.edit().remove("$KEY_PREFIX$cleanId").apply()
      return
    }
    val key = getOrCreateSecretKey()
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, key)
    val iv = cipher.iv
    val encrypted = cipher.doFinal(cleanKey.toByteArray(Charsets.UTF_8))
    val payload =
      Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(encrypted, Base64.NO_WRAP)
    prefs.edit().putString("$KEY_PREFIX$cleanId", payload).apply()
  }

  fun readApiKey(context: Context, providerId: String): String {
    val cleanId = providerId.trim()
    if (cleanId.isEmpty()) return ""
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val payload = prefs.getString("$KEY_PREFIX$cleanId", null) ?: return ""
    val parts = payload.split(":")
    if (parts.size != 2) return ""
    return runCatching {
      val iv = Base64.decode(parts[0], Base64.NO_WRAP)
      val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
      val key = getOrCreateSecretKey()
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
      String(cipher.doFinal(encrypted), Charsets.UTF_8)
    }.getOrDefault("")
  }

  fun hasApiKey(context: Context, providerId: String): Boolean {
    val cleanId = providerId.trim()
    if (cleanId.isEmpty()) return false
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return !prefs.getString("$KEY_PREFIX$cleanId", null).isNullOrBlank()
  }

  fun deleteApiKey(context: Context, providerId: String) {
    val cleanId = providerId.trim()
    if (cleanId.isEmpty()) return
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .remove("$KEY_PREFIX$cleanId")
      .apply()
  }

  fun maskApiKey(apiKey: String): String {
    val clean = apiKey.trim()
    if (clean.isEmpty()) return "Not set"
    if (clean.length <= 8) return "••••" + clean.takeLast(2)
    return "${clean.take(4)}••••${clean.takeLast(4)}"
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
}
