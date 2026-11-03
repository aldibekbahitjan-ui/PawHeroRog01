# Step 226 — RPG Mode Portal Loading Screen

## Base version

`activitypet_step_225_hotfix_9_pawhero_launch_loading_screen(2).zip`

## Purpose

Adds a dedicated RPG transition/loading screen that appears when the user enters the RPG tab. The regular app launch loading screen remains unchanged.

## Implemented flow

1. User taps the RPG tab from another application section.
2. The normal bottom navigation is temporarily hidden.
3. A full-screen portal sequence is displayed.
4. Five forest states transition from a bright safe forest into the darker pixel-art Rift atmosphere.
5. The purple portal remains the visual anchor in every stage.
6. One loading message changes above a persistent progress bar.
7. After the final stage, the existing RPG Village opens automatically.

## Visual implementation

- Added five optimized WEBP backgrounds at 941 × 1672.
- Stages 1–3 use the approved light-to-dark forest progression.
- Stages 4–5 use the revised, less toxic purple balance and stronger game-like pixel treatment.
- The final stage keeps subtle distant monster eyes/silhouettes without making them the primary focus.
- Added a dark transparent gradient for text readability.
- Added `PawHero` and localized RPG mode labels at the top.
- Added a semi-transparent dark loading panel with a restrained purple border.
- Added animated stage crossfades and an animated percentage/progress bar.
- The loading overlay consumes taps so users cannot accidentally interact with the screen underneath.

## Loading stages

Russian copy:

1. `Пробуждаем портал…`
2. `Собираем путь в Разлом…`
3. `Синхронизируем героя…`
4. `Разлом искажает лес…`
5. `Открываем Разлом…`

Localized variants are included for EN, RU, KK, ZH, ES, JA and FR.

## Changed files

1. `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
   - Added RPG entry-loading state and stage timing.
   - Intercepts navigation to the RPG tab.
   - Hides bottom navigation during the transition.
   - Opens the existing RPG screen after loading completes.
   - Draws the loading screen as a full-screen overlay without resetting the active app state.

2. `mobile/src/main/java/com/example/activitypet/phone/RpgModeLoadingScreen.kt`
   - New dedicated Compose loading screen.
   - Localized loading copy.
   - Five-stage background mapping.
   - Crossfade, progress animation, percentage and transparent loading panel.

3. New drawable resources:
   - `rpg_loading_stage_1.webp`
   - `rpg_loading_stage_2.webp`
   - `rpg_loading_stage_3.webp`
   - `rpg_loading_stage_4.webp`
   - `rpg_loading_stage_5.webp`

## Preserved logic

The update does not intentionally change:

- Home UI and calculations;
- AI Assistant and Gemini submit flow;
- rewarded action logic;
- Health Connect;
- CameraX and exercise recognition;
- profile or statistics data;
- RPG Village, Rift Gate, Battle Prep or battle gameplay;
- saved RPG progress;
- existing PawHero app-launch loading screen.

## Build and verification

### Gradle build

Not run. The project archive contains `gradle-wrapper.properties`, but does not include `gradlew` or the Gradle wrapper JAR, and no system Gradle executable is installed.

### Static checks completed

- Kotlin delimiter/structure scan for both changed Kotlin files — passed.
- Kotlin compiler parsing attempt — no syntax-oriented parser errors found; unresolved Android/Compose references are expected without the Android Gradle classpath.
- Required resource-reference check — passed.
- Five WEBP files decode successfully at 941 × 1672 — passed.
- Diff scope check against the base ZIP — only the intended Kotlin files and five new resources differ before documentation/report creation.
- Final ZIP integrity check — required after packaging.

## GitHub

GitHub was not changed.
