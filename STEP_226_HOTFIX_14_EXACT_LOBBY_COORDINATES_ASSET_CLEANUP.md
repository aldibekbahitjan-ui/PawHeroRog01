# Step 226 Hotfix 14 — Exact Lobby Coordinates and Asset Cleanup

## Updated placement

The interactive village now uses the supplied 941 × 1672 design coordinate system.
For every building, X and Y are treated as the center of the displayed asset. Width and height are applied independently instead of deriving height from an old aspect ratio.

- Alchemy: center 305,294; size 161 × 212
- Druid: center 253,602; size 216 × 203
- Enchanter: center 481,786; size 241 × 249
- Forge: center 230,1086; size 178 × 185
- Storage: center 632,1071; size 175 × 154
- Guild: center 695,608; size 227 × 153
- Recruit: center 730,176; size 284 × 338

## Asset replacement

- Replaced all seven building resources with the latest supplied PNG assets.
- Alpha-cropped each source asset.
- Converted each asset to transparent lossless WebP.
- Removed the previous seven processed building files before writing the replacements.
- Removed the two unused legacy lobby background resources:
  - `rpg_lobby_twilight_village.webp`
  - `rpg_lobby_friendly_village.webp`
- Retained `rpg_village_interactive_background.webp` as the active lobby background.

## Preserved

- Map panning and pinch zoom.
- Building click actions and existing RPG panels.
- Rift Gate hotspot and run-start flow.
- Header, currencies, power panel and prior hotfixes.
