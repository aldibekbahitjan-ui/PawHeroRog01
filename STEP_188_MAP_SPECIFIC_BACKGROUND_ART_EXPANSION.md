# Step 188 — Map-specific Background Art Expansion

This step expands the RPG map background art system.

## Base

Based on Step 187:
- Enemy / Boss damage floating numbers are preserved.
- Step 186 hotfix compile fixes are preserved.
- RPG loot/status popup polish is preserved.
- RPG HUD visual pass is preserved.
- Rift Map Selection reference layout is preserved.
- Enemy / Boss Codex reference layout is preserved.

## New background assets

Added 7 map-specific background assets to:

`mobile/src/main/res/drawable-nodpi/`

Assets:

- `spiritpaw_bg_map_nightmare_forest.png`
- `spiritpaw_bg_map_dead_lake.png`
- `spiritpaw_bg_map_stagnation_swamp.png`
- `spiritpaw_bg_map_sunburnt_dunes.png`
- `spiritpaw_bg_map_hollow_chamber.png`
- `spiritpaw_bg_map_balanced_grove.png`
- `spiritpaw_bg_map_auto_rift.png`

## Updated files

- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`

## What changed

### 1. Rift Map Selection cards

Updated the Rift Map Selection background resolver:

- `riftReferenceBackground(...)`
- `riftMapBackgroundRes(...)`

Now each Rift card uses its own map-specific background instead of reusing the same three general scenes.

### 2. RPG run background layer

Added:

- `rpgRunBackgroundRes(...)`

The active RPG run screen now draws the selected map's background artwork as a low-opacity atmospheric layer before terrain and gameplay entities are drawn.

### 3. Visual-only biome expansion

The new backgrounds are visual atmosphere layers only.

## Preserved behavior

No gameplay logic was changed:

- map selection logic is unchanged;
- biome rules are unchanged;
- collision and obstacles are unchanged;
- enemy and boss spawns are unchanged;
- boss skills are unchanged;
- damage, HP, XP and loot are unchanged;
- performance caps remain unchanged.

## Notes

These are derived/temporary biome variants using the existing available scene art. Future steps can replace each file with fully custom map artwork without changing code.

## Next recommended steps

- Step 189 — Final UI consistency cleanup
- Step 190 — Build-error cleanup and release candidate pass
- Step 191 — Map-specific custom asset replacement
