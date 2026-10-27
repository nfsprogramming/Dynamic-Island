package com.example.dynamic_island

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.annotation.NonNull
import com.example.dynamic_island.service.IslandService
import com.example.dynamic_island.state.MediaTrackInfo
import com.example.dynamic_island.state.PillContent
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {

    private val CHANNEL = "com.example.dynamic_island/channel"

    override fun configureFlutterEngine(@NonNull flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL).setMethodCallHandler { call, result ->
            when (call.method) {
                "checkPermissions" -> {
                    val permissions = mapOf(
                        "overlay" to checkOverlayPermission(),
                        "notificationListener" to checkNotificationListenerPermission(),
                        "batteryOptimization" to checkBatteryOptimizationExemption()
                    )
                    result.success(permissions)
                }

                "requestOverlayPermission" -> {
                    requestOverlayPermission()
                    result.success(true)
                }

                "requestNotificationListenerPermission" -> {
                    requestNotificationListenerPermission()
                    result.success(true)
                }

                "requestBatteryOptimization" -> {
                    requestBatteryOptimization()
                    result.success(true)
                }

                "startIslandService" -> {
                    if (checkOverlayPermission()) {
                        IslandService.start(this)
                        result.success(true)
                    } else {
                        result.error("PERMISSION_DENIED", "Overlay permission not granted", null)
                    }
                }

                "stopIslandService" -> {
                    IslandService.stop(this)
                    result.success(true)
                }

                "isServiceRunning" -> {
                    result.success(IslandService.isRunning)
                }

                "updateSettings" -> {
                    val compactW = clampDimension(call.argument<Double>("compactWidth"), 210.0, 60.0, 420.0)
                    val compactH = clampDimension(call.argument<Double>("compactHeight"), 46.0, 20.0, 90.0)
                    val expandedW = clampDimension(call.argument<Double>("expandedWidth"), 355.0, 180.0, 480.0)
                    val expandedH = clampDimension(call.argument<Double>("expandedHeight"), 160.0, 60.0, 350.0)
                    val topMargin = clampDimension(call.argument<Double>("topMargin"), 12.0, -15.0, 150.0)
                    val radius = clampDimension(call.argument<Double>("cornerRadius"), 23.0, 0.0, 50.0)
                    val hideWhenIdle = call.argument<Boolean>("hideWhenIdle") ?: true
                    val showOnLockscreen = call.argument<Boolean>("showOnLockscreen") ?: true

                    IslandService.instance?.let { service ->
                        service.customCompactW = compactW
                        service.customCompactH = compactH
                        service.customExpandedW = expandedW
                        service.customExpandedH = expandedH
                        service.customTopMargin = topMargin
                        service.customCornerRadius = radius
                        service.hideWhenIdle = hideWhenIdle
                        service.showOnLockscreen = showOnLockscreen
                    }
                    result.success(true)
                }

                "testTriggerNotification" -> {
                    val title = sanitizeText(call.argument<String>("title"), "WhatsApp • Alex")
                    val message = sanitizeText(call.argument<String>("message"), "Hey! Are we meeting for coffee today?")
                    val notif = PillContent.Notification(
                        id = "test_${System.currentTimeMillis()}",
                        title = title,
                        text = message,
                        packageName = "com.whatsapp",
                        appName = "WhatsApp"
                    )
                    IslandService.instance?.eventManager?.onNotificationPosted(notif)
                    result.success(true)
                }

                "testTriggerMedia" -> {
                    val title = sanitizeText(call.argument<String>("title"), "Starboy")
                    val artist = sanitizeText(call.argument<String>("artist"), "The Weeknd ft. Daft Punk")
                    val isPlaying = call.argument<Boolean>("isPlaying") ?: true
                    val media = PillContent.Music(
                        track = MediaTrackInfo(
                            title = title,
                            artist = artist,
                            isPlaying = isPlaying,
                            packageName = "com.spotify.music",
                            trackId = "test_starboy"
                        )
                    )
                    IslandService.instance?.eventManager?.onMediaUpdated(media)
                    result.success(true)
                }

                "testTriggerCall" -> {
                    val caller = sanitizeText(call.argument<String>("caller"), "Sarah Jenkins")
                    val isOngoing = call.argument<Boolean>("isOngoing") ?: true
                    val callState = PillContent.Call(
                        callerName = caller,
                        callerNumber = "+1 (555) 019-2834",
                        isIncoming = !isOngoing,
                        isOngoing = isOngoing
                    )
                    IslandService.instance?.eventManager?.onCallUpdated(callState)
                    result.success(true)
                }

                "testReset" -> {
                    IslandService.instance?.eventManager?.reset()
                    result.success(true)
                }

                else -> {
                    result.notImplemented()
                }
            }
        }
    }

    /**
     * Validates a dimension received over the platform channel. Rejects null,
     * NaN and infinite values and clamps to the same ranges the Flutter UI
     * enforces, so a malformed argument can never produce a zero/negative or
     * screen-filling overlay window.
     */
    private fun clampDimension(value: Double?, default: Double, min: Double, max: Double): Float {
        if (value == null || value.isNaN() || value.isInfinite()) return default.toFloat()
        return value.coerceIn(min, max).toFloat()
    }

    /**
     * Validates a free-text argument: null/blank falls back to the provided
     * default and long strings are truncated so they cannot overflow the
     * overlay TextViews.
     */
    private fun sanitizeText(value: String?, default: String): String {
        val trimmed = value?.trim().orEmpty()
        if (trimmed.isBlank()) return default
        return if (trimmed.length > 120) trimmed.take(120) else trimmed
    }

    private fun checkOverlayPermission(): Boolean {
        return Settings.canDrawOverlays(this)
    }

    private fun requestOverlayPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun checkNotificationListenerPermission(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        return flat != null && flat.contains(packageName)
    }

    private fun requestNotificationListenerPermission() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        startActivity(intent)
    }

    private fun checkBatteryOptimizationExemption(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    private fun requestBatteryOptimization() {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            startActivity(fallback)
        }
    }
}
