# Security Policy

## Supported Versions

Security fixes apply to the latest active release line:

| Version | Status |
|---|---|
| `4.x` (`versionCode` 10) | Active development |
| `< 4.0` | Unsupported |

---

## Reporting a Vulnerability

If you discover a security vulnerability (for example: credential exposure, TLS validation bypass, path traversal in backup/import parsers, or unintended financial data leakage), please report it **privately** before opening a public issue:

- **Email**: `abidursaim@gmail.com` (Subject: `[LedgeX Security] Brief summary`)

Please include:
- A description of the issue and potential impact.
- Affected files or components.
- Steps or a proof-of-concept to reproduce the issue.

Do not include real user financial data or live credentials in reports.

---

## Security Architecture Overview

- **Local Data Isolation**: Portfolio accounts, ledger entries, and quotes are stored in private app storage via Room SQLite (`android:allowBackup="false"`).
- **Backup File Encryption**: User-configured backup encryption seals exported `JSON`, `CSV`, `TSV`, `ZIP`, scheduled local auto-backups, and remote uploads in `LXENC1` (**AES-256-GCM** + **PBKDF2-HMAC-SHA256**, `60,000` iterations) envelopes so raw backup files never expose plaintext records.
- **Credential Encryption**: Remote backup credentials (Nextcloud/WebDAV passwords or Custom HTTP Bearer tokens), the active backup encryption key, and optional user-supplied AI provider API keys (`AiKeyStore`) are protected via **Android Keystore (`AES/GCM/NoPadding`, 256-bit key)** before persistence.
- **App Lock & Opt-In Screen Shield**: Separate Biometric / Device PIN App Lock (`BiometricLockManager` via `androidx.biometric`) and an explicit opt-in **Screen Capture Shield** (`WindowManager.LayoutParams.FLAG_SECURE` in `MainActivity.kt`).
- **Transport Security**: `app/src/main/res/xml/network_security_config.xml` sets `cleartextTrafficPermitted="false"` by default, allowing cleartext HTTP solely for listed public CA AIA intermediate certificate endpoints used by `AiaResolvingTrustManager`, which still validates full chains against the Android system `X509TrustManager`.
- **Release Signing**: Release builds load signing paths and passwords strictly from environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`); production signing keys must never be committed to source control.
