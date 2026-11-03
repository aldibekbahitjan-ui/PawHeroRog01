# STEP 175 — Scene Backgrounds Integration

Applied the three new fantasy scene artworks as real screen backdrops inside the app.

## What changed
- Added full-screen illustrated background scenes to the main UI flow.
- Added a reusable `SpiritPawSceneBackdrop()` composable with a dark readability overlay.
- Imported 3 new background assets into `mobile/src/main/res/drawable-nodpi/`.

## Screen mapping
- **Home** → `spiritpaw_bg_home_moonlake_01`
- **Chronicle / Stats** → `spiritpaw_bg_home_moonlake_01`
- **Profile / Avatar Forge** → `spiritpaw_bg_home_moonlake_01`
- **Pet** → `spiritpaw_bg_pet_shrine_01`
- **Food AI / Oracle** → `spiritpaw_bg_pet_shrine_01`
- **Tribe Settlement** → `spiritpaw_bg_tribe_village_01`

## Files updated
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/src/main/res/drawable-nodpi/spiritpaw_bg_home_moonlake_01.png`
- `mobile/src/main/res/drawable-nodpi/spiritpaw_bg_tribe_village_01.png`
- `mobile/src/main/res/drawable-nodpi/spiritpaw_bg_pet_shrine_01.png`

## Notes
- Backgrounds are intentionally overlaid with a dark gradient so cards and text remain readable.
- This step is visual/UI only and does not change gameplay logic.
