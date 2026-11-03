# UI/UX Step 27 — Pet Mood States

## Added
- Home fox now reacts visually to pet stats, not only readiness.
- Added mood states:
  - Radiant
  - Stable
  - Hungry
  - Thirsty
  - Tired
  - Restless
  - Fragile Spirit
- Added a small mood badge under the fox evolution title.
- Home hint text now explains the most important action to improve the pet.
- Fox aura accent now changes according to the pet's current weak/strong stat.
- Idle motion intensity now changes by mood:
  - tired/fragile = calmer movement
  - radiant = livelier movement

## Logic source
Mood state is derived from the existing fixed pet stats only:
- mood
- hydration
- food/hunger
- energy

## Not changed
- PhoneViewModel
- PhoneRepository
- FoodAiService
- Wear OS sync
- Pet stat mapping
- RPG stat mapping
- Evolution streak thresholds
- Food/AI diary logic

## Updated file
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
