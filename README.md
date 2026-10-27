# Dynamic Island for Android

A high-performance, native Android Dynamic Island background overlay system built with **Flutter** for the intuitive control center and **Native Kotlin** for the floating overlay window (`TYPE_APPLICATION_OVERLAY`), real-time physics spring animations (`DynamicAnimation`), notification ingestion, and media session routing.

---

## Overview

Dynamic Island brings fluid, contextual multitasking to Android devices. Running as a persistent 24/7 foreground service, it floats seamlessly over apps and lockscreens to display incoming notifications, active media playback with real-time waveform visualization, and ongoing call states.

The system is designed with a **100% on-device, privacy-first architecture**—no internet permissions required, zero analytics tracking, and no external server dependencies.

```mermaid
flowchart TD
    subgraph Event_Producers ["1. System Ingestion"]
        NLS["NotificationListenerService<br/>(WhatsApp, Messages, System)"]
        MSM["MediaSessionManager<br/>(Spotify, YouTube Music)"]
        BER["SystemEventReceiver<br/>(Battery, Charging, Boot)"]
    end

    subgraph State_Engine ["2. Priority State Arbiter"]
        EM["IslandEventManager<br/>(Priority Preemption & Auto-Return)"]
        Timing["IslandTimingConfig<br/>(3.5s Notification Timeout)"]
    end

    subgraph Service_Host ["3. Service Host & Lifecycle"]
        IFS["IslandService<br/>(START_STICKY Foreground Service)"]
        Boot["BootReceiver<br/>(Auto-start on BOOT_COMPLETED)"]
    end

    subgraph Display_Layer ["4. Window Overlay Layer"]
        WC["CutoutPositionManager<br/>(DisplayCutout API 28+)"]
        Spring["IslandSpringEngine<br/>(SpringAnimation & SpringForce)"]
        Pill["PillView & PillGestureController<br/>(Tap, Long-Press, Swipe Dismiss)"]
    end

    NLS -->|Post / Cancel| EM
    MSM -->|Playback / Meta| EM
    BER -->|Power State| EM
    EM --- Timing
    EM -->|StateFlow / Events| IFS
    Boot -->|startForegroundService| IFS
    IFS --> WC
    IFS --> Spring
    Spring --> Pill
```

---

## Features (Implemented)

- **24/7 Foreground Overlay Service**: `IslandService` runs as a sticky Android foreground service (`START_STICKY`) with a low-importance notification channel to ensure zero OEM termination.
- **Physics-Based Spring Animations**: `IslandSpringEngine` utilizes Android Jetpack `DynamicAnimation` (`SpringForce` stiffness 280f, damping ratio 0.72f) for natural, organic morphing between idle, compact, and expanded cards.
- **Strict Priority Preemption State Machine**:
  1. **Priority 1 (Active Calls)**: Ongoing or incoming VoIP and cellular calls.
  2. **Priority 2 (Notifications)**: Incoming alerts preempt lower priority states for 3.5 seconds before auto-reverting.
  3. **Priority 3 (Media Playback)**: Persistent display while music or media is playing.
  4. **Priority 4 (Idle)**: Sleek, compact pill or fully hidden.
- **Live Media Session & Real-Time Waveform**: `MusicIslandView` and `WaveformVisualizer` monitor active OS media sessions (Spotify, YouTube Music, Apple Music) with track metadata, playback status, and animated audio waveforms.
- **Camera Cutout & Punch-Hole Calibration**: `CutoutPositionManager` queries `DisplayCutout` (Android 9.0+) to automatically wrap around center, left, or right camera punch holes.
- **Full Geometry & Sizing Controls**: Sliders in the Flutter Settings screen allow real-time calibration of:
  - Top Offset Margin (-15 dp to 150 dp)
  - Compact Pill Width & Height (60–420 dp $\times$ 20–90 dp)
  - Expanded Card Width & Height (180–480 dp $\times$ 60–350 dp)
  - Corner Radius (0–50 dp)
  - Auto-Hide when Idle toggle
  - Lockscreen visibility toggle
- **Interactive Pill Gestures**:
  - **Single Tap**: Expands the compact pill into a detailed card or launches the target application.
  - **Swipe (Horizontal/Vertical)**: Instantly dismisses temporary alerts.
  - **Outside Tap**: Automatically collapses expanded cards back to compact mode.
- **In-App Interactive Simulator**: Full-fidelity simulator in Flutter to test and preview spring dynamics, music playback, alerts, and sizing without needing system permissions.
- **Guided 3-Step Permission Onboarding**: Interactive permission setup for Overlay Drawing (`SYSTEM_ALERT_WINDOW`), Notification Listener Access (`BIND_NOTIFICATION_LISTENER_SERVICE`), and Battery Optimization Exemption (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`).
- **Boot Persistence**: `BootReceiver` automatically starts the overlay service on device boot (`BOOT_COMPLETED` and `QUICKBOOT_POWERON`).

---

## Tech Stack

| Layer | Technology | Purpose |
| :--- | :--- | :--- |
| **Control UI & Simulator** | Flutter 3 (Dart 3) | Control center, live preview simulator, sizing calibration UI |
| **Styling & Typography** | Bundled Inter fonts (`assets/fonts/`), Glassmorphism | Dark aesthetic (`#0D0D11`), glass cards, translucent blurs |
| **Persistence** | `shared_preferences` | User calibration settings storage across restarts |
| **System Overlay** | Android Kotlin (`WindowManager`) | `TYPE_APPLICATION_OVERLAY` with `FLAG_NOT_FOCUSABLE` |
| **Physics Animation** | `androidx.dynamicanimation` | `SpringAnimation` and `SpringForce` for fluid transitions |
| **Notification Pipeline** | `NotificationListenerService` | Real-time system notification interception and dismissal |
| **Media Pipeline** | `MediaSessionManager` | Active media session metadata and playback state monitoring |

---

## Architecture & Project Structure

```
Dynamic-Island/
├── android/
│   ├── app/
│   │   ├── build.gradle.kts          # Android build configuration & dependencies
│   │   └── src/main/
│   │       ├── AndroidManifest.xml   # Permissions, foreground services, broadcast receivers
│   │       └── kotlin/com/example/dynamic_island/
│   │           ├── MainActivity.kt   # Platform MethodChannel bridge
│   │           ├── overlay/          # WindowManager, Spring engine, Pill view, Waveform
│   │           │   ├── CutoutPositionManager.kt
│   │           │   ├── IslandSpringEngine.kt
│   │           │   ├── MusicIslandView.kt
│   │           │   ├── PillGestureController.kt
│   │           │   ├── PillView.kt
│   │           │   └── WaveformVisualizer.kt
│   │           ├── producers/        # Event ingestion (Notifications, Media, System)
│   │           │   ├── IslandNotificationListener.kt
│   │           │   ├── MediaSessionManager.kt
│   │           │   └── SystemEventReceiver.kt
│   │           ├── service/          # 24/7 Service host & Boot receiver
│   │           │   ├── BootReceiver.kt
│   │           │   ├── IslandAutoHideController.kt
│   │           │   └── IslandService.kt
│   │           └── state/            # State machine contracts, priority queue
│   │               ├── IslandEventManager.kt
│   │               ├── IslandTimingConfig.kt
│   │               ├── PillContent.kt
│   │               └── PillState.kt
├── lib/                              # Flutter Control Center Application
│   ├── main.dart                     # App entry point & theme initialization
│   ├── models/
│   │   ├── island_settings.dart      # Sizing & calibration model
│   │   └── island_state.dart         # Flutter-side UI state definitions
│   ├── screens/
│   │   ├── home_screen.dart          # Master switch, live simulator, test triggers
│   │   ├── onboarding_screen.dart    # 3-step permission checker
│   │   └── settings_screen.dart      # Sizing sliders & cutout alignment picker
│   ├── services/
│   │   └── dynamic_island_channel.dart # MethodChannel communication
│   └── widgets/
│       ├── glass_card.dart           # Glassmorphism container widget
│       ├── island_simulator.dart     # Canvas-drawn interactive pill preview
│       └── permission_tile.dart      # Permission status tile
├── assets/fonts/                     # Bundled Inter font weights (400/500/600/700/800)
├── test/
│   └── widget_test.dart              # Flutter smoke and widget tests
├── .github/workflows/release.yml     # Tag-triggered APK release workflow
├── Dockerfile                        # Digest-pinned, non-root APK build environment
├── docker-compose.yml                # One-shot APK build service with cache volumes
├── pubspec.yaml                      # Flutter dependencies and version specification
└── LICENSE                           # MIT License
```

---

## Prerequisites

- **Flutter SDK**: 3.50.x stable (project pins Dart SDK `^3.10.7`)
- **Android SDK**: Min SDK 26 (Android 8.0 Oreo), Target SDK from the pinned Flutter toolchain
- **Java / JDK**: OpenJDK 17

---

## Installation & Setup

1. **Clone the repository**:
   ```bash
   git clone https://github.com/nfsprogramming/Dynamic-Island.git
   cd Dynamic-Island
   ```

2. **Install Flutter dependencies**:
   ```bash
   flutter pub get
   ```

3. **Verify code quality**:
   ```bash
   flutter analyze
   flutter test
   ```

4. **Run on a connected Android device**:
   ```bash
   flutter run
   ```

---

## Android Permissions & Security

Dynamic Island requires specific Android system permissions to operate over the OS:

| Permission | Reason |
| :--- | :--- |
| `SYSTEM_ALERT_WINDOW` | Required to render `TYPE_APPLICATION_OVERLAY` window on top of other apps. |
| `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps the overlay service alive 24/7 without being killed by the Android system. |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Permits background monitoring of active media playback sessions. |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Grants access to display notification titles, text, and icons in the island. |
| `RECEIVE_BOOT_COMPLETED` | Restores the floating island automatically when the device is rebooted. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Exempts the service from aggressive OEM background execution limits. |
| `POST_NOTIFICATIONS` | Displays the low-priority persistent foreground service notification. |

> **Privacy Note**: Dynamic Island operates entirely on-device. The Inter font family is bundled under `assets/fonts/`, so the release APK performs **zero network requests** — no telemetry, no analytics, no font downloads, and the app declares no `INTERNET` permission.

---

## Building a Release APK

To compile the release APK:

```bash
flutter build apk --release
```

The compiled release package will be located at:
```
build/app/outputs/flutter-apk/app-release.apk
```

The release build is intentionally **unsigned** (the debug key is public and must never identify a shipped app). Sign it with your own keystore before distributing:

```bash
keytool -genkey -v -keystore release.keystore -alias island -keyalg RSA -keysize 4096 -validity 10000
zipalign -p 4 app-release.apk app-release-aligned.apk
apksigner sign --ks release.keystore --out DynamicIsland-v1.1.0-release.apk app-release-aligned.apk
```

Never commit `release.keystore`, `key.properties`, or `.env` — all are covered by `.gitignore`.

## Docker (APK build environment)

This project is an Android-only app: it has no backend and no Flutter web target, so the containerised workflow builds the **release APK**. The image is pinned by digest, runs the build as a non-root user, keeps no secrets, and exports caches into named volumes.

```bash
# Build the image and produce ./dist/DynamicIsland-v1.1.0-release-unsigned.apk
docker compose up --build

# Or run it as a one-shot job (recommended)
docker compose run --rm apk-builder

# Rebuild after changing pubspec/gradle files
docker compose build --no-cache apk-builder

# Watch the build log
docker compose logs -f apk-builder

# Stop/remove the finished service container
docker compose down

# Reset the cached dependencies (pub + gradle caches)
docker compose down -v
```

Copy `.env.example` to `.env` to change `BUILD_NAME` / `BUILD_NUMBER`. There is no URL to open once the build finishes — the deliverable lands in `./dist/` along with `checksums.txt`.

Scan the built image with:

```bash
trivy image dynamic-island/apk-builder:1.1.0
```

---

## Limitations

- **Aggressive OEM Battery Managers**: Devices from vendors like Xiaomi (MIUI/HyperOS), Huawei (EMUI), and Samsung (OneUI) may enforce non-standard background task killing. Make sure to complete Step 3 in the onboarding screen to exempt Dynamic Island from battery optimization.
- **Secure Input Fields**: When typing in password or payment fields, Android's `FLAG_SECURE` prevents overlays from intercepting or capturing touch events, as intended by system security policies.

---

## Contributing

Contributions, bug reports, and pull requests are welcome!
1. Fork the repository.
2. Create your feature branch (`git checkout -b feature/amazing-feature`).
3. Ensure static analysis and tests pass (`flutter analyze && flutter test`).
4. Commit your changes (`git commit -m 'Add amazing feature'`).
5. Push to the branch (`git push origin feature/amazing-feature`).
6. Open a Pull Request.

---

## License

This project is licensed under the **MIT License** - see the [LICENSE](LICENSE) file for details.
