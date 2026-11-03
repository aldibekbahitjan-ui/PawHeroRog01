# Step 183 — RPG Gameplay HUD Visual Pass

This step applies the reference visual direction to the active RPG gameplay HUD.

## Base

Based on Step 182:
- Home reference layout is preserved.
- Pet reference layout is preserved.
- Tribe Village Hub layout is preserved.
- Bottom navigation redesign is preserved.
- Stats / Profile / Food reference pass is preserved.
- Rift Map Selection reference layout is preserved.
- Inventory / Item Detail reference layout is preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`

## What changed

### 1. HUD action buttons

Updated:

- `CompactHudAction`

Pause / Resume / Lobby buttons now use:
- cleaner dark glass surface;
- subtle border;
- smaller icons;
- less bulky layout.

### 2. HP / XP bars

Updated:

- `RightEdgeBars`
- `EdgeBar`

The HP / XP panel now uses:
- compact rounded container;
- clearer HP text value;
- better XP level label;
- thicker progress bars for readability.

### 3. Run stats panel

Updated:

- `MinimalStatsPanel`
- `StatTiny`

The run stats panel now uses:
- `RIFT RUN` header;
- compact stat chips;
- wave / time / kills / gems;
- material summary line;
- warmer, less technical look.

### 4. Skill buttons

Updated:

- `SkillButtonSmall`

Skill buttons now use:
- compact beige active state;
- calmer inactive state;
- clearer cooldown progress bar;
- less heavy visual style.

### 5. Pause overlay

The pause overlay now uses:
- warm beige reference-style surface;
- cleaner text hierarchy;
- subtle accent border.

## Preserved behavior

No gameplay logic was changed:

- player movement is unchanged;
- enemy spawning is unchanged;
- boss skills are unchanged;
- cooldown logic is unchanged;
- HP / XP values are unchanged;
- pause/resume behavior is unchanged;
- exit to lobby behavior is unchanged;
- wave / kills / crystals logic is unchanged.

## Next recommended steps

- Step 184 — Map-specific background art integration
- Step 185 — Enemy / Boss Codex Reference Layout
- Step 186 — RPG damage / loot popup visual polish
