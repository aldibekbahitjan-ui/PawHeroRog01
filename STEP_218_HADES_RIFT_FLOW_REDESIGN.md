# Step 218 — Hades-style Rift Flow Redesign

Base archive: `activitypet_step_217_building_asset_foundation.zip`

## Goal
Make Rift Gate and Run Preparation less card-heavy and more ritual / dark-fantasy inspired, while keeping existing gameplay systems intact.

## Changes

### Rift Gate
- Reworked into a Hades-inspired destination ritual screen.
- Added a large hero destination panel with portal glow, threat, reward, best wave and runs.
- Replaced long vertical card flow with:
  - `Rift Gate` top bar;
  - destination omen hero;
  - compact `Enemy Pact` section;
  - horizontal `Choose Rift Map` sigil selector;
  - bottom `Prepare` action.

### Run Preparation
- Reworked into a shorter preparation screen.
- Removed the huge equipment/potion/rune list from the main preparation screen.
- Added compact battle summary:
  - map omen;
  - power vs recommended power;
  - readiness status;
  - compact loadout chips;
  - compact rewards/pact preview.

### Separate Battle Prep window
- Added separate `Battle Prep` dialog for equipment and supplies.
- The detailed loadout screen now opens through `Open Battle Prep` / `Loadout`.
- Existing combat kit, Forge gear, Potion pouch and Enchanter rune logic are reused.

## Not changed
- Village lobby background.
- Bottom navigation.
- Gameplay logic.
- Potion effects from Step 214.
- Enchanter upgrades from Step 215.
- Storage redesign from Step 216.
- Building visual foundation from Step 217.

## Build note
Gradle build was not run because the archive does not contain `gradlew` and system `gradle` is not available in this environment. Static bracket balance checks were completed for `MainActivity.kt`.
