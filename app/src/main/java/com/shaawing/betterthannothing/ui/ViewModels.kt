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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private val CreationExtras.container: AppContainer
    get() = (this[APPLICATION_KEY] as BtnApplication).container

private val WhileVisible = SharingStarted.WhileSubscribed(5_000)

data class TodayUiState(val summary: TodaySummary, val units: UnitPreferences)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModel(logs: LogRepository, settings: SettingsRepository) : ViewModel() {
    val state: StateFlow<TodayUiState?> =
        combine(
            currentDateFlow().flatMapLatest { date -> logs.observeToday(date) },
            settings.settings,
        ) { data, s -> TodayUiState(buildTodaySummary(data, s.energyTargetKj), s.units) }
            .stateIn(viewModelScope, WhileVisible, null)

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
                logs.observeWindow(today.minusDays(DAYS - 1L), today)
            },
            settings.settings,
        ) { window, s -> ProgressUiState(buildProgressSummary(window.to, DAYS, window), s.units) }
            .stateIn(viewModelScope, WhileVisible, null)

    companion object {
        const val DAYS = 14
        val Factory = viewModelFactory {
            initializer { ProgressViewModel(container.logRepository, container.settingsRepository) }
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
    fun fillWithSampleData() = viewModelScope.launch { logs.replaceWithSampleData() }
    fun deleteAllData() = viewModelScope.launch { logs.clearAll() }

    companion object {
        val Factory = viewModelFactory {
            initializer { SettingsViewModel(container.logRepository, container.settingsRepository) }
        }
    }
}
