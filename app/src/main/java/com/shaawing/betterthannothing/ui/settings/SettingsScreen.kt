@file:OptIn(ExperimentalLayoutApi::class)

package com.shaawing.betterthannothing.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.shaawing.betterthannothing.BuildConfig
import com.shaawing.betterthannothing.reminder.ReminderNotifier
import com.shaawing.betterthannothing.reminder.formatReminderTime
import com.shaawing.betterthannothing.reminder.stepReminderMinute
import com.shaawing.betterthannothing.ui.components.DinerSwitch
import java.time.LocalDate
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shaawing.betterthannothing.R
import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.data.settings.ENERGY_TARGET_RANGE_KJ
import com.shaawing.betterthannothing.data.settings.UserSettings
import com.shaawing.betterthannothing.ui.components.DinerCard
import com.shaawing.betterthannothing.ui.components.DinerChip
import com.shaawing.betterthannothing.ui.components.DinerLabel
import com.shaawing.betterthannothing.ui.components.StreakBadge
import com.shaawing.betterthannothing.ui.theme.AppTheme
import com.shaawing.betterthannothing.ui.theme.ThemeGrid
import com.shaawing.betterthannothing.ui.components.DinerSegmented
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerDimens
import com.shaawing.betterthannothing.units.DistanceUnit
import com.shaawing.betterthannothing.units.EnergyUnit
import com.shaawing.betterthannothing.units.HeightUnit
import com.shaawing.betterthannothing.units.UnitPreferences
import com.shaawing.betterthannothing.units.WeightUnit
import com.shaawing.betterthannothing.units.formatEnergy
import kotlin.math.roundToInt
import kotlin.math.abs
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.shaawing.betterthannothing.data.ActivityLevel
import com.shaawing.betterthannothing.data.EnergyGoal
import com.shaawing.betterthannothing.data.HEIGHT_RANGE_CM
import com.shaawing.betterthannothing.data.MAX_AGE
import com.shaawing.betterthannothing.data.MIN_AGE
import com.shaawing.betterthannothing.data.Profile
import com.shaawing.betterthannothing.data.Sex
import com.shaawing.betterthannothing.data.estimateEnergy
import com.shaawing.betterthannothing.ui.components.DinerButton
import com.shaawing.betterthannothing.ui.components.DinerTextField
import com.shaawing.betterthannothing.units.cmToFeetInches
import com.shaawing.betterthannothing.units.feetInchesToCm
import com.shaawing.betterthannothing.units.formatHeight
import com.shaawing.betterthannothing.units.formatApproxEnergy
import com.shaawing.betterthannothing.units.snapEnergyKj
import com.shaawing.betterthannothing.data.settings.DEFAULT_ENERGY_TARGET_KJ
import com.shaawing.betterthannothing.units.formatWeight

private enum class PendingAction { FillSample, FillSampleTodayEmpty, DeleteAll }

/** What the Developer card can preview. */
sealed interface CelebrationPreview {
    data class FirstLog(val streak: Int) : CelebrationPreview
    data class Upgrade(val kinds: Set<LogKind>) : CelebrationPreview
}

@Composable
fun SettingsScreen(
    settings: UserSettings,
    /** Latest weigh-in, for the energy estimate. */
    latestWeightKg: Double?,
    onProfileChange: (Profile) -> Unit,
    onUnitsChange: (UnitPreferences) -> Unit,
    onEnergyTargetChange: (Double) -> Unit,
    onFillWithSampleData: (includeToday: Boolean) -> Unit,
    onDeleteAllData: () -> Unit,
    onThemeChange: (AppTheme) -> Unit,
    onReminderEnabledChange: (Boolean) -> Unit,
    onReminderMinuteChange: (Int) -> Unit,
    onPreviewCelebration: (CelebrationPreview) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Diner.colors
    val t = Diner.type
    val units = settings.units
    var pending by rememberSaveable { mutableStateOf<PendingAction?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DinerDimens.screenPadding)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(DinerDimens.sectionGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = "Back", tint = c.ink)
            }
            Text("Settings", style = t.screenTitle, color = c.ink)
        }

        AboutYouCard(settings.profile, units.height, onProfileChange)

        DinerCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Daily energy target", style = t.cardTitle, color = c.ink)
            EnergyTargetStepper(settings.energyTargetKj, units.energy, onEnergyTargetChange)
            EstimateBlock(settings.profile, latestWeightKg, settings.energyTargetKj, units, onUse = onEnergyTargetChange)
            Text(
                "${formatEnergy(DEFAULT_ENERGY_TARGET_KJ, units.energy)} ${units.energy.symbol} is the usual food-label reference. Going over is fine. It's a guide, not a rule.",
                style = t.bodySmall,
                color = c.textBodyMuted,
            )
        }

        DinerCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Theme", style = t.cardTitle, color = c.ink)
            ThemeGrid(
                selected = AppTheme.fromName(settings.themeName) ?: AppTheme.Default,
                onSelect = onThemeChange,
            )
        }

        ReminderCard(settings.reminderEnabled, settings.reminderMinuteOfDay, onReminderEnabledChange, onReminderMinuteChange)

        DinerCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Units", style = t.cardTitle, color = c.ink)
            UnitRow("Weight", WeightUnit.entries.map { it to it.symbol }, units.weight) { onUnitsChange(units.copy(weight = it)) }
            UnitRow("Energy", EnergyUnit.entries.map { it to it.symbol }, units.energy) { onUnitsChange(units.copy(energy = it)) }
            UnitRow("Height", HeightUnit.entries.map { it to it.symbol }, units.height) { onUnitsChange(units.copy(height = it)) }
            UnitRow("Distance", DistanceUnit.entries.map { it to it.symbol }, units.distance) { onUnitsChange(units.copy(distance = it)) }
            Text(
                "Everything is stored in metric, so switching never changes your data.",
                style = t.bodySmall,
                color = c.textBodyMuted,
            )
            if (units != UnitPreferences.Default) {
                TextButton(onClick = { onUnitsChange(UnitPreferences.Default) }) {
                    Text("Reset to defaults", style = t.bodyStrong, color = c.ketchupStrong)
                }
            }
        }

        if (BuildConfig.DEBUG) DinerCard(
            Modifier.fillMaxWidth(),
            color = c.surfaceAlt,
            shadow = 0.dp,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Developer", style = t.cardTitle, color = c.ink)
            Text("Handy for testing.", style = t.bodySmall, color = c.textBodyMuted)
            TextButton(onClick = { pending = PendingAction.FillSample }) {
                Text("Fill with sample data", style = t.bodyStrong, color = c.ink)
            }
            TextButton(onClick = { pending = PendingAction.FillSampleTodayEmpty }) {
                Text("Sample data, today empty", style = t.bodyStrong, color = c.ink)
            }
            val context = LocalContext.current
            TextButton(onClick = { ReminderNotifier.show(context, LocalDate.now(), streak = 4) }) {
                Text("Send a test reminder now", style = t.bodyStrong, color = c.ink)
            }
            DinerLabel("Preview a trophy moment", modifier = Modifier.padding(top = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "Day 1", 4 to "4 days", 7 to "7 days", 30 to "30 days", 100 to "100 days").forEach { (streak, label) ->
                    DinerChip(label, selected = false, onClick = { onPreviewCelebration(CelebrationPreview.FirstLog(streak)) })
                }
                DinerChip("Silver", selected = false, onClick = {
                    onPreviewCelebration(CelebrationPreview.Upgrade(setOf(LogKind.Food, LogKind.Workout)))
                })
                DinerChip("Gold", selected = false, onClick = {
                    onPreviewCelebration(CelebrationPreview.Upgrade(LogKind.entries.toSet()))
                })
            }
            DinerLabel("Streak badge tiers", modifier = Modifier.padding(top = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 3, 7, 14, 30, 100).forEach { StreakBadge(it) }
            }
            TextButton(onClick = { pending = PendingAction.DeleteAll }) {
                Text("Delete all data", style = t.bodyStrong, color = c.ketchupStrong)
            }
        }
    }

    pending?.let { action ->
        val (title, body, confirm) = when (action) {
            PendingAction.FillSample, PendingAction.FillSampleTodayEmpty -> Triple(
                "Replace with sample data?",
                "This deletes everything you've logged and fills the last two weeks with made-up entries.",
                "Replace",
            )
            PendingAction.DeleteAll -> Triple(
                "Delete all data?",
                "Every food, weight and workout log will be gone for good. Settings are kept.",
                "Delete",
            )
        }
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(title, style = t.cardTitle, color = c.ink) },
            text = { Text(body, style = t.body, color = c.textBodyMuted) },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    when (action) {
                        PendingAction.FillSample -> onFillWithSampleData(true)
                        PendingAction.FillSampleTodayEmpty -> onFillWithSampleData(false)
                        PendingAction.DeleteAll -> onDeleteAllData()
                    }
                }) { Text(confirm, style = t.bodyStrong, color = c.ketchupStrong) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("Cancel", style = t.bodyStrong, color = c.ink) }
            },
            containerColor = c.surface,
        )
    }
}

private fun notificationsAllowed(context: android.content.Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

/** Optional daily nudge: a switch, and a time stepper while it's on. */
@Composable
private fun ReminderCard(
    enabled: Boolean,
    minuteOfDay: Int,
    onEnabledChange: (Boolean) -> Unit,
    onMinuteChange: (Int) -> Unit,
) {
    val c = Diner.colors
    val t = Diner.type
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(notificationsAllowed(context)) }
    var deniedJustNow by remember { mutableStateOf(false) }

    // Coming back from system settings may have changed the answer.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) allowed = notificationsAllowed(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        allowed = notificationsAllowed(context)
        deniedJustNow = !granted
        if (granted) onEnabledChange(true)
    }

    DinerCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Reminder", style = t.cardTitle, color = c.ink)
            DinerSwitch(checked = enabled, onCheckedChange = { on ->
                deniedJustNow = false
                when {
                    !on -> onEnabledChange(false)
                    Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else -> onEnabledChange(true)
                }
            })
        }
        if (enabled) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepButton("‹", "Earlier") { onMinuteChange(stepReminderMinute(minuteOfDay, -1)) }
                Text(formatReminderTime(minuteOfDay), style = t.hero, color = c.ink)
                StepButton("›", "Later") { onMinuteChange(stepReminderMinute(minuteOfDay, +1)) }
            }
        }
        Text(
            "One gentle nudge if nothing's logged by then. Never more than one a day.",
            style = t.bodySmall,
            color = c.textBodyMuted,
        )
        if (deniedJustNow || (enabled && !allowed)) {
            Text(
                "Notifications are off for this app in system settings.",
                style = t.bodySmall,
                color = c.textBodyMuted,
            )
        }
    }
}

/** −/+ stepper in the user's energy unit; snaps to 100 kJ or 25 kcal steps. */
@Composable
private fun EnergyTargetStepper(targetKj: Double, unit: EnergyUnit, onChange: (Double) -> Unit) {
    val c = Diner.colors
    val step = if (unit == EnergyUnit.KJ) 100.0 else 25.0
    fun stepped(direction: Int): Double {
        val snapped = (unit.fromKj(targetKj) / step).roundToInt() * step
        return unit.toKj(snapped + direction * step).coerceIn(ENERGY_TARGET_RANGE_KJ)
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton("−", "Decrease target") { onChange(stepped(-1)) }
        Text("${formatEnergy(targetKj, unit)} ${unit.symbol}", style = Diner.type.hero, color = c.ink)
        StepButton("+", "Increase target") { onChange(stepped(+1)) }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit) {
    val c = Diner.colors
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .border(DinerDimens.outline, c.ink, CircleShape),
    ) {
        Text(symbol, style = Diner.type.sectionTitle, color = c.ink, modifier = Modifier.padding(bottom = 2.dp))
    }
}

@Composable
private fun <T> UnitRow(label: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = Diner.type.body, color = Diner.colors.ink)
        DinerSegmented(options, selected, onSelect)
    }
}

// ---------------------------------------------------------------- About you + estimate

/** Height, year born, sex (for the formula), activity and goal. Each change saves straight away. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutYouCard(profile: Profile, heightUnit: HeightUnit, onChange: (Profile) -> Unit) {
    val c = Diner.colors
    val t = Diner.type
    val thisYear = LocalDate.now().year
    DinerCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("About you", style = t.cardTitle, color = c.ink)
        Text(
            "For a personal energy estimate. It never leaves your phone.",
            style = t.bodySmall,
            color = c.textBodyMuted,
        )

        // Height: typed, in the user's unit; saved in cm once it's a sensible number.
        FieldRow("Height") {
            if (heightUnit == HeightUnit.CM) {
                var text by rememberSaveable(heightUnit) { mutableStateOf(profile.heightCm?.roundToInt()?.toString() ?: "") }
                val cm = text.toIntOrNull()?.toDouble()?.takeIf { it in HEIGHT_RANGE_CM }
                NumberField(text, "Height in centimetres", "cm", isError = text.isNotBlank() && cm == null, width = 110) {
                    text = it
                    it.toIntOrNull()?.toDouble()?.takeIf { v -> v in HEIGHT_RANGE_CM }?.let { v -> onChange(profile.copy(heightCm = v)) }
                }
            } else {
                val (ft0, in0) = profile.heightCm?.let(::cmToFeetInches) ?: (null to null)
                var feet by rememberSaveable(heightUnit) { mutableStateOf(ft0?.toString() ?: "") }
                var inches by rememberSaveable(heightUnit) { mutableStateOf(in0?.toString() ?: "") }
                fun save(f: String, i: String) {
                    val ft = f.toIntOrNull() ?: return
                    val inch = (if (i.isBlank()) 0 else i.toIntOrNull() ?: return).takeIf { it in 0..11 } ?: return
                    feetInchesToCm(ft, inch).takeIf { it in HEIGHT_RANGE_CM }?.let { onChange(profile.copy(heightCm = it)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(feet, "Height, feet", "ft", isError = false, width = 76) { feet = it; save(it, inches) }
                    NumberField(inches, "Height, inches", "in", isError = (inches.toIntOrNull() ?: 0) > 11, width = 76) { inches = it; save(feet, it) }
                }
            }
        }

        FieldRow("Year born") {
            var text by rememberSaveable { mutableStateOf(profile.birthYear?.toString() ?: "") }
            val valid = text.toIntOrNull()?.takeIf { thisYear - it in MIN_AGE..MAX_AGE }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (valid != null) Text("Age ${thisYear - valid}", style = t.caption, color = c.textMuted)
                NumberField(text, "Year born", null, isError = text.length == 4 && valid == null, width = 110) {
                    text = it.take(4)
                    text.toIntOrNull()?.takeIf { y -> thisYear - y in MIN_AGE..MAX_AGE }?.let { y -> onChange(profile.copy(birthYear = y)) }
                }
            }
        }

        DinerLabel("Sex · only picks the formula")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Sex.entries.forEach { sex ->
                DinerChip(sex.label, selected = profile.sex == sex, onClick = { onChange(profile.copy(sex = sex)) })
            }
        }

        DinerLabel("How active?")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ActivityLevel.entries.forEach { level ->
                DinerChip(level.label, selected = profile.activity == level, onClick = { onChange(profile.copy(activity = level)) })
            }
        }
        profile.activity?.let { Text(it.hint, style = t.bodySmall, color = c.textBodyMuted) }

        DinerLabel("Goal")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EnergyGoal.entries.forEach { goal ->
                DinerChip(goal.label, selected = profile.goal == goal, onClick = { onChange(profile.copy(goal = goal)) })
            }
        }
        Text(profile.goal.hint, style = t.bodySmall, color = c.textBodyMuted)
    }
}

@Composable
private fun FieldRow(label: String, field: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Diner.type.body, color = Diner.colors.ink)
        field()
    }
}

@Composable
private fun NumberField(value: String, label: String, suffix: String?, isError: Boolean, width: Int, onChange: (String) -> Unit) {
    DinerTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(4)) },
        label = label,
        suffix = suffix,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        modifier = Modifier.width(width.dp),
    )
}

/** "Your estimate: 9,400 kJ [Use this]", or what's still needed to work it out. */
@Composable
private fun EstimateBlock(profile: Profile, weightKg: Double?, targetKj: Double, units: UnitPreferences, onUse: (Double) -> Unit) {
    val c = Diner.colors
    val t = Diner.type
    val unit = units.energy
    val today = LocalDate.now()
    val estimate = estimateEnergy(profile, weightKg, today)
    val suggestedKj = estimate?.let { snapEnergyKj(it.targetKj, unit) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.surfaceAlt)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DinerLabel("Your estimate")
        when {
            estimate != null -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${formatEnergy(suggestedKj!!, unit)} ${unit.symbol}", style = t.sectionTitle, color = c.ink)
                    if (abs(targetKj - suggestedKj) < 1) {
                        Text("✓ That's your target", style = t.bodyStrong, color = c.mintStrong)
                    } else {
                        DinerButton("Use this", onClick = { onUse(suggestedKj) }, container = c.mustard, contentColor = c.onAccent, modifier = Modifier.width(128.dp))
                    }
                }
                val goal = profile.goal
                val goalPart = if (goal.adjustKj == 0.0) "" else {
                    val sign = if (goal.adjustKj < 0) "−" else "+"
                    " · ${goal.label} $sign${formatEnergy(abs(goal.adjustKj), unit)} ${unit.symbol}"
                }
                Text(
                    "Maintenance about ${formatApproxEnergy(estimate.maintenanceKj, unit)} ${unit.symbol}$goalPart",
                    style = t.bodySmall,
                    color = c.textBodyMuted,
                )
                Text(
                    "From ${profile.heightCm?.let { formatHeight(it, units.height) }} · ${formatWeight(weightKg!!, units.weight)} ${units.weight.symbol} · " +
                        "age ${estimate.age} · ${profile.activity?.label?.lowercase()}.",
                    style = t.bodySmall,
                    color = c.textBodyMuted,
                )
                Text(
                    if (estimate.usualExerciseKj < 1) {
                        "${profile.activity?.label} doesn't budget for exercise, so any workout you log is added to that day."
                    } else {
                        "${profile.activity?.label} covers about ${formatApproxEnergy(estimate.usualExerciseKj, unit)} ${unit.symbol} " +
                            "of exercise a day. Log a bigger workout and the extra is added to that day."
                    },
                    style = t.bodySmall,
                    color = c.textBodyMuted,
                )
                if (estimate.floored) {
                    Text("That's as low as we'll go: never below what you burn at rest.", style = t.bodySmall, color = c.textBodyMuted)
                }
            }
            !profile.isComplete -> Text("Fill in About you above and we'll work one out.", style = t.bodySmall, color = c.textBodyMuted)
            else -> Text("Log a weigh-in and we'll work one out.", style = t.bodySmall, color = c.textBodyMuted)
        }
    }
}
