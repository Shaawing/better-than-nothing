package com.shaawing.betterthannothing.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shaawing.betterthannothing.R
import com.shaawing.betterthannothing.ui.components.DinerCard
import com.shaawing.betterthannothing.ui.components.DinerSegmented
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerDimens
import com.shaawing.betterthannothing.units.DistanceUnit
import com.shaawing.betterthannothing.units.EnergyUnit
import com.shaawing.betterthannothing.units.HeightUnit
import com.shaawing.betterthannothing.units.UnitPreferences
import com.shaawing.betterthannothing.units.WeightUnit

@Composable
fun SettingsScreen(
    units: UnitPreferences,
    onUnitsChange: (UnitPreferences) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Diner.colors
    val t = Diner.type
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DinerDimens.screenPadding)
            .padding(top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(DinerDimens.sectionGap),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = "Back", tint = c.ink)
            }
            Text("Settings", style = t.screenTitle, color = c.ink)
        }

        DinerCard(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Units", style = t.cardTitle, color = c.ink)
            UnitRow("Weight", WeightUnit.entries.map { it to it.symbol }, units.weight) { onUnitsChange(units.copy(weight = it)) }
            UnitRow("Energy", EnergyUnit.entries.map { it to it.symbol }, units.energy) { onUnitsChange(units.copy(energy = it)) }
            UnitRow("Height", HeightUnit.entries.map { it to it.symbol }, units.height) { onUnitsChange(units.copy(height = it)) }
            UnitRow("Distance", DistanceUnit.entries.map { it to it.symbol }, units.distance) { onUnitsChange(units.copy(distance = it)) }
        }

        Text(
            "Defaults are Australian standard. Everything is stored in metric, so switching units never changes your data.",
            style = t.bodySmall,
            color = c.textBodyMuted,
        )
        if (units != UnitPreferences.AustralianDefault) {
            TextButton(onClick = { onUnitsChange(UnitPreferences.AustralianDefault) }) {
                Text("Reset to Australian defaults", style = t.bodyStrong, color = c.ketchupStrong)
            }
        }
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
