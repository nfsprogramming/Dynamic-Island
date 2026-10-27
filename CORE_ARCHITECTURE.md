# Dynamic Island: Core Architecture Specification

> **Purpose**: A pure, UI-agnostic architectural blueprint for building an Android Dynamic Island background overlay system from scratch.

---

## 1. System Topology

```mermaid
flowchart TD
    subgraph Event_Producers ["1. Event Producers"]
        NLS["NotificationListenerService"]
        MSM["MediaSessionManager"]
        BR["Hardware / Battery Broadcasts"]
    end

    subgraph Core_Engine ["2. State Arbiter & Engine"]
        SA["StateArbiter (Priority Reducer)"]
        StateFlow["StateFlow&lt;PillState&gt;"]
    end

    subgraph Service_Host ["3. Service Host & Lifecycle"]
        IFS["IslandForegroundService (START_STICKY)"]
        Boot["BootReceiver (BOOT_COMPLETED)"]
    end

    subgraph Display_Layer ["4. Window Overlay Layer"]
        WC["IslandWindowController (WindowManager)"]
        Overlay["TYPE_APPLICATION_OVERLAY Window"]
    end

    NLS -->|Post / Remove| SA
    MSM -->|Playback / Meta| SA
    BR -->|Power State| SA
    SA --> StateFlow
    StateFlow --> IFS
    Boot -->|startForegroundService| IFS
    IFS -->|Attach / Update / Detach| WC
    WC --> Overlay
```

---

## 2. The 4 Fundamental Subsystems

| Subsystem | Responsibilities | Core Android APIs |
| :--- | :--- | :--- |
| **1. Event Ingestion** | Captures incoming notifications, dismissals, active media sessions, and power events without polling. | `NotificationListenerService`, `MediaSessionManager`, `BroadcastReceiver` |
| **2. State Arbiter** | Priority evaluation, temporary vs. persistent states, preemption, and auto-return timers. | Kotlin Coroutines `StateFlow`, Timers/Handlers |
| **3. Service Lifecycle** | Keeps the process alive 24/7 as a foreground service; handles system kill/restarts and boot launch. | `android.app.Service`, `startForeground()`, `START_STICKY`, `RECEIVE_BOOT_COMPLETED` |
| **4. Overlay Window** | Draws the floating pill on top of the entire OS without stealing keyboard focus or obstructing gestures. | `android.view.WindowManager`, `TYPE_APPLICATION_OVERLAY`, `FLAG_NOT_FOCUSABLE` |

---

## 3. Pure State Model

```kotlin
sealed interface PillState {
    /** Overlay is hidden or collapsed into zero dimensions */
    data object Idle : PillState

    /** Active notification or grouped notification count */
    data class Notification(
        val id: String,
        val title: String,
        val text: String,
        val packageName: String,
        val count: Int = 1,
        val isOngoing: Boolean = false,
        val priorityScore: Float = 0f
    ) : PillState

    /** Active audio playback */
    data class Media(
        val title: String,
        val artist: String?,
        val isPlaying: Boolean,
        val packageName: String
    ) : PillState

    /** Ongoing or incoming VoIP / cellular call */
    data class Call(
        val caller: String,
        val isOngoing: Boolean
    ) : PillState
}
```

---

## 4. Priority Hierarchy & Preemption Rules

```
Priority 1: Active Call (Ongoing — persistent until hang up)
     │
Priority 2: Notification (Temporary — preempts Media for 3.5s timeout)
     │
Priority 3: Media Playback (Persistent while audio session is active)
     │
Priority 4: Idle / Hidden (Zero dimension surface)
```

### Preemption Flow:
1. **Media is active** $\rightarrow$ Emit `PillState.Media`.
2. **Notification arrives** $\rightarrow$ Preempts display $\rightarrow$ Emit `PillState.Notification` $\rightarrow$ Start 3500ms timeout.
3. **Timeout expires or user swipes away**:
   - If media session is still active $\rightarrow$ Revert to `PillState.Media`.
   - If no media active $\rightarrow$ Revert to `PillState.Idle`.

---

## 5. Overlay Window Rules (`WindowManager`)

```kotlin
val params = WindowManager.LayoutParams(
    WindowManager.LayoutParams.WRAP_CONTENT,
    WindowManager.LayoutParams.WRAP_CONTENT,
    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
    // Critical overlay flags:
    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or      // Do NOT steal keyboard/input focus
    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or   // Render into the status bar space
    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or   // Allow precision positioning
    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,  // Detect taps outside pill to collapse
    PixelFormat.TRANSLUCENT                               // Transparent background outside pill
).apply {
    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
    // Ensure overlay draws behind camera punch-holes / notches safely
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }
}
```

---

## 6. Minimal Scratch Project Structure

```
com.example.dynamicisland/
├── state/
│   ├── PillState.kt              # Sealed state contracts
│   └── StateArbiter.kt           # Preemption, priority queue, and timeout manager
├── producers/
│   ├── NotificationIngester.kt   # NotificationListenerService implementation
│   └── MediaIngester.kt          # MediaSessionManager active sessions listener
├── overlay/
│   ├── WindowController.kt       # Raw WindowManager add / update / remove logic
│   └── TouchRouter.kt            # GestureDetector for Tap (Expand) and Swipe (Dismiss)
└── service/
    ├── IslandForegroundService.kt# Lifecycle daemon, NotificationChannel, startForeground
    └── BootReceiver.kt           # BOOT_COMPLETED auto-launch
```

---

## 7. Required Android Permissions

```xml
<!-- Overlay Drawing -->
<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />

<!-- 24/7 Background Execution -->
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
<uses-permission android:name="android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" />

<!-- Event Access -->
<uses-permission android:name="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```
