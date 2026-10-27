package com.example.dynamic_island.state

import android.app.PendingIntent
import android.graphics.Bitmap

/**
 * Universal sealed hierarchy describing what the Dynamic Island is showing.
 * PillState describes the size (IDLE, COMPACT, EXPANDED).
 * PillContent describes the content.
 */
sealed class PillContent {

    /**
     * Unique identifier for session-level dismissal.
     */
    abstract val sessionId: String

    /**
     * Whether this event is ongoing/persistent (e.g. playing music, call, timer)
     * or temporary (e.g. notification, charging connection).
     */
    abstract val isOngoing: Boolean

    /**
     * Empty content when island is idle.
     */
    data object Empty : PillContent() {
        override val sessionId: String = "empty"
        override val isOngoing: Boolean = false
    }

    /**
     * Notification event (messages, emails, alerts).
     */
    data class Notification(
        val id: String,
        val title: String,
        val text: String,
        val packageName: String,
        val appName: String,
        val icon: Bitmap? = null,
        val contentIntent: PendingIntent? = null,
        val groupCount: Int = 1,
        override val isOngoing: Boolean = false,
        val isCritical: Boolean = false
    ) : PillContent() {
        override val sessionId: String = "notif_$id"
    }

    /**
     * Active music / media playback.
     */
    data class Music(
        val track: MediaTrackInfo
    ) : PillContent() {
        override val sessionId: String = "music_${track.trackId.ifBlank { track.title }}"
        override val isOngoing: Boolean = track.isPlaying
    }

    /**
     * Phone or VoIP call.
     */
    data class Call(
        val callerName: String,
        val callerNumber: String? = null,
        val callerPhoto: Bitmap? = null,
        val isIncoming: Boolean = true,
        override val isOngoing: Boolean = true,
        val durationSeconds: Long = 0L,
        val answerIntent: PendingIntent? = null,
        val rejectIntent: PendingIntent? = null
    ) : PillContent() {
        override val sessionId: String = "call_${callerName}_${callerNumber ?: ""}"
    }

    /**
     * Battery / charging state.
     */
    data class Charging(
        val batteryLevel: Int,
        val isFastCharging: Boolean = false,
        val chargingType: String = "Charging"
    ) : PillContent() {
        override val sessionId: String = "charging_$batteryLevel"
        override val isOngoing: Boolean = false
    }

    /**
     * Active timer countdown.
     */
    data class Timer(
        val title: String = "Timer",
        val remainingSeconds: Long,
        val totalSeconds: Long,
        val isRunning: Boolean = true,
        val pauseResumeIntent: PendingIntent? = null
    ) : PillContent() {
        override val sessionId: String = "timer_${title}_$totalSeconds"
        override val isOngoing: Boolean = isRunning && remainingSeconds > 0
    }

    /**
     * Alarm ringing or upcoming.
     */
    data class Alarm(
        val title: String = "Alarm",
        val timeText: String,
        val dismissIntent: PendingIntent? = null,
        val snoozeIntent: PendingIntent? = null
    ) : PillContent() {
        override val sessionId: String = "alarm_${title}_$timeText"
        override val isOngoing: Boolean = true
    }

    /**
     * File or app download progress.
     */
    data class Download(
        val fileName: String,
        val progressPercent: Int,
        val downloadSpeed: String? = null,
        val isCompleted: Boolean = false
    ) : PillContent() {
        override val sessionId: String = "download_$fileName"
        override val isOngoing: Boolean = !isCompleted
    }

    /**
     * Turn-by-turn navigation.
     */
    data class Navigation(
        val instruction: String,
        val distance: String,
        val roadName: String? = null,
        val maneuverIcon: Bitmap? = null
    ) : PillContent() {
        override val sessionId: String = "nav_${instruction}_$distance"
        override val isOngoing: Boolean = true
    }

    /**
     * System events (Bluetooth, Wi-Fi, Hotspot, Screenshot, etc.)
     */
    data class SystemEvent(
        val title: String,
        val subtitle: String? = null,
        val iconRes: Int? = null,
        val iconBitmap: Bitmap? = null
    ) : PillContent() {
        override val sessionId: String = "sysevent_${title}_${subtitle ?: ""}"
        override val isOngoing: Boolean = false
    }
}
