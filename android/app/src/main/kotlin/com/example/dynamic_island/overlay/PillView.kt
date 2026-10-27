package com.example.dynamic_island.overlay

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.*
import androidx.cardview.widget.CardView
import androidx.core.view.ViewCompat
import com.example.dynamic_island.state.MediaTrackInfo
import com.example.dynamic_island.state.PillContent
import com.example.dynamic_island.state.PillState

/**
 * Universal Cutout-Anchored Pill View for Dynamic Island.
 * Dynamically displays any PillContent in both COMPACT and EXPANDED visual states.
 */
class PillView(
    context: Context,
    private val onExpand: () -> Unit,
    private val onCollapse: () -> Unit,
    private val onDismiss: () -> Unit,
    private val onPlayPause: () -> Unit,
    private val onNext: () -> Unit,
    private val onPrev: () -> Unit,
    private val onOpenApp: () -> Unit,
    private val onUserTouch: () -> Unit,
    private val onInsetsAvailable: (insets: android.view.WindowInsets, w: Int, h: Int) -> Unit
) : FrameLayout(context), PillGestureListener {

    private val cardView = CardView(context)
    private val containerLayout = FrameLayout(context)

    // --- Compact Views ---
    private val compactRoot = LinearLayout(context)
    private val compactIcon = ImageView(context)
    private val compactText = TextView(context)
    private val compactWaveform = WaveformVisualizer(context)

    // --- Expanded Views ---
    private val expandedRoot = FrameLayout(context)
    private val musicIslandView = MusicIslandView(
        context = context,
        onPlayPauseClick = { onPlayPause() },
        onNextClick = { onNext() },
        onPrevClick = { onPrev() },
        onOpenAppClick = { onOpenApp() }
    )
    private val genericExpandedView = LinearLayout(context)
    private val expHeaderIcon = ImageView(context)
    private val expHeaderTitle = TextView(context)
    private val expHeaderBadge = TextView(context)
    private val expMainTitle = TextView(context)
    private val expSubtitle = TextView(context)
    private val expProgressBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal)
    private val expActionsRow = LinearLayout(context)

    val gestureController = PillGestureController(context, this)
    var currentState: PillState = PillState.IDLE
        private set
    var currentContent: PillContent = PillContent.Empty
        private set

    init {
        cardView.setCardBackgroundColor(Color.BLACK)
        cardView.radius = dpToPx(23f)
        cardView.cardElevation = dpToPx(12f)
        cardView.maxCardElevation = dpToPx(16f)
        cardView.preventCornerOverlap = false
        cardView.useCompatPadding = false

        val borderDrawable = GradientDrawable().apply {
            setColor(Color.BLACK)
            setStroke(dpToPx(1f).toInt(), Color.parseColor("#1FFFFFFF"))
            cornerRadius = dpToPx(23f)
        }
        containerLayout.background = borderDrawable

        buildCompactLayout()
        buildExpandedGenericLayout()

        expandedRoot.addView(musicIslandView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        expandedRoot.addView(genericExpandedView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        containerLayout.addView(compactRoot, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        containerLayout.addView(expandedRoot, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        cardView.addView(containerLayout, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(cardView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        gestureController.attachToView(this)

        ViewCompat.setOnApplyWindowInsetsListener(this) { view, insetsCompat ->
            val rootInsets = view.rootWindowInsets
            if (rootInsets != null) {
                val displayMetrics = context.resources.displayMetrics
                onInsetsAvailable(rootInsets, displayMetrics.widthPixels, displayMetrics.heightPixels)
            }
            insetsCompat
        }

        renderState(PillState.IDLE, animate = false)
    }

    private fun buildCompactLayout() {
        compactRoot.orientation = LinearLayout.HORIZONTAL
        compactRoot.gravity = Gravity.CENTER_VERTICAL
        val padH = dpToPx(10f).toInt()
        val padV = dpToPx(5f).toInt()
        compactRoot.setPadding(padH, padV, padH, padV)

        val iconSize = dpToPx(24f).toInt()
        compactRoot.addView(compactIcon, LinearLayout.LayoutParams(iconSize, iconSize).apply {
            marginEnd = dpToPx(8f).toInt()
        })

        compactText.apply {
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        compactRoot.addView(compactText, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        compactWaveform.setMode(true)
        val waveW = dpToPx(22f).toInt()
        val waveH = dpToPx(16f).toInt()
        compactRoot.addView(compactWaveform, LinearLayout.LayoutParams(waveW, waveH))
    }

    private fun buildExpandedGenericLayout() {
        genericExpandedView.orientation = LinearLayout.VERTICAL
        val pad = dpToPx(14f).toInt()
        genericExpandedView.setPadding(pad, pad, pad, pad)

        // Header: Icon + App/Category Name + Badge/Count
        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val iconSize = dpToPx(20f).toInt()
        headerRow.addView(expHeaderIcon, LinearLayout.LayoutParams(iconSize, iconSize).apply {
            marginEnd = dpToPx(8f).toInt()
        })

        expHeaderTitle.apply {
            setTextColor(Color.parseColor("#A0A0A5"))
            textSize = 12f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        headerRow.addView(expHeaderTitle, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        expHeaderBadge.apply {
            setTextColor(Color.WHITE)
            textSize = 11f
            val bg = GradientDrawable().apply {
                setColor(Color.parseColor("#33FFFFFF"))
                cornerRadius = dpToPx(8f)
            }
            background = bg
            val bp = dpToPx(4f).toInt()
            setPadding(bp * 2, bp / 2, bp * 2, bp / 2)
            visibility = View.GONE
        }
        headerRow.addView(expHeaderBadge, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        genericExpandedView.addView(headerRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dpToPx(8f).toInt()
        })

        // Main Title (e.g. sender, caller name, download file, timer)
        expMainTitle.apply {
            setTextColor(Color.WHITE)
            textSize = 16f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        genericExpandedView.addView(expMainTitle, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        // Subtitle / Body
        expSubtitle.apply {
            setTextColor(Color.parseColor("#D0D0D5"))
            textSize = 13f
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        genericExpandedView.addView(expSubtitle, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dpToPx(3f).toInt()
        })

        // Progress Bar (for downloads, timers, charging)
        expProgressBar.apply {
            isIndeterminate = false
            max = 100
            progress = 50
            visibility = View.GONE
        }
        genericExpandedView.addView(expProgressBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(6f).toInt()).apply {
            topMargin = dpToPx(10f).toInt()
        })

        // Actions Row (Call Answer/Reject, Alarms, etc.)
        expActionsRow.apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            visibility = View.GONE
        }
        genericExpandedView.addView(expActionsRow, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dpToPx(10f).toInt()
        })
    }

    fun updateContent(content: PillContent) {
        this.currentContent = content

        when (content) {
            is PillContent.Music -> {
                compactWaveform.visibility = View.VISIBLE
                compactText.visibility = View.GONE
                compactWaveform.setPlaying(content.track.isPlaying)

                if (content.track.albumArt != null) {
                    compactIcon.setImageBitmap(getCircularBitmap(content.track.albumArt))
                } else {
                    val gradient = GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        intArrayOf(Color.parseColor("#8E2DE2"), Color.parseColor("#4A00E0"))
                    ).apply { shape = GradientDrawable.OVAL }
                    compactIcon.background = gradient
                    compactIcon.setImageResource(android.R.drawable.ic_media_play)
                    compactIcon.setColorFilter(Color.WHITE)
                    val p = dpToPx(4f).toInt()
                    compactIcon.setPadding(p, p, p, p)
                }

                musicIslandView.visibility = View.VISIBLE
                genericExpandedView.visibility = View.GONE
                musicIslandView.bindTrack(content.track)
            }

            is PillContent.Notification -> {
                compactWaveform.visibility = View.GONE
                compactText.visibility = View.VISIBLE
                compactText.text = "${content.appName}: ${content.title.ifBlank { content.text }}"

                if (content.icon != null) {
                    compactIcon.setImageBitmap(getCircularBitmap(content.icon))
                } else {
                    compactIcon.setImageResource(android.R.drawable.ic_dialog_info)
                    compactIcon.setColorFilter(Color.WHITE)
                }

                musicIslandView.visibility = View.GONE
                genericExpandedView.visibility = View.VISIBLE

                expHeaderIcon.setImageBitmap(content.icon)
                expHeaderTitle.text = content.appName
                expHeaderBadge.visibility = if (content.groupCount > 1) View.VISIBLE else View.GONE
                expHeaderBadge.text = "${content.groupCount}"

                expMainTitle.text = content.title.ifBlank { content.appName }
                expSubtitle.text = content.text
                expProgressBar.visibility = View.GONE
                expActionsRow.visibility = View.GONE
            }

            is PillContent.Call -> {
                compactWaveform.visibility = View.GONE
                compactText.visibility = View.VISIBLE
                compactText.text = "☎ ${content.callerName}"

                if (content.callerPhoto != null) {
                    compactIcon.setImageBitmap(getCircularBitmap(content.callerPhoto))
                } else {
                    compactIcon.setImageResource(android.R.drawable.stat_sys_phone_call)
                    compactIcon.setColorFilter(Color.parseColor("#34C759"))
                }

                musicIslandView.visibility = View.GONE
                genericExpandedView.visibility = View.VISIBLE

                expHeaderIcon.setImageResource(android.R.drawable.stat_sys_phone_call)
                expHeaderIcon.setColorFilter(Color.parseColor("#34C759"))
                expHeaderTitle.text = if (content.isIncoming) "Incoming Call" else "Ongoing Call"
                expHeaderBadge.visibility = View.GONE

                expMainTitle.text = content.callerName
                expSubtitle.text = content.callerNumber ?: if (content.isOngoing) "Connected" else "Ringing..."
                expProgressBar.visibility = View.GONE

                buildCallActions(content)
            }

            is PillContent.Charging -> {
                compactWaveform.visibility = View.GONE
                compactText.visibility = View.VISIBLE
                compactText.text = "⚡ ${content.batteryLevel}%"
                compactIcon.setImageResource(android.R.drawable.ic_lock_idle_charging)
                compactIcon.setColorFilter(Color.parseColor("#30D158"))

                musicIslandView.visibility = View.GONE
                genericExpandedView.visibility = View.VISIBLE

                expHeaderIcon.setImageResource(android.R.drawable.ic_lock_idle_charging)
                expHeaderIcon.setColorFilter(Color.parseColor("#30D158"))
                expHeaderTitle.text = content.chargingType
                expHeaderBadge.visibility = View.GONE

                expMainTitle.text = "${content.batteryLevel}% Charged"
                expSubtitle.text = if (content.isFastCharging) "Fast Charging Active" else "Cable Charging"
                expProgressBar.visibility = View.VISIBLE
                expProgressBar.progress = content.batteryLevel
                expActionsRow.visibility = View.GONE
            }

            is PillContent.Timer -> {
                compactWaveform.visibility = View.GONE
                compactText.visibility = View.VISIBLE
                compactText.text = "⏱ ${formatSeconds(content.remainingSeconds)}"
                compactIcon.setImageResource(android.R.drawable.ic_menu_recent_history)
                compactIcon.setColorFilter(Color.parseColor("#FF9500"))

                musicIslandView.visibility = View.GONE
                genericExpandedView.visibility = View.VISIBLE

                expHeaderIcon.setImageResource(android.R.drawable.ic_menu_recent_history)
                expHeaderIcon.setColorFilter(Color.parseColor("#FF9500"))
                expHeaderTitle.text = content.title
                expHeaderBadge.visibility = View.GONE

                expMainTitle.text = formatSeconds(content.remainingSeconds)
                expSubtitle.text = if (content.isRunning) "Counting down..." else "Paused"
                expProgressBar.visibility = View.VISIBLE
                if (content.totalSeconds > 0) {
                    expProgressBar.progress = ((content.totalSeconds - content.remainingSeconds) * 100 / content.totalSeconds).toInt()
                }
                expActionsRow.visibility = View.GONE
            }

            is PillContent.Alarm -> {
                compactWaveform.visibility = View.GONE
                compactText.visibility = View.VISIBLE
                compactText.text = "⏰ ${content.timeText}"
                compactIcon.setImageResource(android.R.drawable.ic_lock_idle_alarm)
                compactIcon.setColorFilter(Color.parseColor("#FF453A"))

                musicIslandView.visibility = View.GONE
                genericExpandedView.visibility = View.VISIBLE

                expHeaderIcon.setImageResource(android.R.drawable.ic_lock_idle_alarm)
                expHeaderIcon.setColorFilter(Color.parseColor("#FF453A"))
                expHeaderTitle.text = content.title
                expHeaderBadge.visibility = View.GONE

                expMainTitle.text = content.timeText
                expSubtitle.text = "Alarm Ringing"
                expProgressBar.visibility = View.GONE
                expActionsRow.visibility = View.GONE
            }

            is PillContent.Download -> {
                compactWaveform.visibility = View.GONE
                compactText.visibility = View.VISIBLE
                compactText.text = "↓ ${content.progressPercent}%"
                compactIcon.setImageResource(android.R.drawable.stat_sys_download)
                compactIcon.setColorFilter(Color.parseColor("#0A84FF"))

                musicIslandView.visibility = View.GONE
                genericExpandedView.visibility = View.VISIBLE

                expHeaderIcon.setImageResource(android.R.drawable.stat_sys_download)
                expHeaderIcon.setColorFilter(Color.parseColor("#0A84FF"))
                expHeaderTitle.text = "Downloading"
                expHeaderBadge.visibility = View.GONE

                expMainTitle.text = content.fileName
                expSubtitle.text = "${content.progressPercent}%" + if (content.downloadSpeed != null) " • ${content.downloadSpeed}" else ""
                expProgressBar.visibility = View.VISIBLE
                expProgressBar.progress = content.progressPercent
                expActionsRow.visibility = View.GONE
            }

            is PillContent.Navigation -> {
                compactWaveform.visibility = View.GONE
                compactText.visibility = View.VISIBLE
                compactText.text = "↗ ${content.distance}"
                compactIcon.setImageResource(android.R.drawable.ic_menu_directions)
                compactIcon.setColorFilter(Color.parseColor("#34C759"))

                musicIslandView.visibility = View.GONE
                genericExpandedView.visibility = View.VISIBLE

                expHeaderIcon.setImageResource(android.R.drawable.ic_menu_directions)
                expHeaderIcon.setColorFilter(Color.parseColor("#34C759"))
                expHeaderTitle.text = "Navigation"
                expHeaderBadge.visibility = View.GONE

                expMainTitle.text = content.instruction
                expSubtitle.text = "${content.distance}" + if (content.roadName != null) " on ${content.roadName}" else ""
                expProgressBar.visibility = View.GONE
                expActionsRow.visibility = View.GONE
            }

            is PillContent.SystemEvent -> {
                compactWaveform.visibility = View.GONE
                compactText.visibility = View.VISIBLE
                compactText.text = content.title
                compactIcon.setImageResource(content.iconRes ?: android.R.drawable.ic_dialog_info)
                compactIcon.setColorFilter(Color.WHITE)

                musicIslandView.visibility = View.GONE
                genericExpandedView.visibility = View.VISIBLE

                expHeaderIcon.setImageResource(content.iconRes ?: android.R.drawable.ic_dialog_info)
                expHeaderIcon.setColorFilter(Color.WHITE)
                expHeaderTitle.text = "System"
                expHeaderBadge.visibility = View.GONE

                expMainTitle.text = content.title
                expSubtitle.text = content.subtitle ?: ""
                expProgressBar.visibility = View.GONE
                expActionsRow.visibility = View.GONE
            }

            is PillContent.Empty -> {
                compactWaveform.visibility = View.GONE
                compactText.visibility = View.GONE
                compactIcon.setImageDrawable(null)
                musicIslandView.visibility = View.GONE
                genericExpandedView.visibility = View.GONE
            }
        }
    }

    private fun buildCallActions(call: PillContent.Call) {
        expActionsRow.removeAllViews()
        expActionsRow.visibility = View.VISIBLE

        // Decline Button (Red Circle)
        val declineBtn = ImageView(context).apply {
            val bg = GradientDrawable().apply {
                setColor(Color.parseColor("#FF3B30"))
                shape = GradientDrawable.OVAL
            }
            background = bg
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setColorFilter(Color.WHITE)
            val p = dpToPx(10f).toInt()
            setPadding(p, p, p, p)
            setOnClickListener {
                try { call.rejectIntent?.send() } catch (e: Exception) { e.printStackTrace() }
            }
        }
        val btnSize = dpToPx(44f).toInt()
        expActionsRow.addView(declineBtn, LinearLayout.LayoutParams(btnSize, btnSize).apply {
            marginEnd = dpToPx(36f).toInt()
        })

        // Accept Button (Green Circle)
        val acceptBtn = ImageView(context).apply {
            val bg = GradientDrawable().apply {
                setColor(Color.parseColor("#34C759"))
                shape = GradientDrawable.OVAL
            }
            background = bg
            setImageResource(android.R.drawable.ic_menu_call)
            setColorFilter(Color.WHITE)
            val p = dpToPx(10f).toInt()
            setPadding(p, p, p, p)
            setOnClickListener {
                try { call.answerIntent?.send() } catch (e: Exception) { e.printStackTrace() }
            }
        }
        expActionsRow.addView(acceptBtn, LinearLayout.LayoutParams(btnSize, btnSize))
    }

    fun renderState(state: PillState, animate: Boolean = true) {
        val previousState = this.currentState
        this.currentState = state
        gestureController.onStateChanged(state)

        when (state) {
            PillState.IDLE -> {
                compactRoot.visibility = View.GONE
                expandedRoot.visibility = View.GONE
            }

            PillState.COMPACT -> {
                if (animate && previousState == PillState.EXPANDED) {
                    // Smooth cross-fade from expanded -> compact
                    expandedRoot.animate()
                        .alpha(0f)
                        .scaleX(0.92f)
                        .scaleY(0.92f)
                        .setDuration(120L)
                        .setListener(object : AnimatorListenerAdapter() {
                            override fun onAnimationEnd(animation: Animator) {
                                expandedRoot.visibility = View.GONE
                                compactRoot.visibility = View.VISIBLE
                                compactRoot.alpha = 0f
                                compactRoot.scaleX = 0.92f
                                compactRoot.scaleY = 0.92f
                                compactRoot.animate()
                                    .alpha(1f)
                                    .scaleX(1f)
                                    .scaleY(1f)
                                    .setDuration(180L)
                                    .setInterpolator(DecelerateInterpolator())
                                    .setListener(null)
                                    .start()
                            }
                        })
                        .start()
                } else {
                    expandedRoot.visibility = View.GONE
                    compactRoot.visibility = View.VISIBLE
                    compactRoot.alpha = 1f
                    compactRoot.scaleX = 1f
                    compactRoot.scaleY = 1f
                }
            }

            PillState.EXPANDED -> {
                if (animate) {
                    compactRoot.visibility = View.GONE
                    expandedRoot.visibility = View.VISIBLE
                    expandedRoot.alpha = 0f
                    expandedRoot.scaleX = 0.94f
                    expandedRoot.scaleY = 0.94f
                    expandedRoot.animate()
                        .setStartDelay(60L)
                        .alpha(1f)
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(240L)
                        .setInterpolator(DecelerateInterpolator())
                        .setListener(null)
                        .start()
                } else {
                    compactRoot.visibility = View.GONE
                    expandedRoot.visibility = View.VISIBLE
                    expandedRoot.alpha = 1f
                    expandedRoot.scaleX = 1f
                    expandedRoot.scaleY = 1f
                }
            }
        }
    }

    fun setPillDimensions(width: Float, height: Float, cornerRadius: Float) {
        val maxRadius = Math.min(width, height) / 2f
        val clampedRadius = if (maxRadius > 0f) Math.min(cornerRadius, maxRadius) else cornerRadius

        val borderDrawable = GradientDrawable().apply {
            setColor(Color.BLACK)
            setStroke(dpToPx(1f).toInt(), Color.parseColor("#1FFFFFFF"))
            this.cornerRadius = clampedRadius
        }
        containerLayout.background = borderDrawable
        cardView.radius = clampedRadius
    }

    override fun onExpandRequested() = onExpand()
    override fun onCollapseRequested() = onCollapse()
    override fun onDismissRequested() = onDismiss()
    override fun onNextTrackRequested() = onNext()
    override fun onPrevTrackRequested() = onPrev()
    override fun onContentTap() = onOpenApp()
    override fun onUserTouchInteraction() = onUserTouch()

    private fun formatSeconds(seconds: Long): String {
        val m = seconds / 60
        val s = seconds % 60
        return String.format("%02d:%02d", m, s)
    }

    private fun dpToPx(dp: Float): Float = dp * context.resources.displayMetrics.density

    private fun getCircularBitmap(bitmap: Bitmap): Bitmap {
        val size = Math.min(bitmap.width, bitmap.height)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = Rect(0, 0, size, size)
        val rectF = RectF(rect)

        canvas.drawARGB(0, 0, 0, 0)
        canvas.drawOval(rectF, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(bitmap, rect, rect, paint)
        return output
    }
}
