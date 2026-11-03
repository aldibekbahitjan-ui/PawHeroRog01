# Step 25 — Final Fox Asset Integration + Safe Home Idle Animation

## Added
- Integrated the uploaded `fox.zip` asset pack into the Android project.
- Added all 9 fox evolution images as drawable-nodpi assets:
  - pet_fox_tail_1.png
  - pet_fox_tail_2.png
  - pet_fox_tail_3.png
  - pet_fox_tail_4.png
  - pet_fox_tail_5.png
  - pet_fox_tail_6.png
  - pet_fox_tail_7.png
  - pet_fox_tail_8.png
  - pet_fox_tail_9.png

## Updated
- Home fox evolution now uses exact direct mapping 1–9 tails.
- Added safe Compose idle animation:
  - light breathing scale
  - soft vertical floating
  - subtle left/right tilt
  - aura pulse

## Files changed
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
- mobile/src/main/res/drawable-nodpi/pet_fox_tail_1.png
- mobile/src/main/res/drawable-nodpi/pet_fox_tail_2.png
- mobile/src/main/res/drawable-nodpi/pet_fox_tail_3.png
- mobile/src/main/res/drawable-nodpi/pet_fox_tail_4.png
- mobile/src/main/res/drawable-nodpi/pet_fox_tail_5.png
- mobile/src/main/res/drawable-nodpi/pet_fox_tail_6.png
- mobile/src/main/res/drawable-nodpi/pet_fox_tail_7.png
- mobile/src/main/res/drawable-nodpi/pet_fox_tail_8.png
- mobile/src/main/res/drawable-nodpi/pet_fox_tail_9.png

## Not changed
- PhoneViewModel
- PhoneRepository
- FoodAiService
- Wear OS sync
- RPG mapping
- Pet stat mapping
