# Step 209 — Building Upgrade Panels

Base archive: `activitypet_step_208_hotfix_compact_navy_lobby.zip`

## Goal
Make the new RPG village lobby interactive: tapping a building opens a compact dark-blue building panel instead of immediately jumping into the old full-screen management screen.

## Changes

### RPG Village Lobby
- Added `RpgVillageBuildingSheetType` for village building interactions.
- Added `TribeBuildingUpgradeDialog` in the app palette:
  - dark navy background;
  - cream title text;
  - purple action button;
  - compact info rows.
- Added `RpgBuildingInfoRow` for reusable panel rows.

### Building panels
Each building now has a panel with:
- building name;
- icon;
- level/status;
- description;
- current bonus;
- next bonus;
- upgrade/build cost;
- requirement/status;
- `Manage` button if the building is already built and has an old detailed subpanel;
- `Build` / `Upgrade` button when available.

### Included buildings
- Guild — future camp feature panel.
- Recruit — future crew feature panel.
- Storage — build/upgrade + manage old storage panel.
- Forge — build/upgrade + manage old forge panel.
- Alchemy — build/upgrade + manage old alchemy panel.
- Enchanter — build/upgrade + manage old enchanter panel.

## Notes
- Existing detailed subpanels were preserved.
- Existing build/upgrade callbacks were reused.
- Existing Rift Gate behavior was preserved.
- Background and bottom navigation were not changed.

## Validation
Gradle build was not run because the project archive does not include `gradlew` and system `gradle` is not installed in the environment.
Static checks performed:
- `MainActivity.kt` braces balanced.
- Kotlin edit reviewed around the modified composables.
- ZIP archive created.
