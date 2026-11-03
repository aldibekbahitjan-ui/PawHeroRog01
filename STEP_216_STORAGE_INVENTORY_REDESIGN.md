# Step 216 — Storage Inventory Redesign

Base archive: `activitypet_step_215_enchanter_skill_upgrades.zip`

## Scope
Storage is now treated as the central inventory overview for the RPG village loop.

## Changes
- Reworked the Storage detail panel from a simple resource grid into a full warehouse dashboard.
- Added Storage load status based on the highest material stack:
  - Plenty of space
  - Healthy stock
  - High load
  - Almost full
- Added a capacity progress bar showing the highest stored stack against the current per-material cap.
- Added inventory stat pills:
  - Total stored items
  - Active stacks
  - Prepared outputs
- Grouped materials into clear sections:
  - Core Materials
  - Magic Reagents
  - Boss Trophies
- Added per-resource rows with:
  - icon
  - amount / capacity
  - progress bar
  - usage hint
- Added Prepared Inventory summary:
  - Forge Gear
  - Potions
  - Runes
- Added Next Storage Upgrade plan with:
  - next level
  - next capacity
  - cost
  - upgrade progress
  - build/upgrade button

## Not changed
- No new art assets.
- No gameplay balance changes.
- No map, lobby, run combat, potion effect or enchanter logic changes.

## Validation
Gradle build was not run because this archive does not contain `gradlew` and system Gradle is unavailable in the environment. Static bracket balance checks were performed on `MainActivity.kt`.
