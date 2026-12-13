
<div align="center">

# LedgeX

### Your Investments. Your Records. Your Control.

**An offline-first investment ledger and personal stock portfolio manager for Android.**

Track your investments. Understand your portfolio. Keep control of your financial records.

<br/>

[![Version](https://img.shields.io/badge/version-3.2.1-blue?style=for-the-badge)](https://github.com/abidursaim/LedgeX/releases)
[![License](https://img.shields.io/badge/license-MIT-green?style=for-the-badge)](LICENSE)
[![Platform](https://img.shields.io/badge/platform-Android-orange?style=for-the-badge)](https://developer.android.com/)
[![Language](https://img.shields.io/badge/language-Kotlin-purple?style=for-the-badge)](https://kotlinlang.org/)

<br/>

<a href="https://github.com/abidursaim/LedgeX/releases">
  <img src="https://img.shields.io/badge/⬇_Download_Latest_Release-2563EB?style=for-the-badge" alt="Download Latest Release"/>
</a>

<br/><br/>

[Features](#-features) · [Privacy](#-privacy-first) · [Backup & Restore](#-backup--recovery) · [External Services](#-external-services--network-usage) · [Build from Source](#-installation) · [Changelog](CHANGELOG.md) · [Contributing](#-contributing)

</div>

---

## Overview

LedgeX is an open-source, offline-first Android application (`com.abidursaim.ledgex`) designed to help investors maintain, organize, and analyze their personal stock portfolios on **Android 7.0 (API 24) and newer** (targeting Android 16 / API 36).

Unlike cloud-dependent portfolio trackers, LedgeX stores your core financial records locally on your device in a Room SQLite database. No mandatory account, subscription, or cloud service is required.

Market data can optionally be synchronized from:

| Market / Purpose | Data Source |
|---|---|
| Bangladesh | Dhaka Stock Exchange (DSE) |
| Bangladesh | Chittagong Stock Exchange (CSE) |
| United States | NASDAQ (`nasdaqtrader.com`, `api.nasdaq.com`) |
| United States | NYSE & Other US Exchanges (`nasdaqtrader.com`) |
| Individual Quote Fallback | Yahoo Finance & Stooq (for per-holding price refresh) |
| Custom | User-provided CSV / JSON files or Custom URL / Proxy |

Whether you maintain records purely offline or synchronize quotes across markets, LedgeX keeps your ledger local on your device.

---

## ✨ Features

### 📒 Investment Ledger

Manage your investments across multiple brokerage accounts.

- Buy and Sell transactions.
- Deposits and Withdrawals.
- Dividend tracking.
- Multiple brokerage accounts.
- Configurable per-account trading fees.
- Transaction history and activity tracking.
- Shared search and sorting across Activity and Holdings.

### 📈 Multi-Exchange Market Data

Monitor different stock markets from one application.

- DSE and CSE synchronization.
- Public, SME and ATB board support.
- NASDAQ and NYSE support.
- Company directory synchronization.
- Live and day-end market quotes.
- Historical market snapshots.
- Exchange-specific symbol isolation.
- Custom CSV and JSON imports.

### 📊 Portfolio Analytics

Understand your investment performance through detailed calculations.

| Metric | Description |
|---|---|
| Realized P/L | Profit or loss from completed trades |
| Unrealized P/L | Potential profit or loss on current holdings |
| Average Cost | Weighted average acquisition cost |
| Win Rate | Percentage of profitable completed trades |
| Profit Factor | Ratio of gross profits to gross losses |
| Cash Flow | Investment deposits, withdrawals and other flows |
| Equity Curve | Portfolio value over time with Line & Bar chart modes and Equity vs. Deposits legend |
| Allocation | Market and category distribution |

### 🔐 Privacy & Security

Your financial records should remain under your control.

- On-device Room Database storage.
- Biometric application lock.
- Screen capture protection.
- Launcher icon and application title disguise.
- Masked portfolio balances in home-screen widgets with protective auto-cover timeout.
- Optional self-hosted Nextcloud, WebDAV, and custom REST backup sync.

### 🎨 Customizable Interface

Choose from three distinct visual experiences with dynamic accent adaptation.

| Theme | Experience |
|---|---|
| Material 3 | Modern Material You design and dynamic colors |
| Windows 11 Fluent | Native WinUI 3 / Fluent 2 surfaces, hairline borders, and Windows blue accents |
| Komi Retro Store | Crisp retro typography, ink-bordered cards, switches, sliders & buttons |

Additional customization:

- Custom font presets & dynamic color adaptation across Material 3 and Komi Retro.
- Solid floating navigation bar styles (Docked Bar, Centered Floating Pill, and horizontal Right Pill).
- Light, Dark, and System appearance modes.
- **Secret Unlocked Developer & Customization Options**: Tap the App Version row in Settings → About 7 times to unlock advanced Interface Themes, Navigation Bar Styles, Icon Themes, and App Disguise options.

### 📱 Home-Screen Widgets

- 1×2 portfolio widgets (Total Equity, Total Holdings, Unrealized P/L), 3×2 Portfolio Graph widget (Line & Bar modes with color legend), & 2×2 Holdings List.
- Automatic theme & accent matching (Material 3, Windows 11 Fluent, Komi Retro) with instant refresh on theme changes.
- Masked balances by default with tap-to-reveal and protective auto-cover timeout.

### ☁️ Backup & Recovery

LedgeX supports both manual portable backups and scheduled local snapshots without requiring cloud accounts:

- **Manual Export & Restore (Storage Access Framework)**: Export your portfolio (`accounts`, `records`, `quotes`, and non-secret `settings`) to **JSON**, **CSV**, **TSV**, or **ZIP** via Android's document picker (`CreateDocument`) with no broad storage permissions required. Restore auto-detects JSON, CSV, TSV, and ZIP files (`OpenDocument`).
- **Scheduled Local Folder Snapshots**: Pick any device or SD card folder (`OpenDocumentTree`) to automatically save `ledgex_auto_backup.json` on your chosen schedule (`LocalAutoBackupManager`).
- **Optional Remote Sync**: User-configured Nextcloud, WebDAV, or Custom HTTP (`PUT`/`GET`) synchronization of `ledgex_backup.json`, with credentials encrypted locally using Android Keystore (`AES/GCM/NoPadding`).

### 🔄 Updates & Notifications

- GitHub Releases update checker.
- Atom feed fallback for API rate limits.
- Direct release links.
- Retry controls.
- Scheduled portfolio performance notifications.

### 🌍 Country-Aware Experience

- Regional exchange database.
- Country-aware onboarding.
- Brokerage suggestions.
- Currency catalog.
- Searchable stock market terminology glossary.

---

## 🖼️ Screenshots

<div align="center">

| Dashboard | Holdings |
|:---:|:---:|
| <img src="screenshots/dashboard.png" alt="dashboard" />| <img src="screenshots/portfolio.png" alt="portfolio" /> |

| Analytics | Settings |
|:---:|:---:|
| <img src="screenshots/analytics.png" alt="analytics" /> | <img src="screenshots/settings.png" alt="settings" /> |

</div>

*Screenshots will be updated with actual application captures.*

---

## 🔒 Privacy First

LedgeX follows an **offline-first** architecture. See [PRIVACY.md](PRIVACY.md) for the full technical breakdown.

**Your financial records belong to you.**

- No mandatory cloud account or subscription.
- No analytics, crash reporting, advertising SDKs, or Google Play Services / Firebase dependencies.
- Core financial records remain locally in Room SQLite and private `SharedPreferences`.
- Market synchronization and remote backups (Nextcloud, WebDAV, Custom HTTP) are optional.

---

## 🌐 External Services & Network Usage

Network access is strictly used for:

1. **Market Data Synchronization (Optional)**: Public exchange feeds (`old.dsebd.org`, `dse.com.bd`, `dsebd.org`, `cse.com.bd`, `nasdaqtrader.com`, `api.nasdaq.com`), individual ticker quote refresh (`query1.finance.yahoo.com`, `stooq.com`), or a user-configured exchange URL / relay proxy.
2. **GitHub Releases Update Check (Opt-In)**: Checks `api.github.com` / `github.com` for newer releases only when triggered manually or if you opt into automatic checks in **Settings → About** (disabled by default; no APKs are auto-downloaded or silently installed).
3. **Remote Backup Sync (Optional & User-Configured)**: Uploads/downloads `ledgex_backup.json` strictly to the Nextcloud, WebDAV, or Custom HTTP URL you configure.
4. **TLS AIA Intermediate Certificate Lookup**: Resolves missing intermediate X.509 certificates over HTTP from allowlisted public CA hosts in `network_security_config.xml` when verifying exchange HTTPS chains against Android's system trust store.

---

## 🛠️ Technology Stack

| Component | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose & Material 3 |
| Database | Room (SQLite) |
| Preferences | SharedPreferences |
| Networking | OkHttp |
| Background Tasks | WorkManager |
| Asynchronous Operations | Kotlin Coroutines |
| Dependency Processing | KSP |
| Image Loading | Coil Compose |
| Security | AndroidX Biometric, Android Keystore (`AES/GCM/NoPadding`) |
| Optional Remote Backup | Self-hosted Nextcloud, WebDAV & Custom HTTP Sync |
| Testing | JUnit 4, Robolectric, AndroidX Test |

<details>
<summary><strong>Build Configuration & Supported Android Range</strong></summary>

- Supported Android Range: **Android 7.0 (API 24) – Android 16 (API 36)** (`minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1`)
- Gradle Wrapper: `9.3.1`
- Kotlin: `2.4.21`
- Android Gradle Plugin: `9.1.1`
- KSP: `2.3.14`
- Java Bytecode Target: `11` (JDK 17 recommended for building)

</details>

---

## 📦 Installation

### Download

1. Visit the [LedgeX Releases](https://github.com/abidursaim/LedgeX/releases) page.
2. Select the latest stable release (e.g., `v3.2`).
3. Download the release APK (`LedgeX-v3.2.apk`).
4. Install it on your Android device.

You may need to enable installation from unknown sources. GitHub Actions CI (`.github/workflows/build-apk.yml`) builds a signed release APK when repository signing secrets (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD`) are configured and publishes the release asset as `LedgeX-<tag>.apk`.

### Build from Source

**Requirements**

- **JDK 17** (matching `.github/workflows/build-apk.yml`; targets Java 11 bytecode).
- **Android SDK** with `platforms;android-36.1` and `build-tools;36.0.0`.
- **Git**.
- Android Studio is optional; LedgeX can be built entirely from the command line using the Gradle Wrapper (`9.3.1`).

**1. Clone the repository**

```bash
git clone https://github.com/abidursaim/LedgeX.git
cd LedgeX
```

**2. Build the debug APK (command line)**

Linux / macOS:

```bash
chmod +x gradlew
./gradlew assembleDebug
```

Windows:

```bat
gradlew.bat assembleDebug
```

Debug builds expect `debug.keystore` at the repository root (or generate one via `keytool -genkeypair -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"`).

**3. Build a signed release APK (optional)**

Release signing reads environment variables rather than committed secrets:

```bash
export KEYSTORE_PATH=/path/to/upload-key.jks
export STORE_PASSWORD=...
export KEY_PASSWORD=...
./gradlew assembleRelease
```

**4. Output APK paths**

```text
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/release/app-release.apk
```

---

## 🧪 Testing

Local JVM unit tests live in `app/src/test/java/com/example/` and use **JUnit 4** and **Robolectric** (`app/src/androidTest/` contains a template `AndroidJUnit4` context test; Espresso and Compose UI test libraries are declared in Gradle for test support).

Run unit tests:

```bash
./gradlew :app:testDebugUnitTest
```

---

## ⚠️ Known Limitations & Technical Debt

LedgeX is actively developed. The following are known engineering limitations and areas for improvement.

<details>
<summary><strong>1. Large Core Source Files</strong></summary>

Some components contain substantial amounts of logic in individual files:

- `StockExchangeSyncService.kt` — approximately 3,452 lines.
- `PortfolioRepository.kt` — approximately 1,331 lines.

Modularization would improve maintainability, readability and testability.

</details>

<details>
<summary><strong>2. Exchange Synchronization Reliability</strong></summary>

Market synchronization relies on direct HTTP requests and exchange endpoints rather than official brokerage APIs.

Changes to exchange infrastructure or response formats may interrupt synchronization and require code updates.

</details>

<details>
<summary><strong>3. Release Optimization</strong></summary>

R8 code shrinking and obfuscation are currently disabled in the release build configuration.

</details>

<details>
<summary><strong>4. Release Build & Platform Notes</strong></summary>

Some internal resource identifiers and build metadata follow Android Studio / Gradle template conventions.

</details>

<details>
<summary><strong>5. Platform Support</strong></summary>

LedgeX currently supports Android only, with a minimum supported version of Android 7.0 (API 24).

</details>

<details>
<summary><strong>6. Independent Development</strong></summary>

LedgeX is maintained by an independent developer. Development, maintenance and exchange compatibility updates depend on available development resources.

</details>

---

## 🗺️ Roadmap

Potential areas for future improvement:

- [ ] Modularize large networking and repository components.
- [ ] Improve exchange synchronization resilience.
- [ ] Expand automated test coverage.
- [ ] Enable and validate release optimization.
- [ ] Clean up legacy project files and dependencies.
- [ ] Improve documentation.
- [ ] Expand international market support.
- [ ] Explore additional distribution channels.

---

## 🤝 Contributing

Contributions, bug reports, and feature suggestions are welcome! See [CONTRIBUTING.md](CONTRIBUTING.md) for setup, style, and dependency guidelines, and [SECURITY.md](SECURITY.md) for private vulnerability reporting.

For bugs and feature requests, open an issue on GitHub Issues with your app version (`Settings → About`), Android version, and clear reproduction steps (without attaching personal financial backups or credentials).

---

## ⚖️ Disclaimer

LedgeX is a personal investment record-keeping and portfolio management application.

It is not a brokerage platform, financial advisor, or investment recommendation service.

Market prices and financial calculations may depend on user-entered records and external data sources. Data availability and accuracy are not guaranteed.

Always independently verify your financial records and market information before making investment decisions.

---

## 📄 License & Attributions

LedgeX source code is licensed under the **MIT License** — see [LICENSE](LICENSE).

Third-party library licenses, bundled font licenses (SIL OFL 1.1), and copyright notices are documented in [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md) and [NOTICE](NOTICE). Release history is tracked in [CHANGELOG.md](CHANGELOG.md), and privacy details are documented in [PRIVACY.md](PRIVACY.md).

---

<div align="center">

### Built with care by Abidur Saim

**Made in Bangladesh 🇧🇩**

[GitHub](https://github.com/abidursaim) · [Repository](https://github.com/abidursaim/LedgeX) · [Releases](https://github.com/abidursaim/LedgeX/releases)

<br/>

**LedgeX**

*Your Investments. Your Records. Your Control.*

</div>
