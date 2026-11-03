# PawHero Rog v0.5.15 — Board depth sorting

## Change

Board cells are now rendered by their vertical position on the map:

- smaller Y (higher on the background) = lower visual layer;
- larger Y (closer to the bottom of the background) = higher visual layer;
- the hero marker remains inside the selected cell layer;
- route coordinates, random cell generation, fixed camp positions and gameplay rules are unchanged.

## Implementation

`Modifier.zIndex(point.second)` is applied to every board cell, where `point.second` is the normalized Y coordinate in the 941 × 1672 source map.
