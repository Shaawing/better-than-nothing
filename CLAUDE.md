# Better Than Nothing

A personal Android fitness tracker for logging energy intake, body weight and workouts. It's built for one user (the repo owner), not for the Play Store. The repo is licensed GPLv3.

## Current status (as of 15 Dec 2026)

**Start here when picking the project up in a new chat.**

### Where the code is

- Branch `feature/quick-log`, with everything committed. Commits so far: `eabaecb` scaffold → `ea03155` Room/DataStore → `61c4929` quick logging, rewards, streaks, themes, editable history → "Add History backfill, always-estimated food energy and DB v2" (History's + per day, rough sizes all store energy, migration v1→v2 with `MigrationTest`, plate number fix, this status section). Run `git log` to confirm.
- **15 Dec 2026:** rough-guess examples, recent meals, edit date/time, History-today celebration, home-screen widget, gentle reminder and the debug-only Developer card (built by three parallel Sonnet workers in worktrees, merged and reviewed), all verified on the S10+. 
- **16 Dec 2026:** favourites (DB v3), About you + energy estimate, workout top-ups, kcal default, dark default theme, the 89-exercise workout catalogue (DB v4), Today's food/workouts pages and Weight history. All verified on the S10+, committed, and **merged (fast-forward) into `main` and pushed**.
- Tests: 82 JVM (`testDebugUnitTest`) and 12 on-device (`connectedDebugAndroidTest`), all passing.
- The latest release build is installed on the user's S10+. Its data is sample data plus the user's own test logs, so it isn't precious, but **don't delete it without asking**. The theme is Diner. The first-launch theme picker was already used during testing, so clearing app data is the only way to see it again.

### Done

1. Scaffold, Diner theme, Today/Progress/History/Settings screens.
2. Storage: Room (logs) and DataStore (units, energy target, theme).
3. Quick-log bottom sheets for food, weight and workout, with Undo.
4. Rewards: celebrations, milestone trophies, trophy upgrades, metal and stickers per day, streak tiers, the combined TODAY badge with escalating copy, and the napping-trophy "nothing yet" card.
5. Colour themes (4), picked on first launch.
6. History: edit (tap), delete (swipe, with Undo), backfill any day (+).
7. Every food entry records energy. Rough guesses are fine.
8. Rough-guess buttons show examples; a "Recent" row of named meals repeats one in one tap.
9. Edit mode can move an entry to another day/time ("When" steppers under the title).
10. History's + for *today* celebrates exactly like Today's buttons (shared `loggedEvent()` / `handleLoggedToday`).
11. Home-screen widget (`widget/`): status line plus Food/Weight/Workout buttons that open the app on that sheet.
12. Optional gentle reminder (`reminder/`), off by default; Settings › Reminder. The Developer card shows in debug builds only.
14. "About you" (Settings): height, year born, sex, activity, goal → a suggested energy target ("Use this"); a one-time nudge on Today.
16. Workout catalogue (`data/WorkoutCatalog.kt`, 89 exercises in 5 categories incl. golf 18/9 holes walked) with sets/reps/weight, holds and durations; DB v4. Dark (Late Night) is the default theme.
15. Workouts: rough burn shown on Today and in History; big workout days add to that day's target (never subtract).
13. "Your usuals": Recent | ★ Favourites tabs in the Food and Workout sheets, with a ☆ on every row; History's edit sheet has an "Add to favourites" toggle.

### Next up / open items

Roughly in priority order. Confirm with the user before starting.

- **Backup and export.** All data lives only on the phone, so losing the phone means losing the data. Plan: export/import a JSON or CSV file via the Android share sheet or the Storage Access Framework (e.g. to Drive or Dropbox). This was step 6 of the original roadmap and is the most important gap.
- **Refine the log categories.** The user said "we can refine the log categories later" (food/weight/workout options, rough-size values, workout detail).
- Pending small decisions the user hasn't answered:
  - Is ~1,300 kcal (5,500 kJ) right for "A lot, idk"?
  - Should the 3–6 day (Flame) streak half of the TODAY badge get its own colour, given it's mustard like the left half?
- Known gaps:
  - The distance unit setting exists but nothing uses it yet.
  - The widget's midnight-refresh alarm is lost after a force-stop until the next 30-minute `onUpdate`.
- Later ideas from the roadmap: a Baseline Profile for startup speed, and updating the toolchain (AGP 8.7.2, Kotlin 2.1.0 and the Compose BOM from 2024.12 were chosen because they were cached locally).

### How the user likes to work

- Show visual options before committing to a direction (e.g. the 3 theme mockups). Use `AskUserQuestion` with previews when a request is genuinely ambiguous.
- They test on the real phone and give feedback from it, so verify every UI change on the S10+ with screenshots before reporting.
- Funny, self-deprecating copy is a feature, not a garnish.
- They make decisions quickly. Record them in this file (see the decisions log).

### Decisions log

- Stack: Kotlin + Jetpack Compose + Room ("standard tools").
- Look: the Diner theme (from 3 mockups), plus 3 extra palettes chosen on first launch. **Late Night (dark) is the default** (`AppTheme.Default`, 16 Dec 2026), so the picker starts on it.
- Units: kg, **kcal**, cm, km by default (16 Dec 2026: the user switched the default from kJ to kcal), switchable in Settings. Rough figures are shown rounded to tidy kcal; storage is still kJ.
- Trophies: metal = how many kinds logged, **separate stickers** = which kinds. The user tried attachments drawn on the trophy, asked for them to be clearer, then chose stickers.
- Today: **one combined TODAY badge** (trophy + streak), not two badges. Copy escalates per kind: "Better than nothing" → "Even better than nothing" → "Better than most!".
- Food: **never missing energy**. Rough guesses always store an estimate.
- Misclicks: fix them in History (tap to edit, swipe to delete, Undo everywhere). Missed days can be backfilled. Editing can move an entry's day/time (15-min steps, not past today); the meal slot isn't changed automatically.
- Rough-guess examples: Small "A banana or a flat white", Medium "2 eggs on toast and an OJ", Large "Burger, chips and a soft drink", A lot "Half a pizza, a beer, regrets" (`RoughSize.example`).
- Usuals (chosen from 3 mockups): **Recent | ★ Favourites tabs** over rows with a ☆ each. A food row **logs in one tap**; a workout row **fills in the form** (name + duration) so it can be tweaked. Starring also works in History's edit sheet. Favourites are snapshots, matched by name (trimmed, case-insensitive), A to Z. Only *named* meals (with a note) can be recent or starred.
- Energy estimate (`data/EnergyEstimate.kt`): Mifflin-St Jeor resting burn × activity factor + goal adjustment (snapped to the stepper grid in the UI), **never below resting burn or 1,200 kcal**. Weight = latest weigh-in. It's only *suggested* ("Use this" in Settings › Daily energy target); the stepper still works. Sex is Female or Male only (the user removed "Rather not say"). Age comes from the year born.
- Goals (`EnergyGoal`, kcal/day): Lose weight −500, Lose a little −250, Tone up −150, Maintain 0, Just eat better 0, Fuel my training +150, Build muscle +250, Gain weight +500. Floor: resting burn or 1,200 kcal. Activity (`ActivityLevel`): 1.2 / 1.375 / 1.55 / 1.725 / 1.9 ("Full send").
- Workouts and energy (`data/WorkoutBurn.kt`): burn = (MET − 1) × latest weight × hours (MET by keyword in the name, default 5; no duration = 30 min). The activity level already budgets "usual" exercise (resting × (factor − 1.2)), so a day's workouts **only ever add** what goes beyond that, rounded to 50 kcal ("Only ever add" chosen over "Replace exactly", so logging never lowers the target). No complete profile or no weigh-in = no top-up. Today shows a green "Workout +400" line; rough figures use `formatApproxEnergy` (50 kJ / 10 kcal).
- Workout catalogue: energy from the **2024 Adult Compendium** (pacompendium.com, verified). Weight training is rated by style: machines/isolation 02054 (3.5), squat/hinge 02052 (5.0), heavy barbell press/row 02050 (6.0), kettlebell swings 02058 (9.8). Golf walked uses 15285 "walking, pulling clubs" (4.5; carrying is 4.3): 18 holes 255 min, 9 holes 125 min. Time for sets = sets × (reps × tempo + rest); holds store seconds in `reps`. Dumbbell weights are per dumbbell. The picker is an **accordion** (user found chips too noisy): category rows with counts, one open at a time, exercises one per line under group headings (`WorkoutCatalog.grouped`: Legs/Chest/Back/Shoulders/Arms/Upper body/Core/Full body; Running & walking/Cycling/Machines/Swimming/Classes; Golf/Racquet/Team/Outdoors/Mind & body) with their default and a ☆ on the right (starring from the list saves your latest numbers for it if it's recent, else its defaults). Picking folds it into a "Bench press · Change" card; renaming makes it a custom workout. Never change an exercise id (they're stored).
- Profile nudge: one card on Today ("Want a target that fits you?", Sure / Nah, I'm good), only once something has been logged and the profile is incomplete; either answer dismisses it for good.
- Widget and reminder: no new dependencies (RemoteViews + AlarmManager, inexact alarms only). Reminder is off by default, at most one a day, only if nothing is logged, and never threatens the streak.

## Product principles

These decide every feature and UI question. If a change would break one, flag it before building.

1. **Logging must never feel like a chore.** Any entry should take a few taps. Rough guesses are one tap.
2. **Rough data counts, but energy is never missing.** A food entry can be a rough guess ("A lot, idk"), but it always stores an *estimated* energy so the tracker's totals stay meaningful. Partial logs are first-class data, not errors.
3. **Participation trophies.** Logging *anything* on a day earns that day's trophy 🏆. More kinds logged earns a better metal. Trophies sit on a "trophy shelf", and consecutive days make a streak. Don't attach trophies to hitting targets.
4. **No guilt.** No red warnings, shaming copy or "you failed" states. Going over the energy target is shown neutrally ("1,150 kcal over", in ink, not red).
5. **Tone: warm and self-deprecating.** Example copy: "Better than nothing", "Participation: excellent.", "The couch is winning. For now." The weight chart's title is "Weigh Better Than Nothing".

## Units and locale

- **Defaults:** kilograms (kg) for weight, **kilocalories (kcal)** for food energy, centimetres (cm) for height, kilometres (km) for distance. (`UnitPreferences.Default`; it was kJ until 16 Dec 2026. A saved unit choice wins over the default.)
- **Dates:** day before month, e.g. "Tue 15 Dec". Times like "12:30 pm". Weeks start on **Monday**.
- **Settings let the user switch:** weight kg ↔ lb, energy kJ ↔ kcal, height cm ↔ ft/in, distance km ↔ mi.
- **Storage:** always store canonical metric values (kg, **kJ**, cm, km) and convert only when displaying or reading input, so switching units never rewrites data. 1 kcal = 4.184 kJ; 1 kg = 2.20462 lb.
- **UI copy:** say "Energy" rather than "Calories" in labels. Casual Aussie words are welcome ("Brekkie").
- The default energy target is **2,000 kcal** (`DEFAULT_ENERGY_TARGET_KJ` = 8,368 kJ), the usual food-label reference. The user's own target on the S10+ is 8,800 kJ (shows as 2,103 kcal) until they step it or tap "Use this".
- Rounding for display: `snapEnergyKj` (stepper/estimate: 100 kJ / 25 kcal), `formatRoughEnergy` (rough guesses: 100 kJ / 50 kcal), `formatApproxEnergy` (burn, maintenance: 50 kJ / 10 kcal).

## Tech stack

- Kotlin, Jetpack Compose (Material 3 as a base, heavily re-themed), a single-activity app with Compose Navigation.
- **Room** (with KSP) stores log entries, and **DataStore Preferences** stores settings (units, energy target, theme). Manual DI: `BtnApplication` owns an `AppContainer`. ViewModels use `viewModelFactory` and read the container from `APPLICATION_KEY`.
- Offline-first, with all data on the device. No accounts and no backend.
- Versions live in `gradle/libs.versions.toml`: AGP 8.7.2, Kotlin 2.1.0, KSP 2.1.0-1.0.29, Room 2.6.1 (+ room-testing), Gradle 8.10.2, Compose BOM 2024.12.01, compileSdk/targetSdk 35, **minSdk 26**.
- Package and applicationId: `com.shaawing.betterthannothing` (debug adds `.debug`).

## Project layout

```
app/src/main/java/com/shaawing/betterthannothing/
  MainActivity.kt, BtnApplication.kt
  data/
    db/Entities.kt         FoodEntry / WeightEntry / WorkoutEntry / Favourite, MealSlot, RoughSize
    db/BtnDatabase.kt      DAO, converters, DB (v4) + MIGRATION_1_2…MIGRATION_3_4
    settings/              SettingsRepository (DataStore): units, energy target, theme, reminder, profile
    AppContainer.kt        manual DI + currentDateFlow()
    LogRepository.kt       log/update/delete/restore, observe windows/today/logged days, sample data
    Models.kt              TodaySummary, ProgressSummary, DayLog, LogKind…
    Summaries.kt           pure builders for Today/Progress (unit-tested)
    History.kt             LogEntry (sealed), HistoryDay, buildHistory()
    WorkoutCatalog.kt      Exercise, ExerciseCategory/Kind, WorkoutCatalog (89, Compendium-sourced), WorkoutLog
    WorkoutBurn.kt         MET burn (catalogue or name match), workout top-up
    EnergyEstimate.kt      Profile, Sex, ActivityLevel, EnergyGoal, estimateEnergy() (unit-tested)
    Usuals.kt              Usuals, RecentMeal/RecentWorkout, recent de-dupe, favourite mapping (unit-tested)
    Rewards.kt             streaks, StreakTier, TrophyMetal, all reward/badge copy
    SampleData.kt          two weeks of sample logs (Developer tools, previews)
  ui/
    BtnApp.kt              BtnRoot (theme + first-launch picker), Scaffold, NavHost, bottom bar,
                           snackbars, celebration overlay host, sheet wiring
    ViewModels.kt          Today / Progress / History / Settings / App ViewModels
    theme/                 Color.kt (4 palettes), Theme.kt (AppTheme, Diner.colors/type), Type.kt,
                           ThemePicker.kt
    components/            DinerComponents (cards, buttons, chips, text field, TodayBadge…),
                           Trophies (drawTrophy, LoggedTrophy, KindSticker, TrophyShelf), Streak,
                           EnergyPlate, Charts, Motion (rememberReduceMotion)
    today/                 TodayScreen, NothingYetCard
    log/QuickLogSheet.kt   log + edit sheet for all three kinds
    history/HistoryScreen.kt
    progress/ProgressScreen.kt
    settings/SettingsScreen.kt
    reward/CelebrationOverlay.kt
  units/                   Units (enums, conversions), Format (AU formatting), Parse (input parsing)
  widget/                  QuickLogIntent (shared deep-link contract), QuickLogWidgetProvider, WidgetStatus
  reminder/                ReminderLogic (pure), ReminderScheduler, ReminderReceiver(+Boot), ReminderNotifier
app/schemas/               exported Room schemas (committed; also androidTest assets)
app/src/main/res/font/     fraunces_extrabold.ttf, dm_sans_{regular,medium,bold}.ttf (OFL licences in third_party/fonts/)
```

- Use theme tokens and shared components. Don't hard-code colours or radii in screens.
- Icons are vector drawables in `res/drawable/ic_*.xml`: 24-unit grid, 2dp round stroke, tinted at runtime.
- Strings are hard-coded in Kotlin. It's an English-only personal app.
- **Fonts are static instances**, not variable fonts. On the real device, a variable resource font ignored its weight setting. To add a weight, cut it from the Google Fonts variable file with fontTools, e.g. `fonttools varLib.instancer DMSans[opsz,wght].ttf wght=600 opsz=14 -o dm_sans_semibold.ttf`. Fraunces uses `wght=800 opsz=28 SOFT=drop WONK=drop`.
- **Design for 360dp-wide screens.** The user's S10+ runs at 360dp, narrower than the 390dp mockups.

## Data model

- Tables `food_entries`, `weight_entries` and `workout_entries`. Each row has `day` (local date, indexed) and `loggedAt` (Instant).
- Table `favourites` (v3): a snapshot per starred meal/workout, unique on (`kind`, `key` = lowercased trimmed name); re-starring replaces it. `kind` stores the `LogKind` **name**, so never rename a `LogKind` constant either.
- Units are canonical: kJ, kg and minutes. **Every food entry has energy.** `RoughSize` Small ~600 / Medium ~2,500 / Large ~4,000 / "A lot, idk" ~5,500 kJ (`UNKNOWN`) stores its estimate with `isEstimate = true`. `FoodEntry.energyKj` is still a nullable column for old data, but nothing writes null any more.
- `MealSlot` is picked automatically from the time of day, and has a `typicalTime` used for backfills. Enums are stored by **name**: labels and numbers can change, but **never rename an enum constant** without a migration.
- **Any entity change needs a DB version bump and a migration**, because real user data must never be wiped. Schemas are exported to `app/schemas/` and committed. Every migration gets a case in `MigrationTest` (on-device, `room-testing`). A new version's JSON is generated on the *first* build, so build once before running a new migration test.
  - **v1 → v2** (`MIGRATION_1_2`, data only): old null-energy food entries became "A lot, idk" estimates (5,500 kJ, frozen in the SQL on purpose).
  - **v2 → v3** (`MIGRATION_2_3`): adds the `favourites` table and its unique index (SQL copied from the exported 3.json).
  - **v3 → v4** (`MIGRATION_3_4`): `workout_entries` and `favourites` gain nullable `exerciseId`, `sets`, `reps`, `loadKg`.
- Streaks: `streakAsOf()` counts consecutive logged days over the full history (400-day lookback). An unlogged *today* doesn't break the streak, because the day isn't over.
- Logging against a date (`LogRepository.logX(…, day = …)`): today means "now". A past day gets a sensible time (food uses its meal's `typicalTime`, so Brekkie 8:00, Lunch 12:30, Snacks 15:00, Dinner 18:30; weigh-in 7:30; workout 17:30).

## Building and running

- JVM tests: `./gradlew testDebugUnitTest` (units, formatting, summaries, rewards, history).
- On-device tests: `./gradlew connectedDebugAndroidTest` (Room in-memory, plus migrations). Debug builds use applicationId suffix **`.debug`** (label "BTN Debug"), so these tests install and uninstall a separate app and **never touch the real app's data**. Keep it that way.
- If a Gradle run fails partway (e.g. on a test), `assembleRelease` may not have run. Rebuild before installing, or you'll install a stale APK.
- **Test on the user's real phone**, a Samsung Galaxy S10+ (SM-G975F, Android 12 / API 31), connected over USB with adb.
- Install a **release** build to judge the app (Compose debug builds are much slower): `./gradlew assembleRelease && adb install -r app/build/outputs/apk/release/app-release.apk`. Release builds are minified and signed with the debug key, which is fine for sideloading. Installing over the existing app keeps its data and runs any DB migrations.
- Launch: `adb shell am start -n com.shaawing.betterthannothing/.MainActivity`
- Screenshot: `adb exec-out screencap -p > shot.png` (720×1520). Downscale or crop with PIL before viewing. If the phone is locked, ask the user to unlock it; never try to unlock it yourself.
- "Stay awake while charging" is on (`adb shell svc power stayon usb`; turn it off with `stayon false`).
- Tap coordinates use the 720×1520 px override resolution: Today tab (136,1350), History (360,1350), Progress (584,1350), settings icon (632,142) when Today is scrolled to the top. Tabs keep their scroll position. Avoid BACK on Today, because it closes the app.
- Snackbars last about 4s. To test Undo, tap it within about 1s in the same command, or a late tap lands on whatever is underneath. **The phone holds the user's own entries: undo or clean up anything you log while testing.**
- Frame timing: `adb shell dumpsys gfxinfo com.shaawing.betterthannothing reset`, use the app, then `... gfxinfo com.shaawing.betterthannothing`. **Don't take screenshots while measuring**, because they tank the frame rate. Baselines: tab switches and scrolling, median 9ms, about 3% janky. Celebration: 1 janky frame out of 181.

## Performance rules

- **No blur, no glow, no `RenderEffect`.** "Shadows" are **solid offset shapes** drawn behind (`Modifier.hardShadow`), so they cost about the same as a border.
- Draw charts, rings, trophies, flames and illustrations with Compose `Canvas` or vector drawables, never bitmaps. Animate only transforms and alpha.
- Respect the system "remove animations" setting via `rememberReduceMotion()`.
- **Bundle the fonts** as resources.
- Use `LazyColumn` with stable keys for growing lists (History).

## Visual design

Reference mockups: https://claude.ai/artifact/9bUvdPFf8dDYuVgBxmoUsu (the **Diner** row was chosen; the Sticker Book and Night Shift rows were rejected). It's a cozy retro diner look: cream paper, ketchup and mustard, chunky serif numbers, thick ink outlines, solid drop shadows.

### Colours and themes

There are four themes (`ui/theme/Color.kt`, `AppTheme` in `Theme.kt`): **Diner** (the default), **Late Night** (dark), **Milkshake** (strawberry/banana/pistachio) and **Seaside** (sand/navy/coral). They're picked on **first launch** (`ThemePickerScreen`, shown while `UserSettings.themeName` is null) and can be changed in Settings › Theme. Stored by enum name, so never rename an `AppTheme` constant.

**Always use theme tokens; never hard-code hex in screens.** Token names come from Diner but are *roles*: in Milkshake "ketchup" is raspberry.

| Token | Diner | Role |
|---|---|---|
| `background` / `surface` / `surfaceAlt` | `#FBF3E4` / `#FFFDF8` / `#F3E6CF` | Screen, cards, plate fill and stat tiles |
| `track` | `#EAD9BD` | Ring tracks, chart gridlines, row dividers |
| `ink` | `#2B1D14` | Main text and **outlines** (cream in Late Night) |
| `textMuted` / `textBodyMuted` | `#7A6555` / `#5C4A3D` | Labels / longer muted copy |
| `ketchup` / `ketchupStrong` / `onKetchup` | `#D6452F` / `#C23B26` / `#FFF8EC` | Graphics / buttons and accent text (4.5:1) / text on it |
| `ketchupWash` | `#F6D9CF` | Chart fill |
| `mustard`, `mint` | `#E9A92B`, `#8CC5A8` | Trophies, badges, nav pill; workout button |
| **`onAccent`** | `#2B1D14` | Text/icons on mustard or mint. **Dark in every theme**, so don't use `ink` on mustard |
| `mintStrong` | `#2F6B52` | Positive trend text, sparklines |
| `wood`, `dashed` | `#B9773E`, `#B79F86` | Shelf plank; dashed outlines and missed trophies |
| **`shadow`** | `#2B1D14` | Solid offset shadows (near-black in Late Night) |
| **`navBackground`** / `navInactive` / `onNavSelected` | `#2B1D14` / `#D9C8B4` / `#FBF3E4` | Bottom bar and snackbars |
| **`scrim`** / `onScrim` | `#2B1D14` / `#FBF3E4` | Celebration backdrop and text |
| `isDark` | false | Status-bar icons, Material dark scheme |

- `BetterThanNothingTheme(theme)` sets the status-bar icons. Each screen calls `SystemNavBarIcons(darkBehind)` for the nav-bar icons: true when our dark bottom bar is behind them, false on Settings and the picker.
- Fixed colours in every theme: trophy metals (bronze `#CD8A4E`, silver `#C7CDD6`, gold `#EDB33C`), the cream (`#FFF8EC`) trophy star/shine, flame core and couch pillow.

### Typography

- **Fraunces** ExtraBold for screen titles, big numbers and card headings. **DM Sans** 400/500/700 for everything else.
- Screen title 34sp/40. Hero numbers 24–30sp (21sp for 5+ character plate totals). Section heading 18–20sp. Body 13–14sp. Labels 11–12sp **bold uppercase, letter-spacing 0.08em**.

### Shapes

- 2dp `ink` outlines. Solid shadow offset 4dp (3dp on buttons), no blur. Radii: large cards 24, small cards 20, buttons 18, pills fully rounded. Screen padding 20dp, section gaps 16dp. Touch targets at least 48dp.
- Bottom nav: a `navBackground` bar with 24dp top corners, 76dp tall, tabs **Today / History / Progress**, and a mustard pill behind the active icon.
- Shared components: `DinerCard` (optional `onClick`), `ShadowButton` (the base for all buttons, sinks when pressed), `DinerButton`, `QuickLogButton`, `DinerChip`, `DinerSegmented`, `DinerTextField`, `DinerLabel`, `DinerPill`, `DashedHintCard`, `StatTile`.

## Screens and features

- **Today:** date and title (settings icon top right). Then the **TODAY badge**, once anything is logged (see Rewards), or a faded at-risk streak badge. Then the **energy plate card** (per-meal breakdown; replaced by the napping-trophy `NothingYetCard` until something is logged today), weight and workout cards with a sparkline, three quick-log buttons (Food = ketchup, Weight = mustard, Workout = mint), and a dashed hint card. Taps (user's call, 16 Dec 2026): the **energy card → "Today's food"** page (plate, Log food button, entries by meal, tap to edit), the **workout card → "Today's workouts"** page (count, minutes, burn, top-up line, Log workout button, entries, tap to edit), the **weight card → Progress** scrolled to the chart (it has a **Log weight** button), and the **TODAY badge → Progress** scrolled to the trophy shelf (`ProgressFocus`). Fixing misclicks on other days stays in History.
- **Quick-log sheet** (`QuickLogSheet`, a ModalBottomSheet):
  - **Food:** meal chips (auto-picked by time), four *one-tap* rough guesses (Small / Medium / Large / "A lot, idk", the last highlighted as the no-effort option), or a typed number plus an optional note. Every option records energy. Each guess shows `RoughSize.example`. A note typed before tapping a guess is saved with it, and named meals appear under **Recent | ★ Favourites** (`UsualsSection`, from `observeUsuals()`); a tap logs it again on the selected meal chip.
  - **Weight:** pre-filled with the last weigh-in, ±0.1 steppers.
  - **Workout:** **Recent | ★ Favourites** rows (a tap fills in everything), **Pick an exercise** (category chips → exercise chips), a name field (custom), then Sets/Reps/Weight steppers (`DinerStepper`; 2.5 kg / 5 lb, 0 = Bodyweight), Sets/Seconds for holds, or duration chips for timed/custom, and a live "About 120 kcal · ~15 min" line. A blank name logs as "Workout". Text helpers in `ui/log/WorkoutText.kt`.
  - The usuals tab last used is remembered per kind for the app session. The section hides until there's something to show, and in edit mode.
  - Every save buzzes, closes the sheet and offers **Undo**. Typed values are validated (`ENERGY_ENTRY_RANGE_KJ`, `WEIGHT_ENTRY_RANGE_KG`) with a gentle inline message.
  - The same sheet does **edit mode** (`editing = entry` + `EditActions`: prefilled, "When" date/time steppers, Save, "Delete this entry") and **backfill mode** (`forDateLabel`: a "For Mon 14 Dec" pill).
  - Saves from Today run in `viewModelScope`, and results come back as one-shot `LoggedEvent`s over a Channel.
- **History** (`HistoryScreen`, `HistoryViewModel`): every day from today back to the earliest entry (at least 7; max window 90 days), newest first. Each day header has a mini `LoggedTrophy` (dashed if missed, pending if today), "Today" / "Yesterday" / "Mon 14 Dec", count and metal, energy total, and a **+** (a menu of Food/Weight/Workout to backfill that day). Each row shows the kind's sticker, title, detail and time.
  - **Tap a row to edit.** **Swipe left to delete** (also an accessibility action). Undo re-inserts the exact entity (same id) via `LogRepository.restore()`.
  - Backfills earn that day's trophy and can repair a streak (on purpose). They get a snackbar with Undo and no celebration.
  - `LogEntry` (sealed) wraps the Room entities. Use `entry.key` for keys, because ids are only unique per table.
- **Today's food / Today's workouts** (`ui/today/TodayDetailScreens.kt`, routes `today/food` and `today/workouts`): pages on top of Today with a back arrow and no bottom bar (`PageRoutes`, like Settings). They read `HistoryViewModel` (today's entries) and share `EditEntrySheet` with History. Any page can log for today via `TodayLogSheetHost` (its own TodayViewModel, celebrations and Undo included); keep it composed for the whole page so the save's event isn't missed.
- **Weight history** (`ui/progress/WeightHistoryScreen.kt`, route `progress/weight`, `WeightHistoryViewModel`): opened by tapping Progress' weight card ("All time ›"). Every weigh-in since the first: 1M / 3M / 6M / 1Y / **All** (default) ranges (`weightRangeView`, never before the first weigh-in), a time-true chart (`WeightHistoryChart`: x by date, tap/drag to read a day), Lowest / Highest / Logged tiles, Log weight, and the full list (LazyColumn, newest first, change vs previous shown neutrally; tap to edit via `EditEntrySheet`).
- **Progress:** the "Weigh Better Than Nothing" chart (with a Log weight button; tap the card for Weight history), the trophy shelf (2 rows of 7, `StreakBadge` in the header) with a "Trophy key" card, and average energy and workout-count tiles.
- **Deep link:** `QuickLogIntent.open(context, kind)` (extra `com.shaawing.betterthannothing.QUICK_LOG` = `LogKind` name) opens Today with that sheet. `MainActivity` is `singleTop`. Used by the widget and the reminder's Food/Weight/Workout actions. Test it with `adb shell am start -n com.shaawing.betterthannothing/.MainActivity --es com.shaawing.betterthannothing.QUICK_LOG Weight`.
- **Widget:** 4×1 (resizable); status from `buildWidgetStatus()`, re-tinted to the chosen theme on API 31+. Refreshed by an app-scope collector in `BtnApplication`, `onUpdate` (30 min), and an inexact alarm just after midnight.
- **Settings:** an **About you** card (height typed in cm or ft+in per the unit setting, year born, sex/activity/goal chips; saves as you go), a daily energy target stepper (100 kJ / 25 kcal) with **Your estimate** and **Use this**, a theme grid, a **Reminder** card (`DinerSwitch`, 30-min time stepper, default 7:30 pm), unit pickers, "Reset to defaults", and the **Developer** card: fill sample data, "Sample data, today empty", celebration previews (day 1/4/7/30/100, Silver, Gold), a streak tier showcase, a test reminder, and delete all data (with a confirm). **Debug builds only** (`BuildConfig.DEBUG`).

## Rewards

(`data/Rewards.kt`, `ui/reward/CelebrationOverlay.kt`, `ui/components/Trophies.kt`, `ui/components/Streak.kt`)

- **First log of the day:** a full-screen celebration over everything, about 2.6s long and tappable to dismiss. A near-solid scrim, a turning mustard sunburst, the trophy dropping in on a spring, confetti (more at higher streak tiers), a CONFIRM haptic, the title and a random self-deprecating quip, and the streak badge at 1.3×. The Undo snackbar follows after it closes.
- **Milestones** (3, 7, 14, 30, 50, 100, 200, 365): a star on the cup and their own copy ("A whole week. Who even are you?").
- **Trophy upgrades:** logging a *new kind* later the same day replays the celebration with `upgradeCopy()` ("Silver trophy! Ate and moved. Look at you.", "Gold trophy! … The full set."), and the new sticker pops on.
- **A day's trophy** (`LoggedTrophy`): **metal = how many kinds** were logged (bronze 1, silver 2, gold 3; `TrophyMetal`). **Stickers in front of the base = which kinds** (`KindSticker`: the same icon and colour as each log button). The user chose separate stickers over attachments drawn on the trophy, so don't fold them back in. Sizes: shelf 34dp trophy and 13dp stickers (three must fit a 1/7 cell at 360dp), key 44/18, History header 28/12, TODAY badge 30/14, celebration 150/46. Styles: Earned, Milestone, Missed (dashed tan), Pending (dashed mustard, pulsing). `TrophyIcon` with empty `kinds` is the classic mustard trophy (launcher icon, picker previews, couch).
- `drawTrophy` colours: `outline` (default `onAccent`, dark in every theme) edges the metal. `lines` draws the free-standing handles and must contrast with what's *behind*: `ink` on pages, `onScrim` in the celebration, `onAccent` on mustard.
- **TODAY badge** (`TodayBadge(kinds, streak)`): a full-width "ticket" with a solid shadow. The mustard half has today's trophy, a **"TODAY · 2 OF 3"** label, and `todayBadgeLine()`: 1 "Better than nothing", 2 "Even better than nothing", 3 "Better than most!" (it crossfades on change). An ink divider leads to `StreakBadge(embedded = true)`. It pops in on the first log and wiggles on every log.
- **StreakBadge:** "**4**-day streak" (big Fraunces number, one text run). It escalates by `StreakTier`: Spark 1–2, Flame 3–6, Blaze 7–13 (ketchup + sparkle), Bonfire 14–29 (dark, double flame, flicker), Inferno 30–99 (plus a spinning sunburst), Legend 100+ (gold, everything). It bounces when the streak grows and fades (`atRisk`) while today is unlogged.
- **Nothing logged today:** `NothingYetCard`, a trophy asleep on a diner couch with drifting z's. Copy comes from `nothingYetCopy()`, stable per day, and mentions the streak when it's 2 or more.
- **Shelf:** trophies wobble on their base when tapped, and today's trophy sparkles.

## Repo and workflow

- Remote: `git@github.com:Shaawing/better-than-nothing.git` (SSH). `gh` isn't installed.
- Default branch is `main`. Work happens on feature branches. Only commit or push when the user asks.
- Keep this file up to date when a decision changes, especially **Current status** and the **decisions log**.
