# Step 201 — Exercise Reps to Pet State

This step connects AI Assistant → Motion Training reps to the pet state loop.

## Base

Based on:

`activitypet_step_200_hotfix_restore_joint_angle.zip`

## Updated files

- `shared/src/main/java/com/example/activitypet/engine/PetGameEngine.kt`
- `mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt`
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. DailyStats now stores motion training

Added:

```kotlin
val exerciseReps: Int = 0
val exercisePoints: Int = 0
```

These fields are safe for old saved data because they have default values.

### 2. Motion reps now update app state

When Motion Training counts a clean rep, the app calls:

```kotlin
viewModel.addExerciseRep(exerciseType)
```

Repository stores:

- total exercise reps for the day;
- exercise points for the day;
- small level progress;
- small XP;
- +1 crystal every 10 clean reps.

### 3. Pet state now reacts to exercise

`PetGameEngine.evaluateDay(...)` now converts `exercisePoints` into an activity boost.

This means clean reps can improve:

- pet Mood through the activity/daily score;
- pet Energy through a small energy bonus;
- RPG readiness through progress.

## Balance rules

The integration is capped:

- exercise points can only contribute up to 30% of the daily step target equivalent;
- energy bonus is capped at +12;
- exercise reps are capped per day;
- rewards are small to avoid breaking progression.

## Exercise point values

```text
Push-up: 16 points
Pull-up: 22 points
Squat: 14 points
Abs: 12 points
Dumbbell curl: 10 points
```

## Preserved

- CameraX preview;
- ML Kit Pose Detection;
- strict exercise validation;
- automatic rep counting;
- Calories AI tab;
- Food AI diary flow;
- RPG combat logic.
