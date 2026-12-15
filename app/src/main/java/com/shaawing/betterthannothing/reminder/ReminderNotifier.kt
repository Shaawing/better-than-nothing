package com.shaawing.betterthannothing.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.shaawing.betterthannothing.MainActivity
import com.shaawing.betterthannothing.R
import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.widget.QuickLogIntent
import java.time.LocalDate

private const val CHANNEL_ID = "gentle_reminder"
private const val NOTIFICATION_ID = 1

/** Builds and posts the gentle reminder notification. */
object ReminderNotifier {

    /** Clears the reminder (its action buttons, unlike a tap on the body, don't auto-cancel it). */
    fun dismiss(context: Context) = NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)

    fun show(context: Context, date: LocalDate, streak: Int) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val nm = NotificationManagerCompat.from(context)
        if (!nm.areNotificationsEnabled()) return
        ensureChannel(context)

        val copy = reminderCopy(date, streak)
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(Color.parseColor("#D6452F")) // Diner ketchup
            .setContentTitle(copy.title)
            .setContentText(copy.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(copy.text))
            .setContentIntent(openApp(context, null, 0))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setOnlyAlertOnce(true)
        LogKind.entries.forEachIndexed { i, kind ->
            builder.addAction(0, kind.label, openApp(context, kind, i + 1))
        }
        @Suppress("MissingPermission") // checked above
        nm.notify(NOTIFICATION_ID, builder.build())
    }

    private fun openApp(context: Context, kind: LogKind?, requestCode: Int): PendingIntent {
        val intent = if (kind != null) QuickLogIntent.open(context, kind)
        else Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val channel = NotificationChannel(CHANNEL_ID, "Gentle reminder", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "One gentle nudge a day, only if nothing's logged yet."
            enableVibration(false)
            setShowBadge(false)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
