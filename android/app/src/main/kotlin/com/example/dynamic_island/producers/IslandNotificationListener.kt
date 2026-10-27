package com.example.dynamic_island.producers

import android.app.Notification
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.dynamic_island.service.IslandService
import com.example.dynamic_island.state.PillContent

class IslandNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        sbn ?: return

        // Filter out our own notifications to avoid recursion
        if (sbn.packageName == packageName) return

        val notification = sbn.notification ?: return

        // Filter out system noise / background service spam (hotspot, usb debugging, etc.)
        if (isSystemNoiseNotification(sbn, notification)) {
            return
        }

        val extras = notification.extras ?: return

        // Extract title and text
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: ""

        // If both title and text are empty, skip
        if (title.isBlank() && text.isBlank()) return

        // Check if title or text contains noisy background service text
        if (isNoiseText(title) || isNoiseText(text)) {
            return
        }

        val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
        val iconBitmap = extractIconBitmap(notification, sbn.packageName)
        val appName = getAppName(sbn.packageName)
        val category = notification.category

        val eventManager = IslandService.instance?.eventManager ?: return

        // Check for Navigation (e.g., Google Maps)
        if (category == Notification.CATEGORY_NAVIGATION || sbn.packageName.contains("maps")) {
            eventManager.onNavigationUpdated(
                PillContent.Navigation(
                    instruction = title.ifBlank { "Navigating" },
                    distance = text,
                    maneuverIcon = iconBitmap
                )
            )
            return
        }

        // Check for Alarm
        if (category == Notification.CATEGORY_ALARM) {
            eventManager.onAlarmUpdated(
                PillContent.Alarm(
                    title = title.ifBlank { "Alarm" },
                    timeText = text.ifBlank { "Ringing" },
                    dismissIntent = notification.contentIntent
                )
            )
            return
        }

        // Check for Download / Progress
        val progress = extras.getInt(Notification.EXTRA_PROGRESS, -1)
        val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, -1)
        if (progress >= 0 && progressMax > 0) {
            val pct = (progress * 100 / progressMax)
            eventManager.onDownloadUpdated(
                PillContent.Download(
                    fileName = title.ifBlank { "Downloading file" },
                    progressPercent = pct,
                    isCompleted = pct >= 100
                )
            )
            return
        }

        // Standard App / Messaging Notification
        val pillNotif = PillContent.Notification(
            id = sbn.key ?: "${sbn.packageName}_${sbn.id}",
            title = title,
            text = text,
            packageName = sbn.packageName,
            appName = appName,
            icon = iconBitmap,
            contentIntent = notification.contentIntent,
            groupCount = 1,
            isOngoing = isOngoing,
            isCritical = category == Notification.CATEGORY_CALL || category == Notification.CATEGORY_ALARM
        )

        eventManager.onNotificationPosted(pillNotif)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        sbn ?: return
        val id = sbn.key ?: "${sbn.packageName}_${sbn.id}"
        IslandService.instance?.eventManager?.onNotificationRemoved(id)
    }

    private fun isSystemNoiseNotification(sbn: StatusBarNotification, notification: Notification): Boolean {
        val pkg = sbn.packageName.lowercase()

        // Filter system packages that produce noisy permanent notifications
        if (pkg == "android" ||
            pkg == "com.android.systemui" ||
            pkg == "com.android.settings" ||
            pkg == "com.google.android.gms" ||
            pkg == "com.android.vending" ||
            pkg.contains("tethering")
        ) {
            return true
        }

        val category = notification.category
        if (category != null) {
            if (category == Notification.CATEGORY_SERVICE ||
                category == Notification.CATEGORY_SYSTEM ||
                category == Notification.CATEGORY_LOCATION_SHARING ||
                category == Notification.CATEGORY_WORKOUT
            ) {
                return true
            }
        }

        return false
    }

    private fun isNoiseText(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("hotspot") ||
                lower.contains("tethering") ||
                lower.contains("usb debugging") ||
                lower.contains("charging") ||
                lower.contains("cable connected") ||
                lower.contains("vpn is active") ||
                lower.contains("keyboard") ||
                lower.contains("input method") ||
                lower.contains("screenshot saved") ||
                lower.contains("battery saver") ||
                lower.contains("running in background") ||
                lower.contains("background usage")
    }

    private fun getAppName(packageName: String): String {
        return try {
            val pm = packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        } catch (e: Exception) {
            packageName
        }
    }

    private fun extractIconBitmap(notification: Notification, packageName: String): Bitmap? {
        try {
            val largeIcon: Icon? = notification.getLargeIcon()
            if (largeIcon != null) {
                val drawable = largeIcon.loadDrawable(this)
                if (drawable != null) return drawableToBitmap(drawable)
            }

            val pm = packageManager
            val appDrawable = pm.getApplicationIcon(packageName)
            return drawableToBitmap(appDrawable)
        } catch (e: Exception) {
            return null
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }
        val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 64
        val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 64
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
