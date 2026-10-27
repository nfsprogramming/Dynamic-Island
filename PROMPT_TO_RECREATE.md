# Prompt to Recreate Dynamic Island From Scratch

Copy and paste the prompt below into an AI agent or use it as a complete project specification to build the Dynamic Island background overlay from scratch.

---

```markdown
# Task: Build a High-Performance Android Dynamic Island Notification Pill From Scratch

## Objective
Build a native Android Dynamic Island background overlay system in Kotlin. The system must render a persistent, floating notification pill over other apps using `WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY`, driven by a 24/7 Foreground Service, with physics-based spring animations, gesture recognition, media session integration, and notification routing.

Do NOT use `AccessibilityService`. Build this with clean, modular, privacy-first architecture (100% on-device, no network calls).

---

## Technical Specifications
* **Language**: Kotlin
* **Minimum SDK**: API 26 (Android 8.0+)
* **Target SDK**: API 34+ (Android 14+)
* **Overlay Mechanism**: `WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY`
* **Service Architecture**: Sticky Foreground `Service` with dedicated `IMPORTANCE_LOW` channel
* **Animations**: Physics-based springs (`androidx.dynamicanimation:dynamicanimation`)

---

## Architecture Requirements

Split the codebase strictly into these modular components:

```
com.example.dynamicisland/
├── state/
│   ├── PillState.kt              # Sealed interface for UI state (Idle, Notification, Media, Call)
│   └── StateArbiter.kt           # State machine managing priority preemption and timeouts
├── producers/
│   ├── NotificationListener.kt   # Extends NotificationListenerService to ingest notifications
│   └── MediaSessionIngester.kt   # Monitors active MediaControllers for music metadata & state
├── overlay/
│   ├── IslandWindowController.kt # WindowManager lifecycle, flags, display cutouts, and positioning
│   ├── IslandAnimationController.kt # SpringAnimation & SpringForce engine for size and radius
│   └── PillView.kt               # Custom ViewGroup with Compact/Expanded modes & GestureDetector
└── service/
    ├── IslandService.kt          # Sticky Foreground Service host coordinating state and overlay
    └── BootReceiver.kt           # BroadcastReceiver starting IslandService on BOOT_COMPLETED
```

---

## Step-by-Step Implementation Instructions

### 1. State Model (`PillState.kt`)
Define an immutable sealed hierarchy:
* `PillState.Idle`
* `PillState.Notification(id, title, text, packageName, count, icon, contentIntent, isOngoing)`
* `PillState.Media(title, artist, isPlaying, albumArt, packageName)`
* `PillState.Call(caller, isOngoing, intent, actions)`

### 2. State Arbiter & Priority Logic (`StateArbiter.kt`)
Implement priority hierarchy and auto-return:
* **Priority**: Call (1) > Notification (2) > Media (3) > Idle (4).
* Incoming notifications temporarily preempt media for 3.5 seconds.
* Upon notification dismissal or timeout:
  - If media is active $\rightarrow$ return to `PillState.Media`.
  - Otherwise $\rightarrow$ return to `PillState.Idle`.

### 3. Window Overlay Controller (`IslandWindowController.kt`)
* Attach/detach views using `WindowManager`.
* Layout parameters:
  - `TYPE_APPLICATION_OVERLAY`
  - `FLAG_NOT_FOCUSABLE` (never steal keyboard/input focus)
  - `FLAG_LAYOUT_IN_SCREEN` and `FLAG_LAYOUT_NO_LIMITS`
  - `FLAG_WATCH_OUTSIDE_TOUCH` (collapse expanded pill when tapping outside)
  - `PixelFormat.TRANSLUCENT`
  - `Gravity.TOP or Gravity.CENTER_HORIZONTAL`
  - `layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS` (API 28+)
* Support portrait and landscape X/Y coordinate offsets.

### 4. Spring Animation Engine (`IslandAnimationController.kt`)
* Use `SpringAnimation` and `SpringForce` (stiffness ~280f, dampingRatio ~0.72f).
* Smoothly interpolate width, height, and corner radius between states:
  - Compact Pill: ~200dp width $\times$ 50dp height (25dp radius)
  - Expanded Card: ~350dp width $\times$ 180dp height (24dp radius)
  - Idle / Hidden: 0dp $\times$ 0dp

### 5. Custom Pill View & Gestures (`PillView.kt`)
* Custom ViewGroup hosting Compact layout, Expanded layout, and Media layout.
* Integrate `GestureDetector`:
  - **Single Tap**: Expand compact pill into card / launch content intent.
  - **Long Press**: Manual card expansion.
  - **Swipe (Horizontal/Vertical)**: Dismiss temporary notification pill.
* Implement `performClick()` for accessibility semantics.

### 6. Sticky Foreground Service (`IslandService.kt`)
* Inherits from `android.app.Service`.
* `onCreate()`: Creates `NotificationChannel` with `IMPORTANCE_LOW` and calls `startForeground()`.
* `onStartCommand()`: Returns `START_STICKY`.
* Exposes public thread-safe API: `addPill()`, `removePill()`, `updatePill(state: PillState)`.
* Clean teardown in `onDestroy()`: detaches window overlay and cancels coroutine scopes.

### 7. Ingesting Events
* **NotificationListener**: Extends `NotificationListenerService`, filters out internal/ongoing noise, feeds top notifications to `StateArbiter`.
* **MediaSessionIngester**: Registers `addOnActiveSessionsChangedListener` with `MediaSessionManager` to capture playback changes.

### 8. Boot Persistence (`BootReceiver.kt`)
* Intercepts `android.intent.action.BOOT_COMPLETED`.
* Starts `IslandService` via `ContextCompat.startForegroundService()` if `Settings.canDrawOverlays(context)` is true.

### 9. Guided Onboarding (`OnboardingActivity.kt`)
* 3-step permission checker:
  1. System Overlay: `Settings.ACTION_MANAGE_OVERLAY_PERMISSION`
  2. Notification Access: `Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`
  3. Battery Optimization Exemption: `Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`

### 10. Manifest Declaration (`AndroidManifest.xml`)
* Permissions:
  ```xml
  <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
  <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
  <uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />
  <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />
  <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
  <uses-permission android:name="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE" />
  <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
  <uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />
  ```
* Service entry:
  ```xml
  <service
      android:name=".service.IslandService"
      android:enabled="true"
      android:exported="false"
      android:foregroundServiceType="specialUse|mediaPlayback">
      <property
          android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE"
          android:value="Dynamic notification and media status overlay pill" />
  </service>
  ```
```
