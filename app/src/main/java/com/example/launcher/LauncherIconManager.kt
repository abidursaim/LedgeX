package com.example.launcher

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.example.R

data class LauncherIdentityOption(
  val id: String,
  val title: String,
  val subtitle: String,
  val launcherLabel: String,
  val aliasClassName: String,
  @DrawableRes val foregroundRes: Int,
  @DrawableRes val backgroundRes: Int?,
  val isDisguise: Boolean,
)

object LauncherIconManager {

  const val DEFAULT_ID = "default"

  val stockIconOptions: List<LauncherIdentityOption> =
    listOf(
      LauncherIdentityOption(
        id = DEFAULT_ID,
        title = "LedgeX Light",
        subtitle = "Default",
        launcherLabel = "LedgeX",
        aliasClassName = "com.example.LedgeXDefaultAlias",
        foregroundRes = R.drawable.ledgex_logo_light_mark,
        backgroundRes = R.drawable.ic_launcher_background_light,
        isDisguise = false,
      ),
      LauncherIdentityOption(
        id = "dark_logo",
        title = "LedgeX Dark",
        subtitle = "Midnight",
        launcherLabel = "LedgeX",
        aliasClassName = "com.example.LedgeXDarkAlias",
        foregroundRes = R.drawable.ledgex_logo_dark_mark,
        backgroundRes = R.drawable.ic_launcher_background_dark,
        isDisguise = false,
      ),
      LauncherIdentityOption(
        id = "candlestick",
        title = "Candlestick",
        subtitle = "Market Pro",
        launcherLabel = "LedgeX",
        aliasClassName = "com.example.LedgeXCandlestickAlias",
        foregroundRes = R.drawable.ic_fg_candlestick,
        backgroundRes = R.drawable.ic_bg_candlestick,
        isDisguise = false,
      ),
      LauncherIdentityOption(
        id = "bull_surge",
        title = "Bull Surge",
        subtitle = "Momentum",
        launcherLabel = "LedgeX",
        aliasClassName = "com.example.LedgeXBullSurgeAlias",
        foregroundRes = R.drawable.ic_fg_bull_surge,
        backgroundRes = R.drawable.ic_bg_bull_surge,
        isDisguise = false,
      ),
      LauncherIdentityOption(
        id = "rocket_growth",
        title = "Breakout",
        subtitle = "Growth",
        launcherLabel = "LedgeX",
        aliasClassName = "com.example.LedgeXRocketAlias",
        foregroundRes = R.drawable.ic_fg_rocket_growth,
        backgroundRes = R.drawable.ic_bg_rocket_growth,
        isDisguise = false,
      ),
      LauncherIdentityOption(
        id = "vault_shield",
        title = "Vault Shield",
        subtitle = "Wealth Guard",
        launcherLabel = "LedgeX",
        aliasClassName = "com.example.LedgeXVaultAlias",
        foregroundRes = R.drawable.ic_fg_vault,
        backgroundRes = R.drawable.ic_bg_vault,
        isDisguise = false,
      ),
      LauncherIdentityOption(
        id = "komi_retro",
        title = "Komi Retro",
        subtitle = "16-Bit Arcade",
        launcherLabel = "LedgeX",
        aliasClassName = "com.example.LedgeXKomiRetroAlias",
        foregroundRes = R.drawable.ic_retro_launcher_logo,
        backgroundRes = null,
        isDisguise = false,
      ),
    )

  val disguiseOptions: List<LauncherIdentityOption> =
    listOf(
      LauncherIdentityOption(
        id = "disguise_calc",
        title = "CalcPro",
        subtitle = "Calculator Utility",
        launcherLabel = "CalcPro",
        aliasClassName = "com.example.DisguiseCalcAlias",
        foregroundRes = R.drawable.ic_fg_disguise_calc,
        backgroundRes = R.drawable.ic_bg_disguise_calc,
        isDisguise = true,
      ),
      LauncherIdentityOption(
        id = "disguise_notes",
        title = "QuickNotes",
        subtitle = "Notes & Lists",
        launcherLabel = "QuickNotes",
        aliasClassName = "com.example.DisguiseNotesAlias",
        foregroundRes = R.drawable.ic_fg_disguise_notes,
        backgroundRes = R.drawable.ic_bg_disguise_notes,
        isDisguise = true,
      ),
      LauncherIdentityOption(
        id = "disguise_weather",
        title = "SkyCast",
        subtitle = "Weather Radar",
        launcherLabel = "SkyCast",
        aliasClassName = "com.example.DisguiseWeatherAlias",
        foregroundRes = R.drawable.ic_fg_disguise_weather,
        backgroundRes = R.drawable.ic_bg_disguise_weather,
        isDisguise = true,
      ),
      LauncherIdentityOption(
        id = "disguise_steps",
        title = "StepTrack",
        subtitle = "Daily Activity",
        launcherLabel = "StepTrack",
        aliasClassName = "com.example.DisguiseStepsAlias",
        foregroundRes = R.drawable.ic_fg_disguise_steps,
        backgroundRes = R.drawable.ic_bg_disguise_steps,
        isDisguise = true,
      ),
    )

  val allOptions: List<LauncherIdentityOption> = stockIconOptions + disguiseOptions

  fun normalizePresetId(rawId: String?): String {
    return when (rawId?.trim()?.lowercase()) {
      null, "", "default", "light", "light_logo", "ledgex_light" -> DEFAULT_ID
      "dark", "dark_logo", "ledgex_dark" -> "dark_logo"
      "bull", "bull_surge" -> "bull_surge"
      "rocket", "rocket_growth" -> "rocket_growth"
      "star", "vault", "vault_shield" -> "vault_shield"
      "candlestick" -> "candlestick"
      "komi", "retro", "komi_retro" -> "komi_retro"
      "disguise_calc" -> "disguise_calc"
      "disguise_notes" -> "disguise_notes"
      "disguise_weather" -> "disguise_weather"
      "disguise_steps" -> "disguise_steps"
      else -> DEFAULT_ID
    }
  }

  fun findOption(rawId: String?): LauncherIdentityOption {
    val normalized = normalizePresetId(rawId)
    return allOptions.firstOrNull { it.id == normalized } ?: stockIconOptions.first()
  }

  fun applyIdentity(context: Context, rawId: String?): LauncherIdentityOption {
    val target = findOption(rawId)
    val pm = context.packageManager
    val pkg = context.packageName

    // Enable the selected alias FIRST so the launcher never transiently sees zero entries.
    val targetComponent = ComponentName(pkg, target.aliasClassName)
    pm.setComponentEnabledSetting(
      targetComponent,
      PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
      PackageManager.DONT_KILL_APP,
    )

    // Disable all other launcher aliases so only a single launcher icon ever appears.
    allOptions.forEach { option ->
      if (option.aliasClassName != target.aliasClassName) {
        val comp = ComponentName(pkg, option.aliasClassName)
        val currentState = pm.getComponentEnabledSetting(comp)
        if (currentState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
          pm.setComponentEnabledSetting(
            comp,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
          )
        }
      }
    }

    return target
  }

  fun currentActiveIdentity(context: Context): LauncherIdentityOption {
    val pm = context.packageManager
    val pkg = context.packageName
    allOptions.forEach { option ->
      val comp = ComponentName(pkg, option.aliasClassName)
      val state = pm.getComponentEnabledSetting(comp)
      if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
        return option
      }
    }
    val prefs = context.getSharedPreferences("ledgex_prefs", Context.MODE_PRIVATE)
    return findOption(prefs.getString("custom_launcher_icon", DEFAULT_ID))
  }
}
