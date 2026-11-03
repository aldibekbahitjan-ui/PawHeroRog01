# Step 226 Hotfix 11 — Basic Warm-up Movements

## Summary
Expanded the camera-recognized warm-up from a single marching motion into five selectable basic movements.

## Added warm-up movements
1. March in place — knee/opposite arm lift and return.
2. Arm raises — both arms down, overhead, and back down.
3. Side steps — neutral stance, wide side step, and return.
4. Side bends — centered torso, side bend, and return to center.
5. Half squats — standing, shallow squat, and return to standing.

## User flow
- Select `Warm-up` in the exercise list.
- Select one of the five warm-up movement cards.
- Choose the camera and start the full-screen session.
- The selected movement name, guide, adaptive skeleton, and cycle counter are shown during training.
- Users may complete the five-minute warm-up task across multiple sessions and different warm-up movements.

## Recognition and safety
- Every movement has separate start, active, and transition phases.
- A cycle is counted only after `start -> active -> start`.
- A warm-up minute is still credited only after at least four camera-recognized cycles in that minute.
- Half squats use the existing floor-line and two-foot support validation.
- The existing camera lifecycle, adaptive skeleton, squat reliability, energy split, and calendar fixes remain included.

## Files changed
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Validation
- All five movement routes and detectors are present.
- Warm-up detector functions were compiled separately with Kotlin stubs.
- Kotlin structure and delimiter balance were checked statically.
- Full Android Gradle build was not run because the project does not include `gradle-wrapper.jar`.
- GitHub was not updated.
