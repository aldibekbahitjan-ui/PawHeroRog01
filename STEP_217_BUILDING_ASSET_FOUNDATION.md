# Step 217 — Building Asset Foundation / Visual Tier Preview

Base archive: `activitypet_step_216_storage_inventory_redesign.zip`

## Scope
This step prepares the RPG village for future building assets without adding or replacing image files yet.

## Changes
- Added a reusable building visual tier model:
  - `BuildingVisualSpec`
  - `buildingVisualStage`
  - `buildingVisualShortStage`
  - `buildingVisualDescription`
  - `buildingVisualSpec`
- Added clear future asset slots:
  - `rpg_forge_plot`
  - `rpg_forge_lv_1` … `rpg_forge_lv_7`
  - `rpg_alchemy_plot`
  - `rpg_alchemy_lv_1` … `rpg_alchemy_lv_7`
  - `rpg_enchanter_plot`
  - `rpg_enchanter_lv_1` … `rpg_enchanter_lv_7`
  - `rpg_storage_plot`
  - `rpg_storage_lv_1` … `rpg_storage_lv_7`
- Added visual stage rules:
  - Not built → Empty Plot
  - Lv.1–2 → Tent Workshop
  - Lv.3–4 → Craft House
  - Lv.5–6 → Grand Hall
  - Lv.7 → Master House
- Added a compact `Village Visual Stage` strip under the RPG lobby header.
- Updated building hotspots to show a small stage label under the building name.
- Updated the Building Upgrade dialog to show:
  - current visual stage;
  - future asset slot name.

## Not changed
- No new generated art assets were imported.
- Existing village background remains unchanged.
- Gameplay, maps, potion effects, Enchanter upgrades, Storage logic and bottom navigation were not changed.

## Validation
Gradle build was not run because this archive does not contain `gradlew` and system Gradle is unavailable in the environment. Static brace/parenthesis/bracket count checks were performed on `MainActivity.kt`.
