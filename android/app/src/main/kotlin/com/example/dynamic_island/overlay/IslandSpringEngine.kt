package com.example.dynamic_island.overlay

import android.animation.ValueAnimator
import android.view.animation.PathInterpolator

/**
 * High-performance fluid spring physics engine.
 * Emulates Apple's elastic fluid morphing with natural overshoot and rubber-band deceleration.
 */
class IslandSpringEngine(
    private val onUpdate: (width: Float, height: Float, cornerRadius: Float, alpha: Float) -> Unit
) {

    var currentWidth: Float = 0f
        private set
    var currentHeight: Float = 0f
        private set
    var currentCornerRadius: Float = 0f
        private set
    var currentAlpha: Float = 1f
        private set

    private var animator: ValueAnimator? = null

    // Elastic fluid spring curve: Apple-like explosive stretch + organic rubber-band settle
    private val fluidExpandInterpolator = PathInterpolator(0.18f, 1.36f, 0.28f, 1.0f)
    // Smooth magnetic snap-back curve for retraction
    private val fluidCollapseInterpolator = PathInterpolator(0.32f, 0.0f, 0.12f, 1.0f)
    // Gentle morph curve for state changes (e.g. music -> call)
    private val fluidMorphInterpolator = PathInterpolator(0.25f, 1.15f, 0.30f, 1.0f)

    enum class TransitionType {
        EXPAND,
        COLLAPSE,
        MORPH
    }

    fun animateTo(
        targetWidth: Float,
        targetHeight: Float,
        targetCornerRadius: Float,
        targetAlpha: Float = 1.0f,
        durationMs: Long = 420L,
        type: TransitionType = TransitionType.EXPAND
    ) {
        animator?.cancel()

        val startW = currentWidth
        val startH = currentHeight
        val startR = currentCornerRadius
        val startA = currentAlpha

        val interpolatorToUse = when (type) {
            TransitionType.EXPAND -> fluidExpandInterpolator
            TransitionType.COLLAPSE -> fluidCollapseInterpolator
            TransitionType.MORPH -> fluidMorphInterpolator
        }

        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = interpolatorToUse
            addUpdateListener { va ->
                val fraction = va.animatedValue as Float
                currentWidth = startW + (targetWidth - startW) * fraction
                currentHeight = startH + (targetHeight - startH) * fraction
                currentCornerRadius = startR + (targetCornerRadius - startR) * fraction
                currentAlpha = startA + (targetAlpha - startA) * fraction
                onUpdate(currentWidth, currentHeight, currentCornerRadius, currentAlpha)
            }
            start()
        }
    }

    fun setImmediate(width: Float, height: Float, cornerRadius: Float, alpha: Float = 1.0f) {
        animator?.cancel()
        currentWidth = width
        currentHeight = height
        currentCornerRadius = cornerRadius
        currentAlpha = alpha
        onUpdate(width, height, cornerRadius, alpha)
    }
}
