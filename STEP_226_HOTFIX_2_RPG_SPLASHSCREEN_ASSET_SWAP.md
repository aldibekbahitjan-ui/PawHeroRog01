# Step 226 Hotfix 2 — RPG Splashscreen Asset Swap

## Summary
Replaced the previous RPG run-start loading backgrounds with the new five splashscreen images provided by the user and removed the old background assets from the project.

## What changed
- Replaced the five old `rpg_loading_stage_*.webp` images with the new user-provided `rpg_splashscreen_*.png` images.
- Updated `RpgModeLoadingScreen.kt` to reference the new drawable resource names.
- Deleted the old RPG loading background files from `drawable-nodpi`.

## Files changed
- `mobile/src/main/java/com/example/activitypet/phone/RpgModeLoadingScreen.kt`
- `mobile/src/main/res/drawable-nodpi/rpg_splashscreen_1.png`
- `mobile/src/main/res/drawable-nodpi/rpg_splashscreen_2.png`
- `mobile/src/main/res/drawable-nodpi/rpg_splashscreen_3.png`
- `mobile/src/main/res/drawable-nodpi/rpg_splashscreen_4.png`
- `mobile/src/main/res/drawable-nodpi/rpg_splashscreen_5.png`
- Removed:
  - `mobile/src/main/res/drawable-nodpi/rpg_loading_stage_1.webp`
  - `mobile/src/main/res/drawable-nodpi/rpg_loading_stage_2.webp`
  - `mobile/src/main/res/drawable-nodpi/rpg_loading_stage_3.webp`
  - `mobile/src/main/res/drawable-nodpi/rpg_loading_stage_4.webp`
  - `mobile/src/main/res/drawable-nodpi/rpg_loading_stage_5.webp`

## Validation
- Confirmed all five new images are present and each has resolution `941 x 1672`.
- Confirmed no remaining references to `rpg_loading_stage_*` in the codebase.
- Kotlin file structure checked statically.
- Gradle build not run because `gradlew`/wrapper execution is unavailable in this environment.
- GitHub not updated.
