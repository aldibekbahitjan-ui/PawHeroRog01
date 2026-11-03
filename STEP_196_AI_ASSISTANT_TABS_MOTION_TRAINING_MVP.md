# Step 196 — AI Assistant Tabs + Motion Training MVP

## Base

Based on Step 195:
- Dark Minimal Tabs Rebalance is preserved.
- Home dark minimal style is preserved.
- App icon scale hotfix is preserved.
- RPG and pet systems are unchanged.

## User request

Add Motion Training into the AI Assistant section and split AI into two tabs:

1. Calories — existing calorie / meal AI assistant.
2. Motion Training — exercise counter module.

Target exercises:
- push-ups;
- squats;
- abs / crunches;
- pull-ups;
- dumbbell curls.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. Added AI Assistant tabs

Added:

```kotlin
private enum class AiAssistantTab {
    CALORIES,
    MOTION
}
```

The AI screen now has a tab switcher:

- `Calories`
- `Motion Training`

### 2. Preserved existing calorie AI

The previous Food Oracle / meal analysis flow remains inside the `Calories` tab:

- camera meal scan;
- gallery meal scan;
- text meal input;
- Gemini food analysis;
- chat history;
- save meal result flow.

### 3. Added Motion Training MVP tab

Added:

```kotlin
private enum class MotionExerciseType {
    SQUAT,
    PUSH_UP,
    ABS,
    PULL_UP,
    DUMBBELL
}
```

Added new composables:

- `AiAssistantTabSwitcher(...)`
- `AiAssistantTabButton(...)`
- `MotionTrainingTab(...)`
- `MotionTrainingHero(...)`
- `MotionExerciseCard(...)`
- `MotionTrainingSafetyCard(...)`

### 4. Motion Training UI

The new Motion Training tab includes:

- exercise selector;
- selected exercise hero card;
- reps counter;
- Start / Stop button;
- Reset button;
- `+1 test` button for UI/MVP testing before camera tracking;
- setup note for CameraX + pose detection.

### 5. Exercise types included

- Squats
- Push-ups
- Abs / crunches
- Pull-ups
- Dumbbell curls

## Important limitation

This is a safe MVP UI step.

It does **not** connect CameraX or pose detection yet. The counter has a temporary `+1 test` button so the UI and state flow can be tested without adding new camera/ML dependencies.

Camera-based automatic counting should be added in the next step.

## Next recommended step

Step 197 — CameraX + Pose Detection integration:

- open camera inside Motion Training;
- show camera preview;
- request camera permission;
- connect pose detector;
- draw body landmarks overlay;
- prepare automatic rep counting.

## Preserved behavior

No existing logic was changed:

- Food AI logic unchanged.
- Meal chat unchanged.
- Health Connect unchanged.
- RPG combat unchanged.
- Pet state unchanged.
- Profile calculations unchanged.
- Theme switching unchanged.
