Step 40 — Free Polygon City State + Ownership Layer

What changed:
- Added server-ready local territory claim model for free polygons.
- Captured polygons now store owner, area, route distance, steps, fused walking score, power, status and sync state.
- Added local city room state with max 100 players.
- Added local leaderboard/power board for the city room.
- Added pending sync counter so the next step can connect Firebase/Supabase without redesigning the map logic.
- Added contested polygon status for overlapping captures.
- Kept the free polygon approach, not grid cells.

Updated file:
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
