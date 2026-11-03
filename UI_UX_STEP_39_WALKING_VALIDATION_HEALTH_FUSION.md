Step 39 — Walking Validation + Health/Watch Fusion

What changed:
- Territory capture now combines GPS validation with Health Connect / watch step proof.
- Added fused walking score based on GPS accepted points, anti-vehicle checks, and step-vs-distance ratio.
- Start Capture refreshes Health Connect data and stores starting step count.
- Finish Capture refreshes Health Connect data again and validates step delta.
- Added anti-car validation:
  - stricter speed threshold
  - GPS jump rejection
  - GPS accuracy rejection
  - AntiCar score
- Added validation metrics on the map:
  - Fusion score
  - Health ON/OFF
  - Steps
  - meters per step
  - AntiCar score
  - GPS score

Updated file:
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
