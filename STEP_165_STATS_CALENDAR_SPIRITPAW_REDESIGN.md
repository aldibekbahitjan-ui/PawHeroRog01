# Step 165 — Stats / Calendar Screen SpiritPaw Redesign

Applied the SpiritPaw UI direction to the Stats / Calendar / Chronicle screen.

## Base

This update is based on Step 164:
- Home screen uses SpiritPaw UI.
- Bottom navigation uses SpiritPaw UI.
- Pet screen uses SpiritPaw UI.
- Tribe / RPG Hub uses SpiritPaw UI.
- Rift Map Selection uses SpiritPaw UI.
- SpiritPaw UI Kit is present.
- FPS/RAM optimization from Step 158 rollback build is preserved.
- Gameplay balance from Step 157 is preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. Chronicle / Stats shell

`CalendarScreen` now uses:

- `SpiritPawUi.appBackground()`
- `SpiritPawHeader`

instead of the older Arcane screen/header style.

### 2. Empty state

The no-history state now uses:

- `SpiritPawEmptyState`

### 3. Hero analytics card

`ChronicleHeroCard` was redesigned:

- dark fantasy analytics panel;
- large average score circle;
- streak / days / strong / low pills;
- cleaner progress bar.

### 4. Metric tiles

`ChronicleMetricTile` now uses warm beige SpiritPaw cards:

- Readiness
- Consistency

### 5. Month cards

`ChronicleMonthCard` now uses SpiritPaw panels and improved AVG badge styling.

### 6. Day details sheet

The bottom sheet for selected day details was redesigned:

- SpiritPaw background;
- SpiritPaw header;
- warm cards for steps / water / sleep / calories;
- SpiritPaw panels for macros and food diary.

### 7. Day dots

Calendar day dots now use the new dark fantasy style with stronger readable borders and semantic score colors.

### 8. Score colors

`scoreAccent()` now uses SpiritPaw semantic colors:
- high score — Health Green
- medium score — Gold
- low score — Danger
- no score — muted

Added:
- `scoreTone(score)`

## Preserved logic

No data or calendar logic was changed:

- same `history` input;
- same month grouping;
- same selected date details;
- same `onDateClick`;
- same `onDismissDetails`;
- same bottom sheet behavior;
- same history records;
- same food image preview logic.

## Preserved systems

- Step 160 Home redesign
- Step 161 Bottom navigation redesign
- Step 162 Pet redesign
- Step 163 Tribe / RPG Hub redesign
- Step 164 Rift Map Selection redesign
- Step 158 FPS/RAM optimization rollback build
- Dead Lake boss chain
- Nightmare Forest boss chain with Rat Lord
