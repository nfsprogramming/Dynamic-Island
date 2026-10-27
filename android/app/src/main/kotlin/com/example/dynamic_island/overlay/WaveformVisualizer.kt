package com.example.dynamic_island.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator

/**
 * Reusable animated music equalizer waveform visualizer.
 * Supports compact (few subtle bars) and expanded (rich multi-bar) modes.
 */
class WaveformVisualizer @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1DB954")
        style = Paint.Style.FILL
    }

    private var isPlaying: Boolean = false
    private var isCompact: Boolean = true
    private var animator: ValueAnimator? = null
    private var animFraction: Float = 0f

    // Base heights fractions for organic equalizer motion
    private val compactFractions = floatArrayOf(0.45f, 0.90f, 0.60f, 0.75f)
    private val expandedFractions = floatArrayOf(0.35f, 0.65f, 0.95f, 0.50f, 0.85f, 0.40f, 0.90f, 0.60f, 0.75f)

    init {
        startAnimation()
    }

    fun setPlaying(playing: Boolean) {
        if (this.isPlaying != playing) {
            this.isPlaying = playing
            invalidate()
        }
    }

    fun setMode(compact: Boolean) {
        if (this.isCompact != compact) {
            this.isCompact = compact
            invalidate()
        }
    }

    fun setWaveColor(color: Int) {
        paint.color = color
        invalidate()
    }

    private fun startAnimation() {
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 750L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = LinearInterpolator()
            addUpdateListener { va ->
                animFraction = va.animatedValue as Float
                if (isPlaying) {
                    invalidate()
                }
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val fractions = if (isCompact) compactFractions else expandedFractions
        val barCount = fractions.size
        val barWidth = dpToPx(if (isCompact) 2.2f else 3.2f)
        val cornerR = barWidth / 2f

        val totalBarsWidth = barCount * barWidth
        val availableSpacing = w - totalBarsWidth
        val spacing = if (barCount > 1) (availableSpacing / (barCount - 1)).coerceAtLeast(dpToPx(1.5f)) else 0f

        var startX = (w - (totalBarsWidth + (barCount - 1) * spacing)) / 2f
        if (startX < 0) startX = 0f

        for (i in 0 until barCount) {
            val baseFrac = fractions[i]
            // Animate bar height based on sine shift and fraction
            val heightFrac = if (isPlaying) {
                val waveOffset = (animFraction + (i * 0.22f)) % 1.0f
                val dynamicFactor = (Math.sin(waveOffset * Math.PI * 2) * 0.35f + 0.65f).toFloat()
                (baseFrac * dynamicFactor).coerceIn(0.20f, 1.0f)
            } else {
                0.22f // Static minimal resting height when paused
            }

            val barHeight = (heightFrac * h).coerceAtLeast(barWidth)
            val top = (h - barHeight) / 2f
            val bottom = top + barHeight
            val right = startX + barWidth

            canvas.drawRoundRect(RectF(startX, top, right, bottom), cornerR, cornerR, paint)
            startX += barWidth + spacing
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        animator?.cancel()
    }

    private fun dpToPx(dp: Float): Float {
        return dp * context.resources.displayMetrics.density
    }
}
