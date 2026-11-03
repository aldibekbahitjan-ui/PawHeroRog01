# Ground Forest Tiles Integrated

Applied `Ground tiles.zip` as the new survivor map ground layer.

Added drawable assets:
- `ground_grass_01.png`
- `ground_grass_02.png`
- `ground_moss_01.png`
- `ground_swamp_01.png`
- `ground_path_01.png`

Updated `SpiritSurvivorScreen.kt` so the old brown rounded grid ground is replaced by deterministic forest ground tile rendering. The layout is stable between runs, while grass/moss/swamp/path variation makes the map look less repetitive.
