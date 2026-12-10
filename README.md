
<div align="center">

# LedgeX

### Your Investments. Your Records. Your Control.

**An offline-first investment ledger and personal stock portfolio manager for Android.**

Track your investments. Understand your portfolio. Keep control of your financial records.

<br/>

[![Version](https://img.shields.io/badge/version-3.0-blue?style=for-the-badge)](https://github.com/abidursaim/LedgeX/releases)
[![License](https://img.shields.io/badge/license-MIT-green?style=for-the-badge)](LICENSE)
[![Platform](https://img.shields.io/badge/platform-Android-orange?style=for-the-badge)](https://developer.android.com/)
[![Language](https://img.shields.io/badge/language-Kotlin-purple?style=for-the-badge)](https://kotlinlang.org/)

<br/>

<a href="https://github.com/abidursaim/LedgeX/releases">
  <img src="https://img.shields.io/badge/⬇_Download_Latest_Release-2563EB?style=for-the-badge" alt="Download Latest Release"/>
</a>

<br/><br/>

[Features](#-features) · [Privacy](#-privacy-first) · [Technology](#-technology-stack) · [Installation](#-installation) · [Contributing](#-contributing)

</div>

---

## Overview

LedgeX is an open-source, offline-first Android application designed to help investors maintain, organize, and analyze their personal stock portfolios.

Unlike cloud-dependent portfolio trackers, LedgeX stores your core financial records locally on your device. No mandatory account, subscription, or cloud service is required.

Market data can optionally be synchronized from:

| Market | Data Source |
|---|---|
| Bangladesh | Dhaka Stock Exchange (DSE) |
| Bangladesh | Chittagong Stock Exchange (CSE) |
| United States | NASDAQ |
| United States | NYSE |
| Custom | CSV / JSON files |

Whether you invest in Bangladesh or international markets, LedgeX provides a unified place to maintain your investment records.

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
| Equity Curve | Portfolio value over time |
| Allocation | Market and category distribution |

### 🔐 Privacy & Security

Your financial records should remain under your control.

- On-device Room Database storage.
- Biometric application lock.
- Screen capture protection.
- Launcher icon and application title disguise.
- Masked portfolio balances in home-screen widgets.
- Optional Google Drive backup.

### 🎨 Customizable Interface

Choose from three distinct visual experiences.

| Theme | Experience |
|---|---|
| Material 3 | Modern Material You design and dynamic colors |
| Windows 11 Fluent | Acrylic-inspired surfaces and Windows-style controls |
| Komi Retro Store | Pixel typography, retro colors and sharp cards |

Additional customization:

- Custom font presets.
- Navigation bar styles.
- Dynamic system colors.
- Light and dark appearance.

### 📱 Home-Screen Widgets

- 1×2 portfolio widget.
- 2×2 portfolio widget.
- System light and dark mode support.
- Dynamic Material You colors.
- Masked balances by default.
- Tap-to-reveal balance controls.

### ☁️ Backup & Recovery

- Local backup and restore.
- Custom backup codec.
- Optional Google Drive backup and synchronization.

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

LedgeX follows an offline-first architecture.

**Your financial records belong to you.**

- No mandatory cloud account.
- No mandatory subscription.
- Core financial records remain on your device.
- Market synchronization is optional.
- Google Drive backup is optional.
- You control your investment records.

> Enabling Google Drive backup transfers backup data to your connected Google account. Market synchronization also requires an internet connection.

---

## 🛠️ Technology Stack

| Component | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Design | Material 3 |
| Database | Room |
| Preferences | SharedPreferences |
| Networking | OkHttp |
| Background Tasks | WorkManager |
| Asynchronous Operations | Kotlin Coroutines |
| Dependency Processing | KSP |
| Image Loading | Coil Compose |
| Authentication | Android Credentials, Google ID |
| Security | AndroidX Biometric |
| Cloud Backup | Google Drive integration |
| Testing | JUnit, Robolectric, Espresso, Compose UI Tests |

<details>
<summary><strong>Build Configuration</strong></summary>

- Kotlin: 2.4.21
- Android Gradle Plugin: 9.1.1
- KSP: 2.3.14
- Java Target: 11
- Minimum SDK: 24
- Compile SDK: 36
- Target SDK: 36

</details>

---

## 📦 Installation

### Download

1. Visit the [LedgeX Releases](https://github.com/abidursaim/LedgeX/releases) page.
2. Select the latest stable release.
3. Download the available APK.
4. Install it on your Android device.

You may need to enable installation from unknown sources.

### Build from Source

**Requirements**

- Android Studio.
- Android SDK.
- Java 11-compatible build environment.
- Git.

**1. Clone the repository**

```bash
git clone https://github.com/abidursaim/LedgeX.git
cd LedgeX
```

**2. Open the project**

Open the project in Android Studio and allow Gradle synchronization to finish.

**3. Build the debug APK**

Linux / macOS:

```bash
./gradlew assembleDebug
```

Windows:

```bat
gradlew.bat assembleDebug
```

**4. Find the APK**

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## 🧪 Testing

LedgeX uses automated tests to improve reliability.

Testing frameworks include:

- JUnit 4.
- Robolectric.
- Espresso.
- Compose UI Testing.
- Kotlin Coroutines Test.

Run unit tests:

```bash
./gradlew test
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
<summary><strong>4. Legacy Project Files</strong></summary>

Some unused AI Studio and Firebase template files, commented-out dependencies and legacy internal identifiers remain in the repository.

These are candidates for future cleanup.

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

Contributions, bug reports and feature suggestions are welcome!

To contribute:

1. Fork this repository.
2. Create a feature branch.
3. Implement your changes.
4. Run the available tests.
5. Submit a Pull Request.

For bugs and feature requests, visit [GitHub Issues](https://github.com/abidursaim/LedgeX/issues).

---

## ⚖️ Disclaimer

LedgeX is a personal investment record-keeping and portfolio management application.

It is not a brokerage platform, financial advisor, or investment recommendation service.

Market prices and financial calculations may depend on user-entered records and external data sources. Data availability and accuracy are not guaranteed.

Always independently verify your financial records and market information before making investment decisions.

---

## 📄 License

LedgeX is licensed under the **MIT License**.

You are free to use, modify, distribute and reuse the software under the terms of the license.

See the [LICENSE](LICENSE) file for details.

---

<div align="center">

### Built with care by Abidur Saim

**Made in Bangladesh 🇧🇩**

[GitHub](https://github.com/abidursaim) · [Repository](https://github.com/abidursaim/LedgeX) · [Releases](https://github.com/abidursaim/LedgeX/releases)

<br/>

**LedgeX**

*Your Investments. Your Records. Your Control.*

</div>
he repository.
2. Create a feature branch.
3. Implement your changes.
4. Run the available tests.
5. Submit a Pull Request with a description of your changes.

For bugs and suggestions, use "GitHub Issues" (https://github.com/abidursaim/LedgeX/issues).

Please include reproduction steps and relevant information when reporting bugs.

---

Disclaimer

LedgeX is a personal investment record-keeping and portfolio management application.

It is not a brokerage platform, financial advisor, or investment recommendation service.

Market prices and financial calculations may depend on external data sources and user-entered records. Exchange data availability and accuracy are not guaranteed.

Always independently verify your financial records and market information before making investment decisions.

---

License

LedgeX is licensed under the MIT License.

You are free to use, copy, modify, distribute, and sublicense the software under the terms of the license.

See the "LICENSE" (LICENSE) file for details.

---

Developer

Developed by Abidur Saim

Made in Bangladesh 🇧🇩

"GitHub Profile" (https://github.com/abidursaim)

LedgeX — Your Investments. Your Records. Your Control.
