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
    "Introducing the Multi-Theme Engine with Windows 11 (Fluent) and Komi (Retro Store) themes, plus sharper UI components and core stability upgrades."

  fun entries(activeVersion: String = currentVersion): List<ChangelogEntry> =
    listOf(
      ChangelogEntry(
        version = activeVersion,
        title = "Adaptive Multi-Theme Engine & Release Spotlight",
        badge = "MAJOR RELEASE",
        summary = majorReleaseSummary,
        isMajorRelease = true,
        highlights =
          listOf(
            ChangelogHighlight(
              category = ChangelogCategory.THEMES,
              description =
                "Added switchable Windows 11 (Fluent) Acrylic and Komi (Retro Store) pixel-font retro themes with auto-syncing retro launcher icon alongside the default Material 3 theme.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.EXPERIMENTAL,
              description =
                "Added a 7-tap developer-style unlock on the About App Version row to reveal Experimental UI Themes.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.ARCHITECTURE,
              description =
                "Rebuilt cards, toggles, top bars, docked bar / centered floating pill navigation, chips, buttons, and dialogs with AppCard & LocalDesignTokens to dynamically morph shapes, borders, ripples, and typography per theme.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.PERFORMANCE,
              description =
                "Added the Major Release Spotlight & Full Changelog viewer in Settings -> About, cleaner collapsed Settings sections on startup, and refined contrast across every screen.",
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
