package com.example.dynamic_island.overlay

import android.content.Context
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import com.example.dynamic_island.state.PillState
import kotlin.math.abs

interface PillGestureListener {
    fun onExpandRequested()
    fun onCollapseRequested()
    fun onDismissRequested()
    fun onNextTrackRequested()
    fun onPrevTrackRequested()
    fun onContentTap()
    fun onUserTouchInteraction()
}

/**
 * Robust Gesture Controller for the Dynamic Island overlay.
 * Handles tap, swipe down, swipe up, and horizontal track skips.
 */
class PillGestureController(
    private val context: Context,
    private val listener: PillGestureListener
) : GestureDetector.SimpleOnGestureListener() {

    private val gestureDetector = GestureDetector(context, this)
    private var currentState: PillState = PillState.IDLE

    private val SWIPE_THRESHOLD = 25f
    private val SWIPE_VELOCITY_THRESHOLD = 40f

    fun onStateChanged(state: PillState) {
        this.currentState = state
    }

    fun attachToView(view: View) {
        view.setOnTouchListener { _, event ->
            listener.onUserTouchInteraction()
            gestureDetector.onTouchEvent(event)
            // Return true for action down/up to keep consuming touches on the pill
            true
        }
    }

    override fun onDown(e: MotionEvent): Boolean = true

    override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
        when (currentState) {
            PillState.COMPACT -> {
                listener.onExpandRequested()
                return true
            }
            PillState.EXPANDED -> {
                listener.onContentTap()
                return true
            }
            PillState.IDLE -> return false
        }
    }

    override fun onFling(
        e1: MotionEvent?,
        e2: MotionEvent,
        velocityX: Float,
        velocityY: Float
    ): Boolean {
        if (e1 == null) return false

        val diffY = e2.y - e1.y
        val diffX = e2.x - e1.x

        if (abs(diffY) > abs(diffX)) {
            // Vertical swipe
            if (abs(diffY) > SWIPE_THRESHOLD && abs(velocityY) > SWIPE_VELOCITY_THRESHOLD) {
                if (diffY > 0) {
                    // Swipe Down: Expand if compact
                    if (currentState == PillState.COMPACT) {
                        listener.onExpandRequested()
                        return true
                    }
                } else {
                    // Swipe Up
                    if (currentState == PillState.EXPANDED) {
                        // Minimize to compact
                        listener.onCollapseRequested()
                        return true
                    } else if (currentState == PillState.COMPACT) {
                        // Dismiss current session
                        listener.onDismissRequested()
                        return true
                    }
                }
            }
        } else {
            // Horizontal swipe (Optional for media track navigation)
            if (abs(diffX) > SWIPE_THRESHOLD && abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                if (currentState == PillState.COMPACT || currentState == PillState.EXPANDED) {
                    if (diffX < 0) {
                        listener.onNextTrackRequested()
                        return true
                    } else {
                        listener.onPrevTrackRequested()
                        return true
                    }
                }
            }
        }
        return false
    }
}
