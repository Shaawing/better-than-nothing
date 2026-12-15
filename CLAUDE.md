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

### Colours and themes

There are four user-selectable themes (`ui/theme/Color.kt`, `AppTheme` in `Theme.kt`): **Diner** (the default, cream/ketchup/mustard), **Late Night** (dark), **Milkshake** (strawberry/banana/pistachio) and **Seaside** (sand/navy/coral). They're picked on **first launch** in `ThemePickerScreen`, shown while `UserSettings.themeName` is null, and can be changed in Settings › Theme. Stored by enum name, so never rename an `AppTheme` constant.

**Always use theme tokens; never hard-code hex in screens.** Token names come from Diner but are *roles*: in Milkshake "ketchup" is raspberry.

| Token | Diner | Role |
|---|---|---|
| `background` / `surface` / `surfaceAlt` | `#FBF3E4` / `#FFFDF8` / `#F3E6CF` | Screen, cards, plate fill and stat tiles |
| `track` | `#EAD9BD` | Ring tracks, chart gridlines |
| `ink` | `#2B1D14` | Main text and **outlines** (cream in Late Night) |
| `textMuted` / `textBodyMuted` | `#7A6555` / `#5C4A3D` | Labels / longer muted copy |
| `ketchup` / `ketchupStrong` / `onKetchup` | `#D6452F` / `#C23B26` / `#FFF8EC` | Graphics / buttons and accent text (4.5:1) / text on it |
| `ketchupWash` | `#F6D9CF` | Chart fill |
| `mustard`, `mint` | `#E9A92B`, `#8CC5A8` | Trophies, badges, nav pill; workout button |
| **`onAccent`** | `#2B1D14` | Text/icons on mustard or mint. **Dark in every theme**, so don't use `ink` on mustard |
| `mintStrong` | `#2F6B52` | Positive trend text, sparklines |
| `wood`, `dashed` | `#B9773E`, `#B79F86` | Shelf plank; dashed outlines and missed trophies |
| **`shadow`** | `#2B1D14` | Solid offset shadows (near-black in Late Night) |
| **`navBackground`** / `navInactive` / `onNavSelected` | `#2B1D14` / `#D9C8B4` / `#FBF3E4` | Bottom bar and snackbar |
| **`scrim`** / `onScrim` | `#2B1D14` / `#FBF3E4` | Celebration backdrop and text |
| `isDark` | false | Status-bar icons, Material dark scheme |

- `BetterThanNothingTheme(theme)` sets the status-bar icons. Each screen calls `SystemNavBarIcons(darkBehind)` for the nav-bar icons: true when our dark bottom bar is behind them, false on Settings and the picker.
- Trophy star/shine and the flame core are always cream (`#FFF8EC`). The pillow in the couch drawing is also cream.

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
- **History** (`ui/history/HistoryScreen.kt`, `HistoryViewModel`): the last 90 days, newest first, grouped by day (`buildHistory()` in `data/History.kt`). Each day header has a mini `LoggedTrophy`, "Today" / "Yesterday" / "Mon 14 Dec", the log count, metal and energy total. Each row has the kind's sticker, a title and detail in the user's units, and the time ("12:30 pm").
  - **Tap a row to edit:** the same `QuickLogSheet` opens in edit mode (`editing = entry`): fields prefilled, a **Save** button, and **"Delete this entry"**. For a rough-guess food entry, the guess shows as a placeholder, and saving with the amount blank keeps the guess.
  - **Swipe a row left to delete** (`SwipeToDismissBox`, plus a "Delete" accessibility action). Every delete offers **Undo**, which re-inserts the exact entity (same id) via `LogRepository.restore()`.
  - `LogEntry` (sealed: Food/Weight/Workout) wraps the Room entities. Use `entry.key` for keys, because ids are only unique per table.
  - Today's energy, weight and workout cards are tappable (`DinerCard(onClick)`) and jump to History, so fixing a misclick is two taps. Editing never triggers celebrations.
- Today and Progress read real stored data and have empty states.
- **Quick-log sheets** (`ui/log/QuickLogSheet.kt`, a ModalBottomSheet opened from Today's buttons):
  - **Food:** meal chips (auto-picked by time), four *one-tap* rough guesses (Small snack ~600, Meal ~2,500, Big feed ~4,000 kJ, "Ate a lot, idk" with no number), or a typed number plus an optional note.
  - **Weight:** pre-filled with the last weigh-in, ±0.1 steppers.
  - **Workout:** free-text name plus chips (recent names first, then defaults), optional duration chips. A blank name logs as "Workout".
  - Every save buzzes, closes the sheet and shows a snackbar with **Undo**. The first log of the day says "Trophy earned. Better than nothing!" Saves run in `viewModelScope`, and results come back as one-shot `LoggedEvent`s over a Channel.
  - Typed values are validated against `ENERGY_ENTRY_RANGE_KJ` / `WEIGHT_ENTRY_RANGE_KG` with a gentle inline message.
- **Rewards** (`data/Rewards.kt`, `ui/reward/CelebrationOverlay.kt`, `ui/components/Trophies.kt`):
  - **First log of the day** shows a full-screen celebration over everything, about 2.6s long and tappable to dismiss. A near-solid ink backdrop, a slowly turning mustard sunburst, the trophy dropping in on a bouncy spring, a confetti burst and a CONFIRM haptic as it lands, then the title and a random self-deprecating quip. The Undo snackbar follows after it closes.
  - **Streak milestones** (3, 7, 14, 30, 50, 100, 200, 365) use the Milestone trophy (a star on the cup, ketchup plinth) and their own copy ("A whole week. Who even are you?").
  - **Trophy styles:** Earned, Milestone (star on the cup instead of the shine), Missed (dashed tan), Pending (today unlogged: dashed mustard, pulsing "up for grabs").
  - **A trophy shows what was logged that day** (`LoggedTrophy`): the **metal shows how many kinds** (bronze 1, silver 2, gold all 3; `TrophyMetal`, the same fixed colours in every theme). **Round stickers in front of the base show which kinds** (`KindSticker`): each uses the *same icon and colour as its log button* (Food = ketchup with cutlery, Weight = mustard with scale, Workout = mint with dumbbell). The user asked for the elements to be separate from the trophy and obvious, so don't fold them back into the trophy drawing. Sizes: shelf 34dp trophy and 13dp stickers (three must fit a 1/7 cell at 360dp), key 44/18, celebration 150/46, and the Today badge has a 20dp metal trophy plus 20dp stickers. `TrophyIcon` with empty `kinds` is the classic mustard trophy (launcher icon, theme previews, couch). Progress has a "Trophy key" card.
  - `drawTrophy` colours: `outline` (default `onAccent`, dark in every theme) edges the metal. `lines` draws the free-standing handles and must contrast with what's *behind*: `ink` on pages, `onScrim` in the celebration, `onAccent` on the mustard badge.
  - **Trophy upgrades:** logging a *new kind* later in the day (e.g. a workout after food) triggers the celebration again with `upgradeCopy()` ("Silver trophy! Ate and moved. Look at you." / "Gold trophy! … The full set."), and the new kind's sticker pops on (`Celebration.newKind`). `LoggedEvent.upgraded` and `kindsToday` drive it.
  - **Shelf:** trophies wobble on their base when tapped. Today's earned trophy has a ketchup sparkle.
  - **Today badge** (`TodayBadge(kinds, streak)`): once anything is logged, a **full-width "ticket"** with a solid shadow, so it clearly relates to *today*. The mustard half has today's trophy (metal and stickers), a **"TODAY · 2 OF 3"** label, and a headline from `todayBadgeLine()` that gets more encouraging per kind logged: 1 "Better than nothing", 2 "Even better than nothing", 3 "Better than most!" (it crossfades on change). An ink divider leads to the streak half (`StreakBadge(embedded = true)`, tier styling kept). The user chose one combined badge over two separate ones. It pops in on the first log and wiggles on every log. Before today is logged, only the faded at-risk `StreakBadge` shows.
  - **StreakBadge** (`ui/components/Streak.kt`) shows "**4**-day streak" with the number in big Fraunces, in one text run. It escalates by `StreakTier`: **Spark** 1–2 (plain pill, small flame), **Flame** 3–6 (mustard, two-tone flame), **Blaze** 7–13 (ketchup pill, sparkle), **Bonfire** 14–29 (dark pill with a gold outline, double flame, flicker, 2 sparkles), **Inferno** 30–99 (plus a spinning sunburst), **Legend** 100+ (gold pill, everything). It bounces when the streak grows, and fades (`atRisk`) while today is unlogged. It's used on Today, the Progress shelf header and (scaled 1.3×) in the celebration. Higher tiers also get more confetti.
  - **Nothing logged today:** the energy card is replaced (crossfade) by `NothingYetCard`, a trophy asleep on a diner couch with drifting z's. The copy comes from `nothingYetCopy()` (stable for the day, and mentions the streak when it's 2 or more: "Your 3-day streak is watching nervously.").
  - **Streaks** use the full history (`observeLoggedDays`, 400-day lookback), not the 14-day window.
  - **Performance:** canvas only, transforms and alpha only, no blur. Respects the system "remove animations" setting (`rememberReduceMotion()`: no drop, confetti, flicker or z drift). Measured on the S10+: 1 janky frame out of 181 during the celebration. **Don't measure while taking screenshots**, because screencap tanks the frame rate.
  - Settings › Developer has trophy-moment previews (day 1, 4, 7, 30, 100, plus Silver and Gold upgrades), a row showing every streak tier, and "Sample data, today empty" (streak at risk, so you can try the first-log flow).
- Shared input components: `ShadowButton` (the base for all Diner buttons), `DinerButton`, `DinerChip`, `DinerTextField`.
- Snackbars use `navBackground` with a mustard action and last about 4 seconds, so in adb tests tap Undo within a second or two of logging.

## Repo and workflow

- Remote: `git@github.com:Shaawing/better-than-nothing.git` (SSH). `gh` isn't installed.
- Default branch is `main`. Only commit or push when the user asks.
- Keep this file up to date when a decision changes (stack, design tokens, units, principles).
