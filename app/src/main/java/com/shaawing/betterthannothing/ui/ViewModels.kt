package com.shaawing.betterthannothing.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.shaawing.betterthannothing.BtnApplication
import com.shaawing.betterthannothing.data.AppContainer
import com.shaawing.betterthannothing.data.LogRepository
import com.shaawing.betterthannothing.data.ProgressSummary
import com.shaawing.betterthannothing.data.TodaySummary
import com.shaawing.betterthannothing.data.buildProgressSummary
import com.shaawing.betterthannothing.data.buildTodaySummary
import com.shaawing.betterthannothing.data.currentDateFlow
import com.shaawing.betterthannothing.data.settings.SettingsRepository
import com.shaawing.betterthannothing.data.settings.UserSettings
import com.shaawing.betterthannothing.units.UnitPreferences
import com.shaawing.betterthannothing.data.HistoryDay
import com.shaawing.betterthannothing.data.RecentMeal
import com.shaawing.betterthannothing.data.RecentWorkout
import com.shaawing.betterthannothing.data.Usuals
import com.shaawing.betterthannothing.data.WeightPoint
import com.shaawing.betterthannothing.data.weightPoints
import com.shaawing.betterthannothing.data.WorkoutLog
import com.shaawing.betterthannothing.data.Profile
import java.time.LocalDateTime
import java.time.ZoneId
import com.shaawing.betterthannothing.data.LogEntry
import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.data.buildHistory
import com.shaawing.betterthannothing.data.db.FoodEntry
import com.shaawing.betterthannothing.data.db.WeightEntry
import com.shaawing.betterthannothing.data.db.WorkoutEntry
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import com.shaawing.betterthannothing.ui.theme.AppTheme
import com.shaawing.betterthannothing.data.db.MealSlot
import com.shaawing.betterthannothing.data.db.RoughSize
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val CreationExtras.container: AppContainer
    get() = (this[APPLICATION_KEY] as BtnApplication).container

private val WhileVisible = SharingStarted.WhileSubscribed(5_000)

data class TodayUiState(
    val summary: TodaySummary,
    val units: UnitPreferences,
    val usuals: Usuals,
    /** The one-time "Want a target that fits you?" card. */
    val showProfileNudge: Boolean = false,
)

/** A just-saved entry, for the celebration/snackbar (and its Undo). */
data class LoggedEvent(
    val kind: LogKind,
    val id: Long,
    /** True for the first log of the day. */
    val earnedTrophy: Boolean,
    /** Streak including this log. */
    val streak: Int,
    /** Everything logged today, including this log. */
    val kindsToday: Set<LogKind>,
    /** True when this log added a new kind to an already-earned trophy (bronze → silver → gold). */
    val upgraded: Boolean,
)

/**
 * What a log means for today's trophy, given today's summary from *before* the insert
 * (shared by Today and History's "log for today").
 */
fun loggedEvent(kind: LogKind, id: Long, before: TodaySummary?): LoggedEvent {
    val firstToday = before?.anythingLogged == false
    // While today is unlogged, `streak` counts through yesterday, so this log extends it by one.
    val streak = (before?.streak ?: 0) + if (firstToday) 1 else 0
    val kindsBefore = before?.loggedKinds.orEmpty()
    return LoggedEvent(
        kind = kind,
        id = id,
        earnedTrophy = firstToday,
        streak = streak,
        kindsToday = kindsBefore + kind,
        upgraded = kindsBefore.isNotEmpty() && kind !in kindsBefore,
    )
}

/** An event for a backfilled past day: no trophy moment, just the kind and id (for Undo). */
private fun pastLoggedEvent(kind: LogKind, id: Long) = LoggedEvent(
    kind = kind, id = id, earnedTrophy = false, streak = 0, kindsToday = setOf(kind), upgraded = false,
)

private fun LocalDateTime.toInstantInSystemZone() = atZone(ZoneId.systemDefault()).toInstant()

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(private val logs: LogRepository, private val settings: SettingsRepository) : ViewModel() {
    val state: StateFlow<TodayUiState?> =
        combine(
            currentDateFlow().flatMapLatest { date -> logs.observeToday(date) },
            settings.settings,
            logs.observeUsuals(),
        ) { data, s, usuals ->
            TodayUiState(
                summary = buildTodaySummary(data, s.energyTargetKj, s.profile),
                units = s.units,
                usuals = usuals,
                // Only once they've logged something, so it never gets between a new user and their first trophy.
                showProfileNudge = !s.profile.isComplete && !s.profileNudgeDismissed && data.loggedDays.isNotEmpty(),
            )
        }
            .stateIn(viewModelScope, WhileVisible, null)

    fun dismissProfileNudge() = viewModelScope.launch { settings.dismissProfileNudge() }

    private val _events = Channel<LoggedEvent>(Channel.BUFFERED)
    val events: Flow<LoggedEvent> = _events.receiveAsFlow()

    fun logFood(energyKj: Double?, rough: RoughSize?, meal: MealSlot, note: String?) =
        save(LogKind.Food) { logs.logFood(energyKj, rough, meal, note) }

    fun logWeight(kg: Double) = save(LogKind.Weight) { logs.logWeight(kg) }

    fun logWorkout(log: WorkoutLog) = save(LogKind.Workout) { logs.logWorkout(log) }

    fun undo(event: LoggedEvent) = viewModelScope.launch { logs.delete(event.kind, event.id) }

    fun setFavourite(meal: RecentMeal, starred: Boolean) = viewModelScope.launch { logs.setFavourite(meal, starred) }
    fun setFavourite(workout: RecentWorkout, starred: Boolean) = viewModelScope.launch { logs.setFavourite(workout, starred) }

    // viewModelScope, so a save finishes even if the screen goes away mid-write.
    private fun save(kind: LogKind, insert: suspend () -> Long) = viewModelScope.launch {
        val before = state.value?.summary
        val id = insert()
        _events.send(loggedEvent(kind, id, before))
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { TodayViewModel(container.logRepository, container.settingsRepository) }
        }
    }
}

data class ProgressUiState(val summary: ProgressSummary, val units: UnitPreferences)

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModel(logs: LogRepository, settings: SettingsRepository) : ViewModel() {
    val state: StateFlow<ProgressUiState?> =
        combine(
            currentDateFlow().flatMapLatest { today ->
                combine(
                    logs.observeWindow(today.minusDays(DAYS - 1L), today),
                    logs.observeLoggedDays(today),
                ) { window, days -> buildProgressSummary(today, DAYS, window, days) }
            },
            settings.settings,
        ) { summary, s -> ProgressUiState(summary, s.units) }
            .stateIn(viewModelScope, WhileVisible, null)

    companion object {
        const val DAYS = 14
        val Factory = viewModelFactory {
            initializer { ProgressViewModel(container.logRepository, container.settingsRepository) }
        }
    }
}

data class HistoryUiState(
    val days: List<HistoryDay>,
    val today: LocalDate,
    val units: UnitPreferences,
    val usuals: Usuals,
    /** Today's summary, so logging for today from History can celebrate like Today does. */
    val todaySummary: TodaySummary,
)

/** History: every entry from the last [DAYS] days, with edit, delete and undo. */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(private val logs: LogRepository, settings: SettingsRepository) : ViewModel() {
    val state: StateFlow<HistoryUiState?> =
        combine(
            currentDateFlow().flatMapLatest { today ->
                combine(
                    logs.observeWindow(today.minusDays(DAYS - 1L), today),
                    logs.observeToday(today),
                ) { window, todayData -> Triple(today, buildHistory(window, today), todayData) }
            },
            settings.settings,
            logs.observeUsuals(),
        ) { (today, days, todayData), s, usuals ->
            HistoryUiState(days, today, s.units, usuals, buildTodaySummary(todayData, s.energyTargetKj, s.profile))
        }
            .stateIn(viewModelScope, WhileVisible, null)

    /**
     * Backfill: log against [day]; [onLogged] gets the event (for the Undo). For today the event
     * carries the same trophy/upgrade info as Today's own logs; for past days it doesn't.
     */
    fun logFood(day: LocalDate, energyKj: Double?, rough: RoughSize?, meal: MealSlot, note: String?, onLogged: (LoggedEvent) -> Unit) =
        save(day, LogKind.Food, onLogged) { logs.logFood(energyKj, rough, meal, note, day) }

    fun logWeight(day: LocalDate, kg: Double, onLogged: (LoggedEvent) -> Unit) =
        save(day, LogKind.Weight, onLogged) { logs.logWeight(kg, day) }

    fun logWorkout(day: LocalDate, log: WorkoutLog, onLogged: (LoggedEvent) -> Unit) =
        save(day, LogKind.Workout, onLogged) { logs.logWorkout(log, day = day) }

    private fun save(day: LocalDate, kind: LogKind, onLogged: (LoggedEvent) -> Unit, insert: suspend () -> Long) =
        viewModelScope.launch {
            val current = state.value
            val before = current?.takeIf { day >= it.today }?.todaySummary
            val id = insert()
            onLogged(if (before != null) loggedEvent(kind, id, before) else pastLoggedEvent(kind, id))
        }

    fun undo(event: LoggedEvent) = viewModelScope.launch { logs.delete(event.kind, event.id) }

    fun setFavourite(meal: RecentMeal, starred: Boolean) = viewModelScope.launch { logs.setFavourite(meal, starred) }
    fun setFavourite(workout: RecentWorkout, starred: Boolean) = viewModelScope.launch { logs.setFavourite(workout, starred) }

    fun delete(entry: LogEntry) = viewModelScope.launch { logs.delete(entry) }
    fun restore(entry: LogEntry) = viewModelScope.launch { logs.restore(entry) }

    // [at] (edit mode's "When") moves the entry to another day/time; null leaves it where it is.
    fun updateFood(original: FoodEntry, energyKj: Double?, rough: RoughSize?, meal: MealSlot, note: String?, at: LocalDateTime? = null) =
        viewModelScope.launch {
            logs.update(
                LogEntry.Food(
                    original.copy(
                        day = at?.toLocalDate() ?: original.day,
                        loggedAt = at?.toInstantInSystemZone() ?: original.loggedAt,
                        energyKj = energyKj ?: rough?.estimateKj,
                        isEstimate = energyKj == null && rough != null,
                        roughSize = if (energyKj != null) null else rough,
                        meal = meal,
                        note = note?.takeIf { it.isNotBlank() },
                    ),
                ),
            )
        }

    fun updateWeight(original: WeightEntry, kg: Double, at: LocalDateTime? = null) =
        viewModelScope.launch {
            logs.update(
                LogEntry.Weight(
                    original.copy(
                        day = at?.toLocalDate() ?: original.day,
                        loggedAt = at?.toInstantInSystemZone() ?: original.loggedAt,
                        weightKg = kg,
                    ),
                ),
            )
        }

    fun updateWorkout(original: WorkoutEntry, log: WorkoutLog, at: LocalDateTime? = null) =
        viewModelScope.launch {
            logs.update(
                LogEntry.Workout(
                    original.copy(
                        day = at?.toLocalDate() ?: original.day,
                        loggedAt = at?.toInstantInSystemZone() ?: original.loggedAt,
                        name = log.name.trim(),
                        durationMinutes = log.minutes,
                        exerciseId = log.exerciseId,
                        sets = log.sets,
                        reps = log.reps,
                        loadKg = log.loadKg,
                    ),
                ),
            )
        }

    companion object {
        const val DAYS = 90
        val Factory = viewModelFactory {
            initializer { HistoryViewModel(container.logRepository, container.settingsRepository) }
        }
    }
}

data class WeightHistoryUiState(
    val today: LocalDate,
    /** One per day, oldest first: the chart. */
    val points: List<WeightPoint>,
    /** Every weigh-in, newest first: the list (tap to edit). */
    val entriesNewestFirst: List<WeightEntry>,
    val units: UnitPreferences,
)

/** Weight history: every weigh-in ever, for the time-scaled chart and the full list. */
class WeightHistoryViewModel(logs: LogRepository, settings: SettingsRepository) : ViewModel() {
    val state: StateFlow<WeightHistoryUiState?> =
        combine(currentDateFlow(), logs.observeAllWeights(), settings.settings) { today, all, s ->
            WeightHistoryUiState(today, weightPoints(all), all.sortedByDescending { it.loggedAt }, s.units)
        }.stateIn(viewModelScope, WhileVisible, null)

    companion object {
        val Factory = viewModelFactory {
            initializer { WeightHistoryViewModel(container.logRepository, container.settingsRepository) }
        }
    }
}

/** App-wide settings (theme) for the root composable. */
class AppViewModel(private val settingsRepo: SettingsRepository) : ViewModel() {
    val settings: StateFlow<UserSettings?> = settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setTheme(theme: AppTheme) = viewModelScope.launch { settingsRepo.setTheme(theme.name) }

    companion object {
        val Factory = viewModelFactory {
            initializer { AppViewModel(container.settingsRepository) }
        }
    }
}

data class SettingsUiState(val settings: UserSettings, val latestWeightKg: Double?)

class SettingsViewModel(
    private val logs: LogRepository,
    private val settingsRepo: SettingsRepository,
) : ViewModel() {
    val state: StateFlow<SettingsUiState?> =
        combine(settingsRepo.settings, logs.observeLatestWeightKg()) { s, kg -> SettingsUiState(s, kg) }
            .stateIn(viewModelScope, WhileVisible, null)

    fun setProfile(profile: Profile) = viewModelScope.launch { settingsRepo.setProfile(profile) }

    fun setUnits(units: UnitPreferences) = viewModelScope.launch { settingsRepo.setUnits(units) }
    fun setEnergyTarget(kj: Double) = viewModelScope.launch { settingsRepo.setEnergyTarget(kj) }
    fun setTheme(theme: AppTheme) = viewModelScope.launch { settingsRepo.setTheme(theme.name) }
    fun setReminderEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepo.setReminderEnabled(enabled) }
    fun setReminderMinuteOfDay(minute: Int) = viewModelScope.launch { settingsRepo.setReminderMinuteOfDay(minute) }
    fun fillWithSampleData(includeToday: Boolean) = viewModelScope.launch { logs.replaceWithSampleData(includeToday = includeToday) }
    fun deleteAllData() = viewModelScope.launch { logs.clearAll() }

    companion object {
        val Factory = viewModelFactory {
            initializer { SettingsViewModel(container.logRepository, container.settingsRepository) }
        }
    }
}
