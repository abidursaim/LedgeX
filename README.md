
<h1 align="center">LedgeX</h1>

<p align="center">
  <strong>Your Investments. Your Records. Your Control.</strong>
</p>

<p align="center">
  A personal stock portfolio and investment ledger.
  <br>
  Record, organize, and manage your investment activity in one place.
</p>

<p align="center">
  <a href="https://github.com/abidursaim/LedgeX-/releases">
    <img src="https://img.shields.io/badge/Version-v2.7.1-2563EB?style=flat-square" alt="Version v2.7.1">
  </a>
  <a href="https://github.com/abidursaim/LedgeX-">
    <img src="https://img.shields.io/badge/GitHub-Repository-181717?style=flat-square&logo=github" alt="GitHub">
  </a>
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android">
  <img src="https://img.shields.io/badge/Compose-Material%203-0A6847?style=flat-square" alt="Material 3">
</p>

---

## 📱 Screenshots

<p align="center">
  <em>A closer look at LedgeX</em>
</p>

<table>
  <tr>
    <td align="center" width="50%">
      <strong>Dashboard</strong>
      <br><br>
      <img src="./screenshots/dashboard.png" width="220" alt="Dashboard">
    </td>
    <td align="center" width="50%">
      <strong>Portfolio</strong>
      <br><br>
      <img src="./screenshots/portfolio.png" width="220" alt="Portfolio">
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <strong>Transactions</strong>
      <br><br>
      <img src="./screenshots/transactions.png" width="220" alt="Transactions">
    </td>
    <td align="center" width="50%">
      <strong>Analytics</strong>
      <br><br>
      <img src="./screenshots/analytics.png" width="220" alt="Analytics">
    </td>
  </tr>
</table>

---

## ✨ About LedgeX

LedgeX is an offline-first Android stock portfolio and investment ledger built with Kotlin, Jetpack Compose, and Room. You keep complete local ownership of your portfolio while optionally pulling live and day-end exchange quotes from **DSE** (Dhaka Stock Exchange), **CSE** (Chittagong Stock Exchange), **NASDAQ / NYSE**, or custom local CSV/JSON files.

## 🚀 Key Features

- **Multi-Account Ledger** — Track **Buy, Sell, Deposit, Withdraw, and Dividend** records across multiple brokerage accounts with per-account fee percentages.
- **DSE & CSE Market Sync** — Pull company directories, multi-board quotes (`Public`, `SME`, `ATB`), and historical snapshots with strict `exchange + symbol` isolation (`DSE__GP` vs `CSE__GP`).
- **Country-Aware Onboarding & Suggestions** — First-install welcome guide with regional exchange database and brokerage recommendations plus a searchable **Stock Market Terms** glossary.
- **Rich Portfolio Analytics** — Realized & unrealized P/L, weighted average cost basis, win rate, profit factor, cash flow breakdown, and per-holding inspection.
- **Material 3 Dynamic Expressive UI** — System dynamic colors, light/dark/system modes, customizable fonts, and Normal, Google Photos-style Floating Pill, or Vertical Pill navigation bars.
- **Security & Cloud/Local Backups** — Biometric App Lock, Google Drive sync, WebDAV remote backup, and scheduled local folder auto-backups.

## 🛠️ Getting Started

### Download

Check the [GitHub Releases](https://github.com/abidursaim/LedgeX-/releases) page for versioned APK builds (e.g., `LedgeX-v2.7.1-debug.apk`).

To publish a new version on GitHub, bump `versionName` and `versionCode` in `app/build.gradle.kts` (and optionally push a `v*` tag such as `git tag v2.7.1 && git push origin v2.7.1`) — GitHub Actions automatically runs tests, builds the versioned APK, and publishes the release.

### Build from Source

**1. Clone the repository**

```bash
git clone https://github.com/abidursaim/LedgeX-.git
```

**2. Open the project**

Open the cloned project in Android Studio and allow Gradle synchronization to complete.

**3. Build the debug APK**

Linux / macOS:

```bash
./gradlew assembleDebug
```

Windows:

```powershell
gradlew.bat assembleDebug
```

**4. Find the APK**

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 🧑‍💻 Development

LedgeX is an independent development project.

The project is actively evolving, and functionality, design, and implementation may change over time.

Community feedback and testing are welcome.

## 🤝 Contributing

Contributions, suggestions, and bug reports are welcome.

To contribute:

1. Fork this repository.
2. Create a new branch.
3. Make your changes.
4. Test your changes.
5. Submit a Pull Request.

Found a problem? [Open an issue](https://github.com/abidursaim/LedgeX-/issues).

## ⚠️ Disclaimer

LedgeX is an investment record-keeping application, not a brokerage platform or financial advisory service.

The accuracy of recorded financial information depends on the data entered by the user. Always verify your investment records independently.

---

## 👨‍💻 Developer

<p align="center">
  <strong>Abidur Saim</strong>
  <br>
  Independent Developer · Bangladesh
  <br><br>
  <a href="https://github.com/abidursaim">
    <img src="https://img.shields.io/badge/GitHub-abidursaim-181717?style=for-the-badge&logo=github" alt="GitHub Profile">
  </a>
</p>

---

<p align="center">
  <strong>If you find LedgeX useful, consider giving it a ⭐</strong>
  <br><br>
  Made with ❤️ in Bangladesh
</p>
