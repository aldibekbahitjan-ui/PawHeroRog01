# UI/UX Step 26 — Fox Evolution Polish

## Added
- Polished Home fox evolution presentation.
- Correct “Next tail in X days” wording based on the current streak.
- Added stage detail text: current progress inside the current evolution stage.
- Added safe evolution pulse when a new tail stage unlocks.
- Added aura mood label based on readiness:
  - BRIGHT AURA
  - STABLE AURA
  - LOW SPARK
  - REST NEEDED
- Added subtle sparkle movement around the Home fox avatar.
- Improved aura pulse intensity during evolution unlock.

## Files updated
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Files not changed
- `PhoneViewModel`
- `PhoneRepository`
- `FoodAiService`
- Wear OS sync
- RPG stat mapping
- Pet stat mapping

## Notes
This step keeps the existing PNG asset pipeline and does not require layered tail sprites. It is safe for the current Compose architecture.
