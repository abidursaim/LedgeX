package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.EnhancedEncryption
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.BuildConfig

enum class ChangelogCategory(
  val label: String,
  val icon: ImageVector,
) {
  SECURITY("Zero-Knowledge Encryption Vault", Icons.Rounded.EnhancedEncryption),
  UNIQUENESS("Why LedgeX Stands Apart", Icons.Rounded.Verified),
  THEMES("New Themes & Dynamic Icon", Icons.Rounded.Palette),
  EXPERIMENTAL("Hidden Experimental Menu", Icons.Rounded.DeveloperMode),
  ARCHITECTURE("Adaptive UI & Updater", Icons.Rounded.AutoAwesome),
  PERFORMANCE("Performance & CI Pipeline", Icons.Rounded.Speed),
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
  val isMinorRelease: Boolean = false,
  val highlights: List<ChangelogHighlight>,
)

object ChangelogCatalog {

  val currentVersion: String
    get() = BuildConfig.VERSION_NAME

  val currentVersionCode: Int
    get() = BuildConfig.VERSION_CODE

  val majorReleaseSummary: String =
    "LedgeX v4.3 adds live DSE market data fetching with a fallback cache chain, a 6-step pre-filter & BRAC EPL commission-aware prompt, OpenRouter 'openrouter/free' auto-retries, step-by-step progress & market status badges, full Daily Brief sync parity, and exact Light/Dark LX launcher icons."

  fun entries(activeVersion: String = currentVersion): List<ChangelogEntry> =
    listOf(
      ChangelogEntry(
        version = activeVersion,
        title = "Live DSE Advisor, Sync Parity & Exact LX Icons",
        badge = "MINOR RELEASE",
        summary = majorReleaseSummary,
        isMinorRelease = true,
        highlights =
          listOf(
            ChangelogHighlight(
              category = ChangelogCategory.ARCHITECTURE,
              description =
                "Added live DSE share-price fetching (Direct → proxy → AllOrigins → timestamped local cache) with a 6-step pre-filter sending only top 20 liquid candidates, top 5 gainers/losers, and live holdings with net P/L after ~0.70% BRAC EPL round-trip commission.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.UNIQUENESS,
              description =
                "Enforced strict DSE & BRAC EPL advisor rules (Sun–Thu trading hours, T+2 / T+3 settlement, exact pick counts 3/5/7, structured HOLD / TAKE PARTIAL PROFIT / TRIM / EXIT / STOP-LOSS ALERT labels) and switched OpenRouter default to 'openrouter/free' with 2 automatic retries on 429 or empty responses.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.SECURITY,
              description =
                "Synced Daily Brief notifications now match the primary AI Advisor report — displaying all suggested buys, sell/alert and HOLD positions, DSE Closed / Cached indicators, buy/alert summary counts, and BRAC EPL order-book depth reminders.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.THEMES,
              description =
                "Added 3-step live analysis progress with market closed/cached badges, plus exact unmodified Light (default) and Dark LX launcher icons scaled cleanly inside the adaptive icon safe zone.",
            ),
          ),
      ),
      ChangelogEntry(
        version = "4.2",
        title = "Multi-Provider AI Advisor & Daily Brief Sync",
        badge = "RELEASE",
        summary =
          "LedgeX v4.2 introduces a dedicated Multi-Provider AI Market Advisor (OpenRouter free models, Gemini, OpenAI, Claude & custom APIs) with parallel comparison & consensus, Daily Brief syncing with direct deep-links, automatic GitHub APK download updates, and full adaptive UI polish.",
        highlights =
          listOf(
            ChangelogHighlight(
              category = ChangelogCategory.ARCHITECTURE,
              description =
                "Added a dedicated AI Advisor tab with 3-step guided setup (Provider → Strategy → Insights) supporting OpenRouter ':free' models, Google Gemini, OpenAI, Anthropic Claude, and custom OpenAI-compatible APIs (Groq, DeepSeek, Ollama, LM Studio) with API keys encrypted on-device in Android Keystore.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.UNIQUENESS,
              description =
                "Run multiple AI providers in parallel to compare buy ideas and sell/trim alerts side-by-side with a Multi-AI Consensus banner, 90-day holding history analysis, quick Buy/Sell logging, sorting/filtering tabs (Overview, Buys, Holdings, History), and up to 10 saved reports.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.SECURITY,
              description =
                "Added an always-visible Sync advice with Daily Brief toggle on the AI Advisor page (removing the duplicate Settings button) so daily notifications include multi-AI consensus and an 'Open AI Advisor' shortcut, with zero developer relay servers.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.PERFORMANCE,
              description =
                "Added opt-in automatic GitHub APK download updates with signing compatibility fixes, plus unified adaptive corner roundness across Material 3, Fluent 2, and Komi Retro, clean word-wrap guards, 16dp/8dp spacing, price-range validation, and reactive background sync.",
            ),
          ),
      ),
      ChangelogEntry(
        version = "4.1",
        title = "LX Purple Theme, Backup-Only Vault & Key Grids",
        badge = "RELEASE",
        summary =
          "LedgeX v4.1 brings an LX Purple default opening theme matching the indigo-violet-gold emblem, Backup-Only AES-256-GCM encryption (separate from Biometric App Lock), Seedvault-style 12-box & WhatsApp-style 64-char key UIs, an opt-in Screen Capture Shield, and fixed system Light/Dark LX icon switching.",
        highlights =
          listOf(
            ChangelogHighlight(
              category = ChangelogCategory.THEMES,
              description =
                "Switched the default opening theme from Emerald to LX Purple (#7129E6 / #2D258C / #ECD074 gold) across onboarding, splash screen, lock overlay, widgets, and Material 3 surfaces, alongside fixed Day/Night LX launcher icon switching (mipmap-night-anydpi-v26) with Material You home-screen-only theming.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.SECURITY,
              description =
                "Separated Backup Encryption from Biometric App Lock: backup encryption now seals strictly exported backup files (JSON, CSV, TSV, ZIP, scheduled folder & Nextcloud/WebDAV syncs) with zero plaintext leakage. Set your key once—exports encrypt automatically and restores prompt once.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.SECURITY,
              description =
                "Built Seedvault-style 12-box numbered recovery phrase entry (with autocomplete chips & clipboard distribution) and WhatsApp-style 4×4 (16×4-char) 64-character hex key entry, plus moved FLAG_SECURE into an opt-in Screen Capture Shield toggle so virtual displays never blank out.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.PERFORMANCE,
              description =
                "Hardened API 33+ POST_NOTIFICATIONS runtime permission guards, standardized Locale.US decimal formatting in quick-fill cash chips & analytics, eliminated Kotlin/Lint warnings, and verified encrypted round-trips & Purple theme tokens in unit tests.",
            ),
          ),
      ),
      ChangelogEntry(
        version = "4.0",
        title = "Zero-Knowledge Encryption Vault & One-Tap Updater",
        badge = "MAJOR RELEASE",
        summary =
          "LedgeX v4.0 introduces Zero-Knowledge AES-256-GCM Vault encryption for local databases and backups (Passcode, 12-Word Phrase, or 64-Char Key), a one-tap signed GitHub self-updater, and automated CI release artifacts.",
        isMajorRelease = true,
        highlights =
          listOf(
            ChangelogHighlight(
              category = ChangelogCategory.SECURITY,
              description =
                "Added AES-256-GCM encryption across Room database records, brokerage accounts, settings, and live quotes (LXV1 sealing + column scrubbing) plus encrypted JSON/ZIP/Auto-Backup/WebDAV envelopes (LXENC1).",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.SECURITY,
              description =
                "Choose a Passcode/Passphrase, Proton-style 12-Word Phrase, or WhatsApp-style 64-Char Hex Key derived via RFC 8018 PBKDF2-HMAC-SHA256 (60,000 iterations) with optional AndroidKeyStore Biometric Quick-Unlock and automatic widget/session locking.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.ARCHITECTURE,
              description =
                "Added consistent release signing plus a one-tap Update Now downloader, signature check, and Android installer handoff in Settings → About, alongside fixed GitHub Actions APK artifact uploads.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.UNIQUENESS,
              description =
                "Unlike cloud-account or plaintext SQLite trackers (Yahoo Finance, Delta, DivTracker, Snowball), LedgeX gives you zero telemetry, client-side AES-256 vault & backup encryption, strict DSE/CSE/NASDAQ/NYSE board isolation, three adaptive themes (Material 3, WinUI 3 Fluent, Komi Retro), masked Line/Bar widgets, and stealth disguise.",
            ),
          ),
      ),
      ChangelogEntry(
        version = "3.2",
        title = "WinUI 3 Fluent 2, Line & Bar Charts & Widget Sync",
        badge = "RELEASE",
        summary =
          "LedgeX v3.2 brings authentic Windows 11 (Fluent 2 / WinUI 3) styling, Line & Bar equity charts with legends, instant multi-theme widget sync, and solid floating navigation bars.",
        highlights =
          listOf(
            ChangelogHighlight(
              category = ChangelogCategory.THEMES,
              description =
                "Rebuilt the Windows 11 Fluent theme to strict WinUI 3 / Fluent 2 specs: neutral Mica surfaces, #0067C0/#4CC2FF accents, 1dp hairline borders with dual-layer shadows, frosted floating navbar indicators, bottom-accented search fields, and monochrome icon plates.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.ARCHITECTURE,
              description =
                "Fixed the 3×2 Portfolio Graph widget, added Line & Bar chart modes with an Equity vs. Deposits color legend across charts and widgets, and enabled automatic widget theme synchronization across Material 3, Fluent, and Komi Retro.",
            ),
            ChangelogHighlight(
              category = ChangelogCategory.PERFORMANCE,
              description =
                "Made floating pill navigation bars opaque with zero text bleed-through, anchored the Add Record button above Right Pill & Center Pill navbars until auto-hidden on scroll, and fixed offline JVM unit tests.",
            ),
          ),
      ),
      ChangelogEntry(
        version = "3.1",
        title = "Offline-First Hardening & Komi Retro Polish",
        badge = "RELEASE",
        summary =
          "LedgeX v3.1 delivers stronger offline-first privacy defaults, upgraded Komi Retro typography & Right Side Pill navigation, and streamlined release packaging.",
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
