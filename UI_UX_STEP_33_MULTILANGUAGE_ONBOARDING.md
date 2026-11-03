# Step 33 — Multilanguage App Localization + First Launch Profile Setup

Added:
- App language model: English, Russian, Chinese, Spanish, Japanese, French.
- First-launch onboarding dialog where the user selects language and enters profile data.
- Profile screen language selector for changing language later.
- Localized Home labels, bottom navigation, Profile labels, onboarding labels and daily target labels.
- Stored language and onboarding completion in PhoneAppState.

Files changed:
- shared/src/main/java/com/example/activitypet/engine/PetGameEngine.kt
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
- mobile/src/main/java/com/example/activitypet/phone/ArcaneUi.kt
- mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt

Notes:
- Existing state migration is safe because new fields have default values.
- Streak, RPG progress, Health Connect, Food AI, diary and Wear OS sync were not changed.
