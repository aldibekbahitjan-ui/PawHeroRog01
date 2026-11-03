# Step 226 Hotfix 5 — IntArray mapNotNull Compile Fix

## Problem
Android Studio reported unresolved references in `MainActivity.kt` around the helper used by floor detection:

- `mapNotNull` could not be resolved for the receiver;
- lambda variable `it` was unresolved.

`vararg types: Int` is represented as an `IntArray`. In the project's Kotlin configuration, the expected `mapNotNull` overload is not available for that primitive-array receiver.

## Fix
The expression:

```kotlin
types.mapNotNull { visible(it) }.maxByOrNull { it.position.y }
```

was replaced with a direct loop over the `IntArray`. The helper still selects the visible landmark with the greatest Y coordinate, so the floor-detection behavior is unchanged.

## Changed file
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Scope
No other UI, exercise validation, repetition counting, floor-contact, calendar, RPG, persistence, or splashscreen logic was changed.

## Verification
- The failing `types.mapNotNull` call is no longer present.
- The replacement helper was compiled separately with `kotlinc` using minimal compatible stubs.
- The previously added calendar date-key fix remains present.
- Adaptive pose and floor-support logic remains present.
- Final ZIP integrity was checked.
- Full Android Gradle build was not run because the archive has no `gradle-wrapper.jar` and no system Gradle executable is available.
- GitHub was not updated.
