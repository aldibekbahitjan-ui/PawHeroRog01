# HOTFIX 31 — Village layout aligned to user coordinates

Applied exact asset placement using the user-provided top-left coordinates and sizes on the 941x1672 village design canvas.

Used source values:
- Farm: x=56, y=116, w=390, h=277
- Alchemy: x=565, y=24, w=268, h=402
- Forge: x=12, y=508, w=384, h=257
- Hunter: x=609, y=543, w=304, h=203
- Druid: x=346, y=746, w=263, h=395
- Rift: x=624, y=940, w=257, h=386
- Storage: x=12, y=1059, w=364, h=242

Converted to center-based placement for Compose layout:
- Farm: cx=251, cy=254.5
- Alchemy: cx=699, cy=225
- Forge: cx=204, cy=636.5
- Hunter: cx=761, cy=644.5
- Druid: cx=477.5, cy=943.5
- Rift: cx=752.5, cy=1133
- Storage: cx=194, cy=1180

Updated file:
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
