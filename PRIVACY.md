# Privacy Policy & Network Communication

LedgeX is an **offline-first** personal investment ledger and portfolio tracker for Android (`com.abidursaim.ledgex`). Core financial data is stored locally on your device, and LedgeX does **not** include analytics, crash reporting, advertising SDKs, or proprietary user-tracking frameworks.

---

## 1. Data Stored Locally on Your Device

All personal portfolio records and app settings are stored in local app storage:

- **Room SQLite Database**: Brokerage accounts, Buy/Sell/Deposit/Withdraw/Dividend records, fees, notes, cached stock directories, and market quotes.
- **SharedPreferences (`ledgex_prefs`, `ledgex_secure_backup`)**: UI theme, navigation bar style, app lock toggle, optional Market Brief schedule, update check preferences, and remote backup settings.
- **Android Keystore (`SecureBackupCredentialStore`)**: If you configure Nextcloud, WebDAV, or Custom HTTP backup sync, your server password or bearer token is encrypted locally using Android Keystore (`AES/GCM/NoPadding`) before being written to SharedPreferences.

LedgeX does **not** send your holdings, transactions, balances, or portfolio history to any developer-controlled server.

---

## 2. Permissions Used

Declared in `app/src/main/AndroidManifest.xml`:

| Permission | Purpose |
|---|---|
| `INTERNET` | Optional market data synchronization, user-configured remote backup sync, and GitHub Releases update checks |
| `USE_BIOMETRIC` | Optional Biometric / Device PIN lock screen (`BiometricLockManager`) |
| `POST_NOTIFICATIONS` | Optional scheduled Market Brief notifications and new GitHub release alerts |
| `RECEIVE_BOOT_COMPLETED` | Re-schedules enabled Market Brief alarms after device reboot or timezone/time changes |

LedgeX does **not** request location, contacts, camera, microphone, call log, storage-all-files, or advertising ID permissions.

### Local Region Detection

During initial setup or region selection (`CountrySuggestionsCatalog.detectBestRegion`), LedgeX checks `TelephonyManager.networkCountryIso` and `simCountryIso` (requiring no runtime permissions) as well as the system timezone and `Locale` **strictly locally on-device** to suggest default currencies and stock exchanges. This information is never transmitted off your device.

---

## 3. Network Communications (When & Why They Happen)

### A. Market Data Synchronization (User-Initiated or Opt-In Schedule)
- **When triggered**: Only when you tap sync/refresh in the app or enable the opt-in Market Brief background worker (disabled by default).
- **Endpoints contacted**:
  - **Dhaka Stock Exchange (DSE)**: `old.dsebd.org`, `dse.com.bd`, `dsebd.org`
  - **Chittagong Stock Exchange (CSE)**: `cse.com.bd`
  - **US Markets (NASDAQ / NYSE)**: `www.nasdaqtrader.com` (symbol directories) and `api.nasdaq.com` (market screener)
  - **Quote Fallback (`fetchLatestQuotePrice`)**: When refreshing an individual holding's quote price, LedgeX queries Yahoo Finance (`query1.finance.yahoo.com`) and, for US tickers if needed, Stooq (`stooq.com`) using only the ticker symbol.
  - **Custom Exchange / Proxy URL**: Any custom feed URL or market relay proxy URL you explicitly configure in Exchanges settings.
- **TLS AIA Intermediate Certificate Fetching**: `network_security_config.xml` restricts cleartext HTTP globally (`cleartextTrafficPermitted="false"`), except for specific public Certificate Authority AIA endpoints (`crt.sectigo.com`, `crt.comodoca.com`, `crt.usertrust.com`, `cacerts.digicert.com`, `aia.entrust.net`, `secure.globalsign.com`, `pki.goog`, `i.lencr.org`) so `StockExchangeSyncService`'s `AiaResolvingTrustManager` can resolve missing intermediate X.509 certificates while still enforcing full chain verification against the Android system trust store.

### B. GitHub Releases Update Checker & In-App Updater (`GitHubUpdateManager`)
- **Current Default Behavior**: Automatic periodic update checking (`AppUpdateWorker`) and launch-time checking (`isAutoCheckDue`) are **disabled by default** (`github_auto_update_enabled = false`, strictly opt-in). No GitHub API requests are made unless you manually tap **Check Now** or explicitly enable automatic update checks in **Settings → About**.
- **Optional Automatic Download**: When you enable automatic update checks (or run a manual check), **Auto-download updates** (`github_auto_download_enabled`, on by default) downloads and verifies new release APKs into app cache (`cacheDir/updates/`) so you can install with one tap. You can turn this off anytime in **Settings → About**. LedgeX **never** installs an APK silently without your explicit tap and Android's system package installer confirmation.
- **Endpoints contacted**: `https://api.github.com/repos/abidursaim/LedgeX-/releases/latest`, `/releases?per_page=10`, `https://github.com/abidursaim/LedgeX-/releases.atom`, `https://github.com/abidursaim/LedgeX-/releases/expanded_assets/<tag>`, and HTTPS GitHub release asset downloads (`github.com` / `*.githubusercontent.com`) with `User-Agent: LedgeX-Android/<versionName>`.
- **Data sent**: Standard HTTPS connection metadata (IP address and `User-Agent`). No device identifiers or financial records are sent.

### C. Remote Backup Sync (Disabled Until User-Configured)
- **Providers**: Nextcloud (WebDAV), generic WebDAV, or Custom HTTP (`PUT`/`GET`).
- **When triggered**: Only after you enter a server URL and run Test/Backup/Restore or enable Auto-sync after configuring a server.
- **Data sent**: Your `ledgex_backup.json` snapshot (accounts, ledger records, quotes, and non-secret app settings) plus the HTTP Basic/Bearer authorization header to the exact endpoint you configured.

### D. Optional AI Market Advisor (Disabled Until User Adds a Provider)
- **Providers**: User-configured Bring-Your-Own-Key (BYOK) endpoints for OpenRouter (free & paid), Google Gemini, OpenAI, Anthropic Claude, or Custom OpenAI-Compatible APIs (e.g. Groq, DeepSeek, or local Ollama/LM Studio).
- **Key Storage**: API keys are encrypted locally using Android Keystore (`AES/GCM/NoPadding` in `AiKeyStore`) and are never hardcoded, bundled, or sent to any developer-controlled server.
- **When triggered**: Only when you tap **Analyze**, run **Test Connection**, or have **Sync with Daily Brief notification** enabled with a configured provider.
- **Data sent**: Selected market catalog candidates around your chosen price band, portfolio totals/holdings, trade history summaries, and historical price bar stats are sent directly via HTTPS (or localhost for local models) to the exact AI provider endpoint you configured.

---

## 4. Android System Backup Isolation

`app/src/main/AndroidManifest.xml` declares `android:allowBackup="false"` and configures `app/src/main/res/xml/backup_rules.xml` and `app/src/main/res/xml/data_extraction_rules.xml` to explicitly exclude Room `database` files and `sharedpref` files from Android cloud backup and device-to-device transfer transports. Use LedgeX's manual Storage Access Framework export or user-configured local/remote backup features to move your records between devices.

---

## 5. Local Backup & Export

- **Manual Export / Restore**: Uses Android's Storage Access Framework (`CreateDocument` / `OpenDocument`) with no broad storage permissions to export or import `JSON`, `CSV`, `TSV`, or `ZIP` backups.
- **Scheduled Local Folder Snapshots (`LocalAutoBackupManager`)**: Uses `OpenDocumentTree` persistable folder access to periodically write `ledgex_auto_backup.json` strictly to the local/SD folder you select.
