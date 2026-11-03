# Step 226 Hotfix 13 — Interactive RPG Village Lobby

## Added

- Interactive RPG village map based on the supplied `lobby_backscreen.png`.
- Separate transparent building layers supplied in `assets_lobby(4).zip`:
  - Alchemy
  - Druid
  - Enchanter
  - Forge
  - Guild
  - Recruit Hall
  - Storage
- Buildings placed according to the supplied reference composition.
- One-finger map panning after zoom.
- Pinch-to-zoom from 1.0x to 2.8x around the gesture focal point.
- Compact zoom out, reset and zoom in controls.
- Initial 1.08x centered camera so the map can be moved immediately.
- Clickable building assets connected to the existing RPG screens and dialogs.
- Clickable Rift Gate zone connected to the existing run-start flow.
- Compact labels with building names and current level/status.

## Preserved

- Existing building upgrade logic.
- Recruit NPC roster.
- Druid and Rift Pact flow.
- Forge, Alchemy, Enchanter and Storage panels.
- Rift Gate loading flow.
- Currency header and village power panel.
- Training, nutrition, energy, calendar and earlier hotfixes.

## Assets

The supplied PNG assets were alpha-cropped and converted to transparent lossless WebP resources to reduce package size while preserving visual quality.

## Verification

- All new drawable references resolve to files in `drawable-nodpi`.
- Kotlin delimiter and string/comment balance check passed.
- All WebP assets can be decoded and contain transparency where expected.
- Final ZIP integrity was checked with `unzip -t`.
- Full Android Gradle build was not run because the project does not contain `gradlew` or `gradle-wrapper.jar`.
