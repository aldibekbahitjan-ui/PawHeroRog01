# Step 186 — RPG Damage / Loot Popup Visual Polish

This step visually improves RPG loot/status popups and the run summary overlay.

## Base

Based on Step 185:
- Enemy / Boss Codex reference layout is preserved.
- RPG HUD visual pass is preserved.
- Inventory / Item Detail reference layout is preserved.
- Rift Map Selection reference layout is preserved.
- All previous reference-layout passes are preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`

## What changed

### 1. RPG status/loot toast

Added lightweight in-run status toast state:

- `rpgToast`
- `rpgToastTimer`

Now the HUD can show temporary feedback for:

- XP pickup;
- material pickup;
- level up;
- boss defeated.

Examples:

- `+4 XP`
- `+8 XP • +3 rune`
- `LEVEL UP • Choose a new power`
- `BOSS DEFEATED • +85 crystals`

### 2. Pickup feedback

When the player collects a pickup, the HUD now briefly shows a compact loot message.

### 3. Level-up feedback

When the player levels up, the HUD now briefly shows:

`LEVEL UP • Choose a new power`

### 4. Boss defeated feedback

When a boss is defeated, the HUD now briefly shows:

`BOSS DEFEATED • +X crystals`

### 5. Run summary overlay polish

Updated:

- `RunFinishedOverlay`
- `RunSummaryStat`

The run summary now uses a warmer reference-style card:
- beige surface;
- `RIFT COMPLETE` pill;
- clearer time / wave / kills cards;
- highlighted crystals;
- cleaner loot panel.

### 6. HUD message visual polish

Updated:

- `MinimalStatsPanel`

Status/loot messages now render as small reference-style pills inside the run stats HUD.

## Preserved behavior

No gameplay balance or mechanics were changed:

- damage values are unchanged;
- loot drop values are unchanged;
- XP values are unchanged;
- boss rewards are unchanged;
- pickup magnet behavior is unchanged;
- level-up choices are unchanged;
- combat logic is unchanged;
- enemy and boss behavior is unchanged.

## Notes

This step adds visual feedback through existing HUD/status flow. It does not add persistent floating damage numbers over enemies yet. That can be a separate step if needed.

## Next recommended steps

- Step 187 — Enemy / Boss Damage Floating Numbers
- Step 188 — Map-specific background art expansion
- Step 189 — Final UI consistency cleanup
