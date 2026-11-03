# PawHero Rog v0.5.34 — Yoga with MoveNet Thunder

## What was added

- A separate `Yoga` mode next to the existing exercise tracker.
- On-device MoveNet SinglePose Thunder inference through LiteRT.
- Five starter poses: Mountain, Star, Goddess, Warrior II left and right.
- Verified hold targets of 60, 90 or 120 seconds; the default is 60 seconds.
- A short pose-entry and confirmation phase before the hold timer begins.
- The timer advances only while the selected pose passes the pose rules. Brief
  landmark jitter is tolerated; a longer mismatch pauses the verified hold and
  requires pose confirmation again without deleting already verified time.
- Full-screen camera guidance, skeleton overlay, confidence, feedback and hold
  progress.
- Completed yoga sessions are saved in daily statistics and contribute verified
  active minutes and exercise points.
- Yoga UI and coaching phrases were added for English, Russian, Kazakh, Chinese,
  Spanish, Japanese and French.

## Privacy and cost

The model is bundled in `mobile/src/main/assets` and runs locally. Yoga pose
inference does not call a paid API, does not require an API key and does not send
camera frames to a pose-recognition service.

## Existing exercise tracker

The strict ML Kit repetition tracker remains available under `Exercises` and was
kept independent from the new Yoga pipeline.

## Safety

MoveNet recognizes body keypoints; it is not a medical or biomechanical
assessment. The Yoga screen tells the user to stop on pain or dizziness.

## Verification

- `:mobile:assembleDebug` — successful with Gradle 8.7, Android SDK 35 and JDK 17.
- APK package: `com.pawhero.rog`, version code `38`, version name
  `0.5.34-yoga-movenet-thunder`.
- Model input: float32 `[1, 256, 256, 3]`.
- Model output: float32 `[1, 1, 17, 3]`.
- A local LiteRT smoke inference completed with finite output values.
- The uncompressed model asset and LiteRT native runtime are present in the APK.

Real-device calibration is still recommended for different camera distances,
body proportions and lighting before a public release.
