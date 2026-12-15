package com.shaawing.betterthannothing

import android.app.Application
import com.shaawing.betterthannothing.data.AppContainer
import com.shaawing.betterthannothing.reminder.ReminderScheduler
import com.shaawing.betterthannothing.widget.QuickLogWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class BtnApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderScheduler.keepInSync(this, container.settingsRepository, CoroutineScope(SupervisorJob() + Dispatchers.Default))
        QuickLogWidgetProvider.startRefreshing(this, container)
    }
}
