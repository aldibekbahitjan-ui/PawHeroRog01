# HOTFIX 38 — Adaptive main Training rep tracker

## Root cause
The previous `v0.5.33.1` fix improved `RogExerciseTracker.kt`, but the screen shown in the latest recording is the main **Training / MotionTrainingTab** flow in `MainActivity.kt`. That flow still used the older strict fixed-angle counter.

## Previous conditions in main Training
- Push-up key shoulder/elbow/wrist landmark likelihood: >= 0.58.
- Push-up full-body ACTIVE angle: < 88°; close-up ACTIVE: < 95°.
- Push-up START: > 168° full-body / > 158° close-up.
- Main counter phase confidence: 0.72 for push-ups and most non-squat exercises.
- Floor/support estimation could invalidate squat/push-up cycles.
- Invalid pose reset was frame-count based.
- Rep cooldown: 1100 ms.
- Camera analysis ran on the main UI executor.

## New adaptive tracker
- Continuous joint-angle signal is passed to a dedicated state machine.
- 5-sample median temporal filter.
- One-frame angle jumps >52° are rejected when confidence is weak.
- User-specific START angle calibration.
- Counts **start -> meaningful excursion -> return**, not a single textbook angle.
- Push-up required excursion: 22° from calibrated start.
- Squat required excursion: 24°.
- ABS: 16°; pull-up: 30°; dumbbell curl: 28°.
- 2.2 s tracking grace without erasing calibration.
- 420 ms duplicate-count protection.
- Supports full push-ups, knee push-ups, and close upper-body side view.
- Floor detection is advisory for reps and no longer cancels a valid joint-motion cycle.
- Main Training CameraX analysis moved off the UI thread and capped around 18 FPS.
- Pose overlay smoothing strengthened and large landmark jumps damped.
- Live counter status now exposes the measured joint angle/amplitude for easier tuning.
