# Step 110 — Grave Warden sprites + wave 2 spawn

Applied on top of `activitypet_step_109_unique_bosses.zip`.

Changes:
- Added dedicated Grave Warden directional walk sprite strips to `mobile/src/main/res/drawable-nodpi/`.
- Added `graveWardenWalkSprites` in `SpiritSurvivorScreen.kt`.
- Updated boss drawing so `BossId.GRAVE_WARDEN` uses its own sprites instead of the generic boss sprites.
- Kept generic boss sprites for other bosses, including `Swamp Matriarch`.
- Changed scheduled Grave Warden spawn from wave 20 to wave 2.

Assets added:
- `grave_warden_walk_down.png`
- `grave_warden_walk_down_left.png`
- `grave_warden_walk_down_right.png`
- `grave_warden_walk_left.png`
- `grave_warden_walk_right.png`
- `grave_warden_walk_up.png`
- `grave_warden_walk_up_left.png`
- `grave_warden_walk_up_right.png`
