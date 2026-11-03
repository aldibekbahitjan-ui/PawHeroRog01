# Step 168 — Inventory / Item Detail SpiritPaw Redesign

Applied the SpiritPaw UI direction to the inventory-like RPG item areas.

## Base

This update is based on Step 167:
- Home screen uses SpiritPaw UI.
- Bottom navigation uses SpiritPaw UI.
- Pet screen uses SpiritPaw UI.
- Tribe / RPG Hub uses SpiritPaw UI.
- Rift Map Selection uses SpiritPaw UI.
- Stats / Calendar uses SpiritPaw UI.
- Profile / Settings uses SpiritPaw UI.
- Food Analysis / AI Assistant uses SpiritPaw UI.
- SpiritPaw UI Kit is present.
- FPS/RAM optimization from Step 158 rollback build is preserved.
- Gameplay balance from Step 157 is preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. Forge Stock redesign

`TribeForgeStockPanel` now uses:

- `SpiritPawPanel`
- `SpiritPawSectionTitle`
- SpiritPaw fire/orange styling
- cleaner item list layout
- new note block explaining equipment rules

### 2. Alchemy Stock redesign

`TribeAlchemyStockPanel` now uses:

- `SpiritPawPanel`
- `SpiritPawSectionTitle`
- SpiritPaw green styling
- cleaner potion list layout
- new note block explaining potion preparation

### 3. Item cards / item detail cards

`TribeStockItemCard` was redesigned as an item-detail style card:

- warm beige card when unlocked;
- dark card when locked;
- item icon block;
- title / subtitle;
- status badge:
  - OWNED
  - OWNED xN
  - Lv.X
  - LOCKED
- separate Effect section;
- cost line;
- SpiritPaw craft button.

### 4. Equipment Loadout redesign

`TribeMageSetForgeCard` was redesigned:

- SpiritPaw rift styling;
- clearer current loadout badge:
  - DEFAULT
  - MAGE
- separate Default Spirit Hero card;
- separate Apprentice Mage Set card;
- cleaner equip / unequip controls.

### 5. Added reusable helpers

Added:

- `SpiritPawLoadoutOption`
- `SpiritPawInventoryNote`

These support future inventory/item-detail screens.

## Preserved logic

No crafting or item logic was changed:

- Forge item list is unchanged.
- Alchemy item list is unchanged.
- Crafted item IDs are unchanged.
- Brewed potion IDs are unchanged.
- Mage Set equip / unequip logic is unchanged.
- Crafting costs are unchanged.
- Unlock requirements are unchanged.
- Map selection is unchanged.
- Gameplay balance is unchanged.

## Important note

Cosmetic inventory should remain visual-only. This update does not introduce new gameplay advantages through cosmetics.
Existing Forge/Alchemy RPG effects remain part of the current RPG crafting system and were not changed.

## Preserved systems

- Step 160 Home redesign
- Step 161 Bottom navigation redesign
- Step 162 Pet redesign
- Step 163 Tribe / RPG Hub redesign
- Step 164 Rift Map Selection redesign
- Step 165 Stats / Calendar redesign
- Step 166 Profile / Settings redesign
- Step 167 Food AI redesign
- Step 158 FPS/RAM optimization rollback build
- Dead Lake boss chain
- Nightmare Forest boss chain with Rat Lord
