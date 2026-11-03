# HOTFIX 36 — Dead Lake board + custom cell assets

Version: `0.5.32-dead-lake-board` (`versionCode 31`).

## Changes
- User-provided graveyard image is now the in-run background for `DEAD_LAKE`.
- Added a separate 57-cell route for Dead Lake; coordinates follow the visible stone road on the graveyard artwork.
- Cells #1 and #28 remain fixed campfires for compatibility with existing board generation rules.
- User-provided 4×4 cell sheet was cut programmatically; the black outer background was removed to transparent alpha without image generation.
- Dead Lake uses its own visual cell set for battle, training, campfire, treasure, gold, portal, elixir, shop/magic, magic orb and special/crown encounters.
- Nightmare Forest / original board background, coordinates and cells are unchanged.
- Existing Roguelike gameplay, rewards, skills, modal dice guard and exercise-camera fixes are preserved.
