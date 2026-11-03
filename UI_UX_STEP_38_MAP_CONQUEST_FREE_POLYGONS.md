Step 38 — Map Conquest Prototype / Free Polygons

Added a first playable prototype for real-world territory capture:
- Real Google Map screen in Territory Map mode.
- Free polygon capture instead of grid cells.
- Start Capture / Finish Capture loop.
- GPS trail recording while the user walks.
- Local polygon claim when the trail closes near the start point.
- Basic walking validation:
  - GPS accuracy filter.
  - speed filter to reject vehicle-like movement.
  - minimum route length.
  - minimum / maximum polygon area.
  - walking score based on accepted vs rejected GPS points.
- Captured polygons are rendered locally on the map.

Important:
- This step is local prototype only.
- Multiplayer, server validation, city rooms and Google/Wear step fusion should be added in later steps.
- Requires MAPS_API_KEY in local.properties.

Updated file:
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
