# Step 163 — Tribe / RPG Hub SpiritPaw Redesign

Applied the SpiritPaw UI direction to the Tribe / RPG Hub screen.

## Base

This update is based on Step 162:
- Home screen uses SpiritPaw UI.
- Bottom navigation uses SpiritPaw UI.
- Pet screen uses SpiritPaw UI.
- SpiritPaw UI Kit is present.
- FPS/RAM optimization from Step 158 rollback build is preserved.
- Gameplay balance from Step 157 is preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. RPG hub shell

The RPG hub now uses:

- `SpiritPawScreen`
- `SpiritPawHeader`

instead of the older Arcane shell/header.

### 2. Tribe hero banner

`TribeHeroBanner` was redesigned with SpiritPaw styling:

- dark fantasy panel;
- gold / rift accents;
- cleaner crystal display;
- cleaner stats row:
  - Cap
  - Best wave
  - Runs
- new `Enter Rift Gate` button via `SpiritPawPrimaryButton`;
- test resources button via `SpiritPawSecondaryButton`.

### 3. Building plots section

The building plots section now uses `SpiritPawSectionTitle` and redesigned cards.

### 4. Building cards

`TribeBuildingCard` was redesigned to match the new app UI:

- warm beige cards for available/built buildings;
- dark cards for locked buildings;
- semantic states:
  - Built
  - Ready
  - Locked
- SpiritPaw-style action buttons.

### 5. Storage shortcut

`TribeCompactTribeHint` was redesigned as a SpiritPaw panel.

### 6. Subpanel headers

`TribeSubPanelHeader` was redesigned:

- SpiritPaw panel;
- back button via `SpiritPawSecondaryButton`;
- semantic color by panel type:
  - Storage — Gold
  - Forge — Fire
  - Alchemy — Green
  - Enchanter — Rift

## Preserved logic

No RPG logic was changed:

- Forge still opens Forge Stock + Equipment Loadout.
- Alchemy still opens Alchemy Stock.
- Enchanter still opens Enchanter panel.
- Storage still opens resources/capacity panel.
- Enter Rift Gate still opens map selection.
- Active run still hides bottom navigation.
- Boss chains are unchanged.
- Map selection is unchanged.
- Mage Set equip / unequip is unchanged.
- Gameplay balance is unchanged.

## Preserved systems

- Step 160 Home redesign
- Step 161 Bottom navigation redesign
- Step 162 Pet redesign
- Step 158 FPS/RAM optimization rollback build
- Dead Lake boss chain: Banshi → Grave Warden → Rune Lich
- Nightmare Forest boss chain: Swamp Matriarch → Rat Lord → Moonfang Hunter
