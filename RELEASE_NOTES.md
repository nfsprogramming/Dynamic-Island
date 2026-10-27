Dynamic Island v1.1.0 — security hardening release

Highlights

- Floating Dynamic Island overlay rendered by a native Kotlin foreground service (TYPE_APPLICATION_OVERLAY) with spring physics (Jetpack DynamicAnimation), display-cutout anchoring, and tap/swipe gestures.
- Live content from the system: notifications (NotificationListenerService), active media sessions with waveform (MediaSessionManager), phone call states, charging, navigation, alarm, download progress, with strict priority preemption and auto-return.
- Flutter control center: master switch, guided 3-step permission onboarding, interactive in-app simulator, sizing/offset/radius calibration sliders persisted with shared_preferences.
- 100% on-device: no INTERNET permission and no network requests at runtime. The Inter font family is now bundled under assets/fonts, so typography no longer triggers any font downloads.

Security fixes in this release

- Release builds are no longer signed with the public debug key; the shipped APK is unsigned and must be signed with the owner's keystore (commands in README).
- Notification titles/text, caller names/numbers, alarm titles, download names and event session ids are no longer written to logcat.
- Platform-channel settings arguments (updateSettings, test triggers) are validated and clamped on both the Dart and Kotlin sides; persisted preferences are sanitized on load/save.
- Runtime broadcast receiver registration now uses RECEIVER_NOT_EXPORTED on Android 13+.
- Removed the unused VIBRATE permission and disabled android:allowBackup.
- R8 shrinking/resource shrinking enabled for release builds with keep rules for manifest-referenced Kotlin components.
- Toolchain modernised to build reproducibly on current Flutter: Gradle 9.5.0, AGP 9.3.1 (new DSL), Kotlin plugin 2.4.20, androidx core-ktx 1.17.0, coroutines 1.10.2.
- Added Dockerfile (digest-pinned, non-root APK builder), docker-compose.yml with cache volumes, .dockerignore, .env.example, and a tag-triggered GitHub Actions release workflow.

Install

- Download DynamicIsland-v1.1.0-release-unsigned.apk. It is unsigned: verify the SHA-256 in checksums.txt, then sign it with your own keystore using apksigner (see README "Release signing"), and install the signed APK on Android 8.0+.

Known issues

- The APK is unsigned by design; sideloading it as-is will be rejected by Android.
- shared_preferences_android still applies the Kotlin Gradle Plugin; a future Flutter release will require migrating that plugin to built-in Kotlin (upstream dependency, tracked in README limitations).
- Aggressive OEM battery managers may kill the always-on overlay service unless the user grants the battery-optimization exemption offered during onboarding.
