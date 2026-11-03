# Step 226 Hotfix 3 — Calendar Daily Stats Date-Key Fix

## Problem
The friendly activity calendar passed only the visible day number (`"14"`) to `PhoneViewModel.selectDate()`.
The repository stores and searches daily snapshots using a full ISO date (`"2026-07-14"`).
Because the keys did not match, selecting a recorded calendar day returned an empty `DailyStats` placeholder, making saved steps, water, sleep, calories, repetitions and meal data appear missing.

## Fix
`FriendlyChronicleMonthCard` now constructs the complete date key from:

- `month.yearMonth` — `yyyy-MM`
- `day.label` — zero-padded day of month

Example: `2026-07` + `14` → `2026-07-14`.

The full key is passed to `onDateClick`, allowing `selectDate()` to resolve the correct current-day or historical snapshot.

## Changed files
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `STEP_226_HOTFIX_3_CALENDAR_DAILY_STATS_DATE_KEY_FIX.md`
- `STEP_226_HOTFIX_3_STATIC_PRECHECK_REPORT.json`

## Preserved behavior
- Daily snapshot persistence is unchanged.
- Meal diary persistence is unchanged.
- Statistics UI and month grouping are unchanged.
- RPG splashscreen assets from Hotfix 2 are preserved.
- GitHub was not updated.

## Verification
- Confirmed the friendly calendar no longer calls `onDateClick(day.label)`.
- Confirmed it constructs `${month.yearMonth}-${day.label.padStart(2, '0')}`.
- Confirmed the existing legacy calendar already uses the same ISO date-key format.
- Performed structural checks on the modified Kotlin source.
- Gradle build was not run because the archive does not include an executable `gradlew` or the wrapper JAR.
