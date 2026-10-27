package com.example.dynamic_island.service

import android.util.Log
import com.example.dynamic_island.state.IslandTimingConfig
import com.example.dynamic_island.state.PillContent
import com.example.dynamic_island.state.PillState
import kotlinx.coroutines.*

/**
 * Central Auto-Hide & Auto-Collapse Controller.
 * Ensures single source of truth for all Dynamic Island overlay timers,
 * preventing race conditions and multiple competing timers.
 */
class IslandAutoHideController(
    private val scope: CoroutineScope,
    private val onCollapseRequested: () -> Unit,
    private val onHideRequested: () -> Unit
) {

    companion object {
        private const val TAG = "IslandAutoHide"
    }

    private var autoCollapseJob: Job? = null
    private var autoHideJob: Job? = null
    private var dismissedSessionId: String? = null

    /**
     * Called when the visual state changes.
     */
    fun onStateChanged(newState: PillState, currentContent: PillContent) {
        Log.d(TAG, "[PILL] State changed: $newState with content: ${currentContent::class.simpleName}")
        when (newState) {
            PillState.EXPANDED -> {
                cancelCompactTimer()
                scheduleAutoCollapse()
            }
            PillState.COMPACT -> {
                cancelExpandedTimer()
                evaluateCompactAutoHide(currentContent)
            }
            PillState.IDLE -> {
                cancelAll()
            }
        }
    }

    /**
     * Called when content changes within the current state.
     */
    fun onContentChanged(newContent: PillContent, currentState: PillState) {
        Log.d(TAG, "[PILL] Content changed to: ${newContent::class.simpleName}")

        // If content changes to a new session, clear previous dismissal
        if (newContent.sessionId != dismissedSessionId) {
            dismissedSessionId = null
        }

        if (currentState == PillState.EXPANDED) {
            scheduleAutoCollapse()
        } else if (currentState == PillState.COMPACT) {
            evaluateCompactAutoHide(newContent)
        }
    }

    /**
     * User touch interaction detected on the pill.
     * Resets auto-collapse timer if currently expanded.
     */
    fun onUserInteraction(currentState: PillState) {
        if (currentState == PillState.EXPANDED) {
            Log.d(TAG, "[PILL] User interaction in EXPANDED: resetting auto-collapse timer")
            scheduleAutoCollapse()
        }
    }

    /**
     * Schedule auto-collapse from EXPANDED -> COMPACT after 4500ms.
     */
    private fun scheduleAutoCollapse() {
        autoCollapseJob?.cancel()
        Log.d(TAG, "[PILL] Auto-collapse scheduled: ${IslandTimingConfig.EXPANDED_TIMEOUT_MS}ms")

        autoCollapseJob = scope.launch {
            delay(IslandTimingConfig.EXPANDED_TIMEOUT_MS)
            Log.d(TAG, "[PILL] Auto-collapse triggered: EXPANDED -> COMPACT")
            onCollapseRequested()
        }
    }

    /**
     * Determines whether compact content should auto-hide based on content type.
     */
    private fun evaluateCompactAutoHide(content: PillContent) {
        autoHideJob?.cancel()

        if (content.isOngoing) {
            Log.d(TAG, "[PILL] Ongoing event (${content::class.simpleName}): remaining in COMPACT without auto-hide")
            return
        }

        val timeoutMs = when (content) {
            is PillContent.Notification -> IslandTimingConfig.NOTIFICATION_TIMEOUT_MS
            is PillContent.Charging -> IslandTimingConfig.CHARGING_TIMEOUT_MS
            is PillContent.SystemEvent -> IslandTimingConfig.SYSTEM_EVENT_TIMEOUT_MS
            is PillContent.Download -> IslandTimingConfig.DOWNLOAD_TIMEOUT_MS
            is PillContent.Call -> if (!content.isOngoing) IslandTimingConfig.CALL_DISMISS_TIMEOUT_MS else null
            is PillContent.Empty -> 0L
            else -> null
        }

        if (timeoutMs != null && timeoutMs > 0L) {
            Log.d(TAG, "[PILL] Auto-hide scheduled for ${content::class.simpleName}: ${timeoutMs}ms")
            autoHideJob = scope.launch {
                delay(timeoutMs)
                Log.d(TAG, "[PILL] Auto-hide triggered: COMPACT -> IDLE for ${content::class.simpleName}")
                onHideRequested()
            }
        }
    }

    /**
     * Manual session dismissal (e.g. swipe up on compact).
     */
    fun dismissCurrentSession(sessionId: String) {
        // Session ids can embed caller names/numbers; never log them.
        Log.d(TAG, "[PILL] Session manually dismissed")
        dismissedSessionId = sessionId
        cancelAll()
        onHideRequested()
    }

    fun isSessionDismissed(sessionId: String): Boolean {
        return dismissedSessionId == sessionId
    }

    fun cancelExpandedTimer() {
        autoCollapseJob?.cancel()
        autoCollapseJob = null
    }

    fun cancelCompactTimer() {
        autoHideJob?.cancel()
        autoHideJob = null
    }

    fun cancelAll() {
        cancelExpandedTimer()
        cancelCompactTimer()
    }
}
