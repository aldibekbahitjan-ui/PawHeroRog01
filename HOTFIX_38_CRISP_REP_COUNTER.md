# HOTFIX 38 — Crisp Exercise Rep Counter

Version: 0.5.33.1-crisp-rep-counter

## Fixed
- Reworked Rog exercise rep counting into a deterministic START -> ACTIVE -> START state machine.
- A single high-confidence control-point frame is now enough; medium-confidence phases still require confirmation.
- Short landmark dropouts no longer erase an in-progress repetition (3.2 s tracking grace).
- Squat thresholds now use knee angle plus hip depth to survive front-camera perspective changes.
- Push-up thresholds are calibrated separately for full plank, knee push-ups, and close upper-body framing.
- Floor detection is advisory for squat/push-up/crunch reps and cannot cancel a clear joint-motion phase.
- Plank keeps strict floor/support validation because it is a timed hold.
- Rep callback is committed directly on the confirmed return to START instead of passing through an extra Compose event serial.
- Cooldown reduced to 320 ms; the state machine itself prevents double-counting.

## Based on supplied recordings
- Squat recording showed START and ACTIVE labels while the counter remained at 0.
- Push-up recording showed valid upper/lower phases but intermittent support/landmark changes.

## Changed files
- mobile/src/main/java/com/example/activitypet/phone/RogExerciseTracker.kt
- mobile/build.gradle.kts
