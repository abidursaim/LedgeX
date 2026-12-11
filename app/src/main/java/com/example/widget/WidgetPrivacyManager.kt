package com.example.widget

import android.content.Context

object WidgetPrivacyPolicy {
  const val MASKED_VALUE = "••••••"

  fun shouldRevealValues(
    isGlobalPrivacyEnabled: Boolean,
    isIndividuallyRevealed: Boolean,
  ): Boolean {
    return !isGlobalPrivacyEnabled && isIndividuallyRevealed
  }

  fun maskIfHidden(
    rawValue: String,
    isGlobalPrivacyEnabled: Boolean,
    isIndividuallyRevealed: Boolean,
  ): String {
    return if (shouldRevealValues(isGlobalPrivacyEnabled, isIndividuallyRevealed)) {
      rawValue
    } else {
      MASKED_VALUE
    }
  }
}

object WidgetPrivacyManager {
  const val PREFS_NAME = "ledgex_widget_prefs"
  const val MASKED_VALUE = WidgetPrivacyPolicy.MASKED_VALUE

  private const val KEY_GLOBAL_PRIVACY = "global_privacy_lock"
  private const val KEY_PREFIX_REVEALED = "revealed_"

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun isGlobalPrivacyEnabled(context: Context): Boolean {
    return prefs(context).getBoolean(KEY_GLOBAL_PRIVACY, false)
  }

  fun setGlobalPrivacyEnabled(context: Context, enabled: Boolean) {
    prefs(context).edit().putBoolean(KEY_GLOBAL_PRIVACY, enabled).commit()
  }

  fun isWidgetIndividuallyRevealed(context: Context, appWidgetId: Int): Boolean {
    val p = prefs(context)
    // Default to true so widgets show values immediately upon placement rather than appearing broken/blank.
    return p.getBoolean("$KEY_PREFIX_REVEALED$appWidgetId", true)
  }

  fun isWidgetRevealed(context: Context, appWidgetId: Int): Boolean {
    val p = prefs(context)
    val globalLocked = p.getBoolean(KEY_GLOBAL_PRIVACY, false)
    val individual = p.getBoolean("$KEY_PREFIX_REVEALED$appWidgetId", true)
    return WidgetPrivacyPolicy.shouldRevealValues(globalLocked, individual)
  }

  /**
   * Toggles visibility for a specific widget instance.
   * Returns true if the widget is now revealed, false if masked (or overridden by Global Privacy).
   */
  fun toggleWidgetVisibility(context: Context, appWidgetId: Int): Boolean {
    val p = prefs(context)
    if (p.getBoolean(KEY_GLOBAL_PRIVACY, false)) {
      // Global Privacy Mode overrides individual visibility preferences.
      p.edit().putBoolean("$KEY_PREFIX_REVEALED$appWidgetId", false).commit()
      return false
    }
    // If currently true (default), toggle to false (masked). If false, toggle to true (revealed).
    val current = p.getBoolean("$KEY_PREFIX_REVEALED$appWidgetId", true)
    val nextRevealed = !current
    p.edit().putBoolean("$KEY_PREFIX_REVEALED$appWidgetId", nextRevealed).commit()
    return nextRevealed
  }

  fun clearAllRevealedWidgets(context: Context) {
    val p = prefs(context)
    val editor = p.edit()
    p.all.keys.filter { it.startsWith(KEY_PREFIX_REVEALED) }.forEach { key ->
      editor.remove(key)
    }
    editor.commit()
  }

  fun clearWidgetState(context: Context, appWidgetId: Int) {
    prefs(context).edit().remove("$KEY_PREFIX_REVEALED$appWidgetId").commit()
  }
}
