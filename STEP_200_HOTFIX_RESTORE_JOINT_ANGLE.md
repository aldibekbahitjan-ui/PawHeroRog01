# Step 200 Hotfix — Restore Joint Angle Function

## Fixed issue

Android Studio errors:

```text
Unresolved reference: jointAngleDegrees
Overload resolution ambiguity: Float minus(...)
```

## Cause

The strict validation rewrite in Step 200 accidentally removed the helper function:

```kotlin
private fun jointAngleDegrees(...)
```

All exercise recognizers still call this helper, so Kotlin could not infer the numeric angle values correctly.

## Fix

Restored:

```kotlin
private fun jointAngleDegrees(
    first: PoseLandmark,
    middle: PoseLandmark,
    last: PoseLandmark
): Float
```

## Preserved

- strict exercise validation;
- `validForExercise`;
- START → ACTIVE → START counting;
- CameraX preview;
- ML Kit pose detection;
- AI Calories tab;
- Motion Training tab.
