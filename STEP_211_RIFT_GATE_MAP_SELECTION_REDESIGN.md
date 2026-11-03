# Step 211 — Rift Gate Map Selection Redesign

Base archive: `activitypet_step_210_building_progress_feedback.zip`

## Goal
Make the flow after pressing **Enter Rift Gate** clearer and more game-like.

## Changes
- Redesigned `RiftMapSelectionDialog` into a preview-first Rift Gate selector.
- Map cards no longer start the run immediately.
- Tapping a map now previews/selects it.
- A separate bottom CTA starts the selected map: **Enter Rift Gate**.
- Added selected map hero banner with:
  - map background art;
  - title and biome subtitle;
  - best wave;
  - total runs;
  - reward type;
  - tags.
- Kept the boss codex and common enemy preview.
- Updated map card action label from `START/ENTER` to `READY/VIEW` so the user understands cards are for preview.
- Kept existing real maps and run logic unchanged.

## Files touched
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Notes
- No new assets added.
- Existing background resources are reused.
- Bottom navigation, RPG village lobby, Enter Rift Gate button, and survivor gameplay are unchanged.
- Gradle build was not run because the archive has no `gradlew` and system Gradle is unavailable.
- Static validation: bracket balance checked for `MainActivity.kt`.
