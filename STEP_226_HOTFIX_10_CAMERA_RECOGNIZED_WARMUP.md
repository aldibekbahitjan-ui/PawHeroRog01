# Step 226 Hotfix 10 — Camera-recognized warm-up

## Previous behavior
The daily task "Warm up for 5 minutes" used the general `activeMinutes` value. There was no dedicated warm-up exercise or camera validation, so any active training minute could satisfy the task.

## New warm-up mode
A new `MotionExerciseType.WARM_UP` mode was added to the training selector.

The camera recognizes a guided standing warm-up:
- neutral standing position;
- one knee and/or arm raised;
- return to neutral standing position.

The complete sequence `START -> ACTIVE -> START` counts as one warm-up cycle.

## Validated warm-up minutes
A dedicated `warmupMinutes` field was added to `DailyStats`.

A warm-up minute is credited only when:
- the active exercise is `WARM_UP`;
- the camera detected at least 4 complete warm-up cycles during the minute.

Simply leaving the camera open does not progress the warm-up task.

Each credited warm-up minute also increments the general `activeMinutes` value, so it contributes to the overall activity goal.

## Daily task
The task now uses:
- progress: `warmupMinutes / 5`;
- completion: `warmupMinutes >= 5`.

## UI changes
- Warm-up is the default selected training mode.
- Added a dedicated warm-up card, icon, pose guide and camera placement instructions.
- The fullscreen counter displays `ЦИКЛОВ` for warm-up instead of `ПОВТОРЕНИЙ`.
- The result dialog displays the number of recognized warm-up cycles.

## Files changed
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt`
- `shared/src/main/java/com/example/activitypet/engine/PetGameEngine.kt`

## Validation
- Confirmed all `MotionExerciseType` branches include `WARM_UP`.
- Confirmed the dedicated recognizer is connected to pose analysis.
- Confirmed the daily task no longer uses general active minutes for warm-up completion.
- Kotlin bracket/string/comment structure checked for modified files.
- Full Android Gradle build was not run because the archive has no usable Gradle Wrapper JAR.
- GitHub was not updated.
