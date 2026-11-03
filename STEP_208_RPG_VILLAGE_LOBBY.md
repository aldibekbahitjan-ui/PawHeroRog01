# Step 208 — RPG Village Lobby

Base: `activitypet_step_207_hotfix_widthin_import.zip`

## Changes

- Replaced the main RPG lobby presentation with a vertical village/camp background.
- Added `rpg_lobby_twilight_village.webp` to `mobile/src/main/res/drawable-nodpi/`.
- Reworked the main RPG lobby from the old `Tribe Settlement` card/grid layout into a map-like village hub.
- Added overlay UI:
  - `Rift Adventure` header;
  - compact crystal / wave / run information;
  - clickable village hotspots: Guild, Recruit, Forge, Alchemy, Enchanter, Storage;
  - large bottom CTA: `Enter Rift Gate`.
- `Enter Rift Gate` still opens the existing Rift map selection and then starts the existing survivor run.
- Removed the old main-lobby dependency on `TEST: Fill resources` and the large `Village Buildings` grid from the visible RPG lobby.
- Kept existing building subpanels for Forge, Alchemy, Enchanter, and Storage, so current upgrade/craft/brew logic remains reusable.

## Notes

- This is still a static-background lobby. The code structure now separates the village background from live Compose hotspots, so later steps can replace static building art with level-based building sprites.
- Gradle build was not run in this environment because the project archive does not include `gradlew` and system Gradle is not installed.
