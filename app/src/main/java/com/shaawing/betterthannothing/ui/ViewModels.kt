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
    val recentWorkoutNames: List<String>,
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

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(private val logs: LogRepository, settings: SettingsRepository) : ViewModel() {
    val state: StateFlow<TodayUiState?> =
        combine(
            currentDateFlow().flatMapLatest { date -> logs.observeToday(date) },
            settings.settings,
            logs.observeRecentWorkoutNames(),
        ) { data, s, recent -> TodayUiState(buildTodaySummary(data, s.energyTargetKj), s.units, recent) }
            .stateIn(viewModelScope, WhileVisible, null)

    private val _events = Channel<LoggedEvent>(Channel.BUFFERED)
    val events: Flow<LoggedEvent> = _events.receiveAsFlow()

    fun logFood(energyKj: Double?, rough: RoughSize?, meal: MealSlot, note: String?) =
        save(LogKind.Food) { logs.logFood(energyKj, rough, meal, note) }

    fun logWeight(kg: Double) = save(LogKind.Weight) { logs.logWeight(kg) }

    fun logWorkout(name: String, minutes: Int?) = save(LogKind.Workout) { logs.logWorkout(name, minutes) }

    fun undo(event: LoggedEvent) = viewModelScope.launch { logs.delete(event.kind, event.id) }

    // viewModelScope, so a save finishes even if the screen goes away mid-write.
    private fun save(kind: LogKind, insert: suspend () -> Long) = viewModelScope.launch {
        val before = state.value?.summary
        val firstToday = before?.anythingLogged == false
        // While today is unlogged, `streak` counts through yesterday, so this log extends it by one.
        val streak = (before?.streak ?: 0) + if (firstToday) 1 else 0
        val kindsBefore = before?.loggedKinds.orEmpty()
        val id = insert()
        _events.send(
            LoggedEvent(
                kind = kind,
                id = id,
                earnedTrophy = firstToday,
                streak = streak,
                kindsToday = kindsBefore + kind,
                upgraded = kindsBefore.isNotEmpty() && kind !in kindsBefore,
            ),
        )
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
    val recentWorkoutNames: List<String>,
)

/** History: every entry from the last [DAYS] days, with edit, delete and undo. */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(private val logs: LogRepository, settings: SettingsRepository) : ViewModel() {
    val state: StateFlow<HistoryUiState?> =
        combine(
            currentDateFlow().flatMapLatest { today ->
                logs.observeWindow(today.minusDays(DAYS - 1L), today).map { today to buildHistory(it, today) }
            },
            settings.settings,
            logs.observeRecentWorkoutNames(),
        ) { (today, days), s, recent -> HistoryUiState(days, today, s.units, recent) }
            .stateIn(viewModelScope, WhileVisible, null)

    /** Backfill: log against [day]; [onLogged] gets the kind and id (for the Undo). */
    fun logFood(day: LocalDate, energyKj: Double?, rough: RoughSize?, meal: MealSlot, note: String?, onLogged: (LogKind, Long) -> Unit) =
        viewModelScope.launch { onLogged(LogKind.Food, logs.logFood(energyKj, rough, meal, note, day)) }

    fun logWeight(day: LocalDate, kg: Double, onLogged: (LogKind, Long) -> Unit) =
        viewModelScope.launch { onLogged(LogKind.Weight, logs.logWeight(kg, day)) }

    fun logWorkout(day: LocalDate, name: String, minutes: Int?, onLogged: (LogKind, Long) -> Unit) =
        viewModelScope.launch { onLogged(LogKind.Workout, logs.logWorkout(name, minutes, day = day)) }

    fun undoLog(kind: LogKind, id: Long) = viewModelScope.launch { logs.delete(kind, id) }

    fun delete(entry: LogEntry) = viewModelScope.launch { logs.delete(entry) }
    fun restore(entry: LogEntry) = viewModelScope.launch { logs.restore(entry) }

    fun updateFood(original: FoodEntry, energyKj: Double?, rough: RoughSize?, meal: MealSlot, note: String?) =
        viewModelScope.launch {
            logs.update(
                LogEntry.Food(
                    original.copy(
                        energyKj = energyKj ?: rough?.estimateKj,
                        isEstimate = energyKj == null && rough != null,
                        roughSize = if (energyKj != null) null else rough,
                        meal = meal,
                        note = note?.takeIf { it.isNotBlank() },
                    ),
                ),
            )
        }

    fun updateWeight(original: WeightEntry, kg: Double) =
        viewModelScope.launch { logs.update(LogEntry.Weight(original.copy(weightKg = kg))) }

    fun updateWorkout(original: WorkoutEntry, name: String, minutes: Int?) =
        viewModelScope.launch { logs.update(LogEntry.Workout(original.copy(name = name.trim(), durationMinutes = minutes))) }

    companion object {
        const val DAYS = 90
        val Factory = viewModelFactory {
            initializer { HistoryViewModel(container.logRepository, container.settingsRepository) }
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

class SettingsViewModel(
    private val logs: LogRepository,
    private val settingsRepo: SettingsRepository,
) : ViewModel() {
    val state: StateFlow<UserSettings?> = settingsRepo.settings.stateIn(viewModelScope, WhileVisible, null)

    fun setUnits(units: UnitPreferences) = viewModelScope.launch { settingsRepo.setUnits(units) }
    fun setEnergyTarget(kj: Double) = viewModelScope.launch { settingsRepo.setEnergyTarget(kj) }
    fun setTheme(theme: AppTheme) = viewModelScope.launch { settingsRepo.setTheme(theme.name) }
    fun fillWithSampleData(includeToday: Boolean) = viewModelScope.launch { logs.replaceWithSampleData(includeToday = includeToday) }
    fun deleteAllData() = viewModelScope.launch { logs.clearAll() }

    companion object {
        val Factory = viewModelFactory {
            initializer { SettingsViewModel(container.logRepository, container.settingsRepository) }
        }
    }
}
