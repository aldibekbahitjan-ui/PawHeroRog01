# PawHero Rog — Local Camera Exercise Tracker MVP

## What changed

- The test build remains a separate Android application:
  - applicationId: `com.pawhero.rog`
  - app label: `PawHero Rog`
- The original Survivor-like mode is not exposed by the launcher flow.
- The roguelike MVP now requires real camera-tracked repetitions after level-up.
- The manual `+ repetition` test button was removed.
- Camera processing is local-only. Frames are not uploaded or saved.
- The 90-second challenge timer is retained.
- The reward thresholds are retained:
  - 3 reps: common
  - 6 reps: rare
  - 10 reps: epic
  - 15 reps: mythic

## Supported exercise trackers

1. Squats
2. Push-ups
3. Crunches
4. Arm curls / forearm raises

## Counting rules

A rep is accepted only after a stable cycle:

`START -> ACTIVE -> START`

The tracker also requires:

- required body landmarks visible;
- at least two stable frames in the start/active phase;
- minimum movement duration of 650 ms;
- at least 700 ms between accepted repetitions;
- exercise-specific angle and posture checks.

## Main implementation files

- `mobile/src/main/java/com/example/activitypet/phone/PawHeroRogActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/RogExerciseTracker.kt`
- `mobile/src/main/AndroidManifest.xml`
- `mobile/build.gradle.kts`

## Test notes

This is an MVP heuristic tracker based on CameraX + ML Kit Pose Detection. Thresholds should be calibrated on several real Android phones, body proportions, camera positions, and lighting conditions before production release.
