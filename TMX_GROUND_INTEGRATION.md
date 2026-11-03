# Step 89 — TMX Grass Ground Integration

Integrated `grass.tmx` as the fixed ground map for the Spirit Survivor arena.

Changes:
- Added `mobile/src/main/assets/maps/grass.tmx`.
- Added a lightweight TMX CSV parser in `SpiritSurvivorScreen.kt`.
- Replaced procedural ground selection with TMX-driven ground rendering when the TMX file is available.
- Updated arena size to match the TMX map dimensions: 88 × 132 tiles at 32 px per tile = 2816 × 4224 px.
- Kept the previous procedural ground renderer as fallback if the TMX asset cannot be read.

GID mapping used by the game:
- `1..1521` → `ground_grass_01`
- `1522..3042` → `ground_swamp_01`
- `3043..4563` → `ground_grass_02`
- `4564+` → `ground_moss_01`
- `0` → fallback `ground_grass_01`
