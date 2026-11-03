# HOTFIX 32 — Village coordinate parameter compile fix

Fixed Kotlin named-argument mismatch in `InteractiveRpgVillageMap`.

`InteractiveVillageBuildingAsset()` expects:
- `leftXPx`
- `topYPx`
- `widthPx`
- `heightPx`

Seven building calls incorrectly used `xPx` / `yPx`. They now use `leftXPx` / `topYPx` while preserving the supplied coordinates and sizes exactly.

No gameplay logic was changed.
