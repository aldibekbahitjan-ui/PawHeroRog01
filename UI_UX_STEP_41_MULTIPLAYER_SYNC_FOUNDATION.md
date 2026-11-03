Step 41 — Multiplayer Sync Foundation + Auto Center

What changed:
- Added online-ready conquest DTOs and sync gateway foundation.
- Added local fallback sync gateway so the app compiles without Firebase/Supabase credentials.
- Claims now include cityId, ownerUserId, revision and serverClaimId fields.
- City room panel now shows online-ready queue, pending queued claims and backend status.
- Conquest map automatically centers on the user's current location when location permission is available.
- Added a Locate button to re-center the map manually.
- Added a visible YOU marker on the map.

Updated files:
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
- mobile/src/main/java/com/example/activitypet/phone/ConquestSyncModels.kt

Note:
This is backend-ready foundation. Real Firebase/Supabase live multiplayer requires adding project credentials and choosing the backend provider.
