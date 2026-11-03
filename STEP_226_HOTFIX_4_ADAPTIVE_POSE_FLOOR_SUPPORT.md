# Step 226 Hotfix 4 — Adaptive Pose Skeleton & Floor Support

## Base
`activitypet_step_226_hotfix_3_calendar_daily_stats_fix.zip`

## Added

### Adaptive live skeleton
- The camera analyzer now sends normalized ML Kit pose landmarks to the Compose overlay.
- A live skeleton follows the detected user instead of requiring the user to fit a fixed silhouette.
- Landmark positions are smoothed between frames to reduce jitter.
- Front-camera coordinates are mirrored to match the preview.
- Preview and image analysis now use the same 4:3 aspect ratio for closer overlay alignment.

### Adaptive exercise guide
- The reference guide automatically moves and scales to the detected body bounds.
- For horizontal exercises, the guide flips according to the user's facing direction.
- The guide preserves the exercise template instead of copying incorrect joint angles.

### Floor/support estimation
- Added joint-based floor-line estimation for:
  - squats;
  - push-ups;
  - abs/crunches.
- Squats use both feet/ankles/heels as support anchors.
- Push-ups use wrist plus foot/ankle support.
- Abs use hip plus foot support.
- A green floor line is drawn when support is detected; an orange state is shown when support is incomplete or unstable.
- Repetitions are blocked for floor-dependent exercises until required support points are visible and the support line is accepted.

### UX feedback
- Added camera messages such as:
  - `Скелет подстраивается под вас`;
  - `Покажите пол и точки опоры`;
  - `Пол найден`;
  - `Проверьте упор в пол`.
- The training status card now reports whether floor and support are recognized.

## Changed files
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `STEP_226_HOTFIX_4_ADAPTIVE_POSE_FLOOR_SUPPORT.md`
- `STEP_226_HOTFIX_4_STATIC_PRECHECK_REPORT.json`

## Preserved
- CameraX exercise flow;
- ML Kit pose recognition;
- repetition phase logic;
- daily stats calendar fix;
- RPG splashscreen assets;
- Health Connect, Gemini, RPG and saved progress.

## Technical limitation
This hotfix estimates the floor from visible body support landmarks. It does not perform semantic scene segmentation or ARCore depth-plane detection. This keeps the feature compatible with more Android devices and avoids adding a second heavy vision model.

## Validation
- Required adaptive-pose and floor-support symbols found.
- Old fixed-overlay API removed.
- Kotlin bracket/string/comment structure check passed.
- Calendar full-date click fix remains present.
- Five current RPG splashscreen assets remain present.
- ZIP integrity checked after packaging.
- Gradle build was not run because the archive has no executable Gradle wrapper or wrapper JAR and system Gradle is unavailable.
- GitHub was not updated.
