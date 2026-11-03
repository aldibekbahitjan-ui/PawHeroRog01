Step 18 — Confirm Meal Before Diary + Recalculate Flow

What changed:
1. Food AI meal results are no longer added to diary automatically.
2. Each AI meal card now shows two actions when it is not saved yet:
   - SAVE TO DIARY
   - RECALCULATE
3. Pet Food / satiety update happens only after the user taps SAVE TO DIARY.
4. RECALCULATE fills the Oracle input with a ready prompt using the previous estimate, so the user can replace ___ grams with the actual amount and send a new calculation.
5. Gemini prompt now requires servingGrams in every meal JSON response.
6. If the user does not specify grams, Gemini is instructed to estimate the portion weight and include servingGrams.
7. Food card now displays Portion / Calories / Protein / Carbs / Fat / Pet fuel.
8. Removed auto-add LaunchedEffect that was pushing unsaved AI results into diary.
9. Kept compact Oracle Chamber header from Step 16 and regex compile fixes from Step 17.

Files updated:
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
- mobile/src/main/java/com/example/activitypet/phone/FoodAiService.kt

How to test:
1. Open AI / Oracle Chamber.
2. Send a food photo or food description.
3. Confirm the card shows estimated portion grams.
4. Tap RECALCULATE, edit ___ grams, and send.
5. Tap SAVE TO DIARY only when the estimate is correct.
6. Go to Home and verify Food / satiety changes after saving.

What was not changed:
- PhoneRepository meal logic
- PetGameEngine mapping
- Health Connect
- Wear OS sync
- RPG stat mapping
- UI baseline / navigation
