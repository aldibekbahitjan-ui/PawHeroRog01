# Step 210 — Building Progress Feedback

Base archive: `activitypet_step_209_hotfix_manage_first.zip`

## Goal
Improve the RPG village lobby and building management loop without adding new visual asset layers yet.

## Changes applied

### 1. Building types and future asset structure
Added a typed building layer foundation:

- `BuildingType`
- `buildingAccentColor(type)`
- `buildingSecondaryAccentColor(type)`
- `buildingLevelTier(level)`
- `buildingAssetName(type, level)`

This prepares the code for future layered assets such as:

- `rpg_forge_lv_1`
- `rpg_forge_lv_2`
- `rpg_alchemy_lv_1`
- `rpg_enchanter_lv_1`
- etc.

No new assets were added in this step.

### 2. Compact colored BuildingHotspot badges
Updated the lobby building labels with compact type-based accents:

- Forge: orange/fire accent
- Alchemy: purple/green accent
- Enchanter: blue/magic accent
- Storage: gold/storage accent
- Guild: muted gold
- Recruit: slate/crew accent

The level badge is now integrated into the compact hotspot style.

### 3. Upgrade dialog progress information
The building upgrade dialog now shows:

- Current bonus
- Next level bonus
- Upgrade progress text
- A visual upgrade progress bar
- Cost
- Status / requirement

### 4. Manage-first priority
The building dialog layout now treats `Manage` as the main action and `Build / Upgrade` as the secondary action.

The existing Step 209 manage-first behavior is preserved:

- Built buildings still open their Manage panel first from the village lobby.
- Unbuilt or locked plots open the Build / Upgrade dialog.

### 5. Snackbar feedback
Added snackbar feedback after build/upgrade attempts:

- `Building upgraded`
- `Building built`
- `Not enough resources`

Snackbar host support was added to both the village lobby and subpanel container.

## Files changed

- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `STEP_210_BUILDING_PROGRESS_FEEDBACK.md`

## Build note
Gradle build was not run in this environment because the archive does not include `gradlew` and system Gradle is unavailable.
Static checks were performed for balanced Kotlin brackets and key call signature consistency.
