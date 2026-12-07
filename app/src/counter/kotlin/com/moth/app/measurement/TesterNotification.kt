package com.moth.app.measurement

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Log
import com.moth.app.MainActivity
import com.moth.app.R

/**
 * Local capture build only. An ongoing, silent notification whose status bar icon is the unverified tester total
 * drawn as a number, with the count per app when expanded. It carries only counts and app names, never content,
 * and is hidden on the lock screen. Without the notification permission nothing is posted and counting continues.
 */
internal class TesterNotification(private val service: AccessibilityService) {
    private val manager = service.getSystemService(NotificationManager::class.java)
    private var lastText: String? = null
    private var lastBreakdown: String? = null
    private var blockedLogged = false

    init {
        // A channel from an earlier unreleased tester build, at low importance; importance cannot be raised in place.
        manager.deleteNotificationChannel("moth_tester_counter")
        manager.createNotificationChannel(
            // Default importance with no sound or vibration: low-importance ("silent") notifications can be hidden
            // from the status bar by a system setting, and the status bar number is the point of this one.
            NotificationChannel(CHANNEL, service.getString(R.string.tester_notification_channel), NotificationManager.IMPORTANCE_DEFAULT).apply {
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
                enableVibration(false)
                setSound(null, null)
            },
        )
    }

    /** Posts or updates the notification. [total] is the sum over every app; [breakdown] lists each app's count. */
    fun show(total: Long, breakdown: String) {
        if (!allowed()) {
            if (!blockedLogged) Log.i("MothCalibration", "status bar number off: notifications not allowed for Moth")
            blockedLogged = true
            return
        }
        blockedLogged = false
        val text = StatusBadgeText.of(total)
        if (text == lastText && breakdown == lastBreakdown) return
        lastText = text; lastBreakdown = breakdown
        val open = PendingIntent.getActivity(
            service, 0, Intent(service, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = Notification.Builder(service, CHANNEL)
            .setSmallIcon(Icon.createWithBitmap(badge(text)))
            .setContentTitle(service.getString(R.string.tester_notification_title, java.text.NumberFormat.getIntegerInstance().format(total)))
            .setContentText(breakdown.replace('\n', ' '))
            .setStyle(Notification.BigTextStyle().bigText(breakdown))
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setLocalOnly(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_SECRET)
            .build()
        try { manager.notify(ID, notification) }
        catch (e: RuntimeException) { Log.w("MothCalibration", "notification could not be posted: ${e.javaClass.simpleName}") }
    }

    fun hide() {
        lastText = null; lastBreakdown = null
        manager.cancel(ID)
    }

    /**
     * MTH-047: the counter switched itself off for a payment app. Tapping opens Moth, whose Counter tab offers to switch
     * it back on. It names no app and outlives the service, which is about to stop; [hidePaused] clears it once the
     * counter runs again.
     */
    fun showPaused() {
        if (!allowed()) return
        val open = PendingIntent.getActivity(
            service, 1, Intent(service, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val text = service.getString(R.string.payment_pause_notification_text)
        val notification = Notification.Builder(service, CHANNEL)
            .setSmallIcon(R.drawable.moth_pill_symbol)
            .setContentTitle(service.getString(R.string.payment_pause_notification_title))
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setLocalOnly(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .build()
        try { manager.notify(PAUSED_ID, notification) }
        catch (e: RuntimeException) { Log.w("MothCalibration", "pause notice could not be posted: ${e.javaClass.simpleName}") }
    }

    fun hidePaused() { manager.cancel(PAUSED_ID) }

    private fun allowed(): Boolean =
        manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE &&
            (Build.VERSION.SDK_INT < 33 ||
                service.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    /** White text on a transparent square; Android uses only the alpha of a status bar icon and tints it. */
    private fun badge(text: String): Bitmap {
        val size = ICON_PX
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = size * 0.8f
        }
        // Shrink long text to fit the icon width.
        val width = paint.measureText(text)
        if (width > size * 0.94f) paint.textSize *= size * 0.94f / width
        val baseline = size / 2f - (paint.ascent() + paint.descent()) / 2f
        Canvas(bitmap).drawText(text, size / 2f, baseline, paint)
        return bitmap
    }

    private companion object {
        const val CHANNEL = "moth_tester_count"
        const val ID = 4201
        const val PAUSED_ID = 4202
        const val ICON_PX = 96
    }
}
