# PawHero Rog v0.5.36 — bundled voice coach

## Voice pack

- Integrated all 54 supplied Russian soft-female OGG/Opus recordings.
- Audio is bundled in the APK and requires no network connection or TTS API.
- Each recording is addressed through a stable `PawHeroVoiceCue` identifier,
  independent of UI text and localization.

## Yoga

- Mapped MoveNet pose-rule failures to the matching arm, leg, stance and torso
  recordings.
- Added stable-error confirmation and per-command cooldowns to prevent chatter.
- Added spoken pose recognition, lost-pose recovery, 30/10 second milestones,
  completion and stop messages.

## Exercise tracking

- Added spoken camera and floor-placement guidance.
- Added push-up phase coaching, counted/incomplete rep feedback and torso-loss
  feedback.
- Added signed shoulder-to-ankle body-line checks to distinguish hips that are
  too high from a sagging pelvis.
- Added a visible voice-coach on/off control.

## Playback safety

- Plays only one current instruction; stale corrections are not queued.
- Briefly ducks other audio using Android audio focus.
- Releases MediaPlayer and audio focus when the training UI is disposed.
