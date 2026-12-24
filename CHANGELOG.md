# Changelog

All notable releases of **LedgeX** are documented in this file.

## [4.3] (Build 11) — Minor Release

### Live DSE Market Data & Pre-Filtered AI Pipeline
- **Live DSE Fetching with Fallback Chain**: Before running DSE analysis, LedgeX fetches live prices from `https://www.dse.com.bd/markets/latest-share-price?sort=ltp` via a CORS-safe fallback chain (`Direct` → optional custom proxy → `AllOrigins` → timestamped local cache), extracting Ticker, LTP, % Change, Trade Count, and Volume without relying on the AI model to browse the web.
- **6-Step Pre-Filter & Compact 3-JSON Prompt**: Filters out illiquid or halted stocks (`LTP > 0`, `LTP <= Max Price`, `Volume >= 50,000`, `Trade Count >= 50`), sends the top 20 candidates sorted by volume, top 5 market gainers/losers (`Volume >= 20,000`), and your live portfolio holdings with net P/L calculated after `~0.35%` per side (`~0.70%` round-trip) BRAC EPL commission.
- **Strict DSE & BRAC EPL System Prompt**: Enforces DSE trading hours (10:00 AM–2:20 PM continuous, 2:20–2:30 PM closing, Sun–Thu BST), T+2 / T+3 (Z-category) settlement (no intraday flipping), structured Market Pulse, exact requested pick count (`3`, `5`, or `7`), holding action labels (`HOLD`, `TAKE PARTIAL PROFIT`, `TRIM / EXIT`, `STOP-LOSS ALERT`), and order-book depth reminders.

### OpenRouter Reliability, Live Progress & Status Badges
- **Default Free Model & Retries**: Switched OpenRouter's default free model ID to `openrouter/free` with automatic retry logic (up to 2 retries with a 2-second delay on HTTP 429 rate-limit or empty responses).
- **Step-by-Step Progress & Market Badges**: Displays `1. Fetching live DSE prices...`, `2. Filtering stocks under [X] BDT...`, and `3. Analyzing with AI...` plus visible **DSE Market Closed** and **Cached / Synced** badges.

### Daily Brief Sync Parity
- **Matches AI Advisor Results**: Synced Daily Brief notifications run the exact same live DSE fetch, pre-filter, and active/primary AI report selection as the AI Advisor tab, showing all up to 7 buy suggestions, both sell/alert labels and `HOLD` statuses, `DSE Closed` / `Cached` indicators, buy/alert summary counts, and the BRAC EPL reminder. Enabling sync from either switch now cleanly activates AI Advisor.

### Exact Selectable Light/Dark App Logos
- **Unmodified LX Adaptive Icons**: Added exact Light (default) and Dark **LX** app launcher icons (without bottom text) properly scaled inside the adaptive icon safe zone so they render crisply on home screens across launchers.

---

## [4.2] (Build 10) — Minor Release

### Dedicated Multi-Provider AI Market Advisor
- **Dedicated `AI Advisor` Tab**: Promoted the AI Market Advisor to a full top-level workspace with a 3-step guided setup (**Provider → Strategy → Insights**), keeping all strategy settings editable anytime.
- **Bring Your Own Key (BYOK) Multi-Provider Support**: Connect one or multiple providers side-by-side — **OpenRouter** (including free `:free` models like Llama 3.3, DeepSeek R1, Gemini Flash & Qwen), **Google Gemini**, **OpenAI**, **Anthropic Claude**, and **Custom OpenAI-Compatible APIs** (Groq, DeepSeek, Ollama, LM Studio). API keys stay encrypted locally with **Android Keystore (`AES-256-GCM`)** and are never sent to any developer-controlled server.
- **Parallel Execution, Compare & Consensus**: Run multiple AI providers simultaneously against a single shared portfolio and market scan, inspect agreed buy ideas and sell/trim alerts in the **Multi-AI Consensus** banner, switch seamlessly between Compare and per-provider reports, and retry failed runs individually.
- **Smart Market Scanning & Holdings Review**: Configure target exchange (`DSE`, `CSE`, `NASDAQ`, `NYSE`, etc.), min/max price-per-share band (with inline range validation), risk profile, investment horizon, max buy picks, and focus presets. Analyzes 90-day historical price bars and realized/unrealized P/L to deliver `SELL`, `TRIM`, `HOLD`, or `ADD` recommendations with urgency badges and quick Buy/Sell order logging.
- **Interactive Reports & History**: Dedicated **Overview**, **Buys** (sort by conviction or lowest price with missing quotes sorted last), **Holdings** (filter All / Sell / Hold / Add), and **History** tabs storing up to 10 saved reports with a **Back to Latest** banner, copy, and share actions.

### Daily Brief Sync & Direct Deep-Link
- **Always-Visible Advisor Sync Toggle**: Moved Daily Brief AI synchronization control into a clear toggle directly on the **AI Advisor** page (removing the duplicate configuration button from **Settings → Market Brief**).
- **Multi-AI Consensus Notifications**: Daily Brief notifications automatically embed the latest multi-AI consensus buy picks and sell watch alerts (with reactive live preview in Settings) and include an **"Open AI Advisor"** action button routing straight to the Advisor tab.

### In-App GitHub Auto-Download Updater & Signing Fix
- **Automatic APK Download Option**: When update checks find a newer GitHub release, optional **Auto-download updates** streams and verifies the release APK into app cache for instant one-tap installation via Android's package installer (`FileProvider`).
- **Resolved Upgrade Conflicts**: Hardened release signing compatibility to prevent `"App not installed"` conflicts when upgrading from older releases such as `v3.2.1`.

### Advisor UI Polish & Accuracy Fixes
- **Adaptive Design & Layout Consistency**: Unified corner roundness (`adaptiveShape`, `adaptivePillShape`, `adaptiveFieldShape`) across Material 3, Windows 11 Fluent 2, and Komi Retro themes; standardized `16dp` card padding and `8dp` chip spacing; prevented badge, pill, and button word-wrapping on narrow screens; and fixed provider chip dividers.
- **State & Formatting Accuracy**: Preserved typed price/goal inputs when toggling strategy chips, added inline `Max < Min` range validation, synced the Advisor screen reactively with background Daily Brief runs, guarded missing/zero quotes cleanly (avoiding misleading `-100.00%` or `0.00` outputs), and clarified provider readiness and history state banners.

---

## [4.1] (Build 9) — Minor Release

### Backup-Only Encryption & Decoupled App Lock
- **Backup-Only AES-256-GCM Encryption**: Separated backup file encryption cleanly from Biometric App Lock. Setting a backup encryption key now encrypts **strictly exported and synced backup files** (`JSON`, `CSV`, `TSV`, `ZIP`, scheduled local auto-backups, and Nextcloud/WebDAV/Custom HTTP uploads) as `LXENC1` (`AES-256-GCM`) envelopes—ensuring **zero plaintext portfolio data** can be read from any exported backup file.
- **Set Once, Prompted Once**: Your backup key is derived via **PBKDF2-HMAC-SHA256** (`60,000` iterations) and wrapped in `AndroidKeyStore` so future exports and auto-backups encrypt automatically. Restoring any encrypted backup prompts **once** for your key (with an option to remember it on a new device) while transparently migrating any legacy v4.0 Room database records.
- **Independent Biometric App Lock & Screen Shield**: Biometric / Device PIN App Lock (`Settings → Security & App Lock`) operates independently from Backup Encryption, widgets remain unblocked by backup keys, and `FLAG_SECURE` was moved to an explicit opt-in **Screen Capture Shield** toggle so virtual displays never blank out to black.

### Seedvault & WhatsApp-Style Key Entry UIs
- **Seedvault-Style 12-Box Phrase Grid**: Replaced single-field phrase input with 12 numbered boxes (`1.`–`12.`) in a 3×4 grid featuring live 256-word autocomplete chips, space/next auto-advance, backspace back-stepping, and numbered/whitespace clipboard distribution.
- **WhatsApp-Style 64-Char Key Grid**: Added a 4×4 grid of 16 4-character hexadecimal blocks with live `0 / 64 hex` progress, automatic 4-character box advance, backspace step-back, and grouped/unformatted clipboard paste.

### LX Purple Opening Theme & Dynamic Light/Dark `LX` App Icon
- **Default LX Purple Opening UI**: Replaced the green first-launch/opening palette across onboarding, splash screen, lock overlay, home-screen widgets, and default Material 3 surfaces with the **Purple (`PURPLE`)** palette (`#6D28D9` / `#7129E6` primary violet, `#2D258C` deep indigo, `#ECD074` gold highlights) matching the `LX` brand icon (while keeping `Emerald` selectable in Appearance settings).
- **Fixed System Theme Icon Switching**: Added `mipmap-night-anydpi-v26` adaptive launcher descriptors and `@color/launcher_adaptive_bg` Day/Night color tokens so Android launchers attach `CONFIG_UI_MODE` and reliably shift the **LX** icon between Light (`#FAFAFA`) and Dark (`#11151E`) when the system theme changes.
- **Material You Home-Screen-Only Theming**: Preserved `<monochrome android:drawable="@drawable/ic_launcher_monochrome" />` so Android 13+ Material You dynamic themed icons apply **on the home screen only**, while App Drawer, Recents, and System Settings display the Light/Dark full-color emblem.

### Release Notes UI, Codebase Audit & Test Completeness
- **Styled Release Spotlight & Changelog Viewer**: Enhanced the **Settings → About** spotlight card and changelog dialog with release-type pills (`MINOR RELEASE`, `MAJOR RELEASE`, `CURRENT`), title previews, highlight summary chips, and distinct card emphasis.
- **Full Source Audit & Bug Fixes**: Added explicit Android 13+ `POST_NOTIFICATIONS` permission checks in update/market brief notifications (`GitHubUpdateManager`, `MarketBriefNotificationManager`), fixed locale-dependent comma decimals in cash withdrawal quick-fill chips (`RecordEntrySheet`) and analytics metrics (`AnalyticsScreen`, `PortfolioViewModel`), and cleared Kotlin compiler & Android Lint warnings.
- **Expanded Tests**: Verified encrypted `CSV`/`TSV`/`JSON`/`ZIP` round-trips, Seedvault/WhatsApp clipboard distribution helpers, the 256-word dictionary, and the `LX Purple` opening palette in unit tests.

---

## [4.0] (Build 8) — Major Release

### End-to-End Encryption Vault & Encrypted Backups
- **Mandatory Client-Side Encryption Lock**: Added an on-device **Encryption Vault** (`VaultCryptoEngine` & `VaultStorageManager`) allowing users to lock both local portfolio storage and exported backups using one of three Proton / WhatsApp-inspired lock methods:
  1. **Custom Passcode / Passphrase** (minimum 6 characters).
  2. **12-Word Recovery Phrase** (generated cryptographically from a 256-word dictionary).
  3. **64-Character Encryption Key** (256-bit hexadecimal key formatted in readable 4-character blocks).
- **Cryptographic Architecture & Methods**:
  - **Key Derivation**: RFC 8018 **PBKDF2-HMAC-SHA256** (`60,000` iterations) with separate random 128-bit salts for local storage (`KEK`) and portable backups (`BEK`).
  - **Key Hierarchy & Authenticated Encryption**: Generates a random 256-bit Data Encryption Key (`DEK`) wrapped by the derived `KEK`. Every sensitive Room entity (`PortfolioSettingsEntity`, `BrokerageAccountEntity`, `LedgerRecordEntity`, `StockQuoteEntity`) is sealed via **AES-256-GCM** (`LXV1:` prefix with authenticated AAD) while plaintext database columns are scrubbed on disk.
  - **Memory Hygiene & Auto-Lock**: Decryption keys live strictly in volatile memory while unlocked and are zeroed (`ByteArray.fill(0)`) immediately upon manual lock or backgrounding; home-screen widgets automatically re-mask whenever the vault locks.
  - **Optional Hardware Quick-Unlock**: Biometric Quick-Unlock wraps the `DEK || BEK` bundle using `AndroidKeyStore` (`AES/GCM/NoPadding`) so Face Unlock or Fingerprint can unlock the local session while still requiring your Passcode, 12-Word Phrase, or 64-Char Key to decrypt backups on a new device.
- **Zero-Knowledge Backups (`LEDGY_ENCRYPTED_BACKUP_V1` / `LXENC1`)**:
  - Manual JSON and ZIP exports, scheduled local folder auto-backups (`LocalAutoBackupManager`), and Nextcloud / WebDAV / Custom HTTP uploads are wrapped in **AES-256-GCM** encrypted JSON envelopes (encrypted ZIP bundles exclude plaintext CSV sheets and ship `portfolio.enc.json` + metadata manifest).
  - Restoring on the same device auto-unlocks silently when unlocked; restoring on a fresh device or from an older key opens a dedicated **Decrypt Encrypted Backup** dialog prompting for the original Passcode, 12-Word Phrase, or 64-Char Key.

### One-Tap In-App Self-Updater & Persistent Signing
- **Consistent APK Signatures Across Updates**: Restored persistent fallback keystore verification so locally built and GitHub Actions release APKs share consistent signing identity, eliminating `"App not installed"` update conflicts.
- **One-Tap Download & Install (`GitHubUpdateManager` + `SettingsUpdateCard`)**: Tapping **Update Now** streams the latest GitHub Release APK with live progress tracking, validates package ID & signature compatibility before launching Android's system package installer via `FileProvider`, and handles Android 8+ Unknown Sources permission seamlessly.

### GitHub Actions Workflow & Release Pipeline Fixes
- **Artifact Uploads & Release Synchronization**: Fixed `.github/workflows/build-apk.yml` to accept Android SDK licenses cleanly, install required API 36 build tools, verify signed APKs with `apksigner`, always upload downloadable workflow artifacts via `actions/upload-artifact@v4`, purge stale APK assets, and reliably attach/update `LedgeX-<tag>.apk` on GitHub Releases.

### How LedgeX Differs From Other Portfolio & Ledger Apps
Compared with mainstream stock trackers and personal finance ledgers (such as Yahoo Finance, Delta, Stock Events, DivTracker, Snowball Analytics, or spreadsheet-style portfolio managers):

| Capability | Typical Ledger / Tracker Apps | **LedgeX v4.0** |
|---|---|---|
| **Local Data & Backup Privacy** | Plaintext local SQLite/Room storage & unencrypted CSV/JSON exports, or mandatory vendor cloud sync | **Zero-knowledge AES-256-GCM** encryption across Room DB fields, local auto-backups, ZIP bundles, and self-hosted Nextcloud/WebDAV sync |
| **Recovery & Key Control** | Server-side password reset or zero encryption on exported files | **User-held keys** (Passcode, 12-Word Phrase, or 64-Char Key) with split `DEK`/`BEK` + optional `AndroidKeyStore` biometric convenience |
| **Account & Telemetry Model** | Requires login, subscriptions, analytics SDKs, or ad trackers | **100% offline-first & open source** — zero accounts, zero analytics/crash SDKs, strictly opt-in network features |
| **Market & Exchange Precision** | US-centric tickers or merged symbols across exchanges without board separation | **Strict exchange + symbol + market board isolation** (`DSE`, `CSE`, `Public`/`SME`/`ATB`, `NASDAQ`, `NYSE`, custom CSV/JSON feeds) and per-brokerage fees |
| **Adaptive UI, Widgets & Stealth** | Single fixed UI layout with exposed home widgets | **Three adaptive themes** (Material 3, WinUI 3 / Fluent 2, Komi Retro), synchronized Line/Bar widgets with tap-to-reveal masking, and stealth launcher disguise |
| **Independent Updates** | Store-only updates or manual browser APK hunting | **Built-in verified GitHub Releases self-updater** with automatic pre-install signature check |

---

## [3.2.1] (Build 7)

### Open-Source Distribution Preparation
- Improved release signing configuration compatibility across build environments.
- Updated application version and build metadata.
- No intentional changes to portfolio calculations or existing user data.


## [3.2] (Build 6)

### WinUI 3 / Fluent 2 Theme Redesign
- Rebuilt the Windows 11 `Fluent` theme to strict WinUI 3 / Fluent 2 specifications (leaving Material 3 and Komi Retro untouched): neutral Mica backgrounds (`#F3F3F3` Light / `#202020` Dark), elevated `#FFFFFF` / `#2C2C2C` cards with `1.dp` hairline borders (`#E5E5E5` / `#3D3D3D`) and tight `2.dp` dual-layer downward shadows, and Windows 11 blue primary accents (`#0067C0` / `#4CC2FF`).
- Updated Fluent semantic badges (`#DFF6DD`/`#107C10` Profit & `#FDE7E9`/`#C42B1C` Loss), neutral `#F0F0F0` InfoBadges, `6.dp` inner sub-cards, WinUI 3 segmented tabs with bottom accent bars, bottom-accented search inputs, `36.dp` monochrome rounded-square transaction icon plates, and `32.dp` action button plates.
- Upgraded the Fluent floating bottom & pill navigation bars to a frosted `0.96f` opaque capsule (`6.dp` radius, `1.dp` border, `16.dp` elevation shadow) with a centered `3.dp × 16.dp` bottom accent pill indicator.

### Charts & Home-Screen Widgets
- Fixed `"Can't load widget"` in the 3×2 Portfolio Graph widget (`PortfolioChartWidgetProvider`) by replacing disallowed RemoteViews `<View>` tags with `<ImageView>` bitmap rendering of the live portfolio equity curve.
- Added a **Line | Bar** graph mode switcher and **Equity vs. Deposits** color indication legend across the dashboard/analytics chart (`EquityCurveChart`) and home-screen Portfolio Graph widget.
- Added automatic widget theme & dark/light synchronization whenever switching between Material 3, Windows 11 Fluent, and Komi Retro themes.

### Navigation, Layout & Testing
- Removed semi-transparency from floating pill navigation bars so underlying list content never bleeds through.
- Fixed the floating `+ Add Record` FAB clearance so it sits cleanly above the Right Pill and Center Pill navbars and only animates down when bars auto-hide on scroll.
- Updated `app/build.gradle.kts` (`versionCode = 6`, `versionName = "3.2"`), `VERSION`, `README.md`, and `fastlane/metadata/android/en-US/changelog/6.txt`, and resolved offline unit test execution (`robolectric.properties` `sdk=34` and JVM-safe `WidgetThemeAndChartTest`).

---

## [3.1] (Build 5)

### Privacy & Offline-First Hardening
- Made GitHub Releases update checks strictly **opt-in** (`github_auto_update_enabled = false` by default).
- Disabled Android system cloud Auto Backup (`android:allowBackup="false"`) and configured explicit `database` and `sharedpref` exclusions in `backup_rules.xml` and `data_extraction_rules.xml`.
- Removed all Google Drive and legacy Google account integration code for a cleaner offline-first architecture; remote sync now targets Nextcloud, WebDAV, and Custom HTTP exclusively alongside local SAF JSON/CSV/TSV/ZIP backups.

### UI, Themes & Navigation
- Installed bundled `Chakra Petch` (`chakra_petch.ttf`) and `IBM Plex Mono` (`ibm_plex_mono.ttf`) SIL OFL 1.1 fonts for the Komi Retro Store theme.
- Added the floating **Right Side Pill** (`VERTICAL_PILL`) navigation bar option in Settings → Appearance.
- Styled all 4 home-screen widgets to match Material 3, Windows 11 Fluent, and Komi Retro themes with dynamic colors and protective auto-cover balance masking.
- Moved all Interface Themes (`Material 3`, `Windows 11 Fluent`, `Komi Retro`), Launcher Icons, and `Right Side Pill` navigation directly into **Settings → Appearance & Navigation**, while keeping `App Disguise` behind the 7-tap App Version unlock, plus updated Settings → About & Release Notes for v3.1.

### Build, Release & Documentation
- Updated `app/build.gradle.kts` (`versionCode = 5`, `versionName = "3.1"`), `VERSION`, and `fastlane/metadata/android/en-US/changelog/5.txt`.
- Updated `.github/workflows/build-apk.yml` to build a release APK when signing secrets (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`) are configured and publish versioned release APKs as `LedgeX-v<version>.apk` (removing `-debug` from the release filename).
- Aligned `okhttp` to `4.12.0` in `gradle/libs.versions.toml` and set `dependenciesInfo { includeInBundle = false }`.
- Removed prebuilt binary artifacts and unverified/stub assets; added `PRIVACY.md`, `NOTICE`, `THIRD_PARTY_LICENSES.md`, `CONTRIBUTING.md`, `SECURITY.md`, and `CHANGELOG.md`.

---

## [3.0.1] (Build 4)

- Removed legacy Google Drive dependencies and began transition toward strict offline-first sync.
- Styled all 4 home-screen widgets across Material 3, Windows 11 Fluent, and Komi Retro Store themes.
- Added protective auto-cover timeout for revealed home-screen widgets.
- Refined Komi Retro typography, controls, and consolidated UI Theme & Appearance settings.

---

## [3.0] (Build 3)

- Added the Adaptive Multi-Theme Engine (Material 3, Windows 11 Fluent Acrylic, Komi Retro Store).
- Added Major Release Spotlight & Full Changelog viewer in Settings → About.
- Rebuilt cards, toggles, top bars, navigation styles, chips, buttons, and dialogs with `AppCard` and `LocalDesignTokens`.
- Enhanced DSE, CSE, NASDAQ, and NYSE market data support, privacy controls, and home-screen widgets.

---

## [2.9.0]

- Added multi-account brokerage tracking with configurable fee percentages.
- Added strict exchange + symbol isolation for DSE, CSE, and US markets.
- Added country-aware onboarding and searchable Stock Market Terms glossary.

---

## [2.0.0]

- Added 1×2 and 2×2 Glance home-screen widgets following system light/dark mode and Material You accents with corner privacy toggles.
- Added Atom feed fallback for rate-limited GitHub Releases checks.
- Unified Activity & Holdings search and sorting.

---

## [1.0.0]

- Initial offline-first LedgeX release built with Kotlin, Jetpack Compose, and local Room database persistence for Buy, Sell, Deposit, Withdraw, and Dividend records with P/L analytics and CSV/JSON backup.
