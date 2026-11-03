# Step 176 — Reference Layout Rebuild: Home Screen

This step rebuilds the Home screen layout to be closer to the approved SpiritPaw reference.

## Base

Based on Step 175:
- Scene backgrounds are preserved.
- Pet / Tribe / Stats / Profile / Food AI background integration is preserved.
- Fox animation timing hotfix is preserved.
- UI assets from Step 173 are preserved.
- Pet visual pass from Step 174 is preserved.

## Main goal

Step 175 added background images, but the screen layout still looked too far from the reference.
Step 176 starts the actual reference-layout rebuild, beginning with Home.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed on Home

### 1. New compact Home layout

`HomeScreen` now uses a more compact reference-style structure:

- compact top dashboard header;
- large fox hero block;
- speech bubble beside the fox;
- compact XP/progress row;
- Daily Progress panel;
- 2x2 beige metric cards;
- short status/message strip at the bottom.

### 2. New Home-specific components

Added:

- `SpiritPawReferenceHomeHeader`
- `SpiritPawReferenceHomeHero`
- `SpiritPawReferenceDailyDashboard`
- `SpiritPawReferenceMetricCard`
- `SpiritPawReferenceHomeMessage`
- `SpiritPawReferenceTinyPill`

### 3. Beige metric cards

The four daily activity cards now visually follow the reference more closely:

- Steps
- Water
- Calories
- Sleep

Each card uses:
- warm beige surface;
- decorative icon asset;
- compact value/target text;
- progress bar;
- clickable action.

### 4. Better reference direction

This step reduces the “generic dark Compose card” feeling on Home and moves toward the original mockup language:
- more compact layout;
- larger companion focus;
- warmer cards;
- clearer dashboard hierarchy;
- less vertical stretching.

## Preserved logic

No gameplay/data logic was changed:

- Health Connect logic is unchanged.
- Sync logic is unchanged.
- Water / steps / meal / sleep actions are unchanged.
- Pet state calculation is unchanged.
- RPG logic is unchanged.
- Maps, bosses, crafting and equipment are unchanged.

## Next recommended steps

- Step 177 — Pet Reference Layout Rebuild
- Step 178 — Tribe Village Hub Reference Layout Rebuild
- Step 179 — Bottom Navigation Final Redesign
- Step 180 — Stats / Profile / Food / Inventory Reference Pass
