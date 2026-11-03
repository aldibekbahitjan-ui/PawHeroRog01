# Step 151 — Dead Lake map + decor integration

Applied over `activitypet_step_150_moonfang_hunter_integration.zip`.

## Added assets

- `mobile/src/main/assets/maps/dead_lake.png`
- `mobile/src/main/assets/decor/dead_lake/*.png`

The Dead Lake map asset is normalized to the current Spirit Survival world size `2816 x 4224`.

## Code changes

- Added `BiomeType.DEAD_LAKE`.
- Sleep-deficit biome now opens `Dead Lake`.
- `SpiritRunView` loads:
  - `maps/dead_lake.png` for Dead Lake,
  - `decor/dead_lake` for Dead Lake decoration,
  - existing forest/swamp assets for the other biomes.
- `loadGroundTexture()` and `loadDecorSprites()` now accept asset paths.

## Collision rule

All files from `decor_lake.zip` are integrated strictly as visual `DecorSprite` assets.

They are **not** added to `ObstacleKind`, **not** added to `loadObstacleSprites()`, and **not** used by `moveWithCollision()` or obstacle masks.

For Dead Lake, generated blocking obstacles, terrain overlays, and damage hazards are disabled in this step so the new painted map can be tested without invisible collisions.

## Test checklist

1. Start an RPG run with sleep as the weakest score to trigger `Dead Lake`.
2. Confirm the ground is Dead Lake, not `grass.png`.
3. Confirm skulls/bones/candles/souls/grass/mushrooms/stones/tombstone appear as visual decoration.
4. Confirm the player can walk through every `decor_lake.zip` decoration.
5. Confirm old biomes still load `maps/grass.png` and `decor/items`.
