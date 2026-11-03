# Step 226 Hotfix 1 — Run-start RPG Loading and Portal Alignment

## Base version

`activitypet_step_226_rpg_mode_portal_loading_screen.zip`

## Fixed behavior

### Loading trigger

- Removed the RPG loading sequence from the bottom-navigation transition into the RPG Village.
- Opening the RPG tab now immediately opens the existing village/lobby.
- The five-stage loading sequence now starts only after the user confirms `Start Rift Run` in Run Preparation.
- The actual `SpiritSurvivorScreen` run starts only after the fifth loading stage has completed.
- The bottom navigation is hidden during both loading and active gameplay.

### No empty frame between backgrounds

- Removed `Crossfade` from the five-background sequence.
- All five WEBP resources are resolved and kept mounted from the first loading-screen composition.
- Stage switching is performed by changing image alpha between already mounted, fully opaque images.
- This avoids a white/black blank frame caused by decoding the next resource during the transition.

### All five images are visible

- Added five explicit stage durations:
  - stage 1 — 900 ms;
  - stage 2 — 900 ms;
  - stage 3 — 900 ms;
  - stage 4 — 900 ms;
  - stage 5 — 950 ms.
- The gameplay screen is opened only after all five durations finish.

### Portal alignment

All five source backgrounds were normalized to the same 941×1672 canvas and re-framed around a common portal anchor.

Measured portal centers after alignment:

- Stage 1: approximately `(470.0, 937.5)`;
- Stage 2: approximately `(470.5, 937.0)`;
- Stage 3: approximately `(470.0, 937.0)`;
- Stage 4: approximately `(470.0, 937.0)`;
- Stage 5: approximately `(470.0, 936.5)`.

The maximum center movement is approximately one source pixel, so the portal remains visually fixed while the forest changes.

## Changed files

1. `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
   - Removed loading interception when selecting the RPG tab.
   - Added run-loading state inside `ConquestHubScreen`.
   - Connected the loading sequence to the final `Start Rift Run` callback.
   - Starts gameplay after all five loading stages.

2. `mobile/src/main/java/com/example/activitypet/phone/RpgModeLoadingScreen.kt`
   - Removed `Crossfade`.
   - Preloads and keeps all five background painters mounted.
   - Performs gap-free direct stage switching.

3. `mobile/src/main/res/drawable-nodpi/rpg_loading_stage_1.webp`
4. `mobile/src/main/res/drawable-nodpi/rpg_loading_stage_2.webp`
5. `mobile/src/main/res/drawable-nodpi/rpg_loading_stage_3.webp`
6. `mobile/src/main/res/drawable-nodpi/rpg_loading_stage_4.webp`
7. `mobile/src/main/res/drawable-nodpi/rpg_loading_stage_5.webp`
   - Re-framed to keep the portal in the same position and scale.

8. `STEP_226_HOTFIX_1_STATIC_PRECHECK_REPORT.json`
   - Static verification and file hashes.

## Verification

- Kotlin delimiter/string/comment-aware balance check for modified Kotlin files — passed.
- Old RPG-entry loading state references — absent.
- Run-start loading hook — found.
- Five stage durations — found.
- All five backgrounds referenced and mounted — passed.
- Crossfade removal — verified.
- All five WEBP files decode as 941×1672 — passed.
- Portal center alignment — passed.
- ZIP integrity — checked after packaging.

## Gradle build

Not run. The project does not include an executable `gradlew` or `gradle-wrapper.jar`, and system Gradle is unavailable.

## GitHub

GitHub was not changed.
