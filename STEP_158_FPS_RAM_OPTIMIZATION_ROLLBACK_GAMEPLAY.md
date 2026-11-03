# Step 158 — FPS / RAM optimization with gameplay rollback

This version rolls back the previous gameplay-balance Step 158 and uses Step 157 as the base.

## Rollback

The previous gameplay optimization changes were not kept:
- no wave duration changes;
- no spawn pacing changes;
- no XP curve changes;
- no enemy damage changes;
- no boss reward balance changes.

This build preserves Step 157 gameplay and applies only technical FPS/RAM optimization.

## FPS / RAM optimizations

### 1. Sprite frame cache
Added cached fixed-grid frame ranges:

- before: fixed-grid sprite ranges could be recalculated repeatedly during draw calls;
- after: ranges are cached per sprite image and expected frame count.

This reduces per-frame allocation/calculation during enemy and boss animation rendering.

### 2. Runtime visual caps
Reduced visual-only state-list caps:

- particles: 180 → 120
- projectiles: 64 → 48
- enemy shots: 64 → 40
- pickups: 120 → 80
- area effects: 32 → 24
- player trail: 28 → 18

This reduces Canvas draw calls and memory churn in crowded fights.

### 3. Decor count reduction
Reduced generated decor placements:

- Dead Lake: 150 → 92
- Desert: 64 → 46
- Nightmare: 88 → 62
- Swamp: 96 → 68
- Hollow: 84 → 58
- Balanced: 78 → 54

Decor remains visual-only. Gameplay collisions and boss logic are unchanged.

### 4. Large asset downscale
Downscaled heavy runtime images to reduce RAM/GPU upload:

- `maps/dead_lake.png`: 2816×4224 → 1408×2112
- `maps/grass.png`: 1365×2048 → 1024×1536
- obstacle and obstacle mask assets: 1254×1254 → 640×640
- large walk sprite sheets for Banshi, Rat Lord, Moonfang Hunter, etc. reduced to smaller runtime dimensions

This significantly lowers decoded bitmap memory usage.

## Preserved

- Step 157 Tribe building subpanels
- Rift map selection
- Equipment loadout and Mage Set unequip
- Dead Lake blocking objects
- Dead Lake boss chain: Banshi → Grave Warden → Rune Lich
- Nightmare Forest boss chain: Swamp Matriarch → Rat Lord → Moonfang Hunter
- Existing gameplay balance from Step 157
