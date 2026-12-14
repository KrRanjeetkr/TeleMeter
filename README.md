<<<<<<< HEAD
# Telemetry Launcher

**Telemetry Launcher** is an Android home-screen launcher that doubles as a privacy-friendly, on-device **device telemetry dashboard**. It replaces your home screen while quietly recording screen time, data usage, cache growth, device health, and package install/uninstall events — all stored **locally** on the device, with nothing sent to any server.

> Package: `com.trident.telemetry` · App name: **Telemetry Launcher** · Version 1.2

<p align="center">
  <img src="docs/screenshot-dashboard.png" alt="Telemetry Launcher dashboard" width="320">
</p>

> _The Home dashboard, captured from a debug build running on an Android emulator (API 37). Usage figures are low because the emulator was freshly booted — on a real device the KPI cards, hourly chart, and category breakdown fill out with daily activity._

---

## Features

The app is organized into **five bottom-navigation destinations**:

| Screen | What it does |
| --- | --- |
| **Home (Dashboard)** | KPI cards for screen time, reclaimable cache, internet usage, and device health; an hourly screen-time + temperature chart; a screen-time-by-category donut; and a searchable, sortable list of every tracked app. |
| **All Logs** | A chronological, filterable audit feed — app foreground sessions, package install/update/uninstall events, boot events, and telemetry sync runs. |
| **App Drawer** | A grid of all launchable apps. Tap to launch; long-press to open the system **App Info** screen. |
| **Storage** | Device cache headline with a one-tap **Clear Cache** (only *this* app's cache & temp files are wiped — no other app is touched), plus a read-only per-app cache breakdown. |
| **Analytics** | Multi-day trends: daily screen time, Wi-Fi vs. mobile data, and peak-temperature history. |

### Telemetry captured
- **Screen time** — per-app foreground time, unlock count, launch count, hourly rollups, and individual foreground sessions.
- **Network usage** — Wi-Fi vs. mobile bytes, per app and in total.
- **Device health** — live temperature, battery level & health, charging state, and thermal status.
- **Storage / cache** — reclaimable cache per app.
- **System events** — package added / replaced / removed and boot events, via broadcast receivers.

### Why it stores its own copy
Android purges `UsageStats` after roughly **7 days**. A background **WorkManager** job (`TelemetrySyncWorker`) snapshots live telemetry into a local **Room** database every ~30 minutes (and on demand), so historical records survive well past that window. Sync is re-scheduled automatically after reboot.

---

## Tech stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3 (custom dark "DeepSlate" theme)
- **Architecture:** MVVM — Compose screens → ViewModels → repositories → Room / system services
- **DI:** Hilt (with `HiltWorker`)
- **Persistence:** Room (`telemetry.db`) + DataStore Preferences
- **Background work:** WorkManager
- **Navigation:** Navigation-Compose
- **Images:** Coil (app icons)
- **Permissions UX:** Accompanist Permissions
- **Build:** Gradle (Kotlin DSL) + KSP

### Project layout

```
app/src/main/java/com/trident/telemetry/
├── TelemetryApp.kt            # Application + Hilt + WorkManager config
├── MainActivity.kt            # Single-activity Compose host (also the HOME launcher)
├── core/util/                 # Date keys, formatters, file cleaner
├── data/
│   ├── local/                 # Room database, entities, DAOs
│   └── repository/            # Usage, network, device-health, storage, launcher repos
├── domain/model/              # Usage, network, storage, health, category models
├── di/                        # Hilt modules
├── receiver/                  # Package-lifecycle + boot-completed receivers
├── worker/                    # TelemetrySyncWorker + scheduler
└── ui/
    ├── theme/ components/ navigation/
    ├── onboarding/            # Permission onboarding flow
    └── screens/               # home, logs, drawer, storage, analytics
```

---

## Permissions

The app requests the following (declared in `AndroidManifest.xml`):

| Permission | Purpose |
| --- | --- |
| `PACKAGE_USAGE_STATS` | Read app screen-time / usage (user grants via **Settings → Usage access**). |
| `QUERY_ALL_PACKAGES` | List installed & launchable apps for the drawer and per-app records. |
| `ACCESS_NETWORK_STATE` | Attribute Wi-Fi vs. mobile data usage. |
| `RECEIVE_BOOT_COMPLETED` | Re-schedule telemetry sync after a reboot. |
| `REQUEST_DELETE_PACKAGES` | Offer uninstall from the app drawer / records. |
| `FOREGROUND_SERVICE` | Keep periodic telemetry work reliable. |
| `POST_NOTIFICATIONS` | Surface sync / status notifications. |

Usage access is a special-access permission and must be granted manually by the user; the onboarding flow guides them to the right system screen.

---

## Building & running

### Requirements
- Android Studio (latest stable) with **JDK 17**
- Android SDK **compileSdk 36**, **minSdk 29** (Android 10), **targetSdk 36**

### Build from the command line
```bash
# Debug build
./gradlew assembleDebug

# Install to a connected device/emulator
./gradlew installDebug

# Run unit tests
./gradlew test
```

The debug APK is written to `app/build/outputs/apk/debug/`.

### Release signing
Release builds are signed from a local, **uncommitted** `keystore.properties` at the project root:

```properties
storeFile=/absolute/path/to/release.keystore
storePassword=••••••
keyAlias=••••••
keyPassword=••••••
```

If the file is absent (a fresh clone or CI without secrets), the release build simply stays **unsigned** instead of failing; debug builds are unaffected. Release builds also enable R8 minification and resource shrinking.

### Set it as the home launcher
After installing, press **Home** and choose **Telemetry Launcher** (set as default if you want it permanent). The activity registers both the standard `LAUNCHER` and the `HOME` intent filters.

---

## Privacy

All telemetry stays **on the device** in a local Room database. The app has no networking/analytics dependencies and sends no usage data off-device.

---

## License

No license file is currently included in this repository. Add one (e.g. `LICENSE`) to declare usage terms before distributing.
=======
# TeleMeter
>>>>>>> db8047d4e9d78c2f01833d402cbec9acf5716851
