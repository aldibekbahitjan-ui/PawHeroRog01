# Step 44 — Multiplayer Rules

Implemented local multiplayer rule foundation for Free Polygon Conquest.

## Added rules
- Neutral capture: new free polygon becomes owned territory.
- Reinforce own zone: walking around an existing owned polygon increases defense power.
- Rival attack: overlapping a rival polygon starts an attack resolution.
- Frontline rule: attacking rival territory from a non-adjacent position creates a contested zone instead of full takeover.
- Adjacent attack bonus: attacking near your owned territory gives stronger attack power.
- Defense power: each zone has defense power and effective power.
- Inactivity decay: old zones gradually lose effective power over days.
- Counter-window: recently captured/attacked zones receive a short active-window power boost.
- Local rival seeding: prototype creates Rival North / Rival East zones near the user for testing.
- Rule event feed: recent conquest events are displayed in the Conquest panel.

## Backend-ready notes
All rule outcomes still go through the local queued sync state, so the same rule result can later be submitted to Firebase/Supabase without changing the map UI.

Changed file:
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
