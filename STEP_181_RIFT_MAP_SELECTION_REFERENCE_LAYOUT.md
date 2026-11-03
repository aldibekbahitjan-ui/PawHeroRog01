# Step 181 — Rift Map Selection Reference Layout

This step rebuilds the Rift Map Selection dialog toward the approved SpiritPaw reference style.

## Base

Based on Step 180:
- Home reference layout is preserved.
- Pet reference layout is preserved.
- Tribe Village Hub layout is preserved.
- Bottom navigation redesign is preserved.
- Stats / Profile / Food reference pass is preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. Rift dialog layout

Updated:

- `RiftMapSelectionDialog`

The dialog now uses:
- scenic backdrop;
- compact premium header;
- selected map banner;
- larger scenic map cards;
- warmer UI surfaces.

### 2. New Rift-specific reference components

Added:

- `RiftReferenceHeader`
- `RiftReferenceSelectedBanner`
- `RiftReferenceMapCard`
- `riftReferenceBackground`

### 3. Scenic map cards

Each map card now uses a background scene and overlay, instead of only a dark technical panel.

Temporary background mapping:

- Nightmare Forest → village scene
- Dead Lake → moon lake scene
- Swamp → village scene
- Desert → moon lake scene
- Hollow Chamber → pet shrine scene
- Balanced Grove → pet shrine scene
- Auto Rift → village scene

This keeps the layout ready for future custom map-specific artworks.

### 4. Preserved behavior

No gameplay logic was changed:

- selected map logic is unchanged;
- start run flow is unchanged;
- boss chains are unchanged;
- biome rules are unchanged;
- map enum values are unchanged;
- RPG combat logic is unchanged.

## Next recommended steps

- Step 182 — Inventory / Item Detail Reference Layout
- Step 183 — RPG Gameplay HUD Visual Pass
- Step 184 — Map-specific background art integration
