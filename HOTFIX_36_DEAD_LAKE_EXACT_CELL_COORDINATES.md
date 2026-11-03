# HOTFIX 36 — Dead Lake exact cell coordinates

- Dead Lake background reference size: 941 × 1672 px.
- Dead Lake cell reference size: 61 × 59 px.
- Dead Lake now uses 54 cells from the supplied coordinate list.
- Source x/y are treated as top-left coordinates and converted to center coordinates internally.
- Dead Lake fixed campfires: cell #1 and cell #27.
- Original first map remains 57 cells with campfires #1 and #28.
- Dead Lake cell selected-state scaling is disabled so base cells remain exactly 61 × 59 relative to the 941 × 1672 background.
- Source coordinate #7 was `x=688, y=1968`, which is outside the 1672 px background. It is interpreted as `y=1068`, matching the sequence 1117 → 1068 → 1019.
- Board layout persistence version bumped to v15 so old 57-cell Dead Lake layouts regenerate safely.
