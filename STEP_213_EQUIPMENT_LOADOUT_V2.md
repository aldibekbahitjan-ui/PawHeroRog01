# Step 213 — Equipment Loadout V2

Base archive: `activitypet_step_212_hotfix_padding_compile.zip`

## Changes

- Expanded the Rift Run Preparation screen into an equipment-focused pre-run flow.
- Added active combat kit cards:
  - Spirit Hero
  - Mage Caster
- Mage Caster can be prepared/equipped from the preparation screen when owned or when Forge Lv.3 is reached.
- Default Spirit kit can be re-equipped directly from preparation.
- Added Forged Gear panel:
  - lists crafted Forge items;
  - shows their passive effects;
  - marks them as auto-applied modifiers.
- Added Potion Pouch panel:
  - groups brewed Alchemy potions;
  - shows quantities and effects;
  - leaves full potion consumption rules for the next step.
- Kept the original four-slot preview:
  - Weapon
  - Armor
  - Potion
  - Skill
- Updated readiness power calculation to include:
  - active combat kit;
  - crafted forged gear;
  - mage set ownership;
  - potion inventory.

## Preserved

- Village lobby background and bottom navigation unchanged.
- Rift map selection unchanged.
- Existing gameplay screen unchanged.
- No new visual assets added.

## Validation

Gradle build was not run because this archive has no `gradlew`, and system `gradle` is unavailable in the environment.
Performed static bracket/parenthesis checks on `MainActivity.kt`.
