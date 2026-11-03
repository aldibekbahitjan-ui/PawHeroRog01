# Step 226 Hotfix 7 — Fullscreen Training Flow

## Summary
The training UI is split into a simple exercise selection screen and a separate fullscreen camera session.

## New flow
1. Open the Training tab.
2. Select an exercise.
3. Select front or rear camera.
4. Press **Start workout**.
5. The camera opens in a fullscreen dialog.
6. During the session only the essential HUD remains: exercise name, repetition counter, adaptive pose overlay, floor/support feedback, one changing instruction and **Finish**.
7. Finishing the session shows a compact result dialog with repetitions and elapsed time.

## Selection screen changes
- Removed the embedded live camera preview from the initial training screen.
- Removed the counter/status card from the initial screen.
- Kept exercise cards, selected exercise information, camera choice, placement instruction and one primary start button.

## Fullscreen session
- Fullscreen camera overlay hides the underlying AI screen and bottom navigation.
- Adaptive live skeleton and reference guide remain enabled.
- Floor/support detection remains enabled for squats, push-ups and abs.
- Large repetition counter is always visible.
- One short dynamic technique/status hint is shown at the bottom.
- A persistent **Finish** button is shown at the top.
- Accidental finish is protected by a confirmation dialog.

## Result
- Shows selected exercise, repetitions and elapsed time.
- Offers **Done** or **Repeat**.
- Camera-validated repetitions continue to be saved through the existing daily activity callback.

## Files changed
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Validation
- Confirmed the initial selection screen no longer calls `MotionCameraPreviewCard`.
- Confirmed `MotionCameraPreview` is mounted only inside the fullscreen active session for this flow.
- Confirmed start/end callbacks are explicit and active-minute tracking still follows `motionSessionActive`.
- Confirmed adaptive skeleton and floor detection calls remain connected.
- Checked balanced Kotlin brackets, strings and comments with a static scanner.
- Full Android Gradle build was not run because the archive does not contain `gradlew` or `gradle-wrapper.jar`.
- GitHub was not updated.
