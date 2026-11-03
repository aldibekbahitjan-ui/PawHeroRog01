# Step 226 Hotfix 9 — Squat Counter Reliability Fix

## Problem
Squats were visible to the live skeleton and the floor line was detected, but repetitions stayed at zero.

## Root causes
- The squat detector selected the best shoulder, hip, knee and ankle independently. On a front-facing person this could combine landmarks from different body sides and produce an unstable knee angle.
- The old setup validation required a nearly upright torso during every frame. A normal forward torso lean in the lower squat position could mark the movement invalid and reset the repetition cycle.
- The standing/down phase confidence thresholds were stricter than the displayed movement required.
- A single temporarily missing landmark could erase the detected start and lower phases.

## Changes
- Added consistent left/right squat landmark chains.
- Uses the average knee angle of both reliable legs when both are visible.
- Relaxed squat setup validation so a normal controlled torso lean is accepted.
- Squat phases now use practical thresholds:
  - standing: knee angle >= 155 degrees
  - lower position: knee angle <= 125 degrees
- Added a short 10-frame grace period before an invalid pose resets the repetition cycle.
- Lowered only the squat phase confidence gate to 0.58; other exercise gates remain unchanged.
- Added Russian live feedback for the squat phases.

## Expected cycle
Standing -> lower position -> standing = one repetition.

## Files changed
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Validation
- Confirmed old mixed-side squat landmark selection is no longer used.
- Confirmed old strict upright-only validation is no longer referenced.
- Confirmed the state cycle can preserve a squat through brief landmark loss.
- Checked Kotlin delimiter balance.
- ZIP integrity checked.
- Full Android Gradle build was not run because the project archive does not include an executable Gradle wrapper JAR.
- GitHub was not updated.
