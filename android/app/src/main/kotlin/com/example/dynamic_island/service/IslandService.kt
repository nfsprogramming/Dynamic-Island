package com.example.dynamic_island.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.dynamic_island.MainActivity
import com.example.dynamic_island.overlay.*
import com.example.dynamic_island.producers.MediaPlaybackListener
import com.example.dynamic_island.producers.MediaSessionManager
import com.example.dynamic_island.producers.SystemEventReceiver
import com.example.dynamic_island.state.IslandEventManager
import com.example.dynamic_island.state.MediaTrackInfo
import com.example.dynamic_island.state.PillContent
import com.example.dynamic_island.state.PillState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * 24/7 Sticky Foreground Service hosting the Cutout-Anchored Universal Dynamic Island overlay.
 */
class IslandService : Service(), MediaPlaybackListener {

    companion object {
        const val TAG = "IslandService"
        const val CHANNEL_ID = "dynamic_island_foreground_channel"
        const val NOTIFICATION_ID = 1001

        var instance: IslandService? = null
            private set
        var isRunning: Boolean = false
            private set

        fun start(context: Context) {
            val intent = Intent(context, IslandService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, IslandService::class.java)
            context.stopService(intent)
        }
    }

    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var windowManager: WindowManager
    private lateinit var cutoutPositionManager: CutoutPositionManager
    private lateinit var mediaSessionManager: MediaSessionManager
    private lateinit var springEngine: IslandSpringEngine
    private lateinit var systemEventReceiver: SystemEventReceiver

    lateinit var eventManager: IslandEventManager
        private set
    lateinit var autoHideController: IslandAutoHideController
        private set

    private var pillView: PillView? = null
    private var windowLayoutParams: WindowManager.LayoutParams? = null
    private var isAttached = false

    var currentState: PillState = PillState.IDLE
        private set

    // Settings
    var showOnLockscreen = true
    var hideWhenIdle = true
    var customCompactW: Float? = null
    var customCompactH: Float? = null
    var customExpandedW: Float? = null
    var customExpandedH: Float? = null
    var customTopMargin: Float? = null
    var customCornerRadius: Float? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        isRunning = true

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        cutoutPositionManager = CutoutPositionManager(this)
        eventManager = IslandEventManager(serviceScope)

        autoHideController = IslandAutoHideController(
            scope = serviceScope,
            onCollapseRequested = {
                transitionToState(PillState.COMPACT)
            },
            onHideRequested = {
                val current = eventManager.currentContent.value
                if (current !is PillContent.Empty && !current.isOngoing) {
                    eventManager.clearTemporaryEvent(current.sessionId)
                }
                if (eventManager.currentContent.value is PillContent.Empty) {
                    transitionToState(PillState.IDLE)
                }
            }
        )

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildForegroundNotification())

        springEngine = IslandSpringEngine { w, h, r, a ->
            pillView?.alpha = a
            pillView?.setPillDimensions(w, h, r)
            updateWindowDimensions(w, h)
        }

        attachOverlayView()

        // Hook EventManager listener
        eventManager.onContentUpdated = { newContent ->
            mainHandler.post {
                handleContentUpdated(newContent)
            }
        }

        // Hook MediaSessionManager
        mediaSessionManager = MediaSessionManager(this, this)
        mediaSessionManager.start()

        // Hook SystemEventReceiver
        systemEventReceiver = SystemEventReceiver(this, eventManager)
        systemEventReceiver.register()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        mainHandler.post {
            pillView?.rootWindowInsets?.let { insets ->
                val dm = resources.displayMetrics
                cutoutPositionManager.updateInsets(insets, dm.widthPixels, dm.heightPixels)
                applyState(currentState, animate = false)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        instance = null

        serviceJob.cancel()
        systemEventReceiver.unregister()
        mediaSessionManager.stop()
        detachOverlayView()
    }

    private fun handleContentUpdated(content: PillContent) {
        pillView?.updateContent(content)

        if (content is PillContent.Empty) {
            transitionToState(PillState.IDLE)
            return
        }

        if (autoHideController.isSessionDismissed(content.sessionId)) {
            Log.d(TAG, "[PILL] Session ${content.sessionId} is dismissed; staying IDLE")
            return
        }

        if (currentState == PillState.IDLE) {
            if (!isDndActive()) {
                transitionToState(PillState.COMPACT)
            }
        } else {
            autoHideController.onContentChanged(content, currentState)
            applyState(currentState, animate = true)
        }
    }

    private fun attachOverlayView() {
        if (isAttached) return

        val view = PillView(
            context = this,
            onExpand = {
                transitionToState(PillState.EXPANDED)
            },
            onCollapse = {
                transitionToState(PillState.COMPACT)
            },
            onDismiss = {
                val current = eventManager.currentContent.value
                autoHideController.dismissCurrentSession(current.sessionId)
                transitionToState(PillState.IDLE)
            },
            onPlayPause = { mediaSessionManager.playPause() },
            onNext = { mediaSessionManager.skipToNext() },
            onPrev = { mediaSessionManager.skipToPrevious() },
            onOpenApp = { mediaSessionManager.launchPlayerApp() },
            onUserTouch = {
                autoHideController.onUserInteraction(currentState)
            },
            onInsetsAvailable = { insets, w, h ->
                cutoutPositionManager.updateInsets(insets, w, h)
                applyState(currentState, animate = false)
            }
        )
        pillView = view

        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH

        if (showOnLockscreen) {
            flags = flags or WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        }

        val params = WindowManager.LayoutParams(
            1,
            1,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 0
            x = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }
        windowLayoutParams = params

        view.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_OUTSIDE) {
                if (currentState == PillState.EXPANDED) {
                    transitionToState(PillState.COMPACT)
                }
            }
            false
        }

        try {
            windowManager.addView(view, params)
            isAttached = true
            springEngine.setImmediate(0f, 0f, 0f, 0f)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun detachOverlayView() {
        if (!isAttached) return
        try {
            pillView?.let { windowManager.removeView(it) }
            pillView = null
            isAttached = false
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun transitionToState(newState: PillState, animate: Boolean = true) {
        if (currentState == newState && newState != PillState.EXPANDED) return
        this.currentState = newState
        autoHideController.onStateChanged(newState, eventManager.currentContent.value)
        applyState(newState, animate)
    }

    private fun applyState(state: PillState, animate: Boolean = true) {
        mainHandler.post {
            val view = pillView ?: return@post
            val params = windowLayoutParams ?: return@post
            val dm = resources.displayMetrics

            val bounds = cutoutPositionManager.calculateBounds(
                state = state,
                screenWidth = dm.widthPixels,
                screenHeight = dm.heightPixels,
                customCompactW = customCompactW,
                customCompactH = customCompactH,
                customExpandedW = customExpandedW,
                customExpandedH = customExpandedH,
                customTopMargin = customTopMargin,
                customCornerRadius = customCornerRadius
            )

            params.gravity = bounds.gravity
            params.x = bounds.x
            params.y = bounds.y
            try {
                windowManager.updateViewLayout(view, params)
            } catch (e: Exception) {
                e.printStackTrace()
            }

            view.renderState(state, animate)

            val targetAlpha = if (state == PillState.IDLE && hideWhenIdle) 0f else 1f
            val targetW = if (state == PillState.IDLE && hideWhenIdle) 0f else bounds.width.toFloat()
            val targetH = if (state == PillState.IDLE && hideWhenIdle) 0f else bounds.height.toFloat()

            val transitionType = when (state) {
                PillState.EXPANDED -> IslandSpringEngine.TransitionType.EXPAND
                PillState.COMPACT -> if (springEngine.currentWidth > bounds.width) IslandSpringEngine.TransitionType.COLLAPSE else IslandSpringEngine.TransitionType.EXPAND
                PillState.IDLE -> IslandSpringEngine.TransitionType.COLLAPSE
            }

            if (animate) {
                springEngine.animateTo(
                    targetWidth = targetW,
                    targetHeight = targetH,
                    targetCornerRadius = bounds.cornerRadius,
                    targetAlpha = targetAlpha,
                    durationMs = if (state == PillState.EXPANDED) 380L else 300L,
                    type = transitionType
                )
            } else {
                springEngine.setImmediate(targetW, targetH, bounds.cornerRadius, targetAlpha)
            }
        }
    }

    override fun onTrackChanged(track: MediaTrackInfo) {
        eventManager.onMediaUpdated(
            if (track.isPlaying || track.title.isNotBlank()) PillContent.Music(track) else null
        )
    }

    override fun onPlaybackStateChanged(isPlaying: Boolean, track: MediaTrackInfo) {
        eventManager.onMediaUpdated(
            if (isPlaying || track.title.isNotBlank()) PillContent.Music(track) else null
        )
    }

    override fun onPlaybackStopped() {
        eventManager.onMediaUpdated(null)
    }

    private fun isDndActive(): Boolean {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val filter = nm.currentInterruptionFilter
        return filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    }

    private fun updateWindowDimensions(w: Float, h: Float) {
        val params = windowLayoutParams ?: return
        val view = pillView ?: return
        if (!isAttached) return

        params.width = if (w <= 0f) 1 else w.toInt()
        params.height = if (h <= 0f) 1 else h.toInt()
        try {
            windowManager.updateViewLayout(view, params)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Dynamic Island Foreground Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Runs the cutout-anchored universal Dynamic Island overlay"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildForegroundNotification(): Notification {
        val launchIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Dynamic Island Active")
            .setContentText("Dynamic status overlay is running")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }
}
