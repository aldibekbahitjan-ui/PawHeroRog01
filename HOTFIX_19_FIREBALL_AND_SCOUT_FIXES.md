# Hotfix 19 — Fireball and Special Scout fixes

Target: PawHero Main App

## Fixed

1. Removed the accidentally introduced autonomous sky-fire attack from ordinary ELITE enemies.
   - A fire area no longer appears merely because a regular elite exists somewhere in the world.
   - Swamp Matriarch's 10% max-HP reaction is now connected to the already existing fire-area attack of the fire champion/elite enemy.

2. Reduced the Broken Order special Scout health multiplier from x5 to x3.

3. Fixed Fireball targeting near the skill controls.
   - Removed the 150 dp untappable strip at the bottom of the battlefield.
   - Fireball targeting is handled by the battlefield canvas, while actual HUD controls retain their own click targets.
   - A target can now be selected beside the skill buttons, but tapping a control still activates that control instead of placing a Fireball target.

## Version

- versionCode: 3
- versionName: 1.0-hotfix19

## Validation

- Kotlin/KTS files parsed with Kotlin PSI: no syntax errors.
- Android XML resources parsed successfully.
- Static checks confirm all three requested fixes.
- Full APK build was not run because the supplied project does not include `gradle-wrapper.jar` and the environment has no Android SDK/Gradle installation.
