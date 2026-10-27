package com.example.dynamic_island.overlay

import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.dynamic_island.state.MediaTrackInfo

/**
 * Expanded Music Card layout displaying album art, track details, transport controls, and waveform.
 */
class MusicIslandView(
    context: Context,
    private val onPlayPauseClick: () -> Unit,
    private val onNextClick: () -> Unit,
    private val onPrevClick: () -> Unit,
    private val onOpenAppClick: () -> Unit
) : FrameLayout(context) {

    private val albumArtView = ImageView(context)
    private val titleView = TextView(context)
    private val artistView = TextView(context)
    private val playIcon = ImageView(context)
    private val waveformVisualizer = WaveformVisualizer(context)

    init {
        val rootLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dpToPx(14f).toInt()
            setPadding(pad, pad, pad, pad)
        }

        // --- Top Row: Album Art + Track Info + Expanded Waveform ---
        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        // Album Art
        val artSize = dpToPx(52f).toInt()
        topRow.addView(albumArtView, LinearLayout.LayoutParams(artSize, artSize).apply {
            marginEnd = dpToPx(12f).toInt()
        })
        albumArtView.setOnClickListener { onOpenAppClick() }

        // Track Info Column
        val infoLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        titleView.apply {
            text = "Playing Music"
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        artistView.apply {
            text = "Unknown Artist"
            setTextColor(Color.parseColor("#8E8E93"))
            textSize = 12f
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        infoLayout.addView(titleView)
        infoLayout.addView(artistView)
        topRow.addView(infoLayout, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        // Top-right mini waveform in expanded header
        waveformVisualizer.setMode(false)
        val waveW = dpToPx(48f).toInt()
        val waveH = dpToPx(24f).toInt()
        topRow.addView(waveformVisualizer, LinearLayout.LayoutParams(waveW, waveH).apply {
            marginStart = dpToPx(8f).toInt()
        })

        rootLayout.addView(topRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dpToPx(14f).toInt()
        })

        // --- Bottom Row: Transport Controls ---
        val controlsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        // Previous Button
        val prevBtn = ImageView(context).apply {
            setImageResource(android.R.drawable.ic_media_previous)
            setColorFilter(Color.WHITE)
            setOnClickListener { onPrevClick() }
        }
        val iconSize = dpToPx(24f).toInt()
        controlsRow.addView(prevBtn, LinearLayout.LayoutParams(iconSize, iconSize).apply {
            marginEnd = dpToPx(28f).toInt()
        })

        // Circular White Play/Pause Button
        val playBtnContainer = FrameLayout(context).apply {
            val bg = GradientDrawable().apply {
                setColor(Color.WHITE)
                shape = GradientDrawable.OVAL
            }
            background = bg
            setOnClickListener { onPlayPauseClick() }
        }
        playIcon.apply {
            setImageResource(android.R.drawable.ic_media_pause)
            setColorFilter(Color.BLACK)
            val p = dpToPx(8f).toInt()
            setPadding(p, p, p, p)
        }
        val playSize = dpToPx(44f).toInt()
        playBtnContainer.addView(playIcon, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        controlsRow.addView(playBtnContainer, LinearLayout.LayoutParams(playSize, playSize))

        // Next Button
        val nextBtn = ImageView(context).apply {
            setImageResource(android.R.drawable.ic_media_next)
            setColorFilter(Color.WHITE)
            setOnClickListener { onNextClick() }
        }
        controlsRow.addView(nextBtn, LinearLayout.LayoutParams(iconSize, iconSize).apply {
            marginStart = dpToPx(28f).toInt()
        })

        rootLayout.addView(controlsRow, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        addView(rootLayout, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
    }

    fun bindTrack(track: MediaTrackInfo) {
        titleView.text = track.title.ifBlank { "Unknown Track" }
        artistView.text = track.artist ?: "Unknown Artist"

        if (track.albumArt != null) {
            albumArtView.setImageBitmap(getRoundedCornerBitmap(track.albumArt, 12f))
        } else {
            val gradient = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#8E2DE2"), Color.parseColor("#4A00E0"))
            ).apply {
                cornerRadius = dpToPx(12f)
            }
            albumArtView.background = gradient
            albumArtView.setImageResource(android.R.drawable.ic_media_play)
            albumArtView.setColorFilter(Color.WHITE)
            val p = dpToPx(12f).toInt()
            albumArtView.setPadding(p, p, p, p)
        }

        playIcon.setImageResource(
            if (track.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        )
        waveformVisualizer.setPlaying(track.isPlaying)
    }

    private fun dpToPx(dp: Float): Float {
        return dp * context.resources.displayMetrics.density
    }

    private fun getRoundedCornerBitmap(bitmap: Bitmap, cornerRadiusDp: Float): Bitmap {
        val output = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = Rect(0, 0, bitmap.width, bitmap.height)
        val rectF = RectF(rect)
        val radiusPx = dpToPx(cornerRadiusDp)

        canvas.drawARGB(0, 0, 0, 0)
        canvas.drawRoundRect(rectF, radiusPx, radiusPx, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(bitmap, rect, rect, paint)
        return output
    }
}
