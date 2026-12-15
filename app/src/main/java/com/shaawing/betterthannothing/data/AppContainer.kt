package com.shaawing.betterthannothing.data

import android.content.Context
import com.shaawing.betterthannothing.data.db.BtnDatabase
import com.shaawing.betterthannothing.data.settings.SettingsRepository
import com.shaawing.betterthannothing.data.settings.settingsDataStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.LocalDate

/** Manual dependency container: one per process, owned by BtnApplication. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: BtnDatabase by lazy { BtnDatabase.create(appContext) }
    val logRepository: LogRepository by lazy { LogRepository(database) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext.settingsDataStore) }
}

/** Emits the current local date, and again when it rolls over at midnight. */
fun currentDateFlow(): Flow<LocalDate> = flow {
    while (true) {
        emit(LocalDate.now())
        delay(30_000)
    }
}.distinctUntilChanged()
