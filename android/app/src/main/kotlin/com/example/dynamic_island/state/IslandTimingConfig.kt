package com.example.dynamic_island.state

/**
 * Centralized timing configuration for the Dynamic Island system.
 * Modifying timeout values here updates the entire application uniformly.
 */
object IslandTimingConfig {
    const val EXPANDED_TIMEOUT_MS = 4500L
    const val NOTIFICATION_TIMEOUT_MS = 6000L
    const val CHARGING_TIMEOUT_MS = 4000L
    const val SYSTEM_EVENT_TIMEOUT_MS = 5000L
    const val DOWNLOAD_TIMEOUT_MS = 7000L
    const val CALL_DISMISS_TIMEOUT_MS = 3000L
}
