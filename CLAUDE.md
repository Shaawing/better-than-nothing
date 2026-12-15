# Better Than Nothing

A personal Android fitness tracker for logging energy intake, body weight and workouts. It's built for one user (the repo owner), not for the Play Store. The repo is licensed GPLv3.

## Product principles

These decide every feature and UI question. If a change would break one, flag it before building.

1. **Logging must never feel like a chore.** Any entry should take a few taps. Every field is optional except the bare minimum (e.g. a number).
2. **Rough data counts.** Accept vague entries: a food entry can be just "ate a lot, idk" with no number. Partial logs are first-class data, not errors.
3. **Participation trophies.** Logging *anything* on a day earns that day's trophy 🏆. Trophies sit on a "trophy shelf", and consecutive days make a streak. Don't attach trophies to hitting targets.
4. **No guilt.** No red warnings, shaming copy or "you failed" states. Going over the energy target is shown neutrally.
5. **Tone: warm and self-deprecating.** Example copy: "Better than nothing ✓", "Participation: excellent.", "Rough guesses count." The weight screen's title is "Weigh Better Than Nothing".

## Units and locale: Australian by default

- **Defaults:** kilograms (kg) for weight, **kilojoules (kJ)** for food energy, centimetres (cm) for height, kilometres (km) for distance, millilitres (mL) for volume.
- **Dates:** day before month, e.g. "Tue 15 Dec" or "15/12/2026". Weeks start on **Monday**.
- **Settings let the user switch:** weight kg ↔ lb (and optionally st), energy kJ ↔ kcal, height cm ↔ ft/in, distance km ↔ mi.
- **Storage:** always store canonical metric values (kg, kJ, cm, km) and convert only when displaying or reading input, so switching units never rewrites data. 1 kcal = 4.184 kJ; 1 kg = 2.20462 lb.
- **UI copy:** say "Energy" rather than "Calories" in labels, and show whichever unit is selected. Casual Aussie words are welcome ("Brekkie").

## Tech stack (confirmed)

- Kotlin, Jetpack Compose (Material 3 as a base, heavily re-themed), a single-activity app with Compose Navigation.
- **Room** (with KSP) stores log entries, and **DataStore Preferences** stores settings (units, daily energy target). Manual DI: `BtnApplication` owns an `AppContainer`. ViewModels use `viewModelFactory` and read the container from `APPLICATION_KEY`.
- Offline-first, with all data on the device. No accounts and no backend.
- Versions live in `gradle/libs.versions.toml`: AGP 8.7.2, Kotlin 2.1.0, KSP 2.1.0-1.0.29, Room 2.6.1, Gradle 8.10.2, Compose BOM 2024.12.01, compileSdk/targetSdk 35, **minSdk 26**.

## Data model

- Tables `food_entries`, `weight_entries` and `workout_entries` (see `data/db/Entities.kt`). Each row has `day` (local date, indexed) and `loggedAt` (Instant).
- Units are canonical: kJ, kg and minutes. `FoodEntry.energyKj` is **nullable**: an unknown "ate a lot, idk" entry still counts as a log. Rough-size guesses store an estimate with `isEstimate = true`.
- `MealSlot` is picked automatically from the time of day. Enums are stored by name, so **never rename an enum constant without a migration**.
- The schema JSON is exported to `app/schemas/` and committed. **Any entity change needs a version bump and a migration**, because real user data must never be wiped.
- Screen summaries come from pure functions in `data/Summaries.kt` (unit-tested). Streaks don't break until a day is over: an unlogged *today* is skipped.
- The default energy target is 8,700 kJ, the AU food-label reference.
- Settings › Developer has "Fill with sample data" and "Delete all data", for testing until the logging flows exist.
- Package and applicationId: `com.shaawing.betterthannothing`.

## Project layout

```
app/src/main/java/com/shaawing/betterthannothing/
  MainActivity.kt          edge-to-edge setup + setContent
  ui/BtnApp.kt             Scaffold, NavHost, Diner bottom bar, unit-preference state
  ui/theme/                DinerColors, DinerTypography, DinerDimens; access via Diner.colors / Diner.type
  ui/components/           DinerCard, DinerLabel, DinerPill, QuickLogButton, DinerSegmented,
                           DashedHintCard, StatTile, EnergyPlate, TrophyIcon/TrophyShelf, WeightChart, Sparkline
  ui/today|progress|history|settings/   one screen each
  data/                    Models.kt (kJ/kg canonical), SampleData.kt (mock data until Room exists)
  units/                   Units.kt (enums + conversions), Format.kt (AU-locale formatting)
app/src/main/res/font/     fraunces_extrabold.ttf, dm_sans_{regular,medium,bold}.ttf (OFL licences in third_party/fonts/)
```

- **Fonts are static instances**, not variable fonts. On a real device, a variable resource font ignored its weight setting and rendered every weight the same. To add a weight, cut it from the Google Fonts variable file with fontTools, e.g. `fonttools varLib.instancer DMSans[opsz,wght].ttf wght=600 opsz=14 -o dm_sans_semibold.ttf`. Fraunces uses `wght=800 opsz=28 SOFT=drop WONK=drop`.
- **Design for 360dp-wide screens.** The user's S10+ runs at 360dp, which is narrower than the 390dp mockups. The "2,340 left" text had to be split into two lines to fit.

- Use the `Diner` theme tokens and shared components. Don't hard-code colours or radii in screens.
- Icons are vector drawables in `res/drawable/ic_*.xml`: 24-unit grid, 2dp round stroke, tinted at runtime.
- Strings are hard-coded in Kotlin for now. It's an English-only personal app.

## Building and running

- JVM tests: `./gradlew testDebugUnitTest` (units, formatting, summaries).
- On-device tests: `./gradlew connectedDebugAndroidTest` (Room, in-memory). Debug builds use applicationId suffix **`.debug`** (label "BTN Debug"), so these tests install and uninstall a separate app and **never touch the real app's data**. Keep it that way.
- **Test on the user's real phone**, a Samsung Galaxy S10+ (SM-G975F, Android 12 / API 31), connected over USB with adb.
- To judge smoothness, install a **release** build, since Compose debug builds are much slower: `./gradlew assembleRelease && adb install -r app/build/outputs/apk/release/app-release.apk`. Release builds are minified and signed with the debug key, which is fine for sideloading.
- Launch: `adb shell am start -n com.shaawing.betterthannothing/.MainActivity`
- Screenshot: `adb exec-out screencap -p > shot.png`. If the phone is locked, ask the user to unlock it; never try to unlock it yourself.
- "Stay awake while charging" is on (`adb shell svc power stayon usb`; turn it off with `stayon false`).
- Tap coordinates use the 720×1520 px override resolution: Today tab (136,1350), History (360,1350), Progress (584,1350). Tabs keep their scroll position, so scroll to the top before tapping header buttons. Avoid pressing BACK on Today, because it closes the app.
- Frame timing: `adb shell dumpsys gfxinfo com.shaawing.betterthannothing reset`, use the app, then `... gfxinfo com.shaawing.betterthannothing`. First baseline (release build, tab switches and scrolling): 50th percentile 9ms, 90th 16ms, about 3% janky frames.

## Performance rules

The goal is to feel smooth without giving up the look.

- **No blur, no glow, no `RenderEffect`.** The design's "shadows" are **solid offset shapes** (e.g. ink-coloured, offset 4dp down) drawn as a second shape behind the card, so they cost about the same as a border.
- Draw charts, rings and trophies with Compose `Canvas` or vector drawables, never bitmaps.
- **Bundle the fonts** as resources rather than using downloadable fonts, so first paint never waits on the network.
- Use `LazyColumn` for any list that can grow (history), stable keys, and `remember`/`derivedStateOf` to avoid recompositions.
- Add a Baseline Profile once the main screens exist.

## Visual design: the "Diner" theme

Reference mockups are on the design canvas https://claude.ai/artifact/9bUvdPFf8dDYuVgBxmoUsu (the **Diner** row is the chosen theme; the Sticker Book and Night Shift rows were rejected alternatives). It's a cozy retro diner look: cream paper, ketchup and mustard, chunky serif numbers, thick ink outlines.

### Colours

| Token | Hex | Use |
|---|---|---|
| `background` | `#FBF3E4` | Screen background (cream) |
| `surface` | `#FFFDF8` | Cards |
| `surfaceAlt` | `#F3E6CF` | Plate fill, secondary stat tiles |
| `track` | `#EAD9BD` | Ring and progress tracks, chart gridlines (dashed) |
| `ink` | `#2B1D14` | Text, outlines, solid shadows, bottom nav background |
| `textMuted` | `#7A6555` | Labels and secondary text |
| `textBodyMuted` | `#5C4A3D` | Longer muted copy (hints, captions) |
| `ketchup` | `#D6452F` | Graphic strokes (energy ring) |
| `ketchupStrong` | `#C23B26` | Primary button fill, accent text, chart line (passes 4.5:1 on cream) |
| `onKetchup` | `#FFF8EC` | Text and icons on ketchup |
| `mustard` | `#E9A92B` | Trophies, badges, active nav pill (use ink text on it) |
| `mint` | `#8CC5A8` | Workout button fill (ink text) |
| `mintStrong` | `#2F6B52` | Positive trend text, sparklines |
| `wood` | `#B9773E` | Trophy shelf plank |
| `dashed` | `#B79F86` | Dashed hint borders, un-earned trophy outlines |
| `navInactive` | `#D9C8B4` | Inactive bottom-nav labels on ink |

Dark mode isn't designed yet. It's an open question, so don't invent one without asking.

### Typography

- **Fraunces** (variable serif, weight 800) for screen titles, big numbers and card headings.
- **DM Sans** (400/500/700) for everything else.
- Screen title 34sp/40. Hero numbers 24–30sp. Section heading 18–20sp. Body 13–14sp. Labels 11–12sp **bold uppercase, letter-spacing 0.08em**.

### Shapes and components

- **Outlines:** 2dp `ink` border on cards, buttons, badges and the trophy shelf.
- **Solid shadow:** offset `0, 4dp` (3dp on buttons), `ink`, no blur.
- **Corner radii:** large cards 24dp, small cards 20dp, buttons 18dp, stat tiles 18dp, badges/pills fully rounded.
- **Screen padding:** 20dp horizontal, 24dp top. Card padding 16–20dp. Vertical gaps between sections 16dp.
- **Bottom nav:** ink bar with 24dp top corners, 76dp tall, three tabs (**Today / History / Progress**). The active tab has a mustard pill behind its icon.
- **Touch targets:** at least 48dp.
- **Icons:** line icons with a 2dp stroke and round caps and joins.

### Signature graphics

- **Energy "plate":** a circular progress ring (ketchup on a `track` ring) inside a plate (`surfaceAlt` disc with an ink rim). The consumed value and target sit in the centre.
- **Trophy shelf:** rows of 7 trophy icons on a wooden plank, with day initials under them. An earned trophy is a mustard fill with an ink outline. A missed day is a dashed `dashed` outline.
- **Weight chart:** a ketchup line over a pale fill (`#F6D9CF`) with dashed gridlines. The latest point is a mustard dot with an ink outline.
- **Sparklines:** small `mintStrong` trend lines on summary cards.

### Screens so far

- **Today:** date and title, a "Better than nothing" badge (shown once anything is logged), the energy plate card with a per-meal breakdown, weight and workout summary cards, three big quick-log buttons (Food = ketchup, Weight = mustard, Workout = mint), and a dashed hint card.
- **Progress:** the "Weigh Better Than Nothing" chart, the trophy shelf with a streak badge, and average energy and workout-count tiles.
- **Settings** (opened from the sliders icon on Today): a daily energy target stepper (100 kJ or 25 kcal steps), segmented unit pickers (kg|lb, kJ|kcal, cm|ft/in, km|mi), "Reset to Australian defaults", and the Developer card. It was built without a mockup, in the Diner style. All settings persist.
- **History** is a placeholder and isn't designed yet.
- Today and Progress read real stored data and have empty states. Quick-log buttons only show a snackbar so far. The bottom-sheet logging flows are next (`LogRepository.logFood/logWeight/logWorkout` already exist and are tested).

## Repo and workflow

- Remote: `git@github.com:Shaawing/better-than-nothing.git` (SSH). `gh` isn't installed.
- Default branch is `main`. Only commit or push when the user asks.
- Keep this file up to date when a decision changes (stack, design tokens, units, principles).
