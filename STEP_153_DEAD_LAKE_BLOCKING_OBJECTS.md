# Step 153 — Dead Lake blocking objects

Added impassable Dead Lake objects and integrated them into Spirit Survivor.

## Added blocking obstacle assets
Stored in `mobile/src/main/assets/obstacles/`:

- `dead_tree_lantern.png` + `dead_tree_lantern_mask.png`
- `death_statue.png` + `death_statue_mask.png`
- `angel_statue.png` + `angel_statue_mask.png`
- `dead_lake_1.png` + `dead_lake_1_mask.png`
- `dead_lake_2.png` + `dead_lake_2_mask.png`
- `dead_lake_3.png` + `dead_lake_3_mask.png`

Masks are generated from the sprite alpha silhouette so these objects are fully impassable.

## Code changes
In `SpiritSurvivorScreen.kt`:

- expanded `ObstacleKind` with Dead Lake-specific kinds:
  - `DEAD_TREE_LANTERN`
  - `DEATH_STATUE`
  - `ANGEL_STATUE`
  - `DEAD_LAKE_1`
  - `DEAD_LAKE_2`
  - `DEAD_LAKE_3`
- added `obstacleVisualHeightMultiplier()` for per-object visual scaling
- added `deadLakeObstacles()` with fixed placements for the new Dead Lake blocking objects
- updated `generateObstacles()` so `BiomeType.DEAD_LAKE` now returns the new impassable layout
- updated `loadObstacleSprites()` to load all new obstacle sprites and masks

## Dead Lake gameplay result
Dead Lake now contains themed impassable objects:

- cursed lake pools
- a dark tree with lantern
- reaper statue
- eerie angel statue

These objects block movement through the existing obstacle mask collision system.
