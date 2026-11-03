# Step 226 Hotfix 17 — Building Screens Unified Style

Base: Step 226 Hotfix 16 (Glass Lobby Labels Header).

## Updated screens

- Guild building dialog
- Allies / Recruit Hall
- Druid Grove and locked Druid state
- Forge upgrade and management entry
- Alchemy upgrade and management entry
- Enchanter upgrade and management entry
- Storage upgrade and management entry
- Hunter sub-screen opened from Allies

## Visual system

All building screens now share the same PawHero app style:

- warm light background;
- white rounded cards;
- restrained building-specific accent colors;
- identical header structure with icon, title, subtitle, status badge and close button;
- consistent information rows and progress bars;
- consistent primary and secondary actions;
- unified typography, corner radii, spacing and borders;
- warm cards for NPCs, Rift Pacts and Hunter training perks.

## Behavior preserved

- building levels and upgrade costs;
- resource checks and locked reasons;
- crafting and brewing;
- enchantment upgrades;
- storage capacity;
- recruited NPC status;
- Druid Rift Pact selection;
- Hunter training and scout action;
- navigation back to the village.

## Validation

- MainActivity.kt parsed with Kotlin PSI: no syntax errors.
- ZIP integrity checked after packaging.
- Full Android Gradle build was not run because the project does not include a working Gradle Wrapper.
