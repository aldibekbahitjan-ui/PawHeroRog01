# Step 156 — Equipment loadout selection

Added a clearer RPG equipment/loadout section for the Tribe Forge.

## What changed

- `Forge Stock` now includes a visible `Hero Equipment Loadout` section.
- The player can clearly see the current active kit:
  - `DEFAULT` — old/default hero
  - `MAGE` — Apprentice Mage Set / Mage Caster
- Added a dedicated `Default Spirit Hero` loadout card.
- Added a clear `Unequip Mage` action.
- Mage Set can still be equipped again after it has been crafted/unlocked.
- Unequipping Mage Set clears `equippedEquipmentIds` and switches `activeCombatKit` back to `CombatKit.SPIRIT_DEFAULT`.

## Gameplay result

When the player removes Mage Set:
- old/default character is used again;
- default skills return:
  - Rift
  - Fireball
  - Push

When Mage Set is equipped:
- Mage Caster kit is active:
  - Flame Rune
  - Frost Rune
  - Cast Spell

## Preserved

- Map selection before Rift Gate.
- Dead Lake boss chain: Banshi → Grave Warden → Rune Lich.
- Nightmare Forest boss chain: Swamp Matriarch → Rat Lord → Moonfang Hunter.
- Dead Lake blocking objects.
- Existing project architecture.
