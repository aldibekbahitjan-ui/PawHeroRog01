# PawHero Rog v0.5.37 — Minimal AI

## AI nutrition chat

- Removed the large welcome/action block and the preset meal-plan button.
- Empty chat now explains text questions and food-photo analysis without duplicating the camera/gallery controls.
- Added an explicit note that calorie and macro estimates depend on portion size and ingredients.
- Meal-plan requests now require the conversation to confirm allergies, intolerances, medical dietary restrictions, dietary pattern, and the user's goal before a personalized plan is generated.
- Recent chat turns are included in the nutrition request so the safety questions and answers remain in context.

## Training catalog

- Removed Warm-up from the visible training catalog.
- Exercises use a two-column grid: squats, push-ups, sit-ups, pull-ups, and biceps curls.
- Yoga poses use the same compact two-column selection pattern.
- Exercise targets (10/15/20 repetitions), yoga duration (60/90/120 seconds), and Voice Coach are configured in a short pre-start dialog.
- Exercise sessions finish automatically when the selected target is reached.
- Camera selection was removed from the catalog and moved to the active full-screen exercise camera.
- A compact 3–5 minute warm-up recommendation is shown before an exercise starts.

## Compatibility and verification

- Existing ML Kit exercise tracking, MoveNet Thunder yoga tracking, and Voice Coach playback are preserved.
- Android version: `versionCode 41`, `versionName 0.5.37-minimal-ai`.
- `:mobile:compileDebugKotlin`: passed.
- `:mobile:assembleDebug`: passed on JDK 17.
- APK signature verification: passed (debug v2 signature).
- Voice assets: 54 OGG files in source and 54 OGG files in APK.
- MoveNet Thunder asset SHA-256: `8014d8fe22285265f52aa1cea84056b7704f75adf12341a7712d4cb28bd1d9b6` in both source and APK.
