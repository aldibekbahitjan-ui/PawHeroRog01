# Step 199 — Automatic Exercise Rep Counter

This step adds automatic repetition counting to AI Assistant → Motion Training.

## Base

Based on:

`activitypet_step_198_hotfix_clean_path_build_cache.zip`

## Updated file

- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. Rep phase model

Added:

```kotlin
enum class MotionRepPhase {
    START,
    ACTIVE,
    TRANSITION,
    UNKNOWN
}
```

`MotionDetectionUi` now includes:

```kotlin
val repPhase: MotionRepPhase
```

### 2. Automatic counter state machine

The counter now works by phase transitions:

```text
START → ACTIVE → START = +1 rep
```

Debounce protection:

```text
850 ms minimum between counted reps
```

This prevents duplicate counts from noisy pose frames.

### 3. Exercise counting rules

Implemented automatic counting for:

- Squats: `standing → squat down → standing`
- Push-ups: `arms straight → push-up down → arms straight`
- Abs / crunches: `start position → crunch up → start position`
- Pull-ups: `bottom hang → pull-up lift → bottom hang`
- Dumbbell curls: `arm extended → curl up → arm extended`

### 4. UI update

Removed the temporary manual `+1 test` button.

The hero card now shows:

- `Start auto`
- `Stop auto`
- `Reset`
- live counter status:
  - `Auto counter is listening`
  - `Movement phase detected — return to start`
  - `+1 rep counted`
  - `Waiting for a cleaner body position`

### 5. Preserved behavior

No unrelated app logic was changed:

- Calories AI tab unchanged.
- Gemini Food AI unchanged.
- CameraX preview unchanged.
- ML Kit pose detection unchanged.
- RPG unchanged.
- Pet state unchanged.
- Health Connect unchanged.

## Important usage note

For best counting:

- keep the full body / target joints visible;
- use side angle for push-ups, abs, and dumbbell curls;
- use front or side angle for squats;
- keep upper body and bar area visible for pull-ups.

## Build note

Do not extract the project into a folder containing `!`.

Good:

```text
C:\Users\aldib\Desktop\ActivityPet199
```

Bad:

```text
C:\Users\aldib\Desktop\199!
```
