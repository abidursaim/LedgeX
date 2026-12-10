LedgeX

Your Investments. Your Records. Your Control.

An open-source, offline-first Android investment ledger and personal stock portfolio manager. Track, organize, and analyze your investments while keeping control of your financial records.

""License: MIT" (https://img.shields.io/badge/License-MIT-blue.svg)" (LICENSE)
""Android" (https://img.shields.io/badge/Platform-Android-green.svg)" (https://developer.android.com/)
""Kotlin" (https://img.shields.io/badge/Language-Kotlin-purple.svg)" (https://kotlinlang.org/)
""Version" (https://img.shields.io/badge/Version-3.0-orange.svg)" (https://github.com/abidursaim/LedgeX/releases)

"Download Latest Release" (https://github.com/abidursaim/LedgeX/releases) · "Source Code" (https://github.com/abidursaim/LedgeX) · "Report a Bug" (https://github.com/abidursaim/LedgeX/issues) · "Request a Feature" (https://github.com/abidursaim/LedgeX/issues)

---

Overview

LedgeX is a personal investment ledger designed for Android users who want complete control over their portfolio records.

Unlike cloud-dependent investment trackers, LedgeX follows an offline-first architecture. Your core financial records are stored locally on your device using Room Database, without requiring a mandatory account, subscription, or cloud service.

LedgeX can optionally retrieve live and day-end market data from:

- DSE — Dhaka Stock Exchange
- CSE — Chittagong Stock Exchange
- NASDAQ — US stock market
- NYSE — New York Stock Exchange
- Local Files — Custom CSV and JSON imports

Whether you invest in Bangladesh or international markets, LedgeX provides a unified place to maintain your investment records.

Screenshots

Screenshots of the actual application will be added here.

Recommended screenshots:

- Dashboard and portfolio overview
- Investment ledger and holdings
- Portfolio analytics
- Exchange management
- Settings and customization
- Home-screen widgets

---

Key Features

1. Personal Investment Ledger

Maintain a detailed investment history across multiple brokerage accounts.

- Multiple brokerage account support.
- Buy and Sell transaction recording.
- Deposit and Withdraw tracking.
- Dividend recording.
- Configurable trading fee percentages for individual accounts.
- Transaction history and activity tracking.
- Search and sorting across Activity and Holdings.

2. Multi-Exchange Market Data

Track investments across different exchanges and data sources.

Supported markets:

- Dhaka Stock Exchange (DSE).
- Chittagong Stock Exchange (CSE).
- NASDAQ.
- NYSE.

Bangladesh exchange support:

- Public Board.
- SME Board.
- ATB Board.

Additional capabilities:

- Company directory synchronization.
- Live and day-end quote retrieval.
- Historical market snapshots.
- Exchange-specific symbol isolation to prevent conflicts between companies with identical symbols.
- Custom CSV and JSON data imports.

3. Advanced Portfolio Analytics

Understand your portfolio with detailed financial calculations.

- Realized Profit/Loss.
- Unrealized Profit/Loss.
- Weighted Average Cost Basis.
- Win Rate.
- Profit Factor.
- Cash Flow Breakdown.
- Portfolio Equity Curves.
- Market Allocation.
- Category Allocation.
- Individual Holding Performance.

4. Country-Aware Experience

LedgeX includes regional information to make investment management more accessible.

- Regional exchange database.
- Country-aware onboarding.
- Brokerage suggestions.
- Currency catalog.
- Searchable Stock Market Terms glossary.
- Market terminology and educational references.

5. Privacy and Security

Your financial records should remain under your control.

- Offline-First Storage: Core portfolio records are maintained locally using Room Database.
- Biometric App Lock: Protect access using device biometric authentication.
- Screen Protection: Prevent screen capture in protected application windows.
- Launcher Disguise: Change the application icon and title using Android activity aliases.
- Masked Widgets: Hide portfolio balances by default on home-screen widgets.
- Privacy Controls: Reveal masked widget balances through the eye control when needed.

6. Home-Screen Widgets

Access portfolio information directly from your Android home screen.

- 1×2 widget.
- 2×2 widget.
- System light and dark mode adaptation.
- Dynamic Material You colors.
- Masked balances by default.
- Tap-to-reveal balance controls.

7. Backup and Recovery

Keep your investment records recoverable.

- Local backup and restore.
- Custom backup codec.
- Optional Google Drive backup and synchronization.
- Google account authentication through Android credentials and Google authentication libraries.

8. Multiple Visual Experiences

LedgeX includes three distinct interface styles.

Material 3 — Default

- Modern Material You interface.
- Dynamic color support.
- Expressive typography.
- Docked and centered pill navigation styles.

Windows 11 — Fluent

- Acrylic-inspired translucent surfaces.
- Gradient rim borders.
- Windows-inspired switches.
- Accent indicators.

Komi — Retro Store

- Pixel-inspired interface.
- Pixelify Sans and Space Mono typography.
- Retro cartridge-paper and CRT-inspired palettes.
- Sharp corners and offset shadows.
- Unlockable theme.

Additional customization includes font presets and navigation bar styles.

9. Updates and Notifications

- GitHub Releases update checker.
- Automatic release discovery.
- Atom feed fallback when GitHub API requests are rate-limited.
- Direct release links and retry controls.
- Scheduled portfolio performance notifications.

---

Privacy Philosophy

LedgeX is designed around local ownership of financial information.

- No mandatory cloud account.
- No mandatory subscription.
- Core financial records remain on-device.
- Market synchronization is optional.
- Google Drive backup is optional.
- Users retain control over their investment records.

Important: Enabling Google Drive backup sends backup data to the connected Google Drive account. Exchange synchronization also requires network access.

---

Technology Stack

Component| Technology
Programming Language| Kotlin
UI Framework| Jetpack Compose
Design System| Material 3
Database| Room
Preferences| SharedPreferences
Networking| OkHttp
Background Tasks| WorkManager
Asynchronous Operations| Kotlin Coroutines
Dependency Processing| KSP
Image Loading| Coil Compose
Authentication| Android Credentials, Google ID
Biometric Security| AndroidX Biometric
Cloud Backup| Google Drive integration
Automated Testing| JUnit, Robolectric, Espresso, Compose UI Tests

Build Configuration

- Kotlin: 2.4.21
- Android Gradle Plugin: 9.1.1
- KSP: 2.3.14
- Java Target: 11
- Minimum Android SDK: 24
- Compile SDK: 36
- Target SDK: 36

---

Installation

Download the APK

1. Visit the "LedgeX GitHub Releases" (https://github.com/abidursaim/LedgeX/releases) page.
2. Open the latest stable release.
3. Download the available APK.
4. Install it on your Android device.

You may need to allow installation from unknown sources in Android settings.

Build from Source

Requirements:

- Android Studio.
- Java 11-compatible build environment.
- Android SDK.
- Git.

1. Clone the repository

git clone https://github.com/abidursaim/LedgeX.git
cd LedgeX

2. Open the project

Open the project in Android Studio and allow Gradle synchronization to finish.

3. Build the debug APK

Linux / macOS:

./gradlew assembleDebug

Windows:

gradlew.bat assembleDebug

4. Locate the generated APK

app/build/outputs/apk/debug/app-debug.apk

---

Development and Testing

LedgeX uses automated and local testing to help maintain application reliability.

Testing technologies include:

- JUnit 4.
- Robolectric.
- Espresso.
- Jetpack Compose UI Testing.
- Kotlin Coroutines Test.

The project includes tests covering areas such as adaptive themes, exchange source validation, and GitHub update management.

Run unit tests using:

./gradlew test

---

Known Limitations and Technical Debt

LedgeX is actively developed. The following are known engineering limitations and areas for improvement.

1. Large Core Source Files

Some core components contain substantial amounts of logic in individual files:

- "StockExchangeSyncService.kt" — approximately 3,452 lines.
- "PortfolioRepository.kt" — approximately 1,331 lines.

Further modularization would improve maintainability, readability, and testability.

2. Exchange Synchronization Reliability

Market data retrieval currently relies on direct HTTP requests and exchange endpoints rather than official brokerage APIs.

Changes to exchange server infrastructure, response formats, or website structures may interrupt synchronization and require code updates.

3. Release Optimization

R8 code shrinking and obfuscation are currently disabled in the release build configuration.

Release build optimization remains an area for improvement.

4. Legacy Project Structure

Some unused template-related files, commented-out dependencies, and legacy internal identifiers remain in the repository.

These include leftover AI Studio and Firebase-related configuration files and references.

Cleaning up these components is part of ongoing maintenance.

5. Platform Support

LedgeX is currently an Android-only application.

The minimum supported Android version is Android 7.0 (API 24).

6. Development Scope

LedgeX is currently maintained by an independent developer. Feature development, testing, maintenance, and exchange compatibility updates depend on available development resources.

---

Roadmap

Potential areas for future improvement include:

- Modularizing large networking and repository components.
- Improving exchange synchronization resilience.
- Expanding automated test coverage.
- Optimizing release builds.
- Cleaning up legacy project files and dependencies.
- Improving documentation.
- Expanding international market support.
- Exploring additional distribution channels.

---

Contributing

Contributions, bug reports, and feature suggestions are welcome.

If you are interested in improving LedgeX:

1. Fork the repository.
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
