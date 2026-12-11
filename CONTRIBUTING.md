# Contributing to LedgeX

Thank you for your interest in contributing to LedgeX! Every contribution — bug reports, market parser fixes, documentation updates, tests, and pull requests — is welcome.

---

## Reporting Bugs & Suggesting Features

Open an issue on the project's GitHub Issues page and include:

1. **App Version & Build**: Shown in **Settings → About** (`versionName` and `versionCode`).
2. **Android Version & Device Model**: e.g., Android 14 (API 34).
3. **Steps to Reproduce**: Clear sequence of actions leading to the issue.
4. **Expected vs. Actual Behavior**: Including error messages or stack traces if available.

> **Privacy Reminder**: Never attach unredacted portfolio backup files (`ledgex_backup.json`, CSV exports), passwords, tokens, or personal financial records to public GitHub issues.

---

## Development Setup

### Requirements

- **JDK 17** (used in CI; Java 11 source/target compatibility is configured in Gradle).
- **Android SDK** with **Compile SDK 36 (minor 1 / `platforms;android-36.1`)** and **Build-Tools 36.0.0** (matching `.github/workflows/build-apk.yml`).
- **Git** and the included Gradle Wrapper (`./gradlew`, configured for Gradle `9.3.1`).
- Android Studio is optional — all builds and tests work from the command line.

### Building & Testing Locally

```bash
# Run local JVM unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

Debug builds use `debug.keystore` at the repository root (generated automatically if needed with `android`/`androiddebugkey`). Release builds read `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` from environment variables and must never commit release keystores or passwords.

---

## Contribution Guidelines

### Code Style & Architecture
- Language: **Kotlin** with Jetpack Compose & Material 3 (`kotlin.code.style=official` in `gradle.properties`).
- Keep core portfolio records offline-first via local Room persistence.
- Assign `Modifier.testTag("snake_case_name")` on primary interactive Compose UI elements and keep `contentDescription` accurate for accessibility.

### Open-Source & Dependency Policy
To keep LedgeX auditable and free-software compatible:
- **No proprietary SDKs**: Do not add Google Play Services, Firebase, proprietary analytics, crash reporters, or ad networks.
- **FOSS-compatible dependencies & assets**: Any new library or bundled font/image/icon must use an OSI-approved or F-Droid-compatible free license (e.g., MIT, Apache-2.0, BSD, SIL OFL 1.1) and be documented in `THIRD_PARTY_LICENSES.md` and `NOTICE`.
- **Network transparency**: Any new network endpoint must be optional, respect user privacy, and be documented in `PRIVACY.md` and `README.md`.

### Pull Request Checklist
1. Fork the repository and create a focused branch from `main`.
2. Ensure the project compiles cleanly (`./gradlew assembleDebug`) and unit tests pass (`./gradlew :app:testDebugUnitTest`).
3. Update relevant documentation (`README.md`, `PRIVACY.md`, `THIRD_PARTY_LICENSES.md`) if dependencies, permissions, or network endpoints change.
4. Submit a clear Pull Request describing the problem solved and how it was tested.
