package com.shaawing.betterthannothing.data

/*
 * Built-in exercises for the workout sheet, with energy values from the 2024 Adult Compendium
 * of Physical Activities (Herrmann et al., https://pacompendium.com). Each entry's [Exercise.id]
 * is stored with logged workouts: never change or reuse one (add a new id instead).
 */

enum class ExerciseCategory(val label: String) {
    MACHINES("Gym machines"),
    FREE_WEIGHTS("Free weights"),
    BODYWEIGHT("Bodyweight"),
    CARDIO("Cardio"),
    SPORT("Sport & golf"),
}

/** How an exercise is logged. */
enum class ExerciseKind {
    /** Sets × reps, optionally with a weight. */
    SETS_REPS,
    /** Sets × seconds held (plank, wall sit): `reps` stores the seconds. */
    HOLD,
    /** Just a duration (cardio, sport, golf). */
    TIMED,
}

data class Exercise(
    /** Stored in the DB: never change or reuse one. */
    val id: String,
    val name: String,
    val category: ExerciseCategory,
    val kind: ExerciseKind,
    /** MET from the 2024 Adult Compendium (energy ≈ MET × kg × hours). */
    val met: Double,
    /** The Compendium activity code the MET comes from, e.g. "02054". */
    val compendiumCode: String,
    val defaultSets: Int? = null,
    /** Reps per set, or seconds per hold for [ExerciseKind.HOLD]. */
    val defaultReps: Int? = null,
    /** Starting weight in kg; null = bodyweight / no added weight. */
    val defaultLoadKg: Double? = null,
    /** Shows the weight stepper (machines, free weights; optional added weight for some bodyweight moves). */
    val usesLoad: Boolean = defaultLoadKg != null,
    /** Default duration for [ExerciseKind.TIMED]. */
    val defaultMinutes: Int? = null,
    /** Tempo, for estimating time from reps (holds use 1 second per "rep"). */
    val secondsPerRep: Double = 3.0,
    /** Rest after each set, counted in the time estimate (Compendium METs are for whole sessions, rests included). */
    val restSeconds: Int = 75,
    /** Short extra context shown under the name, e.g. "Walked, carrying or pushing clubs". */
    val note: String? = null,
)

/**
 * Minutes to count for energy: [minutes] if given; otherwise sets × (reps × tempo + rest) for
 * strength and holds; otherwise the default duration.
 */
fun Exercise.estimatedMinutes(sets: Int?, reps: Int?, minutes: Int?): Double {
    if (minutes != null) return minutes.toDouble()
    if (kind != ExerciseKind.TIMED) {
        val s = sets ?: defaultSets ?: 3
        val r = reps ?: defaultReps ?: 10
        val perRep = if (kind == ExerciseKind.HOLD) 1.0 else secondsPerRep
        return s * (r * perRep + restSeconds) / 60.0
    }
    return (defaultMinutes ?: DEFAULT_WORKOUT_MINUTES).toDouble()
}

object WorkoutCatalog {
    /*
     * Researched 16 Dec 2026 against pacompendium.com (conditioning-exercise, sports, running,
     * bicycling, walking, water activities). The Compendium rates weight training by style, not
     * per exercise: isolation and machine work 02054 (3.5), squat/hinge patterns 02052 (5.0),
     * heavy barbell pressing/rowing 02050 (6.0). Defaults are for a typical recreational adult.
     */
    val all: List<Exercise> = listOf(
        // ---- Gym machines and free weights
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("leg_press", "Leg press", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 10, defaultLoadKg = 80.0, secondsPerRep = 3.0, restSeconds = 90, note = "Weight is the stack/plates total."),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("leg_extension", "Leg extension", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 12, defaultLoadKg = 35.0, secondsPerRep = 3.0, restSeconds = 60),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("seated_leg_curl", "Seated leg curl", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 12, defaultLoadKg = 30.0, secondsPerRep = 3.0, restSeconds = 60),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("lying_leg_curl", "Lying leg curl", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 12, defaultLoadKg = 25.0, secondsPerRep = 3.0, restSeconds = 60),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("machine_chest_press", "Chest press machine", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 10, defaultLoadKg = 35.0, secondsPerRep = 3.0, restSeconds = 75),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("pec_deck", "Pec deck / machine fly", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 12, defaultLoadKg = 30.0, secondsPerRep = 3.0, restSeconds = 60),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("machine_shoulder_press", "Shoulder press machine", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 10, defaultLoadKg = 25.0, secondsPerRep = 3.0, restSeconds = 75),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("lat_pulldown", "Lat pulldown", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 10, defaultLoadKg = 40.0, secondsPerRep = 3.0, restSeconds = 75),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("seated_cable_row", "Seated cable row", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 10, defaultLoadKg = 40.0, secondsPerRep = 3.0, restSeconds = 75),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("tricep_pushdown", "Cable tricep pushdown", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 12, defaultLoadKg = 25.0, secondsPerRep = 3.0, restSeconds = 60),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("cable_bicep_curl", "Cable bicep curl", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 12, defaultLoadKg = 20.0, secondsPerRep = 3.0, restSeconds = 60),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("cable_crossover", "Cable crossover", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 12, defaultLoadKg = 15.0, secondsPerRep = 3.0, restSeconds = 60, note = "Weight is per side."),
        // 02052 — resistance (weight) training, squats, deadlift, slow or explosive effort (5.0)
        Exercise("smith_machine_squat", "Smith machine squat", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 5.0, compendiumCode = "02052", defaultSets = 3, defaultReps = 8, defaultLoadKg = 40.0, secondsPerRep = 3.5, restSeconds = 105, note = "Weight is the plates only (Smith bars vary)."),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("hip_abductor", "Hip abductor machine", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 15, defaultLoadKg = 35.0, secondsPerRep = 3.0, restSeconds = 60),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("hip_adductor", "Hip adductor machine", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 15, defaultLoadKg = 35.0, secondsPerRep = 3.0, restSeconds = 60),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("seated_calf_raise", "Calf raise machine", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 15, defaultLoadKg = 40.0, secondsPerRep = 3.0, restSeconds = 60),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("assisted_pullup", "Assisted pull-up machine", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 8, defaultLoadKg = 30.0, secondsPerRep = 3.5, restSeconds = 90, note = "Weight is the assistance, not the load lifted. Less is harder."),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("ab_crunch_machine", "Ab crunch machine", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 15, defaultLoadKg = 25.0, secondsPerRep = 3.0, restSeconds = 60),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("back_extension", "Back extension (roman chair)", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 12, usesLoad = true, secondsPerRep = 3.0, restSeconds = 60, note = "Bodyweight. Add a plate if you like."),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("seated_row_machine", "Machine row", ExerciseCategory.MACHINES, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 10, defaultLoadKg = 40.0, secondsPerRep = 3.0, restSeconds = 75),
        // 02052 — resistance (weight) training, squats, deadlift, slow or explosive effort (5.0)
        Exercise("squat", "Barbell back squat", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 5.0, compendiumCode = "02052", defaultSets = 3, defaultReps = 8, defaultLoadKg = 50.0, secondsPerRep = 3.5, restSeconds = 105, note = "Weight is plates plus the bar."),
        // 02052 — resistance (weight) training, squats, deadlift, slow or explosive effort (5.0)
        Exercise("deadlift", "Deadlift", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 5.0, compendiumCode = "02052", defaultSets = 3, defaultReps = 5, defaultLoadKg = 60.0, secondsPerRep = 3.5, restSeconds = 120, note = "Weight is plates plus the bar."),
        // 02050 — resistance (weight lifting - free weight, nautilus or universal-type), power lifting or body building, vigorous effort (6.0)
        Exercise("bench_press", "Bench press", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 6.0, compendiumCode = "02050", defaultSets = 3, defaultReps = 8, defaultLoadKg = 40.0, secondsPerRep = 3.0, restSeconds = 90, note = "Weight is plates plus the bar."),
        // 02050 — resistance (weight lifting - free weight, nautilus or universal-type), power lifting or body building, vigorous effort (6.0)
        Exercise("overhead_press", "Overhead press", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 6.0, compendiumCode = "02050", defaultSets = 3, defaultReps = 8, defaultLoadKg = 30.0, secondsPerRep = 3.0, restSeconds = 90, note = "Weight is plates plus the bar."),
        // 02050 — resistance (weight lifting - free weight, nautilus or universal-type), power lifting or body building, vigorous effort (6.0)
        Exercise("barbell_row", "Barbell row", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 6.0, compendiumCode = "02050", defaultSets = 3, defaultReps = 8, defaultLoadKg = 40.0, secondsPerRep = 3.0, restSeconds = 90, note = "Weight is plates plus the bar."),
        // 02052 — resistance (weight) training, squats, deadlift, slow or explosive effort (5.0)
        Exercise("romanian_deadlift", "Romanian deadlift", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 5.0, compendiumCode = "02052", defaultSets = 3, defaultReps = 10, defaultLoadKg = 50.0, secondsPerRep = 3.5, restSeconds = 90, note = "Weight is plates plus the bar."),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("incline_db_press", "Incline dumbbell press", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 10, defaultLoadKg = 15.0, secondsPerRep = 3.0, restSeconds = 90, note = "Weight is per dumbbell."),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("db_shoulder_press", "Dumbbell shoulder press", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 10, defaultLoadKg = 12.5, secondsPerRep = 3.0, restSeconds = 90, note = "Weight is per dumbbell."),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("db_row", "Dumbbell row", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 10, defaultLoadKg = 17.5, secondsPerRep = 3.0, restSeconds = 75, note = "Weight is per dumbbell. Done one arm at a time."),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("db_curl", "Dumbbell curl", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 10, defaultLoadKg = 10.0, secondsPerRep = 3.0, restSeconds = 60, note = "Weight is per dumbbell."),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("hammer_curl", "Hammer curl", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 10, defaultLoadKg = 10.0, secondsPerRep = 3.0, restSeconds = 60, note = "Weight is per dumbbell."),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("lateral_raise", "Lateral raise", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 12, defaultLoadKg = 5.0, secondsPerRep = 3.0, restSeconds = 60, note = "Weight is per dumbbell."),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("db_fly", "Dumbbell fly", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 12, defaultLoadKg = 10.0, secondsPerRep = 3.0, restSeconds = 60, note = "Weight is per dumbbell."),
        // 02052 — resistance (weight) training, squats, deadlift, slow or explosive effort (5.0)
        Exercise("goblet_squat", "Goblet squat", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 5.0, compendiumCode = "02052", defaultSets = 3, defaultReps = 10, defaultLoadKg = 15.0, secondsPerRep = 3.0, restSeconds = 75, note = "Weight is one dumbbell or kettlebell, held at the chest."),
        // 02052 — resistance (weight) training, squats, deadlift, slow or explosive effort (5.0)
        Exercise("db_lunge", "Dumbbell lunges", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 5.0, compendiumCode = "02052", defaultSets = 3, defaultReps = 10, defaultLoadKg = 10.0, secondsPerRep = 3.5, restSeconds = 75, note = "Weight is per dumbbell. Reps are per leg."),
        // 02054 — resistance (weight) training, multiple exercises, 8-15 reps at varied resistance (3.5)
        Exercise("skull_crushers", "Skull crushers", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 3.5, compendiumCode = "02054", defaultSets = 3, defaultReps = 10, defaultLoadKg = 15.0, secondsPerRep = 3.0, restSeconds = 60, note = "Weight is the total on the bar or EZ-bar."),
        // 02058 — kettlebell swings (9.8)
        Exercise("kettlebell_swing", "Kettlebell swing", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 9.8, compendiumCode = "02058", defaultSets = 4, defaultReps = 15, defaultLoadKg = 12.0, secondsPerRep = 2.0, restSeconds = 60, note = "Weight is the one kettlebell."),
        // 02050 — resistance (weight lifting - free weight, nautilus or universal-type), power lifting or body building, vigorous effort (6.0)
        Exercise("farmers_carry", "Farmer's carry", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.HOLD, met = 6.0, compendiumCode = "02050", defaultSets = 3, defaultReps = 40, defaultLoadKg = 15.0, secondsPerRep = 1.0, restSeconds = 75, note = "Weight is per hand."),
        // 02050 — resistance (weight lifting - free weight, nautilus or universal-type), power lifting or body building, vigorous effort (6.0)
        Exercise("hip_thrust", "Barbell hip thrust", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 5.0, compendiumCode = "02052", defaultSets = 3, defaultReps = 10, defaultLoadKg = 60.0, secondsPerRep = 3.0, restSeconds = 90, note = "Weight is plates plus the bar."),
        // 02052 — resistance (weight) training, squats, deadlift, slow or explosive effort (5.0)
        Exercise("db_rdl", "Dumbbell Romanian deadlift", ExerciseCategory.FREE_WEIGHTS, ExerciseKind.SETS_REPS, met = 5.0, compendiumCode = "02052", defaultSets = 3, defaultReps = 10, defaultLoadKg = 15.0, secondsPerRep = 3.5, restSeconds = 75, note = "Weight is per dumbbell."),
        // ---- Bodyweight, cardio, sport and golf
        // ===== BODYWEIGHT =====
        // 02022 — Calisthenics (e.g., pushups, sit ups, pull-ups, lunges), moderate effort (3.8)
        Exercise("push_ups", "Push-ups", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 3.8, compendiumCode = "02022", defaultSets = 3, defaultReps = 10, secondsPerRep = 2.0, restSeconds = 60),
        // 02056 — Body weight resistance exercises (e.g., squat, lunge, push-up, crunch), general (3.0)
        Exercise("knee_push_ups", "Knee push-ups", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 3.0, compendiumCode = "02056", defaultSets = 3, defaultReps = 10, secondsPerRep = 2.0, restSeconds = 60),
        // 02024 — Calisthenics (e.g., curl ups, abdominal crunches, plank), light effort (2.8)
        Exercise("sit_ups", "Sit-ups", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 2.8, compendiumCode = "02024", defaultSets = 3, defaultReps = 15, secondsPerRep = 2.0, restSeconds = 45),
        // 02024 — Calisthenics (e.g., curl ups, abdominal crunches, plank), light effort (2.8)
        Exercise("crunches", "Crunches", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 2.8, compendiumCode = "02024", defaultSets = 3, defaultReps = 15, secondsPerRep = 2.0, restSeconds = 45),
        // 02022 — Calisthenics (e.g., pushups, sit ups, pull-ups, lunges), moderate effort (3.8)
        Exercise("pull_ups", "Pull-ups", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 3.8, compendiumCode = "02022", defaultSets = 3, defaultReps = 5, defaultLoadKg = null, usesLoad = true, secondsPerRep = 3.0, restSeconds = 75, note = "Add weight if you like; starts at bodyweight."),
        // 02022 — Calisthenics (e.g., pushups, sit ups, pull-ups, lunges), moderate effort (3.8)
        Exercise("chin_ups", "Chin-ups", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 3.8, compendiumCode = "02022", defaultSets = 3, defaultReps = 5, defaultLoadKg = null, usesLoad = true, secondsPerRep = 3.0, restSeconds = 75),
        // 02022 — Calisthenics (e.g., pushups, sit ups, pull-ups, lunges), moderate effort (3.8)
        Exercise("dips", "Dips", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 3.8, compendiumCode = "02022", defaultSets = 3, defaultReps = 8, defaultLoadKg = null, usesLoad = true, secondsPerRep = 2.5, restSeconds = 75, note = "Add weight if you like; starts at bodyweight."),
        // 02056 — Body weight resistance exercises (e.g., squat, lunge, push-up, crunch), general (3.0)
        Exercise("bodyweight_squats", "Bodyweight squats", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 3.0, compendiumCode = "02056", defaultSets = 3, defaultReps = 15, secondsPerRep = 2.5, restSeconds = 60),
        // 02056 — Body weight resistance exercises (e.g., squat, lunge, push-up, crunch), general (3.0)
        Exercise("lunges", "Lunges", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 3.0, compendiumCode = "02056", defaultSets = 3, defaultReps = 12, defaultLoadKg = null, usesLoad = true, secondsPerRep = 2.5, restSeconds = 60, note = "Reps per set, both legs combined."),
        // 02214 — High intensity interval exercise, burpees, mountain climbers, squat jumps, Tabata, vigorous effort (11.0)
        Exercise("burpees", "Burpees", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 11.0, compendiumCode = "02214", defaultSets = 3, defaultReps = 10, secondsPerRep = 4.0, restSeconds = 60),
        // 02020 — Calisthenics (e.g., pushups, sit ups, pull-ups, jumping jacks, burpees, battling ropes), vigorous effort (7.5)
        Exercise("jumping_jacks", "Jumping jacks", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 7.5, compendiumCode = "02020", defaultSets = 3, defaultReps = 30, secondsPerRep = 1.0, restSeconds = 45),
        // 02214 — High intensity interval exercise, burpees, mountain climbers, squat jumps, Tabata, vigorous effort (11.0)
        Exercise("mountain_climbers", "Mountain climbers", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 11.0, compendiumCode = "02214", defaultSets = 3, defaultReps = 30, secondsPerRep = 1.0, restSeconds = 45, note = "Count each knee drive."),
        // 02056 — Body weight resistance exercises (e.g., squat, lunge, push-up, crunch), general (3.0)
        Exercise("glute_bridges", "Glute bridges", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 3.0, compendiumCode = "02056", defaultSets = 3, defaultReps = 15, secondsPerRep = 2.5, restSeconds = 45),
        // 02024 — Calisthenics (e.g., curl ups, abdominal crunches, plank), light effort (2.8)
        Exercise("leg_raises", "Leg raises", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 2.8, compendiumCode = "02024", defaultSets = 3, defaultReps = 12, secondsPerRep = 3.0, restSeconds = 45),
        // 02022 — Calisthenics (e.g., pushups, sit ups, pull-ups, lunges), moderate effort (3.8)
        Exercise("step_ups", "Step-ups", ExerciseCategory.BODYWEIGHT, ExerciseKind.SETS_REPS, met = 3.8, compendiumCode = "02022", defaultSets = 3, defaultReps = 12, secondsPerRep = 2.5, restSeconds = 60),
        // 02024 — Calisthenics (e.g., curl ups, abdominal crunches, plank), light effort (2.8)
        Exercise("plank", "Plank", ExerciseCategory.BODYWEIGHT, ExerciseKind.HOLD, met = 2.8, compendiumCode = "02024", defaultSets = 3, defaultReps = 30, restSeconds = 45, note = "Seconds held per set."),
        // 02024 — Calisthenics (e.g., curl ups, abdominal crunches, plank), light effort (2.8)
        Exercise("side_plank", "Side plank", ExerciseCategory.BODYWEIGHT, ExerciseKind.HOLD, met = 2.8, compendiumCode = "02024", defaultSets = 3, defaultReps = 20, restSeconds = 45, note = "Seconds held per set, one side."),
        // 02056 — Body weight resistance exercises (e.g., squat, lunge, push-up, crunch), general (3.0)
        Exercise("wall_sit", "Wall sit", ExerciseCategory.BODYWEIGHT, ExerciseKind.HOLD, met = 3.0, compendiumCode = "02056", defaultSets = 3, defaultReps = 30, restSeconds = 60, note = "Seconds held per set."),
        // ===== CARDIO =====
        // 12050 — Running, 6-6.3 mph (10 min/mile) (9.3)   [10 km/h = 6.2 mph]
        Exercise("treadmill_run", "Treadmill run", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 9.3, compendiumCode = "12050", defaultMinutes = 30, note = "About 10 km/h."),
        // 12050 — Running, 6-6.3 mph (10 min/mile) (9.3)
        Exercise("outdoor_run", "Outdoor run", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 9.3, compendiumCode = "12050", defaultMinutes = 30, note = "Moderate, about 10 km/h."),
        // 12020 — Jogging, general, self-selected pace (7.5)
        Exercise("jog", "Jog", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 7.5, compendiumCode = "12020", defaultMinutes = 30),
        // 17200 — Walking, 3.5 to 3.9 mph, level, brisk, firm surface, walking for exercise (4.8)
        Exercise("brisk_walk", "Brisk walk", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 4.8, compendiumCode = "17200", defaultMinutes = 30, note = "About 5.6 to 6.3 km/h."),
        // 17034 — Climbing hills, no load, 1 to 5% grade, moderate-to-brisk pace (5.3)
        Exercise("incline_walk", "Incline treadmill walk", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 5.3, compendiumCode = "17034", defaultMinutes = 30, note = "1 to 5% grade."),
        // 01200 — Bicycling, stationary, general (6.8)
        Exercise("stationary_bike", "Stationary bike", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 6.8, compendiumCode = "01200", defaultMinutes = 30, note = "Moderate effort."),
        // 01030 — Bicycling, 12-13.9 mph, leisure, moderate effort (8.0)
        Exercise("outdoor_cycling", "Outdoor cycling", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 8.0, compendiumCode = "01030", defaultMinutes = 45, note = "About 19 to 22 km/h."),
        // 02071 — Rowing, stationary ergometer, general, <100 watts, moderate effort (5.0)
        Exercise("rowing_machine", "Rowing machine", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 5.0, compendiumCode = "02071", defaultMinutes = 20, note = "Moderate, under 100 W."),
        // 02048 — Elliptical trainer, moderate effort (5.0)
        Exercise("elliptical", "Elliptical / cross-trainer", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 5.0, compendiumCode = "02048", defaultMinutes = 30),
        // 02065 — Stair treadmill ergometer, general (9.3)
        Exercise("stair_climber", "Stair climber", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 9.3, compendiumCode = "02065", defaultMinutes = 20),
        // 02068 — Rope skipping exercise, general (11.0)
        Exercise("skipping_rope", "Skipping rope", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 11.0, compendiumCode = "02068", defaultMinutes = 10),
        // 18240 — Swimming laps, freestyle, slow, recreational (5.8)
        Exercise("swim_laps", "Swimming laps", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 5.8, compendiumCode = "18240", defaultMinutes = 30, note = "Freestyle, easy recreational pace."),
        // 18290 — Swimming, crawl, medium speed, ~50 yards/minute, vigorous effort (8.00)
        Exercise("swim_freestyle", "Swimming, freestyle (moderate)", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 8.0, compendiumCode = "18290", defaultMinutes = 30, note = "About 46 m/min."),
        // 02210 — High intensity interval exercise, moderate effort (7.0)
        Exercise("hiit_class", "HIIT class", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 7.0, compendiumCode = "02210", defaultMinutes = 30),
        // 01270 — Bicycling, stationary, RPM/Spin bike class (9.0)
        Exercise("spin_class", "Spin class", ExerciseCategory.CARDIO, ExerciseKind.TIMED, met = 9.0, compendiumCode = "01270", defaultMinutes = 45),
        // ===== SPORT & GOLF =====
        // 15285 — Golf, walking, pulling clubs (4.5)   [alt: 15265 Golf, walking, carrying clubs (4.3)]
        Exercise("golf_18_walk", "Golf, 18 holes (walked)", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 4.5, compendiumCode = "15285", defaultMinutes = 255, note = "Walked with a trolley or carrying your bag: about 4¼ hours and 8 to 10 km."),
        // 15285 — Golf, walking, pulling clubs (4.5)
        Exercise("golf_9_walk", "Golf, 9 holes (walked)", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 4.5, compendiumCode = "15285", defaultMinutes = 125, note = "Walked with a trolley, about 2 hours and 4 to 5 km."),
        // 15290 — Golf, using power cart (Taylor Code 070) (3.5)
        Exercise("golf_cart", "Golf, 18 holes (cart)", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 3.5, compendiumCode = "15290", defaultMinutes = 225, note = "Riding a power cart, about 3¾ hours."),
        // 15270 — Golf, miniature, driving range (3.5)
        Exercise("golf_range", "Driving range", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 3.5, compendiumCode = "15270", defaultMinutes = 45),
        // 15690 — Tennis, singles (Taylor Code 420) (8.0)
        Exercise("tennis_singles", "Tennis, singles", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 8.0, compendiumCode = "15690", defaultMinutes = 60),
        // 15680 — Tennis, doubles (Taylor Code 430) (6.0)
        Exercise("tennis_doubles", "Tennis, doubles", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 6.0, compendiumCode = "15680", defaultMinutes = 60),
        // 15055 — Basketball, general (7.5)
        Exercise("basketball", "Basketball", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 7.5, compendiumCode = "15055", defaultMinutes = 60),
        // 15610 — Soccer, casual, general (Taylor Code 540) (7.0)
        Exercise("soccer", "Football (soccer)", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 7.0, compendiumCode = "15610", defaultMinutes = 60, note = "Casual kick-around."),
        // 15230 — Football, touch, flag, general (Taylor Code 510) (8.0)
        Exercise("footy", "Aussie rules (casual)", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 8.0, compendiumCode = "15230", defaultMinutes = 60, note = "Estimated from touch footy (no official figure for Aussie rules)."),
        // 15477 — Netball (7.0)
        Exercise("netball", "Netball", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 7.0, compendiumCode = "15477", defaultMinutes = 60),
        // 15150 — Cricket, batting, bowling, fielding (4.8)
        Exercise("cricket", "Cricket", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 4.8, compendiumCode = "15150", defaultMinutes = 120),
        // 15652 — Squash, general (7.3)
        Exercise("squash", "Squash", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 7.3, compendiumCode = "15652", defaultMinutes = 45),
        // 15534 — Rock climbing, free boulder (8.8)
        Exercise("bouldering", "Bouldering", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 8.8, compendiumCode = "15534", defaultMinutes = 60),
        // 18220 — Surfing, body or board, general (3.0)
        Exercise("surfing", "Surfing", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 3.0, compendiumCode = "18220", defaultMinutes = 60, note = "Includes sitting and waiting for waves."),
        // 02105 — Pilates, general (2.8)
        Exercise("pilates", "Pilates", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 2.8, compendiumCode = "02105", defaultMinutes = 45),
        // 02175 — Yoga, General (2.3)
        Exercise("yoga", "Yoga", ExerciseCategory.SPORT, ExerciseKind.TIMED, met = 2.3, compendiumCode = "02175", defaultMinutes = 45),
    )

    /** Display groups within each category (body part for strength, type for the rest), in order. */
    private val Groups: List<Pair<String, String>> = listOf(
        "Legs" to "leg_press leg_extension seated_leg_curl lying_leg_curl smith_machine_squat hip_abductor hip_adductor seated_calf_raise squat deadlift romanian_deadlift db_rdl goblet_squat db_lunge hip_thrust bodyweight_squats lunges glute_bridges step_ups wall_sit",
        "Chest" to "machine_chest_press pec_deck cable_crossover bench_press incline_db_press db_fly",
        "Back" to "lat_pulldown seated_cable_row seated_row_machine assisted_pullup back_extension barbell_row db_row",
        "Shoulders" to "machine_shoulder_press overhead_press db_shoulder_press lateral_raise",
        "Arms" to "tricep_pushdown cable_bicep_curl db_curl hammer_curl skull_crushers",
        "Upper body" to "push_ups knee_push_ups pull_ups chin_ups dips",
        "Core" to "ab_crunch_machine sit_ups crunches leg_raises plank side_plank",
        "Full body" to "kettlebell_swing farmers_carry burpees jumping_jacks mountain_climbers",
        "Running & walking" to "treadmill_run outdoor_run jog brisk_walk incline_walk",
        "Cycling" to "stationary_bike outdoor_cycling spin_class",
        "Machines" to "rowing_machine elliptical stair_climber",
        "Swimming" to "swim_laps swim_freestyle",
        "Classes & other" to "hiit_class skipping_rope",
        "Golf" to "golf_18_walk golf_9_walk golf_cart golf_range",
        "Racquet" to "tennis_singles tennis_doubles squash",
        "Team" to "basketball soccer footy netball cricket",
        "Outdoors" to "bouldering surfing",
        "Mind & body" to "pilates yoga",
    )

    private val groupById: Map<String, String> by lazy {
        Groups.flatMap { (group, ids) -> ids.split(' ').map { it to group } }.toMap()
    }

    /** The exercise's group, e.g. "Legs" or "Golf". */
    fun groupOf(e: Exercise): String = groupById[e.id] ?: "Other"

    /** A category's exercises under their group headings, in display order. */
    fun grouped(category: ExerciseCategory): List<Pair<String, List<Exercise>>> {
        val order = Groups.map { it.first }
        return inCategory(category).groupBy(::groupOf).toList().sortedBy { (g, _) -> order.indexOf(g).let { if (it < 0) order.size else it } }
    }

    private val byId: Map<String, Exercise> by lazy { all.associateBy { it.id } }

    fun byId(id: String?): Exercise? = id?.let(byId::get)

    fun inCategory(category: ExerciseCategory): List<Exercise> = all.filter { it.category == category }
}

/** Everything the workout sheet saves. Canonical units (minutes, kg). */
data class WorkoutLog(
    val name: String,
    val minutes: Int? = null,
    val exerciseId: String? = null,
    val sets: Int? = null,
    /** Reps per set, or seconds per hold. */
    val reps: Int? = null,
    /** Null = bodyweight / no weight. */
    val loadKg: Double? = null,
)
