# Step 57 — Enemy Facing Compile Fix

Fixed compile error:

`Unresolved reference: facing`

## Root cause
Caster sprite rendering used `enemy.facing`, but the `Enemy` data class in this project version did not yet have a `facing` field.

## Fixed
- Added `var facing: Vec2 = Vec2(0f, 1f)` to `Enemy`.
- Updated enemy movement loop so `enemy.facing` follows `moveDir`.
- Caster sprite can now choose the correct walking direction.

## Changed file
- `mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`
