Step 23 — Fox Evolution System

What changed:
1. Added a 1–60 day fox evolution progression system.
2. Replaced the static emoji pet on Home with fox evolution artwork.
3. Added tail progression logic:
   - 1–6 days: 1 tail / Starter Spirit
   - 7–14 days: 2 tails / Awakened Spirit
   - 15–23 days: 3 tails / Trained Spirit
   - 24–32 days: 4 tails / Arcane Spirit
   - 33–40 days: 5 tails / Mystic Spirit
   - 41–47 days: 6 tails / Elder Spirit
   - 48–53 days: 7 tails / Celestial Spirit
   - 54–59 days: 8 tails / Divine Spirit
   - 60+ days: 9 tails / Nine-Tailed Spirit
4. Added Home progress display for the next tail unlock.
5. Added a subtle idle pulse animation for the fox avatar.
6. Added fox artwork assets:
   - pet_fox_tail_1.png
   - pet_fox_tail_3.png
   - pet_fox_tail_6.png
   - pet_fox_tail_9.png

Note:
The system tracks 1–9 tails, but the current visual artwork uses four visual tiers: 1 / 3 / 6 / 9 tails. Intermediate tail counts show in the UI and use the closest visual tier. A later sprite pass can add exact 2 / 4 / 5 / 7 / 8 tail artwork.

Files updated:
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
- mobile/src/main/res/drawable-nodpi/pet_fox_tail_1.png
- mobile/src/main/res/drawable-nodpi/pet_fox_tail_3.png
- mobile/src/main/res/drawable-nodpi/pet_fox_tail_6.png
- mobile/src/main/res/drawable-nodpi/pet_fox_tail_9.png

What was NOT changed:
- PhoneViewModel
- PhoneRepository
- FoodAiService
- Wear OS sync
- Health Connect
- RPG stat mapping
- Pet stat mapping
- Food diary logic
- Gameplay logic
