package com.shaawing.betterthannothing.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shaawing.betterthannothing.R
import com.shaawing.betterthannothing.data.SampleData
import com.shaawing.betterthannothing.ui.history.HistoryScreen
import com.shaawing.betterthannothing.ui.progress.ProgressScreen
import com.shaawing.betterthannothing.ui.settings.SettingsScreen
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.today.TodayScreen
import com.shaawing.betterthannothing.units.DistanceUnit
import com.shaawing.betterthannothing.units.EnergyUnit
import com.shaawing.betterthannothing.units.HeightUnit
import com.shaawing.betterthannothing.units.UnitPreferences
import com.shaawing.betterthannothing.units.WeightUnit
import kotlinx.coroutines.launch

private enum class TopDestination(val route: String, val label: String, @DrawableRes val icon: Int) {
    Today("today", "Today", R.drawable.ic_today),
    History("history", "History", R.drawable.ic_history),
    Progress("progress", "Progress", R.drawable.ic_progress),
}

private const val SETTINGS_ROUTE = "settings"

@Composable
fun BtnApp() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    // Mock: unit choices live in memory for now; move to DataStore with the data layer.
    var weightUnit by rememberSaveable { mutableStateOf(WeightUnit.KG) }
    var energyUnit by rememberSaveable { mutableStateOf(EnergyUnit.KJ) }
    var heightUnit by rememberSaveable { mutableStateOf(HeightUnit.CM) }
    var distanceUnit by rememberSaveable { mutableStateOf(DistanceUnit.KM) }
    val units = UnitPreferences(weightUnit, energyUnit, heightUnit, distanceUnit)

    val today = remember { SampleData.today() }
    val progress = remember { SampleData.progress() }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = Diner.colors.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (route != SETTINGS_ROUTE) {
                DinerBottomBar(currentRoute = route) { dest ->
                    nav.navigate(dest.route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = nav,
            startDestination = TopDestination.Today.route,
            modifier = Modifier.padding(innerPadding),
            // Short fades keep tab switches feeling instant.
            enterTransition = { fadeIn(tween(150)) },
            exitTransition = { fadeOut(tween(150)) },
        ) {
            composable(TopDestination.Today.route) {
                TodayScreen(
                    summary = today,
                    units = units,
                    onLog = { kind ->
                        scope.launch {
                            snackbar.currentSnackbarData?.dismiss()
                            snackbar.showSnackbar("${kind.label} logging isn't built yet. This screen is better than nothing.")
                        }
                    },
                    onOpenSettings = { nav.navigate(SETTINGS_ROUTE) { launchSingleTop = true } },
                )
            }
            composable(TopDestination.History.route) { HistoryScreen() }
            composable(TopDestination.Progress.route) { ProgressScreen(progress, units) }
            composable(SETTINGS_ROUTE) {
                SettingsScreen(
                    units = units,
                    onUnitsChange = {
                        weightUnit = it.weight
                        energyUnit = it.energy
                        heightUnit = it.height
                        distanceUnit = it.distance
                    },
                    onBack = { nav.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun DinerBottomBar(currentRoute: String?, onSelect: (TopDestination) -> Unit) {
    val c = Diner.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(c.ink)
            .navigationBarsPadding()
            .height(76.dp)
            .padding(horizontal = 12.dp)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TopDestination.entries.forEach { dest ->
            val selected = currentRoute == dest.route
            val pill by animateColorAsState(if (selected) c.mustard else Color.Transparent, tween(150), label = "navPill")
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .selectable(selected = selected, onClick = { onSelect(dest) }, role = Role.Tab),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(pill)
                        .padding(horizontal = 16.dp, vertical = 3.dp),
                ) {
                    Icon(
                        painterResource(dest.icon),
                        contentDescription = null,
                        tint = if (selected) c.ink else c.navInactive,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    dest.label,
                    style = Diner.type.caption.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                    color = if (selected) c.background else c.navInactive,
                )
            }
        }
    }
}
