Step 19 — Daily Archive Data Sync

What changed:
1. Added persistent daily stat snapshots through PhoneAppState.statHistory.
2. Every update to steps, water, sleep, calories, protein, carbs, fat now also updates the same day snapshot used by Calendar / Day Archive.
3. When the day changes, the previous day is archived with full stats, not only the score.
4. Day Archive now reads historical DailyStats from statHistory instead of returning zeroes for past dates.
5. Meals saved from Oracle / Diary now update today's calories and therefore appear in the Calendar for the day they were saved.
6. Food images are now tied to diary save date via ChatMessagePayload.diarySavedAt, so saved meal photos appear under the correct archive day.

Files updated:
- shared/src/main/java/com/example/activitypet/engine/PetGameEngine.kt
- mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt

Important note:
Old days that were created before this update may still show only score because the app did not previously store full daily stats for them. New days and new saved diary meals will be archived correctly going forward.

What was NOT changed:
- FoodAiService
- Gemini prompt / API logic
- RPG mapping
- Pet mapping
- UI style
- Gameplay logic
