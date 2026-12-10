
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
    <img src="https://img.shields.io/badge/Version-v3.0-2563EB?style=flat-square" alt="Version v3.0">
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
- **Unified Activity & Holdings Navigation** — Identical search and sort controls between Activity and Holdings sub-tabs, with compact vertical icon-only floating controls while scrolling.
- **DSE & CSE Market Sync** — Pull company directories, multi-board quotes (`Public`, `SME`, `ATB`), and historical snapshots with strict `exchange + symbol` isolation (`DSE__GP` vs `CSE__GP`).
- **Country-Aware Onboarding & Suggestions** — First-install welcome guide with regional exchange database and brokerage recommendations plus a searchable **Stock Market Terms** glossary.
- **System-Themed Home Widgets** — 1×2 and 2×2 widgets following system light/dark mode, system typography, and dynamic Material You color palettes.
- **GitHub Auto-Update System** — Integrated update checking connected to GitHub Releases with background checks and direct release downloads.
- **Rich Portfolio Analytics** — Realized & unrealized P/L, weighted average cost basis, win rate, profit factor, cash flow breakdown, and per-holding inspection.
- **Adaptive Multi-Platform UI Theme Engine** — Material 3 Dynamic Expressive UI by default, plus optional **Windows 11 (Fluent)** Acrylic styling and **Komi (Retro Store)** authentic pixel-font retro storefront cards (`Pixelify Sans` + `Space Mono`, vintage paper / CRT colors, `2.dp` sharp corners, `1.5.dp–2.dp` solid ink borders, and `3.dp–4.dp` hard offset shadows) seamlessly applied across every screen, card, dialog, sheet, switch, chip, button, and navigation bar.

## 📋 Changelog (v3.0)

- **Major Release Spotlight & Theme-Aware Changelog**:
  - Added a `"MAJOR RELEASE • v3.0"` spotlight banner inside **Settings > About & Developer** with a `"What's New"` badge and a full **Release Notes & Changelog** viewer categorized by **New Themes**, **Hidden Experimental Menu**, **Adaptive UI Architecture**, and **Performance & Polish**.
- **Adaptive Multi-Theme Engine (Material 3, Fluent, & Komi Retro Store)**:
  - **Material 3 (Default)**: Preserves the full dynamic Material You color scheme, expressive typography, and docked or centered pill navigation styles.
  - **Windows 11 (Fluent)**: Translucent Acrylic surfaces, `1.dp` vertical rim gradient borders, `40×20.dp` WinUI pill switches, top accent navigation indicator, and crisp WinUI corner geometry across every screen and dialog.
  - **Komi (Retro Store)**: Complete retro storefront theme featuring bundled `Pixelify Sans` display typography & `Space Mono` body/ledger copy, vintage cartridge paper / CRT phosphor terminal palettes, `2.dp` boxy corners, `1.5.dp–2.dp` solid ink borders, square pixel toggles, and `3.dp–4.dp` hard offset shadows.
  - Unlocked via a 7-tap gesture on **Settings > About > App Version** (with a one-tap **Hide / Reset** option), while **App Disguise & Custom Title** lives directly in **Settings > Appearance**.
- **System-Themed Home Widgets**: 1×2 and 2×2 Glance/RemoteViews widgets automatically matching system light/dark mode and dynamic Material You colors.
- **GitHub Auto-Update Hardening**: Added Atom feed fallback (`releases.atom`) for rate-limited GitHub API checks, direct release links, and retry controls.
- **Ledger & Settings Polish**: Unified Activity and Holdings search/sort bars with vertical floating scroll controls, and clean collapsed Settings sections on launch.

## 🛠️ Getting Started

### Download

Check the [GitHub Releases](https://github.com/abidursaim/LedgeX-/releases) page for versioned APK builds (e.g., `LedgeX-v3.0-debug.apk`).

To publish a new version on GitHub, bump `versionName` and `versionCode` in `app/build.gradle.kts` (and optionally push a `v*` tag such as `git tag v3.0 && git push origin v3.0`) — GitHub Actions automatically runs tests, builds the versioned APK, and publishes the release.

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
