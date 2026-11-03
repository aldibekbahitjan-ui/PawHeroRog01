# Step 160 — Home Screen SpiritPaw Redesign

Applied the new SpiritPaw UI Kit to the Home screen.

## Base

This update is based on Step 159:
- SpiritPaw UI Kit is present.
- FPS/RAM optimization from Step 158 rollback build is preserved.
- Gameplay balance from Step 157 is preserved.

## Updated screen

`HomeScreen` in:

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. New Home layout

The Home screen now uses the approved neutral dark fantasy / cozy RPG direction:

- dark navy / graphite background;
- warm beige metric cards;
- gold borders;
- purple used for spirit / Rift accents;
- green for activity;
- blue for water;
- orange for calories / food;
- purple for sleep / energy.

### 2. New sections

Added new Home-specific composables:

- `SpiritPawHomeHeader`
- `SpiritPawHomeHeroCard`
- `SpiritPawDailyMetricsPanel`
- `SpiritPawPetStatePanel`
- `SpiritPawQuickActionsPanel`

### 3. Daily dashboard

The daily dashboard now shows four large metric cards:

- Steps
- Water
- Calories
- Sleep

Each card uses `SpiritPawMetricCard`.

### 4. Pet state section

The pet state now uses `SpiritPawStatRow`:

- Mood
- Hydration
- Food
- Energy

### 5. Quick actions

The quick logging actions now use `SpiritPawSecondaryButton`:

- Water
- Meal
- Sleep
- Steps
- Sync
- Connect Health

### 6. Preserved logic

No business logic was changed:
- Health Connect logic is unchanged.
- Water / steps / sleep / meal actions are unchanged.
- Food AI is unchanged.
- Wear OS sync is unchanged.
- RPG logic and balancing are unchanged.
- Navigation is unchanged.

## Notes

Old Home helper composables were left in the file for safety during phased UI migration. They can be cleaned up later after all screens move to SpiritPaw UI.
