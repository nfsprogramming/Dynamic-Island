package com.example.dynamic_island.overlay

import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.view.DisplayCutout
import android.view.Gravity
import android.view.WindowInsets
import com.example.dynamic_island.state.PillState

data class PillLayoutBounds(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
    val gravity: Int,
    val cornerRadius: Float
)

enum class CutoutType {
    CENTER_PUNCH_HOLE,
    LEFT_PUNCH_HOLE,
    RIGHT_PUNCH_HOLE,
    NOTCH,
    PILL_CUTOUT,
    NO_CUTOUT
}

/**
 * Manages display cutout detection, safe-area bounds, and dynamic cutout-anchored pill positioning.
 */
class CutoutPositionManager(private val context: Context) {

    var lastCutoutType: CutoutType = CutoutType.NO_CUTOUT
        private set
    var lastCutoutRect: Rect? = null
        private set
    var statusBarHeightPx: Int = dpToPx(24f).toInt()
        private set
    var safeTopPx: Int = dpToPx(24f).toInt()
        private set

    fun updateInsets(insets: WindowInsets, screenWidth: Int, screenHeight: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val cutout = insets.displayCutout
            if (cutout != null) {
                safeTopPx = cutout.safeInsetTop
                val rects = cutout.boundingRects
                if (rects.isNotEmpty()) {
                    val primaryRect = rects.firstOrNull { it.top == 0 } ?: rects.first()
                    lastCutoutRect = primaryRect

                    val centerX = primaryRect.centerX()
                    val screenCenterX = screenWidth / 2

                    lastCutoutType = when {
                        primaryRect.width() > dpToPx(80f) -> CutoutType.NOTCH
                        primaryRect.width() > dpToPx(38f) -> CutoutType.PILL_CUTOUT
                        centerX < screenCenterX - dpToPx(30f) -> CutoutType.LEFT_PUNCH_HOLE
                        centerX > screenCenterX + dpToPx(30f) -> CutoutType.RIGHT_PUNCH_HOLE
                        else -> CutoutType.CENTER_PUNCH_HOLE
                    }
                    return
                }
            }
        }

        // Fallback when no DisplayCutout is reported
        lastCutoutRect = null
        lastCutoutType = CutoutType.NO_CUTOUT
        safeTopPx = getSystemStatusBarHeight()
    }

    fun calculateBounds(
        state: PillState,
        screenWidth: Int,
        screenHeight: Int,
        customCompactW: Float? = null,
        customCompactH: Float? = null,
        customExpandedW: Float? = null,
        customExpandedH: Float? = null,
        customTopMargin: Float? = null,
        customCornerRadius: Float? = null
    ): PillLayoutBounds {
        val density = context.resources.displayMetrics.density

        return when (state) {
            PillState.IDLE -> {
                PillLayoutBounds(
                    x = 0,
                    y = 0,
                    width = 1,
                    height = 1,
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL,
                    cornerRadius = 0f
                )
            }

            PillState.COMPACT -> {
                val cutout = lastCutoutRect
                val padH = dpToPx(6f).toInt()
                val padV = dpToPx(5f).toInt()

                if (cutout != null && lastCutoutType != CutoutType.NO_CUTOUT) {
                    // Hug cutout with 4-6dp padding
                    val baseW = customCompactW?.let { dpToPx(it).toInt() }
                        ?: (cutout.width() + padH * 2).coerceAtLeast(dpToPx(120f).toInt())
                    val baseH = customCompactH?.let { dpToPx(it).toInt() }
                        ?: (cutout.height() + padV * 2).coerceAtLeast(dpToPx(36f).toInt())
                    val radius = customCornerRadius?.let { dpToPx(it) } ?: (baseH / 2f)

                    val (gravity, xOffset) = when (lastCutoutType) {
                        CutoutType.LEFT_PUNCH_HOLE -> {
                            val x = (cutout.centerX() - baseW / 2).coerceAtLeast(dpToPx(8f).toInt())
                            Pair(Gravity.TOP or Gravity.START, x)
                        }
                        CutoutType.RIGHT_PUNCH_HOLE -> {
                            val x = (screenWidth - cutout.centerX() - baseW / 2).coerceAtLeast(dpToPx(8f).toInt())
                            Pair(Gravity.TOP or Gravity.END, x)
                        }
                        else -> {
                            Pair(Gravity.TOP or Gravity.CENTER_HORIZONTAL, 0)
                        }
                    }

                    val topY = customTopMargin?.let { dpToPx(it).toInt() }
                        ?: (cutout.top + padV).coerceAtLeast(dpToPx(4f).toInt())

                    PillLayoutBounds(
                        x = xOffset,
                        y = topY,
                        width = baseW,
                        height = baseH,
                        gravity = gravity,
                        cornerRadius = radius
                    )
                } else {
                    // No cutout fallback: Top-Center, 8dp below status-bar safe area
                    val width = customCompactW?.let { dpToPx(it).toInt() } ?: dpToPx(190f).toInt()
                    val height = customCompactH?.let { dpToPx(it).toInt() } ?: dpToPx(44f).toInt()
                    val topY = customTopMargin?.let { dpToPx(it).toInt() } ?: (safeTopPx + dpToPx(8f).toInt())
                    val radius = customCornerRadius?.let { dpToPx(it) } ?: (height / 2f)

                    PillLayoutBounds(
                        x = 0,
                        y = topY,
                        width = width,
                        height = height,
                        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL,
                        cornerRadius = radius
                    )
                }
            }

            PillState.EXPANDED -> {
                val maxAllowedWidth = (screenWidth - dpToPx(32f).toInt()).coerceAtMost(dpToPx(365f).toInt())
                val expWidth = customExpandedW?.let { dpToPx(it).toInt().coerceAtMost(maxAllowedWidth) } ?: maxAllowedWidth
                val expHeight = customExpandedH?.let { dpToPx(it).toInt() } ?: dpToPx(160f).toInt()
                val topY = customTopMargin?.let { dpToPx(it).toInt() } ?: (safeTopPx.coerceAtLeast(dpToPx(8f).toInt()))
                val radius = customCornerRadius?.let { dpToPx(it) } ?: dpToPx(24f)

                PillLayoutBounds(
                    x = 0,
                    y = topY,
                    width = expWidth,
                    height = expHeight,
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL,
                    cornerRadius = radius
                )
            }
        }
    }

    private fun getSystemStatusBarHeight(): Int {
        var result = dpToPx(24f).toInt()
        val resourceId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        if (resourceId > 0) {
            result = context.resources.getDimensionPixelSize(resourceId)
        }
        return result
    }

    private fun dpToPx(dp: Float): Float {
        return dp * context.resources.displayMetrics.density
    }
}
