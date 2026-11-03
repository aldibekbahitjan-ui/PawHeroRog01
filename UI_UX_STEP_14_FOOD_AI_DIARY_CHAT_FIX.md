Step 14 — Food AI Diary Binding + Chat UX Fix

What changed:
1. Food AI results now auto-bind to the daily food diary when Gemini returns meal calories/macros.
2. Saved meal calories now immediately affect pet Food / hunger score through the existing PetGameEngine nutrition mapping.
3. Assistant meal messages are saved as already added to diary to prevent duplicate manual adds.
4. Old/raw JSON messages are now parsed inside the chat UI when possible, so they display as proper meal cards instead of JSON text.
5. Gemini parsing was made more tolerant:
   - accepts calories / kcal / colories
   - accepts dishName / name / meal / dish
   - accepts protein / carbs / fat variants
6. Meal display was redesigned with clearer labels and emojis:
   - 🍽️ Dish name
   - 🔥 Calories
   - 💪 Protein
   - 🍞 Carbs
   - 🥑 Fat
   - 🦊 pet-food/RPG note
7. Meal Scan Protocol is now collapsed by default into a compact "Meal scan presets" row.
   This gives the chat area much more vertical space.
8. Manual add button now says: ADD TO DIARY + PET FOOD.
9. Added-state label now says: ADDED TO DIARY • PET FOOD UPDATED.

Files changed:
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
- mobile/src/main/java/com/example/activitypet/phone/FoodAiService.kt
- mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt

What was NOT changed:
- PhoneRepository architecture
- FoodAiService public role
- Health Connect
- Wear OS sync
- RPG mapping
- Pet stat mapping
- Gameplay logic

Expected behavior:
1. Analyze a meal photo or text.
2. Gemini returns meal data.
3. The chat shows a pretty meal card, not raw JSON.
4. The meal is automatically saved to diary.
5. Home screen Food / hunger score updates according to today's calories versus target.
