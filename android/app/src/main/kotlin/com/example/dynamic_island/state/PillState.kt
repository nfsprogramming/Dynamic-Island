package com.example.dynamic_island.state

import android.graphics.Bitmap

/**
 * Exact 3-state machine for Dynamic Island Music Pill.
 */
enum class PillState {
    IDLE,
    COMPACT,
    EXPANDED
}

/**
 * Immutable metadata model for active media playback.
 */
data class MediaTrackInfo(
    val title: String = "",
    val artist: String? = null,
    val isPlaying: Boolean = false,
    val albumArt: Bitmap? = null,
    val packageName: String = "",
    val trackId: String = "",
    val durationMs: Long = 0L,
    val positionMs: Long = 0L
)
