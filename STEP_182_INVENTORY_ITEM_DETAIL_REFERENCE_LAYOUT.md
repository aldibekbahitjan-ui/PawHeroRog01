# Step 182 — Inventory / Item Detail Reference Layout

This step applies the reference visual direction to the RPG inventory-related panels used inside the Tribe building subpanels.

## Base

Based on Step 181:
- Home reference layout is preserved.
- Pet reference layout is preserved.
- Tribe Village Hub layout is preserved.
- Bottom navigation redesign is preserved.
- Stats / Profile / Food reference pass is preserved.
- Rift Map Selection reference layout is preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. Inventory note card

Updated:

- `SpiritPawInventoryNote`

The note card now uses a warmer beige reference-style surface with a medallion icon.

### 2. Stock item cards

Updated:

- `TribeStockItemCard`

Forge and Alchemy stock items now use:
- warmer item-card layout;
- clearer status pill;
- cleaner effect panel;
- compact cost + action row;
- decorative corner asset for unlocked items.

### 3. Equipment loadout

Updated:

- `TribeMageSetForgeCard`
- `SpiritPawLoadoutOption`

The loadout panel now uses:
- reference-style hero/loadout card;
- 2-column loadout choices;
- beige active state;
- compact action buttons;
- clearer Default Hero / Mage Set comparison.

## Preserved behavior

No gameplay logic was changed:

- craft rules are unchanged;
- resource costs are unchanged;
- Forge unlock rules are unchanged;
- Alchemy brew rules are unchanged;
- Mage Set equip/unequip behavior is unchanged;
- inventory remains tied to the existing RPG systems;
- cosmetic inventory rules are unchanged.

## Notes

This step focuses on the existing inventory/stock/loadout areas. A future step can add a standalone full-screen Inventory Codex if needed.

## Next recommended steps

- Step 183 — RPG Gameplay HUD Visual Pass
- Step 184 — Map-specific background art integration
- Step 185 — Enemy / Boss Codex Reference Layout
