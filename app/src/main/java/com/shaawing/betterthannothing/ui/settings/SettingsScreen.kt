package com.shaawing.betterthannothing.ui.settings

import androidx.compose.foundation.border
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
import com.shaawing.betterthannothing.data.settings.ENERGY_TARGET_RANGE_KJ
import com.shaawing.betterthannothing.data.settings.UserSettings
import com.shaawing.betterthannothing.ui.components.DinerCard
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

private enum class PendingAction { FillSample, DeleteAll }

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onUnitsChange: (UnitPreferences) -> Unit,
    onEnergyTargetChange: (Double) -> Unit,
    onFillWithSampleData: () -> Unit,
    onDeleteAllData: () -> Unit,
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

        DinerCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Daily energy target", style = t.cardTitle, color = c.ink)
            EnergyTargetStepper(settings.energyTargetKj, units.energy, onEnergyTargetChange)
            Text(
                "8,700 kJ is the average-adult reference on Aussie food labels. Going over is fine. It's a guide, not a rule.",
                style = t.bodySmall,
                color = c.textBodyMuted,
            )
        }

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

        DinerCard(
            Modifier.fillMaxWidth(),
            color = c.surfaceAlt,
            shadow = 0.dp,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Developer", style = t.cardTitle, color = c.ink)
            Text("For testing until logging is built.", style = t.bodySmall, color = c.textBodyMuted)
            TextButton(onClick = { pending = PendingAction.FillSample }) {
                Text("Fill with sample data", style = t.bodyStrong, color = c.ink)
            }
            TextButton(onClick = { pending = PendingAction.DeleteAll }) {
                Text("Delete all data", style = t.bodyStrong, color = c.ketchupStrong)
            }
        }
    }

    pending?.let { action ->
        val (title, body, confirm) = when (action) {
            PendingAction.FillSample -> Triple(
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
                    if (action == PendingAction.FillSample) onFillWithSampleData() else onDeleteAllData()
                }) { Text(confirm, style = t.bodyStrong, color = c.ketchupStrong) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("Cancel", style = t.bodyStrong, color = c.ink) }
            },
            containerColor = c.surface,
        )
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
