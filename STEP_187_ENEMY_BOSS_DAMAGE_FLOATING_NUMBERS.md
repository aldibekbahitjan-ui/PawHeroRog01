# Step 187 — Enemy / Boss Damage Floating Numbers

This step adds floating damage numbers over enemies and bosses during RPG combat.

## Base

Based on Step 186 Hotfix:
- Step 186 RPG loot/status popup polish is preserved.
- Tribe compile errors are fixed.
- RPG HUD visual pass is preserved.
- Inventory / Item Detail reference layout is preserved.
- Rift Map Selection reference layout is preserved.
- Enemy / Boss Codex reference layout is preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`

## What changed

### 1. Floating damage model

Added:

- `FloatingDamageNumber`

Each number stores:
- world position;
- upward velocity;
- damage text;
- color;
- boss-hit flag;
- lifetime.

### 2. Damage number state

Added:

- `damageNumbers`

The list is capped to avoid unbounded growth.

### 3. Damage number creation

`dealDamageToEnemy(...)` now creates a floating number whenever an enemy receives visible damage.

Color rules:
- normal enemies → white;
- elite/champion enemies → orange;
- bosses → gold and slightly larger.

### 4. Damage number animation

Damage numbers:
- float upward;
- fade out over time;
- use a dark shadow for readability;
- are drawn in the game canvas after enemies.

### 5. Safety cap

Added cap:

`while (damageNumbers.size > 70) damageNumbers.removeAt(0)`

## Preserved behavior

No gameplay mechanics were changed:

- damage values are unchanged;
- boss damage multipliers are unchanged;
- enemy HP logic is unchanged;
- enemy death logic is unchanged;
- loot logic is unchanged;
- XP logic is unchanged;
- boss behavior is unchanged;
- combat balance is unchanged.

## Next recommended steps

- Step 188 — Map-specific background art expansion
- Step 189 — Final UI consistency cleanup
- Step 190 — Build-error cleanup and release candidate pass
