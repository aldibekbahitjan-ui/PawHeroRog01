# Step 170 — Final UI Polish / RPG Mode Switcher Redesign

Applied a final UI polish pass to one remaining visible RPG hub component that still used the older visual language.

## Base

This update is based on Step 168:
- Home screen uses SpiritPaw UI.
- Bottom navigation uses SpiritPaw UI.
- Pet screen uses SpiritPaw UI.
- Tribe / RPG Hub uses SpiritPaw UI.
- Rift Map Selection uses SpiritPaw UI.
- Stats / Calendar uses SpiritPaw UI.
- Profile / Settings uses SpiritPaw UI.
- Food Analysis / AI Assistant uses SpiritPaw UI.
- Inventory / Item Detail / Forge Stock / Alchemy Stock uses SpiritPaw UI.
- FPS/RAM optimization from Step 158 rollback build is preserved.
- Gameplay balance from Step 157 is preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. RPG Mode Switcher redesign

Updated:

`TribeModeSwitcher`

The switcher now uses the SpiritPaw visual language instead of the older Arcane-style cards.

Modes:

- Tribe — Settlement hub
- Dungeon — Turn-based raids
- Territory — Real-world map

### 2. New mode card styling

Each mode card now has:

- warm beige active state;
- dark inactive state;
- semantic accents;
- mode icon;
- active badge;
- rounded SpiritPaw card styling.

### 3. Added helper model

Added:

`QuadMode`

to define RPG hub mode switcher entries cleanly.

## Preserved logic

No RPG logic was changed:

- same mode keys:
  - `tribe`
  - `dungeon`
  - `territory`
- same `onModeChange(item.key)` behavior;
- same selected mode state;
- same Tribe / Dungeon / Territory navigation flow;
- no gameplay changes;
- no map changes;
- no boss changes;
- no equipment or crafting changes.

## Note

This step does not remove older unused composables yet. It only updates a remaining visible UI component safely.
A later cleanup step can remove unused old Arcane helper components after a full Gradle build confirms they are not referenced.
