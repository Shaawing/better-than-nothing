package com.shaawing.betterthannothing.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shaawing.betterthannothing.data.ActivityLevel
import com.shaawing.betterthannothing.data.EnergyGoal
import com.shaawing.betterthannothing.data.Profile
import com.shaawing.betterthannothing.data.Sex
import com.shaawing.betterthannothing.reminder.DEFAULT_REMINDER_MINUTE_OF_DAY
import com.shaawing.betterthannothing.units.DistanceUnit
import com.shaawing.betterthannothing.units.EnergyUnit
import com.shaawing.betterthannothing.units.HeightUnit
import com.shaawing.betterthannothing.units.KJ_PER_KCAL
import com.shaawing.betterthannothing.units.UnitPreferences
import com.shaawing.betterthannothing.units.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/** 2,000 kcal: the usual food-label reference. */
const val DEFAULT_ENERGY_TARGET_KJ = 2_000 * KJ_PER_KCAL
val ENERGY_TARGET_RANGE_KJ = 2_000.0..30_000.0

data class UserSettings(
    val units: UnitPreferences = UnitPreferences.Default,
    val energyTargetKj: Double = DEFAULT_ENERGY_TARGET_KJ,
    /** Chosen colour theme (an `AppTheme` name); null until picked on first launch. */
    val themeName: String? = null,
    /** Optional daily nudge, off by default. */
    val reminderEnabled: Boolean = false,
    val reminderMinuteOfDay: Int = DEFAULT_REMINDER_MINUTE_OF_DAY,
    /** "About you", for the personal energy estimate. */
    val profile: Profile = Profile(),
    /** The one-time "Want a target that fits you?" card on Today has been answered. */
    val profileNudgeDismissed: Boolean = false,
)

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val dataStore: DataStore<Preferences>) {

    val settings: Flow<UserSettings> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { prefs ->
            UserSettings(
                units = UnitPreferences(
                    weight = prefs[WEIGHT_UNIT].toEnumOr(WeightUnit.KG),
                    energy = prefs[ENERGY_UNIT].toEnumOr(EnergyUnit.KCAL),
                    height = prefs[HEIGHT_UNIT].toEnumOr(HeightUnit.CM),
                    distance = prefs[DISTANCE_UNIT].toEnumOr(DistanceUnit.KM),
                ),
                energyTargetKj = prefs[ENERGY_TARGET_KJ] ?: DEFAULT_ENERGY_TARGET_KJ,
                themeName = prefs[THEME],
                reminderEnabled = prefs[REMINDER_ENABLED] ?: false,
                reminderMinuteOfDay = (prefs[REMINDER_MINUTE] ?: DEFAULT_REMINDER_MINUTE_OF_DAY).coerceIn(0, 24 * 60 - 1),
                profile = Profile(
                    heightCm = prefs[HEIGHT_CM],
                    birthYear = prefs[BIRTH_YEAR],
                    sex = prefs[SEX].toEnumOrNull<Sex>(),
                    activity = prefs[ACTIVITY].toEnumOrNull<ActivityLevel>(),
                    goal = prefs[GOAL].toEnumOr(EnergyGoal.MAINTAIN),
                ),
                profileNudgeDismissed = prefs[PROFILE_NUDGE_DISMISSED] ?: false,
            )
        }

    suspend fun setTheme(name: String) {
        dataStore.edit { it[THEME] = name }
    }

    suspend fun setUnits(units: UnitPreferences) {
        dataStore.edit {
            it[WEIGHT_UNIT] = units.weight.name
            it[ENERGY_UNIT] = units.energy.name
            it[HEIGHT_UNIT] = units.height.name
            it[DISTANCE_UNIT] = units.distance.name
        }
    }

    suspend fun setEnergyTarget(kj: Double) {
        dataStore.edit { it[ENERGY_TARGET_KJ] = kj.coerceIn(ENERGY_TARGET_RANGE_KJ) }
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        dataStore.edit { it[REMINDER_ENABLED] = enabled }
    }

    suspend fun setReminderMinuteOfDay(minute: Int) {
        dataStore.edit { it[REMINDER_MINUTE] = minute.coerceIn(0, 24 * 60 - 1) }
    }

    suspend fun setProfile(profile: Profile) {
        dataStore.edit {
            it.setOrRemove(HEIGHT_CM, profile.heightCm)
            it.setOrRemove(BIRTH_YEAR, profile.birthYear)
            it.setOrRemove(SEX, profile.sex?.name)
            it.setOrRemove(ACTIVITY, profile.activity?.name)
            it[GOAL] = profile.goal.name
        }
    }

    suspend fun dismissProfileNudge() {
        dataStore.edit { it[PROFILE_NUDGE_DISMISSED] = true }
    }

    private companion object {
        val HEIGHT_CM = doublePreferencesKey("height_cm")
        val BIRTH_YEAR = intPreferencesKey("birth_year")
        val SEX = stringPreferencesKey("sex")
        val ACTIVITY = stringPreferencesKey("activity_level")
        val GOAL = stringPreferencesKey("energy_goal")
        val PROFILE_NUDGE_DISMISSED = booleanPreferencesKey("profile_nudge_dismissed")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute_of_day")
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val ENERGY_UNIT = stringPreferencesKey("energy_unit")
        val HEIGHT_UNIT = stringPreferencesKey("height_unit")
        val DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        val ENERGY_TARGET_KJ = doublePreferencesKey("energy_target_kj")
        val THEME = stringPreferencesKey("theme")
    }
}

private inline fun <reified T : Enum<T>> String?.toEnumOr(default: T): T =
    this?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default

private inline fun <reified T : Enum<T>> String?.toEnumOrNull(): T? =
    this?.let { name -> enumValues<T>().firstOrNull { it.name == name } }

private fun <T> androidx.datastore.preferences.core.MutablePreferences.setOrRemove(key: Preferences.Key<T>, value: T?) {
    if (value == null) remove(key) else set(key, value)
}
