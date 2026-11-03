# Step 52 — Cast Effect Cleanup Fix

Fixed the issue where cast VFX stayed on the map after use.

Root cause:
- `playerCastEffects` were created for Rift / Fireball / Push
- but they were never decremented and removed in the main update loop
- so the visual effects remained visible on the battlefield

What was fixed:
- added lifetime countdown for `playerCastEffects`
- added auto-removal when `life <= 0f`
- cast effects now correctly disappear after their configured 0.15 sec

Changed file:
- `mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`
