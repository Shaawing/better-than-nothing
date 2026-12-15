package com.shaawing.betterthannothing.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.shaawing.betterthannothing.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import java.time.ZonedDateTime

/** Schedules one inexact alarm for the next reminder. No exact-alarm permission needed. */
object ReminderScheduler {
    private const val REQUEST_CODE = 100

    private fun pendingIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, REQUEST_CODE,
        Intent(context, ReminderReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Sets (replacing) the alarm for the next occurrence after [now]. */
    fun schedule(context: Context, minuteOfDay: Int, now: ZonedDateTime = ZonedDateTime.now()) {
        val at = nextReminderTrigger(now, minuteOfDay)
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at.toInstant().toEpochMilli(), pendingIntent(context))
    }

    fun cancel(context: Context) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarms.cancel(pendingIntent(context))
    }

    /**
     * Keeps the alarm in step with settings: on app start and on every toggle/time change.
     * Rescheduling after the alarm fires, and after boot or clock changes, is done by the receivers.
     */
    fun keepInSync(context: Context, settings: SettingsRepository, scope: CoroutineScope) {
        val appContext = context.applicationContext
        settings.settings
            .map { if (it.reminderEnabled) it.reminderMinuteOfDay else null }
            .distinctUntilChanged()
            .onEach { minute -> if (minute == null) cancel(appContext) else schedule(appContext, minute) }
            .launchIn(scope)
    }
}
