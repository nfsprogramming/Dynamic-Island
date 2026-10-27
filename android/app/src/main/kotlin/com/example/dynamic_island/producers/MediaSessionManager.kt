package com.example.dynamic_island.producers

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager as AndroidMediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import com.example.dynamic_island.state.MediaTrackInfo

interface MediaPlaybackListener {
    fun onTrackChanged(track: MediaTrackInfo)
    fun onPlaybackStateChanged(isPlaying: Boolean, track: MediaTrackInfo)
    fun onPlaybackStopped()
}

/**
 * Robust MediaSession listener and controller interacting with Spotify, YouTube Music, Apple Music, etc.
 */
class MediaSessionManager(
    private val context: Context,
    private val listener: MediaPlaybackListener
) {

    private val androidMediaManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? AndroidMediaSessionManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var currentController: MediaController? = null
    var currentTrackInfo: MediaTrackInfo = MediaTrackInfo()
        private set

    private val sessionsChangedListener =
        AndroidMediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            mainHandler.post { updateActiveControllers(controllers ?: emptyList()) }
        }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            mainHandler.post { handlePlaybackUpdate() }
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            mainHandler.post { handlePlaybackUpdate() }
        }

        override fun onSessionDestroyed() {
            mainHandler.post {
                currentController = null
                currentTrackInfo = MediaTrackInfo()
                listener.onPlaybackStopped()
            }
        }
    }

    fun start() {
        try {
            val listenerComponent = ComponentName(context, IslandNotificationListener::class.java)
            androidMediaManager?.addOnActiveSessionsChangedListener(
                sessionsChangedListener,
                listenerComponent,
                mainHandler
            )
            val initial = androidMediaManager?.getActiveSessions(listenerComponent)
            updateActiveControllers(initial ?: emptyList())
        } catch (e: SecurityException) {
            // Notification listener permission not granted yet
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stop() {
        try {
            currentController?.unregisterCallback(controllerCallback)
            androidMediaManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun updateActiveControllers(controllers: List<MediaController>) {
        currentController?.unregisterCallback(controllerCallback)
        currentController = controllers.firstOrNull()
        currentController?.registerCallback(controllerCallback, mainHandler)
        handlePlaybackUpdate()
    }

    private fun handlePlaybackUpdate() {
        val controller = currentController
        if (controller == null) {
            currentTrackInfo = MediaTrackInfo()
            listener.onPlaybackStopped()
            return
        }

        val metadata = controller.metadata
        val state = controller.playbackState

        val isPlaying = state?.state == PlaybackState.STATE_PLAYING
        val isPaused = state?.state == PlaybackState.STATE_PAUSED
        val isStopped = state?.state == PlaybackState.STATE_STOPPED || state?.state == PlaybackState.STATE_NONE

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_AUTHOR)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)

        val albumArt = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val position = state?.position ?: 0L
        val pkg = controller.packageName ?: ""
        val trackId = "${pkg}_${title}_${artist}"

        if (title.isBlank() && !isPlaying) {
            listener.onPlaybackStopped()
            return
        }

        val previousTrackId = currentTrackInfo.trackId
        val track = MediaTrackInfo(
            title = title.ifBlank { "Playing Audio" },
            artist = artist,
            isPlaying = isPlaying,
            albumArt = albumArt,
            packageName = pkg,
            trackId = trackId,
            durationMs = duration,
            positionMs = position
        )

        currentTrackInfo = track

        if (previousTrackId != trackId) {
            listener.onTrackChanged(track)
        } else {
            listener.onPlaybackStateChanged(isPlaying, track)
        }
    }

    fun playPause() {
        val controller = currentController ?: return
        val state = controller.playbackState?.state
        if (state == PlaybackState.STATE_PLAYING) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    fun skipToNext() {
        currentController?.transportControls?.skipToNext()
    }

    fun skipToPrevious() {
        currentController?.transportControls?.skipToPrevious()
    }

    fun launchPlayerApp() {
        val pkg = currentController?.packageName ?: return
        try {
            val intent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
