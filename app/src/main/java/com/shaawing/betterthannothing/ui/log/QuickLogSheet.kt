package com.shaawing.betterthannothing.ui.log

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.shaawing.betterthannothing.data.RecentWorkout
import com.shaawing.betterthannothing.data.Usuals
import com.shaawing.betterthannothing.data.WorkoutLog
import com.shaawing.betterthannothing.data.Exercise
import com.shaawing.betterthannothing.data.ExerciseCategory
import com.shaawing.betterthannothing.data.ExerciseKind
import com.shaawing.betterthannothing.data.WorkoutCatalog
import com.shaawing.betterthannothing.data.burnKj
import com.shaawing.betterthannothing.data.estimatedMinutes
import com.shaawing.betterthannothing.units.WeightUnit
import com.shaawing.betterthannothing.units.formatApproxEnergy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.draw.alpha
import kotlin.math.roundToInt
import com.shaawing.betterthannothing.data.asRecentMeal
import com.shaawing.betterthannothing.data.asRecentWorkout
import com.shaawing.betterthannothing.data.favouriteKey
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shaawing.betterthannothing.R
import com.shaawing.betterthannothing.data.LogEntry
import com.shaawing.betterthannothing.data.LogKind
import com.shaawing.betterthannothing.data.db.FoodEntry
import com.shaawing.betterthannothing.data.db.WorkoutEntry
import com.shaawing.betterthannothing.data.db.MealSlot
import com.shaawing.betterthannothing.data.db.RoughSize
import com.shaawing.betterthannothing.ui.components.DinerButton
import com.shaawing.betterthannothing.ui.components.DinerChip
import com.shaawing.betterthannothing.ui.components.DinerLabel
import com.shaawing.betterthannothing.ui.components.DinerSegmented
import com.shaawing.betterthannothing.ui.components.DinerTextField
import com.shaawing.betterthannothing.ui.components.ShadowButton
import com.shaawing.betterthannothing.ui.theme.Diner
import com.shaawing.betterthannothing.ui.theme.DinerDimens
import com.shaawing.betterthannothing.units.ENERGY_ENTRY_RANGE_KJ
import com.shaawing.betterthannothing.units.UnitPreferences
import com.shaawing.betterthannothing.units.WEIGHT_ENTRY_RANGE_KG
import com.shaawing.betterthannothing.units.editableNumber
import com.shaawing.betterthannothing.units.formatEnergy
import com.shaawing.betterthannothing.units.formatRoughEnergy
import com.shaawing.betterthannothing.units.parsePositiveNumber
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import com.shaawing.betterthannothing.data.RecentMeal
import com.shaawing.betterthannothing.data.stepTime
import com.shaawing.betterthannothing.units.formatHistoryDay
import com.shaawing.betterthannothing.units.formatTime
import java.time.ZoneId

/** Callbacks for saving. All values are canonical (kJ, kg). */
class QuickLogActions(
    val logFood: (energyKj: Double?, rough: RoughSize?, meal: MealSlot, note: String?) -> Unit,
    val logWeight: (kg: Double) -> Unit,
    val logWorkout: (WorkoutLog) -> Unit,
)

/**
 * Edit-mode saves: the same values as [QuickLogActions] plus the new day/time, which is null
 * when "When" wasn't changed (so the entry's exact timestamp is left alone).
 */
class EditActions(
    val saveFood: (energyKj: Double?, rough: RoughSize?, meal: MealSlot, note: String?, at: LocalDateTime?) -> Unit,
    val saveWeight: (kg: Double, at: LocalDateTime?) -> Unit,
    val saveWorkout: (WorkoutLog, at: LocalDateTime?) -> Unit,
)

/** Starring and unstarring meals and workouts ("Your usuals" and History's edit sheet). */
class FavouriteActions(
    val setMeal: (meal: RecentMeal, starred: Boolean) -> Unit,
    val setWorkout: (workout: RecentWorkout, starred: Boolean) -> Unit,
)

private val DurationChoices = listOf(15, 30, 45, 60, 90)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickLogSheet(
    kind: LogKind,
    units: UnitPreferences,
    lastWeightKg: Double?,
    /** Recent and starred meals/workouts (shown when logging, used for the star when editing). */
    usuals: Usuals,
    actions: QuickLogActions,
    onDismiss: () -> Unit,
    /** Set to edit an existing entry instead of logging a new one: fields start filled in. */
    editing: LogEntry? = null,
    /** Saves for edit mode (with the "When" stepper values). Required when [editing] is set. */
    editActions: EditActions? = null,
    /** Shown as "Delete this entry" when editing. */
    onDelete: (() -> Unit)? = null,
    /** Backfilling from History: shown under the title, e.g. "For Mon 14 Dec". */
    forDateLabel: String? = null,
    /** Star/unstar; null hides the stars. */
    favourites: FavouriteActions? = null,
) {
    val c = Diner.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    // Edit mode: the entry's current day and time, which the "When" section can change.
    val originalAt = remember(editing) {
        editing?.let { it.loggedAt.atZone(ZoneId.systemDefault()).toLocalDateTime().withSecond(0).withNano(0) }
    }
    var whenAt by rememberSaveable(editing) { mutableStateOf(originalAt?.toString()) }
    val newAt: LocalDateTime? = whenAt?.let(LocalDateTime::parse)?.takeIf { it != originalAt }

    // Save, buzz, then slide the sheet away before removing it.
    fun done(save: () -> Unit) {
        save()
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .size(width = 44.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(c.dashed),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DinerDimens.screenPadding)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (forDateLabel != null) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(c.mustard)
                        .border(DinerDimens.outline, c.ink, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text("For $forDateLabel", style = Diner.type.captionStrong, color = c.onAccent)
                }
            }
            // Edit mode: "When" sits right under the title, above Save.
            val header: @Composable () -> Unit = {
                if (favourites != null) EditFavouriteToggle(editing, usuals, favourites)
                whenAt?.let(LocalDateTime::parse)?.let { current -> WhenSection(current) { whenAt = it.toString() } }
            }
            when (kind) {
                LogKind.Food -> FoodContent(units, (editing as? LogEntry.Food)?.entry, usuals, favourites, header) { kj, rough, meal, note ->
                    done { if (editActions != null && editing != null) editActions.saveFood(kj, rough, meal, note, newAt) else actions.logFood(kj, rough, meal, note) }
                }
                LogKind.Weight -> {
                    val edited = (editing as? LogEntry.Weight)?.entry
                    WeightContent(units, edited?.weightKg ?: lastWeightKg, isEdit = edited != null, header = header) { kg ->
                        done { if (editActions != null && editing != null) editActions.saveWeight(kg, newAt) else actions.logWeight(kg) }
                    }
                }
                LogKind.Workout -> WorkoutContent(units, lastWeightKg, usuals, favourites, (editing as? LogEntry.Workout)?.entry, header) { log ->
                    done {
                        if (editActions != null && editing != null) editActions.saveWorkout(log, newAt) else actions.logWorkout(log)
                    }
                }
            }
            if (editing != null && onDelete != null) {
                TextButton(
                    onClick = { done(onDelete) },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Icon(painterResource(R.drawable.ic_delete), contentDescription = null, tint = c.ketchupStrong, modifier = Modifier.size(18.dp))
                    Text("  Delete this entry", style = Diner.type.bodyStrong, color = c.ketchupStrong)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Food

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoodContent(
    units: UnitPreferences,
    initial: FoodEntry?,
    usuals: Usuals,
    favourites: FavouriteActions?,
    header: @Composable () -> Unit,
    onLog: (energyKj: Double?, rough: RoughSize?, meal: MealSlot, note: String?) -> Unit,
) {
    val c = Diner.colors
    val t = Diner.type
    val energyUnit = units.energy
    val isEdit = initial != null
    // A typed number is prefilled; a rough guess shows as the placeholder (blank = keep the guess).
    val typedBefore = initial?.energyKj?.takeIf { !initial.isEstimate }
    var meal by rememberSaveable { mutableStateOf(initial?.meal ?: MealSlot.forTime(LocalTime.now())) }
    var amount by rememberSaveable { mutableStateOf(typedBefore?.let { editableNumber(energyUnit.fromKj(it), 0) } ?: "") }
    var note by rememberSaveable { mutableStateOf(initial?.note ?: "") }
    var showError by rememberSaveable { mutableStateOf(false) }

    val typedKj = parsePositiveNumber(amount)?.let(energyUnit::toKj)?.takeIf { it in ENERGY_ENTRY_RANGE_KJ }
    fun submitTyped() {
        when {
            typedKj != null -> onLog(typedKj, null, meal, note)
            isEdit && amount.isBlank() -> onLog(null, initial?.roughSize, meal, note) // keep the guess / "idk"
            else -> showError = true
        }
    }

    Text(if (isEdit) "Edit food" else "Log food", style = t.sectionTitle.copy(fontSize = 24.sp, lineHeight = 30.sp), color = c.ink)
    header()

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        MealSlot.entries.forEach { slot ->
            DinerChip(
                slot.label,
                selected = meal == slot,
                onClick = { meal = slot },
                modifier = Modifier.weight(1f),
                horizontalPadding = 4.dp,
            )
        }
    }

    if (!isEdit) {
        // One tap logs it again: same energy, guess flag and size, on the meal chip picked above.
        fun logMeal(m: RecentMeal) =
            if (m.isEstimate && m.roughSize != null) onLog(null, m.roughSize, meal, m.note) else onLog(m.energyKj, null, meal, m.note)
        UsualsSection(
            kind = LogKind.Food,
            recent = usuals.recentMeals,
            favourites = usuals.favouriteMeals,
            hint = "One tap",
            emptyRecent = "Meals you log with a note show up here.",
            emptyFavourites = "Nothing starred yet. Tap ☆ on a recent meal to keep it here.",
            title = { it.note },
            detail = { (if (it.isEstimate) "~${formatRoughEnergy(it.energyKj, energyUnit)}" else formatEnergy(it.energyKj, energyUnit)) + " ${energyUnit.symbol}" },
            pickLabel = "Log it",
            isFavourite = usuals::isFavourite,
            onPick = ::logMeal,
            onStar = favourites?.setMeal,
        )
    }

    DinerLabel("Quick guess · one tap")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RoughSize.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { size ->
                    val estimate = size.estimateKj
                    val lazyOption = size == RoughSize.UNKNOWN // highlighted: the no-effort choice
                    ShadowButton(
                        onClick = { onLog(null, size, meal, note) },
                        container = if (lazyOption) c.mustard else c.surface,
                        contentColor = if (lazyOption) c.onAccent else c.ink,
                        modifier = Modifier.weight(1f).height(100.dp + DinerDimens.buttonShadow),
                    ) {
                        Column(
                            Modifier.padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            val ink = if (lazyOption) c.onAccent else c.ink
                            val muted = if (lazyOption) c.onAccent else c.textBodyMuted
                            Text(size.label, style = t.bodyStrong, color = ink)
                            Text(
                                "~${formatRoughEnergy(estimate, energyUnit)} ${energyUnit.symbol}",
                                style = t.captionStrong,
                                color = ink,
                            )
                            Text(size.example, style = t.caption, color = muted, textAlign = TextAlign.Center, maxLines = 2)
                        }
                    }
                }
            }
        }
    }

    DinerLabel("Or type it")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        DinerTextField(
            value = amount,
            onValueChange = { amount = it; showError = false },
            label = "Energy in ${energyUnit.symbol}",
            placeholder = initial?.energyKj?.takeIf { initial.isEstimate }?.let { "~${formatRoughEnergy(it, energyUnit)}" }
                ?: if (isEdit && initial?.energyKj == null) "?" else "0",
            suffix = energyUnit.symbol,
            textStyle = t.number,
            isError = showError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submitTyped() }),
            modifier = Modifier.weight(1f),
        )
        DinerButton(if (isEdit) "Save" else "Log it", onClick = ::submitTyped, modifier = Modifier.width(110.dp))
    }
    if (showError) {
        Text("That number looks off. Try something like 2,500.", style = t.bodySmall, color = c.ketchupStrong)
    }
    DinerTextField(
        value = note,
        onValueChange = { note = it },
        label = "Note (optional)",
        placeholder = "Note (optional), e.g. pad thai",
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth(),
    )
}

// ---------------------------------------------------------------- When (edit mode)

/** "When" for edit mode: ‹ Mon 14 Dec › over ‹ 6:30 pm ›. The date stops at today; time clamps within the day. */
@Composable
private fun WhenSection(at: LocalDateTime, onChange: (LocalDateTime) -> Unit) {
    val c = Diner.colors
    val today = LocalDate.now()
    val date = at.toLocalDate()
    DinerLabel("When")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WhenStepper(
            text = formatHistoryDay(date, today),
            decreaseLabel = "Earlier day",
            increaseLabel = "Later day",
            canIncrease = date < today,
            onStep = { dir -> onChange(at.withDate(date.plusDays(dir.toLong()).coerceAtMost(today))) },
            modifier = Modifier.fillMaxWidth(),
        )
        WhenStepper(
            text = formatTime(at.toLocalTime()),
            decreaseLabel = "Earlier time",
            increaseLabel = "Later time",
            canIncrease = true,
            onStep = { dir -> onChange(at.withTime(stepTime(at.toLocalTime(), dir))) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun LocalDateTime.withDate(date: LocalDate): LocalDateTime = LocalDateTime.of(date, toLocalTime())
private fun LocalDateTime.withTime(time: LocalTime): LocalDateTime = LocalDateTime.of(toLocalDate(), time)

@Composable
private fun WhenStepper(
    text: String,
    decreaseLabel: String,
    increaseLabel: String,
    canIncrease: Boolean,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Diner.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        WhenArrow("‹", decreaseLabel, true) { onStep(-1) }
        Text(text, style = Diner.type.bodyStrong, color = c.ink, maxLines = 1, textAlign = TextAlign.Center)
        WhenArrow("›", increaseLabel, canIncrease) { onStep(+1) }
    }
}

@Composable
private fun WhenArrow(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val c = Diner.colors
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(c.surface)
            .border(DinerDimens.outline, if (enabled) c.ink else c.dashed, CircleShape)
            .semantics { contentDescription = description },
    ) {
        Text(symbol, style = Diner.type.sectionTitle.copy(fontSize = 24.sp), color = if (enabled) c.ink else c.dashed)
    }
}

// ---------------------------------------------------------------- Weight

@Composable
private fun WeightContent(units: UnitPreferences, lastWeightKg: Double?, isEdit: Boolean, header: @Composable () -> Unit, onLog: (kg: Double) -> Unit) {
    val c = Diner.colors
    val t = Diner.type
    val unit = units.weight
    var text by rememberSaveable {
        mutableStateOf(lastWeightKg?.let { editableNumber(unit.fromKg(it), 1) } ?: "")
    }
    var showError by rememberSaveable { mutableStateOf(false) }

    val kg = parsePositiveNumber(text)?.let(unit::toKg)?.takeIf { it in WEIGHT_ENTRY_RANGE_KG }
    fun nudge(delta: Double) {
        val current = parsePositiveNumber(text) ?: return
        text = editableNumber((current + delta).coerceAtLeast(0.1), 1)
        showError = false
    }
    fun submit() {
        if (kg != null) onLog(kg) else showError = true
    }

    Text(if (isEdit) "Edit weight" else "Log weight", style = t.sectionTitle.copy(fontSize = 24.sp, lineHeight = 30.sp), color = c.ink)
    header()
    Text(
        when {
            isEdit -> "Fix the number and save."
            lastWeightKg != null -> "Starts at your last weigh-in. Nudge it and go."
            else -> "Just the number. No judgement."
        },
        style = t.bodySmall,
        color = c.textBodyMuted,
    )

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RoundStepButton("−", "Decrease by 0.1") { nudge(-0.1) }
        DinerTextField(
            value = text,
            onValueChange = { text = it; showError = false },
            label = "Weight in ${unit.symbol}",
            placeholder = "0.0",
            suffix = unit.symbol,
            textStyle = t.heroLarge.copy(textAlign = TextAlign.Center),
            isError = showError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.weight(1f),
        )
        RoundStepButton("+", "Increase by 0.1") { nudge(+0.1) }
    }
    if (showError) {
        Text("That doesn't look like a weight. Check the number?", style = t.bodySmall, color = c.ketchupStrong)
    }
    DinerButton(if (isEdit) "Save" else "Log it", onClick = ::submit, container = c.mustard, contentColor = c.onAccent, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun RoundStepButton(symbol: String, description: String, onClick: () -> Unit) {
    val c = Diner.colors
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(c.surface)
            .border(DinerDimens.outline, c.ink, CircleShape)
            .semantics { contentDescription = description },
    ) {
        Text(symbol, style = Diner.type.sectionTitle.copy(fontSize = 26.sp), color = c.ink)
    }
}

// ---------------------------------------------------------------- Workout

private const val DEFAULT_HOLD_SECONDS = 30
private const val MAX_LOAD_KG = 500.0

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkoutContent(
    units: UnitPreferences,
    lastWeightKg: Double?,
    usuals: Usuals,
    favourites: FavouriteActions?,
    initial: WorkoutEntry?,
    header: @Composable () -> Unit,
    onLog: (WorkoutLog) -> Unit,
) {
    val c = Diner.colors
    val t = Diner.type
    val isEdit = initial != null
    val initialExercise = WorkoutCatalog.byId(initial?.exerciseId)
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var exerciseId by rememberSaveable { mutableStateOf(initialExercise?.id) }
    var category by rememberSaveable { mutableStateOf((initialExercise?.category ?: ExerciseCategory.MACHINES).name) }
    var sets by rememberSaveable { mutableStateOf(initial?.sets ?: initialExercise?.defaultSets ?: 3) }
    var reps by rememberSaveable { mutableStateOf(initial?.reps ?: initialExercise?.defaultReps ?: 10) }
    // 0 = bodyweight / no weight.
    var loadKg by rememberSaveable { mutableStateOf(initial?.loadKg ?: initialExercise?.defaultLoadKg ?: 0.0) }
    var minutes by rememberSaveable { mutableStateOf(initial?.durationMinutes) }
    val haptics = LocalHapticFeedback.current
    val exercise = WorkoutCatalog.byId(exerciseId)
    val weightUnit = units.weight

    fun select(e: Exercise) {
        exerciseId = e.id
        category = e.category.name
        name = e.name
        sets = e.defaultSets ?: 3
        reps = e.defaultReps ?: if (e.kind == ExerciseKind.HOLD) DEFAULT_HOLD_SECONDS else 10
        loadKg = e.defaultLoadKg ?: 0.0
        minutes = if (e.kind == ExerciseKind.TIMED) e.defaultMinutes else null
    }

    // Keep odd durations (a past 40, golf's 240) choosable.
    val durations = (DurationChoices + listOfNotNull(initial?.durationMinutes, minutes, exercise?.defaultMinutes)).distinct().sorted()

    fun buildLog(): WorkoutLog {
        val n = name.trim().ifEmpty { "Workout" }
        return when (exercise?.kind) {
            ExerciseKind.SETS_REPS -> WorkoutLog(n, null, exercise.id, sets, reps, loadKg.takeIf { exercise.usesLoad && it > 0.0 })
            ExerciseKind.HOLD -> WorkoutLog(n, null, exercise.id, sets, reps, loadKg.takeIf { exercise.usesLoad && it > 0.0 })
            ExerciseKind.TIMED -> WorkoutLog(n, minutes, exercise.id)
            null -> WorkoutLog(n, minutes)
        }
    }

    Text(if (isEdit) "Edit workout" else "Log workout", style = t.sectionTitle.copy(fontSize = 24.sp, lineHeight = 30.sp), color = c.ink)
    header()

    if (!isEdit) {
        // A past workout fills in the whole form, so it can be tweaked before logging.
        UsualsSection(
            kind = LogKind.Workout,
            recent = usuals.recentWorkouts,
            favourites = usuals.favouriteWorkouts,
            hint = "Tap to fill in",
            emptyRecent = "Workouts you log show up here.",
            emptyFavourites = "Nothing starred yet. Tap ☆ on a recent workout to keep it here.",
            title = { it.name },
            detail = { w -> workoutDetail(WorkoutCatalog.byId(w.exerciseId), w.sets, w.reps, w.loadKg, w.durationMinutes, weightUnit) },
            pickLabel = "Fill in",
            isFavourite = usuals::isFavourite,
            isSelected = { it.key == favouriteKey(name) && it.exerciseId == exerciseId },
            onPick = { w ->
                val e = WorkoutCatalog.byId(w.exerciseId)
                name = w.name
                if (e != null) {
                    exerciseId = e.id
                    category = e.category.name
                    sets = w.sets ?: e.defaultSets ?: 3
                    reps = w.reps ?: e.defaultReps ?: if (e.kind == ExerciseKind.HOLD) DEFAULT_HOLD_SECONDS else 10
                    loadKg = w.loadKg ?: 0.0
                    minutes = w.durationMinutes ?: if (e.kind == ExerciseKind.TIMED) e.defaultMinutes else null
                } else {
                    exerciseId = null
                    minutes = w.durationMinutes
                }
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onStar = favourites?.setWorkout,
        )
    }

    // Once an exercise is picked, the list folds away so the sets/reps controls are right there.
    var showList by rememberSaveable { mutableStateOf(exerciseId == null) }
    DinerLabel("Pick an exercise")
    if (showList || exercise == null) {
        // Starring from the list saves your latest numbers for it if it's recent, else its defaults.
        fun asWorkout(e: Exercise) = usuals.recentWorkouts.firstOrNull { it.exerciseId == e.id }
            ?: RecentWorkout(e.name, e.defaultMinutes.takeIf { e.kind == ExerciseKind.TIMED }, e.id, e.defaultSets, e.defaultReps, e.defaultLoadKg)
        ExercisePicker(
            selectedId = exerciseId,
            initiallyOpen = exercise?.category,
            weightUnit = weightUnit,
            onPick = { e -> select(e); showList = false },
            isFavourite = { e -> usuals.isFavourite(asWorkout(e)) },
            onStar = favourites?.let { f -> { e, on -> f.setWorkout(asWorkout(e), on) } },
        )
    } else {
        ListCard {
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(onClickLabel = "Change exercise") { showList = true }
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(exercise.name, style = t.bodyStrong, color = c.ink)
                    Text(exercise.category.label, style = t.caption, color = c.textMuted)
                }
                Text("Change", style = t.bodyStrong, color = c.ketchupStrong, modifier = Modifier.padding(horizontal = 8.dp))
            }
        }
    }
    exercise?.note?.let { Text(it, style = t.caption, color = c.textMuted, modifier = Modifier.padding(start = 4.dp)) }

    DinerTextField(
        value = name,
        onValueChange = { new ->
            name = new
            // Renaming turns it into a custom workout.
            if (exercise != null && new.trim() != exercise.name) {
                exerciseId = null
                minutes = null
            }
        },
        label = "Workout name",
        placeholder = "Or type your own",
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
    )

    when (exercise?.kind) {
        ExerciseKind.SETS_REPS, ExerciseKind.HOLD -> {
            val hold = exercise.kind == ExerciseKind.HOLD
            DinerStepper("Sets", "$sets", "Fewer sets", "More sets", { sets-- }, { sets++ }, minusEnabled = sets > 1, plusEnabled = sets < 10)
            if (hold) {
                DinerStepper("Seconds", "$reps s", "Fewer seconds", "More seconds", { reps -= 5 }, { reps += 5 }, minusEnabled = reps > 5, plusEnabled = reps < 600)
            } else {
                DinerStepper("Reps", "$reps", "Fewer reps", "More reps", { reps-- }, { reps++ }, minusEnabled = reps > 1, plusEnabled = reps < 100)
            }
            if (exercise.usesLoad) {
                val step = if (weightUnit == WeightUnit.KG) 2.5 else 5.0
                fun nudgeLoad(direction: Int) {
                    val shown = Math.round(weightUnit.fromKg(loadKg) / step) * step
                    val next = (shown + direction * step).coerceAtLeast(0.0)
                    loadKg = weightUnit.toKg(next).coerceAtMost(MAX_LOAD_KG)
                }
                DinerStepper(
                    "Weight", if (loadKg <= 0.0) "Bodyweight" else formatLoad(loadKg, weightUnit),
                    "Less weight", "More weight", { nudgeLoad(-1) }, { nudgeLoad(+1) },
                    minusEnabled = loadKg > 0.0, plusEnabled = loadKg < MAX_LOAD_KG,
                )
            }
        }
        else -> {
            DinerLabel("How long? · optional")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                durations.forEach { m ->
                    DinerChip(
                        "$m",
                        selected = minutes == m,
                        onClick = { minutes = if (minutes == m) null else m },
                        modifier = Modifier.weight(1f),
                        horizontalPadding = 4.dp,
                    )
                }
            }
            Text("minutes", style = t.caption, color = c.textMuted, modifier = Modifier.padding(start = 4.dp))
        }
    }

    // Only once there's something to estimate (not for a blank form).
    if (lastWeightKg != null && (exercise != null || name.isNotBlank())) {
        val log = buildLog()
        val burn = "About ${formatApproxEnergy(log.burnKj(lastWeightKg), units.energy)} ${units.energy.symbol}"
        val time = if (exercise != null && exercise.kind != ExerciseKind.TIMED) {
            " · ~${exercise.estimatedMinutes(sets, reps, null).roundToInt()} min"
        } else ""
        Text(burn + time, style = t.bodySmall, color = c.textBodyMuted, modifier = Modifier.padding(start = 4.dp))
    }

    DinerButton(
        if (isEdit) "Save" else "Log it",
        onClick = { onLog(buildLog()) },
        container = c.mint,
        contentColor = c.onAccent,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The outlined, rounded list container used by the usuals and the exercise picker. */
@Composable
private fun ListCard(content: @Composable ColumnScope.() -> Unit) {
    val c = Diner.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.surface)
            .border(DinerDimens.outline, c.ink, RoundedCornerShape(20.dp)),
        content = content,
    )
}

@Composable
private fun ListDivider() = Box(Modifier.fillMaxWidth().height(1.dp).background(Diner.colors.track))

/**
 * Expandable categories ("Gym machines · 20 ›"); one open at a time. Inside, exercises sit
 * one per line under small group headings (Legs, Chest… / Golf, Racquet…), each with its
 * default ("3 × 10 · 40 kg", "255 min") so the list is easy to scan.
 */
@Composable
private fun ExercisePicker(
    selectedId: String?,
    initiallyOpen: ExerciseCategory?,
    weightUnit: WeightUnit,
    onPick: (Exercise) -> Unit,
    isFavourite: (Exercise) -> Boolean,
    /** Null hides the stars. */
    onStar: ((Exercise, Boolean) -> Unit)?,
) {
    val c = Diner.colors
    val t = Diner.type
    var open by rememberSaveable { mutableStateOf(initiallyOpen?.name) }
    ListCard {
        ExerciseCategory.entries.forEachIndexed { index, category ->
            if (index > 0) ListDivider()
            val expanded = open == category.name
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .background(if (expanded) c.surfaceAlt else Color.Transparent)
                    .clickable(onClickLabel = if (expanded) "Close" else "Open") { open = if (expanded) null else category.name }
                    .padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(category.label, style = t.bodyStrong, color = c.ink, modifier = Modifier.weight(1f))
                Text("${WorkoutCatalog.inCategory(category).size}", style = t.caption, color = c.textMuted)
                Text(
                    "›",
                    style = t.sectionTitle.copy(fontSize = 22.sp),
                    color = c.ink,
                    modifier = Modifier.padding(start = 10.dp).rotate(if (expanded) 90f else 0f),
                )
            }
            if (expanded) {
                WorkoutCatalog.grouped(category).forEach { (group, exercises) ->
                    DinerLabel(group, modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 2.dp))
                    exercises.forEach { e ->
                        val selected = e.id == selectedId
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .background(if (selected) c.mustard else Color.Transparent),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable(onClickLabel = "Pick") { onPick(e) }
                                    .padding(start = 16.dp, end = if (onStar == null) 16.dp else 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    e.name,
                                    style = t.body,
                                    color = if (selected) c.onAccent else c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                workoutDetail(e, e.defaultSets, e.defaultReps, e.defaultLoadKg, e.defaultMinutes, weightUnit)?.let {
                                    Text(it, style = t.caption, color = if (selected) c.onAccent else c.textMuted, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
                                }
                            }
                            if (onStar != null) {
                                val starred = isFavourite(e)
                                StarButton(starred, e.name, onDark = selected) { onStar(e, !starred) }
                            }
                        }
                    }
                }
                Box(Modifier.height(8.dp))
            }
        }
    }
}

/** A full-width "Label  (−) value (+)" row with 48dp round buttons. */
@Composable
private fun DinerStepper(
    label: String,
    valueText: String,
    minusDescription: String,
    plusDescription: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    minusEnabled: Boolean = true,
    plusEnabled: Boolean = true,
) {
    val c = Diner.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Diner.type.bodyStrong, color = c.ink, modifier = Modifier.weight(1f))
        CircleStep("−", minusDescription, minusEnabled, onMinus)
        Text(
            valueText,
            style = Diner.type.bodyStrong,
            color = c.ink,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.width(92.dp).padding(horizontal = 4.dp),
        )
        CircleStep("+", plusDescription, plusEnabled, onPlus)
    }
}

@Composable
private fun CircleStep(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val c = Diner.colors
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(48.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(CircleShape)
            .background(c.surface)
            .border(DinerDimens.outline, c.ink, CircleShape)
            .semantics { contentDescription = description },
    ) {
        Text(symbol, style = Diner.type.sectionTitle.copy(fontSize = 24.sp), color = c.ink)
    }
}

// ---------------------------------------------------------------- Your usuals (recent + favourites)

private enum class UsualsTab(val label: String) { Recent("Recent"), Favourites("★ Favourites") }

/** The tab last used per kind, so the sheet reopens where you left it (for this app session). */
private val lastUsualsTab = mutableMapOf<LogKind, UsualsTab>()

/**
 * "Recent | ★ Favourites" over a list of past meals or workouts. Tapping a row picks it
 * ([onPick]); the ☆ on each row stars or unstars it. Hidden until there's something to show.
 */
@Composable
private fun <T> UsualsSection(
    kind: LogKind,
    recent: List<T>,
    favourites: List<T>,
    hint: String,
    emptyRecent: String,
    emptyFavourites: String,
    title: (T) -> String,
    detail: (T) -> String?,
    /** Accessibility label for a row tap, e.g. "Log it". */
    pickLabel: String,
    isFavourite: (T) -> Boolean,
    onPick: (T) -> Unit,
    onStar: ((T, Boolean) -> Unit)?,
    isSelected: (T) -> Boolean = { false },
) {
    if (recent.isEmpty() && favourites.isEmpty()) return
    val c = Diner.colors
    val t = Diner.type
    var tab by rememberSaveable { mutableStateOf(lastUsualsTab[kind] ?: UsualsTab.Recent) }
    val items = if (tab == UsualsTab.Recent) recent else favourites

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        DinerSegmented(
            options = UsualsTab.entries.map { it to it.label },
            selected = tab,
            onSelect = { tab = it; lastUsualsTab[kind] = it },
            segmentWidth = 116.dp,
        )
        Text(hint, style = t.caption, color = c.textMuted, textAlign = TextAlign.End, modifier = Modifier.padding(start = 8.dp))
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.surface)
            .border(DinerDimens.outline, c.ink, RoundedCornerShape(20.dp)),
    ) {
        if (items.isEmpty()) {
            Text(
                if (tab == UsualsTab.Recent) emptyRecent else emptyFavourites,
                style = t.bodySmall,
                color = c.textBodyMuted,
                modifier = Modifier.padding(16.dp),
            )
        }
        items.forEachIndexed { index, item ->
            if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.track))
            val selected = isSelected(item)
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .background(if (selected) c.mustard else Color.Transparent),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clickable(onClickLabel = pickLabel) { onPick(item) }
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val ink = if (selected) c.onAccent else c.ink
                    Text(title(item), style = t.bodyStrong, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    detail(item)?.let {
                        Text(it, style = t.body, color = if (selected) c.onAccent else c.textBodyMuted, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
                    }
                }
                if (onStar != null) {
                    val starred = isFavourite(item)
                    StarButton(starred, title(item), onDark = selected) { onStar(item, !starred) }
                }
            }
        }
    }
}

/** ☆ / ★ toggle, 48dp. The filled star is mustard with an ink outline (both icons drawn). */
@Composable
private fun StarButton(starred: Boolean, name: String, onDark: Boolean = false, onToggle: () -> Unit) {
    val c = Diner.colors
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .size(48.dp)
            .toggleable(value = starred, role = Role.Checkbox) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            }
            .semantics { contentDescription = "Favourite: $name" },
        contentAlignment = Alignment.Center,
    ) {
        if (starred) Icon(painterResource(R.drawable.ic_star_filled), null, tint = if (onDark) c.surface else c.mustard, modifier = Modifier.size(22.dp))
        Icon(
            painterResource(R.drawable.ic_star),
            null,
            tint = when {
                onDark -> c.onAccent
                starred -> c.ink
                else -> c.textMuted
            },
            modifier = Modifier.size(22.dp),
        )
    }
}

/** Edit mode: star the entry being edited (named meals and workouts only). */
@Composable
private fun EditFavouriteToggle(editing: LogEntry?, usuals: Usuals, favourites: FavouriteActions) {
    val (starred, toggle) = when (editing) {
        is LogEntry.Food -> editing.entry.asRecentMeal()?.let { m -> usuals.isFavourite(m) to { on: Boolean -> favourites.setMeal(m, on) } }
        is LogEntry.Workout -> editing.entry.asRecentWorkout()?.let { w -> usuals.isFavourite(w) to { on: Boolean -> favourites.setWorkout(w, on) } }
        else -> null
    } ?: return
    val c = Diner.colors
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .background(if (starred) c.mustard else c.surface)
            .border(DinerDimens.outline, c.ink, CircleShape)
            .toggleable(value = starred, role = Role.Switch) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                toggle(it)
            }
            .padding(start = 10.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (starred) Icon(painterResource(R.drawable.ic_star_filled), null, tint = c.surface, modifier = Modifier.size(20.dp))
            Icon(painterResource(R.drawable.ic_star), null, tint = if (starred) c.onAccent else c.ink, modifier = Modifier.size(20.dp))
        }
        Text(
            if (starred) "In your favourites" else "Add to favourites",
            style = Diner.type.bodyStrong,
            color = if (starred) c.onAccent else c.ink,
        )
    }
}
