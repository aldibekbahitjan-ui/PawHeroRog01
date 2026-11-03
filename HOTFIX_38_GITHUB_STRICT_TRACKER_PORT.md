# PawHero Rog v0.5.33.3 — GitHub Strict Tracker Port

Source used: `aldibekbahitjan-ui/PawHero_1.01`, branch `master`, `MainActivity.kt` motion tracker.

## Why
The adaptive v0.5.33.2 counter could treat a small angle excursion / pose jitter as a complete repetition. This update returns counting to the deterministic PawHero tracker logic from GitHub.

## Main Training
- Removed adaptive amplitude/calibration counter from the counting path.
- Restored deterministic cycle: `START -> ACTIVE -> START = +1`.
- A transition frame can never count a repetition.
- Invalid pose is tolerated briefly but resets the armed cycle after 10 consecutive invalid frames.
- Restored confidence gates: squat/warm-up 0.58, abs 0.56, other repetition exercises 0.72.
- Restored 1100 ms anti-double-count cooldown.
- Restored strict floor/support validation for squat and push-up; crunch floor remains advisory.
- Restored GitHub push-up landmark confidence and setup geometry.
- Restored GitHub push-up thresholds: full-body down <88°, top >168°; close view down <95°, top >158°.
- Kept the newer CameraX background processing and pose smoothing fixes because they improve preview stability without changing rep-count semantics.

## Rog Training Cell
- Ported the same deterministic phase cycle to `RogExerciseTracker.kt`.
- Removed adaptive/soft phase confirmation and 320 ms rapid recount behavior.
- Restored 1100 ms cooldown and 10-invalid-frame reset behavior.
- Restored strict squat thresholds: ACTIVE <=125°, START >=155°.
- Restored strict GitHub push-up geometry/landmark confidence/angles.
- Push-up floor estimate again requires wrist + foot support rather than accepting a knee as the lower support.
- Squat/push-up support geometry is a hard validity gate. Plank remains a strict timed hold.

## Preserved
- Current PawHero Rog/Village/Dead Lake systems.
- Camera stability work from v0.5.31.2/v0.5.33.2.
- No GitHub repository files were modified; GitHub was read-only for this port.
