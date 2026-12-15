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

private enum class PendingAction { FillSample, FillSampleTodayEmpty, DeleteAll }

/** What the Developer card can preview. */
sealed interface CelebrationPreview {
    data class FirstLog(val streak: Int) : CelebrationPreview
    data class Upgrade(val kinds: Set<LogKind>) : CelebrationPreview
}

@Composable
fun SettingsScreen(
    settings: UserSettings,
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

        DinerCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Theme", style = t.cardTitle, color = c.ink)
            ThemeGrid(
                selected = AppTheme.fromName(settings.themeName) ?: AppTheme.Default,
                onSelect = onThemeChange,
            )
        }

        DinerCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Daily energy target", style = t.cardTitle, color = c.ink)
            EnergyTargetStepper(settings.energyTargetKj, units.energy, onEnergyTargetChange)
            Text(
                "8,700 kJ is the average-adult reference on Aussie food labels. Going over is fine. It's a guide, not a rule.",
                style = t.bodySmall,
                color = c.textBodyMuted,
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
                "Defaults are Australian standard. Everything is stored in metric, so switching never changes your data.",
                style = t.bodySmall,
                color = c.textBodyMuted,
            )
            if (units != UnitPreferences.AustralianDefault) {
                TextButton(onClick = { onUnitsChange(UnitPreferences.AustralianDefault) }) {
                    Text("Reset to Australian defaults", style = t.bodyStrong, color = c.ketchupStrong)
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
