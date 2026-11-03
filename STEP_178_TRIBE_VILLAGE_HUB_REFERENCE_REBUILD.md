# Step 178 — Tribe Village Hub Reference Layout Rebuild

This step rebuilds the Tribe Settlement screen toward the approved SpiritPaw reference.

## Base

Based on Step 177:
- Home reference layout is preserved.
- Pet reference layout is preserved.
- Scene backgrounds are preserved.
- Fox animation timing is preserved.
- UI assets from `assets.zip` are preserved.
- RPG logic, maps, bosses, crafting and equipment are preserved.

## Main goal

The old Tribe screen still felt like a dark technical RPG panel.
Step 178 makes it feel more like a village hub: a scenic background, warm building tiles, and a clear Rift Gate CTA.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. Tribe lobby structure

The main Tribe lobby now uses:

- compact top header;
- scenic village hero card;
- large Rift Gate button;
- compact village stat row;
- warm 2x2 building grid;
- compact resource strip.

### 2. New Tribe-specific reference components

Added:

- `TribeReferenceTopHeader`
- `TribeReferenceVillageHero`
- `TribeReferenceHeroStat`
- `TribeReferenceBuildingGrid`
- `TribeReferenceBuildingTile`
- `TribeReferenceResourceStrip`

### 3. Stronger village background usage

The village art is now used inside the main hero card:

`R.drawable.spiritpaw_bg_tribe_village_01`

This makes the screen much closer to the reference Village Hub concept.

### 4. Building tiles rebuilt

Forge, Alchemy, Enchanter and Storage are now shown as warm beige tiles, similar to the reference:

- Forge
- Alchemy
- Enchanter
- Storage

Each tile keeps the existing action behavior:
- open if already built;
- build if available;
- show locked state if unavailable.

### 5. Preserved behavior

No gameplay/data logic was changed:

- building unlock logic is unchanged;
- resource capacity logic is unchanged;
- build actions are unchanged;
- open subpanel actions are unchanged;
- Rift Gate start action is unchanged;
- test resource action is unchanged;
- crafting / brewing / enchanting logic is unchanged;
- RPG maps and bosses are unchanged.

## Next recommended steps

- Step 179 — Bottom Navigation Final Redesign
- Step 180 — Stats / Profile / Food / Inventory Reference Pass
- Step 181 — Rift Map Selection Reference Layout
