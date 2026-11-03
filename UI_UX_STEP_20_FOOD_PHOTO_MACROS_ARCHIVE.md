Step 20 — Food Photo + Macros in Day Archive

What changed:
1. Food photos are now preserved for Day Archive after SAVE TO DIARY.
2. AI result messages now keep the analyzed meal image, instead of saving the image only on the user message.
3. For older history where the AI result has no image, Day Archive now searches the previous user image near the saved AI result and uses it as the meal photo.
4. Day Archive now shows daily macro totals under calories:
   - Protein
   - Carbs
   - Fat
5. Macro totals come from the saved DailyStats snapshot for the selected date.

Why photos were missing before:
- The food photo was stored on the user chat message.
- SAVE TO DIARY marked the AI result message as added to diary.
- The AI result message did not contain the image, so Day Archive had calories but no photo.

Files updated:
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
- mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt

What was NOT changed:
- FoodAiService
- Gemini model logic
- PetGameEngine stat mapping
- RPG mapping
- Wear OS sync
- Health Connect logic
