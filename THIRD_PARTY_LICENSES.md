# Third-Party Licenses and Attributions

LedgeX source code is licensed under the [MIT License](LICENSE). The application also incorporates open-source libraries, build/test dependencies, and bundled fonts that remain under their respective licenses.

> Note: Dependency versions and license metadata below reflect `gradle/libs.versions.toml`, `app/build.gradle.kts`, resolved Gradle dependency trees, Maven POM metadata, and embedded SFNT font tables present in this repository.

---

## 1. Runtime Dependencies (`releaseRuntimeClasspath`)

### Jetpack / AndroidX Libraries — Apache License 2.0
Copyright © The Android Open Source Project

| Group | Version(s) | Purpose in LedgeX | License |
|---|---|---|---|
| `androidx.core` (`core`, `core-ktx`, `core-viewtree`) | `1.0.0`, `1.18.0` | Core Android compatibility & Kotlin extensions | Apache-2.0 |
| `androidx.activity` (`activity`, `activity-compose`, `activity-ktx`) | `1.10.1` | Activity Compose integration & SAF launchers | Apache-2.0 |
| `androidx.appcompat` (`appcompat`, `appcompat-resources`) | `1.6.1` | AppCompat & Biometric UI support | Apache-2.0 |
| `androidx.biometric` (`biometric`) | `1.1.0` | Biometric & device credential app lock | Apache-2.0 |
| `androidx.compose.*` (`compose-bom` `2024.09.00`, `animation`, `foundation`, `material`, `material-icons-*`, `material3`, `runtime`, `ui`) | `1.7.0` / `1.7.1` / `1.3.0` | Jetpack Compose UI, Material 3 & icons | Apache-2.0 |
| `androidx.lifecycle` (`lifecycle-*`) | `2.8.7` | Lifecycle, ViewModel, and Compose state | Apache-2.0 |
| `androidx.room` (`room-runtime`, `room-ktx`, `room-common*`) | `2.7.0` | Local SQLite portfolio & market database | Apache-2.0 |
| `androidx.sqlite` (`sqlite`, `sqlite-framework*`) | `2.5.0` | SQLite bindings for Room | Apache-2.0 |
| `androidx.work` (`work-runtime`, `work-runtime-ktx`) | `2.10.0` | Scheduled backups, market briefs & update checks | Apache-2.0 |
| `androidx.graphics:graphics-path` | `1.0.1` | Vector path utilities (`libandroidx.graphics.path.so`) | Apache-2.0 |
| Other transitive `androidx.*` (`annotation`, `arch.core`, `autofill`, `collection`, `concurrent`, `cursoradapter`, `customview`, `drawerlayout`, `emoji2`, `exifinterface`, `fragment`, `interpolator`, `loader`, `profileinstaller`, `resourceinspection`, `savedstate`, `startup`, `tracing`, `vectordrawable`, `versionedparcelable`, `viewpager`) | Various (per resolved graph) | Transitive Jetpack support components | Apache-2.0 |

### Kotlin, Networking, Image Loading & Support Libraries

| Coordinate | Resolved Version | Purpose in LedgeX | License |
|---|---|---|---|
| `org.jetbrains.kotlin:kotlin-stdlib*` | `2.4.21` (and `1.9.0` jdk7/jdk8 shims) | Kotlin standard library | Apache-2.0 |
| `org.jetbrains.kotlinx:kotlinx-coroutines-android`, `kotlinx-coroutines-core*`, `kotlinx-coroutines-bom` | `1.10.2` | Asynchronous coroutines & Flow | Apache-2.0 |
| `com.squareup.okhttp3:okhttp` | `4.12.0` | HTTP client for exchange sync, remote backups & updates | Apache-2.0 |
| `com.squareup.okio:okio`, `okio-jvm` | `3.9.0` | Buffered I/O used by OkHttp & Coil | Apache-2.0 |
| `io.coil-kt:coil`, `coil-base`, `coil-compose`, `coil-compose-base` | `2.7.0` | Image loading in Compose UI | Apache-2.0 |
| `com.google.accompanist:accompanist-drawablepainter` | `0.32.0` | Drawable rendering bridge pulled by Coil Compose | Apache-2.0 |
| `org.jetbrains:annotations` | `23.0.0` | JetBrains static analysis annotations | Apache-2.0 |
| `org.jspecify:jspecify` | `1.0.0` | Nullness annotations (transitive via AndroidX) | Apache-2.0 |
| `com.google.guava:listenablefuture` | `1.0` | `ListenableFuture` interface (transitive via WorkManager/Concurrent) | Unspecified in Maven POM (`listenablefuture:1.0.pom` omits `<licenses>`; upstream Guava distributes it under Apache-2.0) |

---

## 2. Annotation Processing & Build-Time Dependencies (`kspReleaseKotlin`)

Used during compilation only; not packaged into the release APK.

| Coordinate | Resolved Version | Purpose | License (per POM) |
|---|---|---|---|
| `androidx.room:room-compiler` & `room-*` | `2.7.0` | Room DAO/Entity code generation | Apache-2.0 |
| `androidx.room:room-external-antlr` | `2.7.0` | SQL query parser for Room compile-time verification | BSD-3-Clause |
| `com.google.devtools.ksp:symbol-processing-api` | `2.0.10-1.0.24` | Kotlin Symbol Processing API | Apache-2.0 |
| `com.squareup:javapoet` / `kotlinpoet*` | `1.13.0` / `1.17.0` | Source generation | Apache-2.0 |
| `org.jetbrains.kotlinx:kotlinx-serialization-*` | `1.6.3` | Transitive KSP/Room metadata serialization | Apache-2.0 |
| `org.xerial:sqlite-jdbc` | `3.41.2.2` | Host-side SQLite verification for Room | Apache-2.0 |
| `org.checkerframework:checker-qual` | `3.42.0` | Type qualifier annotations | MIT |
| `com.google.auto:*`, `com.google.errorprone:*`, `com.google.code.findbugs:jsr305`, `com.intellij:annotations` | Various | Build-time annotations & helpers | Apache-2.0 (`auto-value-annotations:1.6.3`, `guava:33.2.1-jre`, `failureaccess:1.0.2`, and `commons-codec:1.15` omit `<licenses>` in POM; upstream projects use Apache-2.0) |

---

## 3. Test-Only Dependencies

Not included in release APKs.

| Coordinate | Resolved Version | License (per POM) |
|---|---|---|
| `junit:junit` | `4.13.2` | Eclipse Public License 1.0 (EPL-1.0) |
| `org.robolectric:*` (`robolectric`, `shadows-framework`, `nativeruntime`, etc.) | `4.16.1` | MIT License |
| `androidx.test.*` (`core`, `ext:junit`, `runner`, `espresso-core`) & `androidx.compose.ui:ui-test-*` | `1.6.1` / `1.3.0` / `1.6.2` / `3.7.0` / `1.7.0` | Apache-2.0 |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | `1.10.2` | Apache-2.0 |
| `org.ow2.asm:asm`, `asm-commons`, `asm-tree` | `9.8` | BSD-3-Clause |
| `org.bouncycastle:bcprov-jdk18on` | `1.81` | Bouncy Castle Licence (MIT-style) |
| `com.ibm.icu:icu4j` | `77.1` | Unicode-3.0 |
| `javax.annotation:javax.annotation-api` | `1.3.2` | CDDL + GPLv2 with classpath exception |
| `org.hamcrest:hamcrest-*` | `1.3` | License omitted in 1.3 POM (upstream Hamcrest 1.3 is BSD-3-Clause) |
| `com.google.guava:*`, `com.google.auto.value:*`, `com.google.testparameterinjector:*` | Various | License omitted in POMs (upstream Google Java libraries use Apache-2.0) |

---

## 4. Bundled Fonts (`app/src/main/res/font/`)

All 10 font files present in `app/src/main/res/font/` carry embedded SFNT license metadata referencing the **SIL Open Font License, Version 1.1 (OFL-1.1)**:

| File | Family Name | Copyright & Attribution (from embedded SFNT table) | License |
|---|---|---|---|
| `chakra_petch.ttf` | Chakra Petch | Copyright 2018 The Chakra Petch Project Authors (`https://github.com/m4rc1e/Chakra-Petch.git`) | SIL OFL 1.1 |
| `ibm_plex_mono.ttf` | IBM Plex Mono | Copyright 2017 IBM Corp. All rights reserved. | SIL OFL 1.1 |
| `jetbrains_mono.ttf` | JetBrains Mono | Copyright 2020 The JetBrains Mono Project Authors (`https://github.com/JetBrains/JetBrainsMono`) | SIL OFL 1.1 |
| `outfit.ttf` | Outfit Thin | Copyright 2021 The Outfit Project Authors (`https://github.com/Outfitio/Outfit-Fonts`) | SIL OFL 1.1 |
| `pixelify_sans.ttf` | Pixelify Sans | Copyright 2021 The Pixelify Sans Project Authors (`https://github.com/eifetx/Pixelify-Sans`) | SIL OFL 1.1 |
| `playfair_display.ttf` | Playfair Display | Copyright 2017 The Playfair Display Project Authors (`https://github.com/clauseggers/Playfair-Display`), with **Reserved Font Name "Playfair Display"** | SIL OFL 1.1 |
| `plus_jakarta_sans.ttf` | Plus Jakarta Sans | Copyright 2020 The Plus Jakarta Sans Project Authors (`https://github.com/tokotype/PlusJakartaSans`) | SIL OFL 1.1 |
| `space_grotesk.ttf` | Space Grotesk Light | Copyright 2020 The Space Grotesk Project Authors (`https://github.com/floriankarsten/space-grotesk`) | SIL OFL 1.1 |
| `space_mono.ttf` | Space Mono | Copyright 2016 The Space Mono Project Authors (`https://github.com/googlefonts/spacemono`) | SIL OFL 1.1 |
| `syne.ttf` | Syne | Copyright 2019 The Syne Project Authors (`https://gitlab.com/bonjour-monde/fonderie/syne-typeface`) | SIL OFL 1.1 |

---

## 5. UI Icons & Visual Assets

- **Material Icons**: Provided via `androidx.compose.material:material-icons-core` and `material-icons-extended` (Apache-2.0, The Android Open Source Project).
- **Custom Vector Drawables** (`app/src/main/res/drawable/ic_*.xml`, `widget_*.xml`): Original repository XML assets.
- **Raster Assets & Screenshots** (`ledgex_minimal_logo.png`, `ic_retro_launcher_logo.png`, `mipmap-*/ic_launcher*.png`, `developer_avatar.jpg`, `fastlane/metadata/android/en-US/images/icon.png`, `screenshots/*.png`): Project assets created/added for LedgeX (`developer_avatar.jpg` is a portrait asset for Abidur Saim; no embedded third-party copyright metadata is present).
