# Changelog

All notable releases of **LedgeX** are documented in this file.


## [3.2.1] (Build 7)

### Open-Source Distribution Preparation
- Prepared the application for independent source-based distribution.
- Improved release signing configuration to support unsigned release builds.
- Updated application version and build metadata.
- No intentional changes to portfolio calculations or existing user data.
- 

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
