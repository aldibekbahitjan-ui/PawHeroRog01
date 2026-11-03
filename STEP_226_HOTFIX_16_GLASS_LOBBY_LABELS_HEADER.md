# Step 226 Hotfix 16 — Glass lobby labels and header

Updated the interactive RPG village lobby UI to match the approved reference styling.

## Changes
- Restored a translucent dark glass panel behind the RPG Village title and currencies.
- Added subtle light borders and rounded corners to the main header.
- Added separate translucent currency capsules for crystals and coins.
- Restored translucent dark nameplates below all village buildings.
- Nameplates use each building's accent color for the border, separator, and status/level.
- Restored the matching translucent Rift Gate nameplate.
- Preserved the standalone "Войти в Rift Gate" action button.
- Preserved the Hotfix 15 cleanup: no power/objective card, no zoom controls, and no gesture hint.
- Building coordinates, sizes, click areas, map gestures, assets, and navigation remain unchanged.

## Validation
- Kotlin delimiter/static structure check passed for MainActivity.kt.
- Target composable functions occur once each.
- ZIP integrity test passed.
- Full Android Gradle build was not run because the project does not contain a working Gradle Wrapper JAR.
