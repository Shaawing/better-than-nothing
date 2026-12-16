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
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableIntStateOf
import com.shaawing.betterthannothing.data.LogEntry
import com.shaawing.betterthannothing.units.formatHistoryDay
import java.time.LocalDate
import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.ui.theme.AppTheme
import com.shaawing.betterthannothing.ui.theme.BetterThanNothingTheme
import com.shaawing.betterthannothing.ui.theme.DinerPalette
import com.shaawing.betterthannothing.ui.theme.SystemNavBarIcons
import com.shaawing.betterthannothing.ui.theme.ThemePickerScreen
import com.shaawing.betterthannothing.data.isMilestone
import com.shaawing.betterthannothing.data.rewardCopy
import com.shaawing.betterthannothing.data.upgradeCopy
import com.shaawing.betterthannothing.ui.reward.Celebration
import com.shaawing.betterthannothing.ui.reward.CelebrationOverlay
import com.shaawing.betterthannothing.ui.log.EditActions
import com.shaawing.betterthannothing.ui.log.FavouriteActions
import com.shaawing.betterthannothing.ui.log.QuickLogActions
import com.shaawing.betterthannothing.ui.log.QuickLogSheet
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shaawing.betterthannothing.R
import com.shaawing.betterthannothing.ui.history.HistoryScreen
import com.shaawing.betterthannothing.ui.progress.ProgressScreen
import com.shaawing.betterthannothing.ui.settings.CelebrationPreview
import com.shaawing.betterthannothing.ui.settings.SettingsScreen
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.today.TodayScreen
import com.shaawing.betterthannothing.ui.progress.ProgressFocus
import com.shaawing.betterthannothing.ui.progress.WeightHistoryScreen
import com.shaawing.betterthannothing.ui.today.TodayFoodScreen
import com.shaawing.betterthannothing.ui.today.TodayTarget
import com.shaawing.betterthannothing.ui.today.TodayWorkoutsScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

private enum class TopDestination(val route: String, val label: String, @DrawableRes val icon: Int) {
    Today("today", "Today", R.drawable.ic_today),
    History("history", "History", R.drawable.ic_history),
    Progress("progress", "Progress", R.drawable.ic_progress),
}

private const val SETTINGS_ROUTE = "settings"
private const val FOOD_ROUTE = "today/food"
private const val WORKOUTS_ROUTE = "today/workouts"
private const val WEIGHT_ROUTE = "progress/weight"

/** Pages that sit on top of Today with a back arrow and no bottom bar. */
private val PageRoutes = setOf(SETTINGS_ROUTE, FOOD_ROUTE, WORKOUTS_ROUTE, WEIGHT_ROUTE)

/**
 * Root: applies the chosen colour theme. On first launch (no theme saved yet) it
 * shows the theme picker instead of the app.
 */
@Composable
fun BtnRoot(quickLogRequest: MutableStateFlow<LogKind?> = MutableStateFlow(null)) {
    val vm: AppViewModel = viewModel(factory = AppViewModel.Factory)
    val settings by vm.settings.collectAsStateWithLifecycle()
    val s = settings
    if (s == null) {
        // Settings load in a few ms; hold a plain background rather than flash the wrong theme.
        Box(Modifier.fillMaxSize().background(AppTheme.Default.colors.background))
        return
    }
    val chosen = AppTheme.fromName(s.themeName)
    if (chosen == null) {
        var highlighted by rememberSaveable { mutableStateOf(AppTheme.Default) }
        BetterThanNothingTheme(highlighted) {
            SystemNavBarIcons(darkBehind = false)
            ThemePickerScreen(
                selected = highlighted,
                onSelect = { highlighted = it },
                onConfirm = { vm.setTheme(highlighted) },
            )
        }
    } else {
        BetterThanNothingTheme(chosen) { BtnApp(quickLogRequest) }
    }
}

@Composable
fun BtnApp(quickLogRequest: MutableStateFlow<LogKind?> = MutableStateFlow(null)) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    SystemNavBarIcons(darkBehind = route !in PageRoutes) // pages hide the bottom bar

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun selectTab(dest: TopDestination) {
        nav.navigate(dest.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // A widget/notification asked for a quick-log sheet: get to Today; its route then opens the sheet.
    val quickLogPending by quickLogRequest.collectAsStateWithLifecycle()
    LaunchedEffect(quickLogPending, route) {
        if (quickLogPending == null || route == null || route == TopDestination.Today.route) return@LaunchedEffect
        // Pages sit on top of Today, so just close them. (selectTab from a page would save it
        // into Today's saved state and then restore it straight back.)
        if (route in PageRoutes) nav.popBackStack(TopDestination.Today.route, inclusive = false)
        else selectTab(TopDestination.Today)
    }

    var celebration by remember { mutableStateOf<Celebration?>(null) }
    /** Set when Today sends you to Progress: scroll to the weight chart or the trophy shelf. */
    var progressFocus by remember { mutableStateOf<ProgressFocus?>(null) }
    var afterCelebration by remember { mutableStateOf<(() -> Unit)?>(null) }
    var logPulse by remember { mutableIntStateOf(0) }

    /**
     * A log made for *today* (from Today's buttons or History's +): the first of the day earns the
     * trophy celebration, a new kind upgrades it, otherwise an Undo snackbar. [undo] removes it.
     */
    fun handleLoggedToday(event: LoggedEvent, undo: (LoggedEvent) -> Unit) {
        logPulse++
        fun offerUndo(message: String) {
            snackbar.currentSnackbarData?.dismiss()
            scope.launch {
                val result = snackbar.showSnackbar(message, actionLabel = "Undo", duration = SnackbarDuration.Short)
                if (result == SnackbarResult.ActionPerformed) undo(event)
            }
        }
        if (event.earnedTrophy) {
            // Big moment first; the Undo snackbar follows once it's dismissed.
            celebration = Celebration(
                copy = rewardCopy(event.streak),
                streak = event.streak,
                milestone = isMilestone(event.streak),
                kinds = event.kindsToday,
            )
            afterCelebration = { offerUndo("${event.kind.label} logged. Trophy's on the shelf.") }
        } else if (event.upgraded) {
            // A new kind of log today: the trophy levels up (bronze → silver → gold).
            celebration = Celebration(
                copy = upgradeCopy(event.kindsToday),
                streak = event.streak,
                milestone = false,
                kinds = event.kindsToday,
                newKind = event.kind,
            )
            afterCelebration = { offerUndo("${event.kind.label} logged. Trophy upgraded.") }
        } else {
            offerUndo("${event.kind.label} logged.")
        }
    }

    fun deleteWithUndo(vm: HistoryViewModel, entry: LogEntry) {
        vm.delete(entry)
        snackbar.currentSnackbarData?.dismiss()
        scope.launch {
            val result = snackbar.showSnackbar("${entry.kind.label} entry deleted.", actionLabel = "Undo", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) vm.restore(entry)
        }
    }

    fun saved() {
        snackbar.currentSnackbarData?.dismiss()
        scope.launch { snackbar.showSnackbar("Saved.", duration = SnackbarDuration.Short) }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Diner.colors.background,
            snackbarHost = {
                SnackbarHost(snackbar) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(16.dp),
                        containerColor = Diner.colors.navBackground,
                        contentColor = Diner.colors.onNavSelected,
                        actionColor = Diner.colors.mustard,
                    )
                }
            },
            bottomBar = {
                if (route !in PageRoutes) {
                    DinerBottomBar(currentRoute = route, onSelect = ::selectTab)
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
                    val vm: TodayViewModel = viewModel(factory = TodayViewModel.Factory)
                    val state by vm.state.collectAsStateWithLifecycle()
                    var openSheet by rememberSaveable { mutableStateOf<LogKind?>(null) }
                    LaunchedEffect(quickLogPending) {
                        quickLogPending?.let { openSheet = it; quickLogRequest.value = null }
                    }

                    LaunchedEffect(vm) {
                        vm.events.collect { event -> handleLoggedToday(event, vm::undo) }
                    }

                    state?.let { s ->
                        TodayScreen(
                            summary = s.summary,
                            units = s.units,
                            onLog = { kind -> openSheet = kind },
                            onOpenSettings = { nav.navigate(SETTINGS_ROUTE) { launchSingleTop = true } },
                            onOpen = { target ->
                                when (target) {
                                    TodayTarget.Food -> nav.navigate(FOOD_ROUTE) { launchSingleTop = true }
                                    TodayTarget.Workout -> nav.navigate(WORKOUTS_ROUTE) { launchSingleTop = true }
                                    TodayTarget.Weight -> { progressFocus = ProgressFocus.Weight; selectTab(TopDestination.Progress) }
                                    TodayTarget.Trophies -> { progressFocus = ProgressFocus.Trophies; selectTab(TopDestination.Progress) }
                                }
                            },
                            logPulse = logPulse,
                            showProfileNudge = s.showProfileNudge,
                            onProfileNudge = { setUp ->
                                vm.dismissProfileNudge() // asked once, either way
                                if (setUp) nav.navigate(SETTINGS_ROUTE) { launchSingleTop = true }
                            },
                        )
                        openSheet?.let { kind ->
                            QuickLogSheet(
                                kind = kind,
                                units = s.units,
                                lastWeightKg = s.summary.weightKg,
                                usuals = s.usuals,
                                favourites = FavouriteActions(
                                    setMeal = { m, on -> vm.setFavourite(m, on) },
                                    setWorkout = { w, on -> vm.setFavourite(w, on) },
                                ),
                                actions = QuickLogActions(
                                    logFood = vm::logFood,
                                    logWeight = vm::logWeight,
                                    logWorkout = vm::logWorkout,
                                ),
                                onDismiss = { openSheet = null },
                            )
                        }
                    }
                }
                composable(TopDestination.History.route) {
                    val vm: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory)
                    val state by vm.state.collectAsStateWithLifecycle()
                    var editing by remember { mutableStateOf<LogEntry?>(null) }
                    var adding by remember { mutableStateOf<Pair<LocalDate, LogKind>?>(null) }

                    val historyFavourites = remember(vm) {
                        FavouriteActions(
                            setMeal = { m, on -> vm.setFavourite(m, on) },
                            setWorkout = { w, on -> vm.setFavourite(w, on) },
                        )
                    }
                    state?.let { s ->
                        HistoryScreen(
                            s,
                            onEdit = { editing = it },
                            onDelete = { deleteWithUndo(vm, it) },
                            onAdd = { date, kind -> adding = date to kind },
                        )
                        adding?.let { (date, kind) ->
                            val dayName = formatHistoryDay(date, s.today)
                            // "…logged for today/yesterday." or "…logged for Mon 14 Dec."
                            val forText = if (date >= s.today.minusDays(1)) dayName.lowercase() else dayName
                            val loggedFor: (LoggedEvent) -> Unit = { event ->
                                if (date >= s.today) {
                                    // Logging for today from History behaves exactly like Today's buttons.
                                    handleLoggedToday(event, vm::undo)
                                } else {
                                    snackbar.currentSnackbarData?.dismiss()
                                    scope.launch {
                                        val result = snackbar.showSnackbar(
                                            "${event.kind.label} logged for $forText.",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short,
                                        )
                                        if (result == SnackbarResult.ActionPerformed) vm.undo(event)
                                    }
                                }
                            }
                            QuickLogSheet(
                                kind = kind,
                                units = s.units,
                                lastWeightKg = s.days.asSequence().flatMap { it.entries }
                                    .filterIsInstance<LogEntry.Weight>().firstOrNull()?.entry?.weightKg,
                                usuals = s.usuals,
                                favourites = historyFavourites,
                                forDateLabel = dayName,
                                actions = QuickLogActions(
                                    logFood = { kj, rough, meal, note -> vm.logFood(date, kj, rough, meal, note, loggedFor) },
                                    logWeight = { kg -> vm.logWeight(date, kg, loggedFor) },
                                    logWorkout = { log -> vm.logWorkout(date, log, loggedFor) },
                                ),
                                onDismiss = { adding = null },
                            )
                        }
                        editing?.let { entry ->
                            EditEntrySheet(entry, s, vm, historyFavourites, onSaved = ::saved, onDelete = { deleteWithUndo(vm, it) }) { editing = null }
                        }
                    }
                }
                composable(TopDestination.Progress.route) {
                    val vm: ProgressViewModel = viewModel(factory = ProgressViewModel.Factory)
                    val state by vm.state.collectAsStateWithLifecycle()
                    var openSheet by rememberSaveable { mutableStateOf<LogKind?>(null) }
                    TodayLogSheetHost(openSheet, onClose = { openSheet = null }, onLogged = ::handleLoggedToday)
                    state?.let { s ->
                        ProgressScreen(
                            s.summary,
                            s.units,
                            focus = progressFocus,
                            onFocusHandled = { progressFocus = null },
                            onLogWeight = { openSheet = LogKind.Weight },
                            onOpenWeightHistory = { nav.navigate(WEIGHT_ROUTE) { launchSingleTop = true } },
                        )
                    }
                }
                // Every weigh-in ever, with a time-scaled chart. Edits go through History's edit sheet.
                composable(WEIGHT_ROUTE) {
                    val vm: WeightHistoryViewModel = viewModel(factory = WeightHistoryViewModel.Factory)
                    val history: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory)
                    val state by vm.state.collectAsStateWithLifecycle()
                    val historyState by history.state.collectAsStateWithLifecycle()
                    var editing by remember { mutableStateOf<LogEntry?>(null) }
                    var openSheet by rememberSaveable { mutableStateOf<LogKind?>(null) }
                    val favourites = remember(history) {
                        FavouriteActions(setMeal = { m, on -> history.setFavourite(m, on) }, setWorkout = { w, on -> history.setFavourite(w, on) })
                    }
                    TodayLogSheetHost(openSheet, onClose = { openSheet = null }, onLogged = ::handleLoggedToday)
                    state?.let { s ->
                        WeightHistoryScreen(
                            s,
                            onBack = { nav.popBackStack() },
                            onLogWeight = { openSheet = LogKind.Weight },
                            onEdit = { editing = LogEntry.Weight(it) },
                        )
                    }
                    val hs = historyState
                    if (hs != null) {
                        editing?.let { entry ->
                            EditEntrySheet(entry, hs, history, favourites, onSaved = ::saved, onDelete = { deleteWithUndo(history, it) }) { editing = null }
                        }
                    }
                }
                // "Today's food" and "Today's workouts": behind Today's cards, each with its own log button.
                listOf(FOOD_ROUTE to LogKind.Food, WORKOUTS_ROUTE to LogKind.Workout).forEach { (pageRoute, kind) ->
                    composable(pageRoute) {
                        val vm: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory)
                        val state by vm.state.collectAsStateWithLifecycle()
                        var editing by remember { mutableStateOf<LogEntry?>(null) }
                        var openSheet by rememberSaveable { mutableStateOf<LogKind?>(null) }
                        val favourites = remember(vm) {
                            FavouriteActions(
                                setMeal = { m, on -> vm.setFavourite(m, on) },
                                setWorkout = { w, on -> vm.setFavourite(w, on) },
                            )
                        }
                        TodayLogSheetHost(openSheet, onClose = { openSheet = null }, onLogged = ::handleLoggedToday)
                        state?.let { s ->
                            val today = s.days.firstOrNull { it.date == s.today }?.entries.orEmpty()
                            if (kind == LogKind.Food) {
                                TodayFoodScreen(
                                    s.todaySummary, today.filterIsInstance<LogEntry.Food>(), s.units,
                                    onBack = { nav.popBackStack() }, onLog = { openSheet = LogKind.Food }, onEdit = { editing = it },
                                )
                            } else {
                                TodayWorkoutsScreen(
                                    s.todaySummary, today.filterIsInstance<LogEntry.Workout>(), s.units,
                                    onBack = { nav.popBackStack() }, onLog = { openSheet = LogKind.Workout }, onEdit = { editing = it },
                                )
                            }
                            editing?.let { entry ->
                                EditEntrySheet(entry, s, vm, favourites, onSaved = ::saved, onDelete = { deleteWithUndo(vm, it) }) { editing = null }
                            }
                        }
                    }
                }
                composable(SETTINGS_ROUTE) {
                    val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
                    val settings by vm.state.collectAsStateWithLifecycle()
                    settings?.let { s ->
                        SettingsScreen(
                            settings = s.settings,
                            latestWeightKg = s.latestWeightKg,
                            onProfileChange = vm::setProfile,
                            onUnitsChange = vm::setUnits,
                            onEnergyTargetChange = vm::setEnergyTarget,
                            onFillWithSampleData = vm::fillWithSampleData,
                            onDeleteAllData = vm::deleteAllData,
                            onThemeChange = vm::setTheme,
                            onReminderEnabledChange = vm::setReminderEnabled,
                            onReminderMinuteChange = vm::setReminderMinuteOfDay,
                            onPreviewCelebration = { preview ->
                                celebration = when (preview) {
                                    is CelebrationPreview.FirstLog -> Celebration(
                                        rewardCopy(preview.streak), preview.streak, isMilestone(preview.streak), setOf(LogKind.Food),
                                    )
                                    is CelebrationPreview.Upgrade -> Celebration(upgradeCopy(preview.kinds), 4, false, preview.kinds, newKind = preview.kinds.last())
                                }
                            },
                            onBack = { nav.popBackStack() },
                        )
                    }
                }
            }
        }

        // Over everything, including the bottom bar and system bars.
        celebration?.let {
            CelebrationOverlay(it) {
                celebration = null
                afterCelebration?.invoke()
                afterCelebration = null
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
            .background(c.navBackground)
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
                        tint = if (selected) c.onAccent else c.navInactive,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    dest.label,
                    style = Diner.type.caption.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                    color = if (selected) c.onNavSelected else c.navInactive,
                )
            }
        }
    }
}

/**
 * Lets any page log for today with Today's own rules: a TodayViewModel scoped to the page, whose
 * saves celebrate (first log, upgrades) and offer Undo through [onLogged]. Keep it composed for
 * the whole page, not just while the sheet is open, so the save's event is never missed.
 */
@Composable
private fun TodayLogSheetHost(openSheet: LogKind?, onClose: () -> Unit, onLogged: (LoggedEvent, (LoggedEvent) -> Unit) -> Unit) {
    val vm: TodayViewModel = viewModel(factory = TodayViewModel.Factory)
    val state by vm.state.collectAsStateWithLifecycle()
    LaunchedEffect(vm) { vm.events.collect { onLogged(it, vm::undo) } }
    val s = state ?: return
    openSheet?.let { kind ->
        QuickLogSheet(
            kind = kind,
            units = s.units,
            lastWeightKg = s.summary.weightKg,
            usuals = s.usuals,
            favourites = FavouriteActions(
                setMeal = { m, on -> vm.setFavourite(m, on) },
                setWorkout = { w, on -> vm.setFavourite(w, on) },
            ),
            actions = QuickLogActions(logFood = vm::logFood, logWeight = vm::logWeight, logWorkout = vm::logWorkout),
            onDismiss = onClose,
        )
    }
}

/** Edit (or delete) a logged entry: History, Today's food and Today's workouts all use this. */
@Composable
private fun EditEntrySheet(
    entry: LogEntry,
    s: HistoryUiState,
    vm: HistoryViewModel,
    favourites: FavouriteActions,
    onSaved: () -> Unit,
    onDelete: (LogEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    QuickLogSheet(
        kind = entry.kind,
        units = s.units,
        lastWeightKg = s.todaySummary.weightKg,
        usuals = s.usuals, // the list is hidden while editing; used for the ☆ toggle
        favourites = favourites,
        editing = entry,
        actions = QuickLogActions(logFood = { _, _, _, _ -> }, logWeight = { }, logWorkout = { }),
        editActions = EditActions(
            saveFood = { kj, rough, meal, note, at ->
                (entry as? LogEntry.Food)?.let { vm.updateFood(it.entry, kj, rough, meal, note, at); onSaved() }
            },
            saveWeight = { kg, at -> (entry as? LogEntry.Weight)?.let { vm.updateWeight(it.entry, kg, at); onSaved() } },
            saveWorkout = { log, at ->
                (entry as? LogEntry.Workout)?.let { vm.updateWorkout(it.entry, log, at); onSaved() }
            },
        ),
        onDelete = { onDelete(entry) },
        onDismiss = onDismiss,
    )
}
