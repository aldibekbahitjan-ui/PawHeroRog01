Step 11 — Icon Extraction + Integration

Base:
- Built on Step 10 — Ultra Clean Commercial Polish.

What changed:
1. Added sliced PNG icon assets to:
   mobile/src/main/res/drawable-nodpi/
2. Integrated custom icons into the bottom navigation:
   - Home
   - AI
   - RPG
   - Stats
   - Profile
   - Pet
3. Replaced Home quick-action letter markers with image icons:
   - Water
   - Meal
   - Sleep
   - Steps
   - Sync
   - Connect
4. Replaced stat rune letter markers with image icons:
   - Mood
   - Hydration
   - Food
   - Energy
5. Integrated AI / Oracle screen icons:
   - Oracle header icon
   - Camera
   - Gallery
   - Send
   - Clear chat / trash
   - Remove selected image / close
6. Integrated Profile stepper icons:
   - Plus
   - Minus
7. Integrated Spirit Survival HUD icons:
   - Pause
   - Resume / Play
   - Back to Lobby
8. Fixed a duplicated `shape = RoundedCornerShape(28.dp)` line in SpiritSurvivorScreen pause overlay.

Notes:
- The uploaded icons.zip did not include `ic_action_meal.png` and `ic_action_sleep.png`.
- To keep the build complete, I created them from the matching existing sliced icons:
  - ic_action_meal.png = ic_stat_food.png
  - ic_action_sleep.png = ic_stat_energy.png
- No `remember { painterResource(...) }` pattern was used.
- All icons are loaded with `painterResource(id = R.drawable.xxx)` outside remember blocks.

Files updated:
- mobile/src/main/java/com/example/activitypet/phone/ArcaneUi.kt
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
- mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt
- mobile/src/main/res/drawable-nodpi/*.png

Not changed:
- PhoneViewModel
- PhoneRepository
- FoodAiService
- Wear OS sync
- Health Connect
- RPG stat mapping
- Pet stat mapping
- Gameplay logic
