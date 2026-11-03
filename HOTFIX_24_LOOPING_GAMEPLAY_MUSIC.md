# Hotfix 24 — Looping gameplay music

- Added the provided OGG track as `mobile/src/main/res/raw/rpg_run_theme.ogg`.
- Music starts immediately when the Spirit Survivor combat run becomes active.
- Playback loops continuously for the whole run.
- Music pauses when the app goes to the background and resumes when the game returns to the foreground.
- The MediaPlayer is stopped and released when the run screen closes, preventing duplicate players and audio leaks.
- Music volume is set to 45% to leave room for combat sound effects.
- Updated mobile version to `versionCode 8`, `versionName 1.0-hotfix24`.
