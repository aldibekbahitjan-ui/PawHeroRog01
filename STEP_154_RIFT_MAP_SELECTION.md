# Step 154 — Rift Gate map selection

Added a map/level selection step before starting a Spirit Survivor run.

## User flow

Before:

- `Enter Rift Gate` immediately started the run.

Now:

- `Enter Rift Gate` opens a **Choose Level / Select Rift Map** dialog.
- The player selects a map.
- The selected map is passed into `SpiritSurvivorScreen`.
- The run starts after selection.

## Available map options

- `Auto Rift` — keeps the existing automatic biome selection from real-life stat deficits.
- `Balanced Grove` — stable/balanced map.
- `Sunburnt Dunes` — hydration deficit / desert map.
- `Dead Lake` — Dead Lake map with Banshi, Grave Warden, Rune Lich boss chain.
- `Stagnation Swamp` — activity deficit / swamp map.
- `Hollow Chamber` — nutrition deficit / hollow map.

## Code changes

### `SpiritSurvivorScreen.kt`

- Added public enum:

```kotlin
enum class RpgMapSelection { AUTO, BALANCED, DESERT, DEAD_LAKE, SWAMP, HOLLOW }
```

- Added parameter to `SpiritSurvivorScreen`:

```kotlin
selectedMap: RpgMapSelection = RpgMapSelection.AUTO
```

- Updated biome resolution:

```kotlin
chooseBiome(engineResult, seed, selectedMap)
```

- `chooseBiome()` now supports:
  - automatic stat-based biome selection;
  - forced map selection from the Rift Gate dialog.

### `MainActivity.kt`

- `ConquestHubScreen` now stores:
  - `showRiftMapSelection`
  - `selectedRiftMap`
- `Enter Rift Gate` now opens `RiftMapSelectionDialog` instead of starting immediately.
- Added:
  - `RiftMapOption`
  - `riftMapOptions()`
  - `RiftMapSelectionDialog()`
  - `RiftMapOptionCard()`

## Dead Lake behavior preserved

When the player selects `Dead Lake`, the existing Step 152 boss chain remains active:

- Wave 15 — Banshi
- Wave 30 — Grave Warden
- Wave 50 — Rune Lich

Step 153 Dead Lake blocking objects remain active.
