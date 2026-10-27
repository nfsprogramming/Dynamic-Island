package com.example.dynamic_island.state

import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Universal Island Event Manager & Priority Arbiter.
 * Coordinates multiple concurrent event sources and ensures lower-priority/persistent
 * events (like active music playback) are seamlessly restored after temporary events
 * (such as incoming notifications or charging connections) expire.
 *
 * Priority Hierarchy:
 * 1. CALL
 * 2. CRITICAL NOTIFICATION
 * 3. MEDIA (Music / Podcasts)
 * 4. TIMER / ALARM
 * 5. IMPORTANT SYSTEM EVENT
 * 6. NORMAL NOTIFICATION
 * 7. CHARGING
 */
class IslandEventManager(private val scope: CoroutineScope) {

    companion object {
        private const val TAG = "IslandEventManager"
    }

    private val _currentContent = MutableStateFlow<PillContent>(PillContent.Empty)
    val currentContent: StateFlow<PillContent> = _currentContent.asStateFlow()

    // Persistent & Active Event Slots
    private var activeCall: PillContent.Call? = null
    private var activeMedia: PillContent.Music? = null
    private var activeTimer: PillContent.Timer? = null
    private var activeAlarm: PillContent.Alarm? = null
    private var activeNavigation: PillContent.Navigation? = null
    private var activeDownload: PillContent.Download? = null

    // Temporary Preemption Slots
    private var temporaryNotification: PillContent.Notification? = null
    private var temporaryCharging: PillContent.Charging? = null
    private var temporarySystemEvent: PillContent.SystemEvent? = null

    // Cache of active notifications
    private val notificationMap = ConcurrentHashMap<String, PillContent.Notification>()

    // Event change listener
    var onContentUpdated: ((PillContent) -> Unit)? = null

    // --- Ingestion Methods ---

    fun onCallUpdated(call: PillContent.Call?) {
        Log.d(TAG, "[PILL] Call updated: ${call?.callerName} (ongoing: ${call?.isOngoing})")
        activeCall = call
        reevaluateContent()
    }

    fun onMediaUpdated(music: PillContent.Music?) {
        Log.d(TAG, "[PILL] Media updated: ${music?.track?.title} (playing: ${music?.track?.isPlaying})")
        activeMedia = music
        reevaluateContent()
    }

    fun onTimerUpdated(timer: PillContent.Timer?) {
        Log.d(TAG, "[PILL] Timer updated: ${timer?.remainingSeconds}s (running: ${timer?.isRunning})")
        activeTimer = timer
        reevaluateContent()
    }

    fun onAlarmUpdated(alarm: PillContent.Alarm?) {
        Log.d(TAG, "[PILL] Alarm updated: ${alarm?.title}")
        activeAlarm = alarm
        reevaluateContent()
    }

    fun onNavigationUpdated(nav: PillContent.Navigation?) {
        Log.d(TAG, "[PILL] Navigation updated: ${nav?.instruction}")
        activeNavigation = nav
        reevaluateContent()
    }

    fun onDownloadUpdated(download: PillContent.Download?) {
        Log.d(TAG, "[PILL] Download updated: ${download?.fileName} (${download?.progressPercent}%)")
        activeDownload = download
        reevaluateContent()
    }

    fun onChargingEvent(charging: PillContent.Charging) {
        Log.d(TAG, "[PILL] Charging event: ${charging.batteryLevel}%")
        temporaryCharging = charging
        reevaluateContent()
    }

    fun onSystemEvent(event: PillContent.SystemEvent) {
        Log.d(TAG, "[PILL] System event: ${event.title}")
        temporarySystemEvent = event
        reevaluateContent()
    }

    fun onNotificationPosted(notif: PillContent.Notification) {
        Log.d(TAG, "[PILL] Notification posted: ${notif.title} from ${notif.packageName}")
        notificationMap[notif.id] = notif
        temporaryNotification = notif
        reevaluateContent()
    }

    fun onNotificationRemoved(id: String) {
        Log.d(TAG, "[PILL] Notification removed: $id")
        notificationMap.remove(id)
        if (temporaryNotification?.id == id) {
            temporaryNotification = null
            reevaluateContent()
        }
    }

    /**
     * Clear temporary event when its auto-hide timeout expires or user dismisses it.
     */
    fun clearTemporaryEvent(sessionId: String) {
        if (temporaryNotification?.sessionId == sessionId) {
            temporaryNotification = null
        }
        if (temporaryCharging?.sessionId == sessionId) {
            temporaryCharging = null
        }
        if (temporarySystemEvent?.sessionId == sessionId) {
            temporarySystemEvent = null
        }
        Log.d(TAG, "[PILL] Restoring previous content after temporary event: $sessionId")
        reevaluateContent()
    }

    /**
     * Re-evaluates which content should currently occupy the Dynamic Island based on strict priority.
     */
    @Synchronized
    fun reevaluateContent() {
        // 1. Call Priority (Top)
        activeCall?.let { call ->
            if (call.isOngoing || call.isIncoming) {
                emitContent(call)
                return
            }
        }

        // 2. Critical Notification / Alarm
        activeAlarm?.let { alarm ->
            emitContent(alarm)
            return
        }

        temporaryNotification?.let { notif ->
            if (notif.isCritical) {
                emitContent(notif)
                return
            }
        }

        // 3. Temporary System Notification / Preemption
        temporaryNotification?.let { notif ->
            emitContent(notif)
            return
        }

        // 4. Active Navigation
        activeNavigation?.let { nav ->
            emitContent(nav)
            return
        }

        // 5. Active Media Playback
        activeMedia?.let { media ->
            if (media.track.isPlaying || media.track.title.isNotBlank()) {
                emitContent(media)
                return
            }
        }

        // 6. Active Timer
        activeTimer?.let { timer ->
            if (timer.isRunning && timer.remainingSeconds > 0) {
                emitContent(timer)
                return
            }
        }

        // 7. Active Download
        activeDownload?.let { download ->
            if (!download.isCompleted) {
                emitContent(download)
                return
            }
        }

        // 8. Temporary System Event
        temporarySystemEvent?.let { sysEvent ->
            emitContent(sysEvent)
            return
        }

        // 9. Temporary Charging Connection
        temporaryCharging?.let { charging ->
            emitContent(charging)
            return
        }

        // 10. Fallback: Empty
        emitContent(PillContent.Empty)
    }

    private fun emitContent(content: PillContent) {
        if (_currentContent.value != content) {
            _currentContent.value = content
            onContentUpdated?.invoke(content)
        }
    }

    fun reset() {
        activeCall = null
        activeMedia = null
        activeTimer = null
        activeAlarm = null
        activeNavigation = null
        activeDownload = null
        temporaryNotification = null
        temporaryCharging = null
        temporarySystemEvent = null
        notificationMap.clear()
        emitContent(PillContent.Empty)
    }
}
