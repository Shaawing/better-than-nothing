package com.shaawing.betterthannothing.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.shaawing.betterthannothing.BtnApplication
import com.shaawing.betterthannothing.data.streakAsOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime

/** Fires at the reminder time: nudges only if the reminder is on and nothing is logged today. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as BtnApplication
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val settings = app.container.settingsRepository.settings.first()
                if (!settings.reminderEnabled) return@launch
                val today = LocalDate.now()
                val data = app.container.logRepository.observeToday(today).first()
                if (today !in data.loggedDays) {
                    ReminderNotifier.show(app, today, streakAsOf(today, data.loggedDays))
                }
                // Tomorrow's. Starting from a bit later guards against an early fire re-arming for today.
                ReminderScheduler.schedule(app, settings.reminderMinuteOfDay, ZonedDateTime.now().plusMinutes(30))
            } finally {
                pending.finish()
            }
        }
    }
}

/** Re-arms the alarm after reboot, app update, and clock or timezone changes (all clear or shift alarms). */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as BtnApplication
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val settings = app.container.settingsRepository.settings.first()
                if (settings.reminderEnabled) ReminderScheduler.schedule(app, settings.reminderMinuteOfDay)
            } finally {
                pending.finish()
            }
        }
    }
}
