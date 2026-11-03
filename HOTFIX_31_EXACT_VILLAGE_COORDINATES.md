# HOTFIX 31 — Exact Village Coordinates

The village building assets now use exact top-left pixel coordinates and exact width/height values on the 941×1672 design canvas.

| Asset | x | y | w | h |
|---|---:|---:|---:|---:|
| Farm | 56 | 116 | 390 | 277 |
| Alchemy | 565 | 24 | 268 | 402 |
| Forge | 12 | 508 | 384 | 257 |
| Hunter | 609 | 543 | 304 | 203 |
| Druid | 346 | 746 | 263 | 395 |
| Rift | 624 | 940 | 257 | 386 |
| Storage | 12 | 1059 | 364 | 242 |

Implementation note: `InteractiveVillageBuildingAsset` uses `leftXPx` and `topYPx` directly instead of center-based positioning, so the coordinates correspond 1:1 to the supplied layout values.
