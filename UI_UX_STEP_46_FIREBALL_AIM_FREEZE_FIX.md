# Step 46 — Fireball Aim Freeze Fix

Fixes the Survival Fireball targeting state.

Changes:
- Fireball aim overlay no longer uses changing camera/cooldown values as pointerInput keys.
- Tapping the battlefield immediately disables aim mode and casts Fireball at the tapped world coordinate.
- The bottom joystick/skills area is not covered by the targeting layer, so the run does not feel frozen while aiming.
- Fireball does not require tapping an enemy and has no cast-range check.

Changed file:
- mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt
