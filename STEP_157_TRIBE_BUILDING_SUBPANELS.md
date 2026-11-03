# Step 157 — Tribe building subpanels

Cleaned up the initial RPG / Tribe Settlement screen by moving long stock panels into building-specific subpanels.

## Main RPG screen

The main Tribe Settlement screen now focuses on:
- hero / run summary;
- compact resources shortcut;
- village building overview;
- building cards;
- Rift Gate entry.

The long lists are no longer always shown on the initial RPG screen.

## Building-specific panels

Added internal panel navigation:

- `MAIN`
- `STORAGE`
- `FORGE`
- `ALCHEMY`
- `ENCHANTER`

When the player opens a built building:

### Storage
Shows:
- storage upgrade card;
- full resources / material cap panel.

### Forge
Shows:
- forge upgrade card;
- Forge Stock;
- Hero Equipment Loadout;
- Mage Set equip / unequip controls.

### Alchemy
Shows:
- alchemy upgrade card;
- Alchemy Stock.

### Enchanter
Shows:
- enchanter upgrade card;
- placeholder Enchanter Stock panel for future skill enchantments.

## Village interaction

The village nodes now behave like this:

- if the building is not built and resources are available, tapping it builds/upgrades it;
- if the building is already built, tapping it opens its dedicated panel.

## Preserved systems

- Rift map selection.
- Equipment loadout and Mage Set unequip.
- Dead Lake boss chain: Banshi → Grave Warden → Rune Lich.
- Nightmare Forest boss chain: Swamp Matriarch → Rat Lord → Moonfang Hunter.
- Dead Lake blocking objects.
- Existing project architecture.
