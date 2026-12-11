package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.BuildConfig

enum class ChangelogCategory(
  val label: String,
  val icon: ImageVector,
) {
  THEMES("New Themes", Icons.Rounded.Palette),
  EXPERIMENTAL("Hidden Experimental Menu", Icons.Rounded.DeveloperMode),
  ARCHITECTURE("Adaptive UI Architecture", Icons.Rounded.AutoAwesome),
  PERFORMANCE("Performance & Polish", Icons.Rounded.Speed),
}

@Immutable
data class ChangelogHighlight(
  val category: ChangelogCategory,
  val description: String,
)

@Immutable
data class ChangelogEntry(
  val version: String,
  val title: String,
  val badge: String,
  val summary: String,
  val isMajorRelease: Boolean = false,
  val highlights: List<ChangelogHighlight>,
)

object ChangelogCatalog {

  val currentVersion: String
    get() = BuildConfig.VERSION_NAME

  val currentVersionCode: Int
    get() = BuildConfig.VERSION_CODE

  val majorReleaseSummary: String =
    "LedgeX v3.1 delivers stronger offline-first privacy defaults, upgraded Komi Retro typography & Right Side Pill navigation, and streamlined release packaging."

  fun entries(activeVersion: String = currentVersion): List<ChangelogEntry> =
    listOf(
      ChangelogEntry(
        version = activeVersion,
        title = "Offline-First Hardening & Komi Retro Polish",
        badge = "LATEST RELEASE",
        summary = majorReleaseSummary,
        isMajorRelease = true,
        highlights =
          listOf(
            ChangelogHighlight(
              category = ChangelogCategory.PERFORMANCE,
              description =
                "Strengthened privacy defaults: GitHub release checks are strictly opt-in, Android cloud Auto Backup is disabled (allowBackup=false), and all legacy Google Drive dependencies are removed.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.THEMES,
              description =
                "Completed Komi Retro typography with Chakra Petch and IBM Plex Mono fonts, retro-styled controls, and added the horizontal floating Right Pill navigation bar.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.ARCHITECTURE,
              description =
                "Added Portfolio Graph (3×2) widget and gated Interface Themes, Icon Themes, Right Pill navigation, and App Disguise behind secret 4-tap / 7-tap App Version unlock.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.EXPERIMENTAL,
              description =
                "Streamlined versioned APK release naming (LedgeX-v3.1.apk), restored the 7-tap App Version unlock for App Disguise, and added complete open-source documentation.",
            ),
          ),
      ),
      ChangelogEntry(
        version = "3.0",
        title = "Adaptive Multi-Theme Engine & Release Spotlight",
        badge = "MAJOR RELEASE",
        summary =
          "Introducing the Multi-Theme Engine with Windows 11 (Fluent) and Komi (Retro Store) themes, plus sharper UI components and core stability upgrades.",
        highlights =
          listOf(
            ChangelogHighlight(
              category = ChangelogCategory.THEMES,
              description =
                "Added switchable Windows 11 (Fluent) Acrylic and Komi (Retro Store) retro themes with auto-syncing retro launcher icon alongside the default Material 3 theme.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.ARCHITECTURE,
              description =
                "Rebuilt cards, toggles, top bars, navigation styles, chips, buttons, and dialogs with AppCard & LocalDesignTokens to dynamically morph per theme.",
            ),
          ),
      ),
      ChangelogEntry(
        version = "2.9.0",
        title = "Multi-Account Ledger & Regional Exchanges",
        badge = "RELEASE",
        summary =
          "Multi-brokerage account tracking, DSE & CSE market isolation, and country-aware onboarding.",
        highlights =
          listOf(
            ChangelogHighlight(
              category = ChangelogCategory.ARCHITECTURE,
              description =
                "Introduced multi-account fee percentages, strict exchange + symbol isolation, and a searchable Stock Market Terms glossary.",
            ),
          ),
      ),
      ChangelogEntry(
        version = "2.0.0",
        title = "System Widgets & Update Hardening",
        badge = "RELEASE",
        summary =
          "System-themed home screen widgets, unified Activity & Holdings navigation, and hardened GitHub release checks.",
        highlights =
          listOf(
            ChangelogHighlight(
              category = ChangelogCategory.ARCHITECTURE,
              description =
                "Added 1×2 and 2×2 Glance widgets following system light/dark mode and dynamic Material You accents with corner privacy toggles.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.PERFORMANCE,
              description =
                "Added Atom feed fallback for rate-limited GitHub Releases checks plus unified Activity & Holdings search/sort bars.",
            ),
          ),
      ),
      ChangelogEntry(
        version = "1.0.0",
        title = "Initial Offline-First Release",
        badge = "INITIAL",
        summary =
          "Core LedgeX stock portfolio and investment ledger built with Kotlin, Jetpack Compose, and local Room persistence.",
        highlights =
          listOf(
            ChangelogHighlight(
              category = ChangelogCategory.PERFORMANCE,
              description =
                "Offline-first Room database storage for Buy, Sell, Deposit, Withdraw, and Dividend records with P/L analytics and CSV/JSON backup.",
            ),
          ),
      ),
    )
}
