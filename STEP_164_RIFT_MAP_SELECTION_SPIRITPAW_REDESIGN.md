# Step 164 — Rift Map Selection / Pre-Battle SpiritPaw Redesign

Applied the SpiritPaw UI direction to the Rift Map Selection dialog.

## Base

This update is based on Step 163:
- Home screen uses SpiritPaw UI.
- Bottom navigation uses SpiritPaw UI.
- Pet screen uses SpiritPaw UI.
- Tribe / RPG Hub uses SpiritPaw UI.
- SpiritPaw UI Kit is present.
- FPS/RAM optimization from Step 158 rollback build is preserved.
- Gameplay balance from Step 157 is preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. Rift Map Selection dialog

`RiftMapSelectionDialog` was redesigned with the new neutral dark fantasy / cozy RPG style:

- dark navy / graphite panel;
- rift-purple glow;
- gold section label;
- compact close button;
- selected map summary;
- cleaner mission-selection structure.

### 2. Map cards

`RiftMapOptionCard` was redesigned:

- large mission-style cards;
- semantic accent per map;
- selected state badge;
- `START` / `ENTER` CTA text;
- glowing map icon panel;
- map-specific tags.

### 3. Added map tags

Added helper:

`riftMapTags(option: RiftMapOption)`

Tags currently include:

- Auto Rift: Auto / Adaptive / Recommended
- Balanced Grove: Neutral / Core loop / Test
- Nightmare Forest: Forest / Rat Lord / Moonfang
- Sunburnt Dunes: Desert / Hydration / Pressure
- Dead Lake: Undead / Banshi / Rune Lich
- Stagnation Swamp: Swamp / Toxic / Crowd
- Hollow Chamber: Hollow / Nutrition / Resource

## Preserved logic

No RPG logic was changed:

- Same map options.
- Same `RpgMapSelection` values.
- Same selected map state.
- Same `onSelect(option.map)` behavior.
- Selecting a map still starts the run through existing logic.
- Boss chains are unchanged.
- Biome rules are unchanged.
- Gameplay balance is unchanged.

## Preserved systems

- Step 160 Home redesign
- Step 161 Bottom navigation redesign
- Step 162 Pet redesign
- Step 163 Tribe / RPG Hub redesign
- Step 158 FPS/RAM optimization rollback build
- Dead Lake boss chain: Banshi → Grave Warden → Rune Lich
- Nightmare Forest boss chain: Swamp Matriarch → Rat Lord → Moonfang Hunter
