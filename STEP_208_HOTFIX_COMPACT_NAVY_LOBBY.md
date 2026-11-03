# Step 208 Hotfix — Compact Village Hotspots + Navy Header/CTA

Applied after Step 208 RPG Village Lobby.

## Fixes

- Reduced RPG village building hotspot sizes so labels no longer dominate or cover the background buildings.
- Removed bulky second-line labels for Guild/Recruit.
- Converted Forge / Alchemy / Enchanter / Storage level text into small compact badges.
- Reworked top RPG lobby header to match the app palette:
  - dark navy background;
  - light title/subtitle;
  - navy resource chip.
- Reworked `Enter Rift Gate` CTA to match the app palette:
  - dark navy gradient;
  - light text;
  - purple border accent.
- Kept existing bottom navigation unchanged.
- Kept current village background unchanged.

## Verification

Gradle build was not run in this environment. Static checks only:

- `MainActivity.kt` braces balanced.
- Resource references preserved.
- ZIP archive generated.
