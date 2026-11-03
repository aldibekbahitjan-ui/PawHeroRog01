# Step 225 Hotfix 8 — Daily Archive & Meal Persistence

## Goal
Repair Calendar / Day Archive persistence so that daily health data, approximate meal macros, and meal photos survive navigation, app restarts, day rollover, and chat-history cleanup.

## Implemented

### 1. Persistent daily snapshots
- `DailyStats` continues to be snapshotted after every state update.
- Snapshot retention was increased from 120 to 400 days.
- Calendar month data is now built from the union of score history, `statHistory`, and today's snapshot, so a saved day remains clickable even if an older score record is missing.
- Day rollover archives the complete previous `DailyStats`: steps, water, sleep, calories, protein, carbs, fat, active minutes, exercise reps, and exercise points.

### 2. Dedicated meal diary
Added serializable `MealDiaryEntry` to `PhoneAppState`.

Each confirmed AI meal stores:
- save date and timestamp;
- dish name and estimated serving size;
- estimated calories;
- estimated protein, carbs, and fat;
- health flag;
- source AI message timestamp;
- a permanent internal photo filename.

The save action is atomic: diary flag, meal record, daily calories, and macros are committed through one repository update. Repeated taps cannot add the same meal twice.

### 3. Permanent food photos
- Confirmed food photos are copied from chat Base64 into `filesDir/meal_photos/`.
- Day Archive loads the internal image file instead of depending on temporary chat history.
- Chat history may still be cleaned after 30 days without deleting confirmed meal photos.
- Existing saved diary messages are migrated on startup when their analysis and image are still available.

### 4. Day Archive UI
The selected day now displays:
- steps;
- water;
- sleep;
- calories;
- active minutes;
- exercise repetitions;
- aggregate protein, carbs, and fat;
- individual saved meal cards with photo, dish name, serving size, calories, and approximate macros.

If an older installation has nutrition saved only in chat history, the migration fills missing nutrition totals without overwriting non-zero existing daily totals.

## Files changed
- `shared/src/main/java/com/example/activitypet/engine/PetGameEngine.kt`
- `mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt`
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/UiLocalization.kt`

## Compatibility
- Existing state JSON remains compatible because `mealDiary` defaults to an empty list.
- Existing `DailyStats`, score history, chat messages, RPG state, profile, streak, and rest-day state are preserved.
- Old photos that were already removed from storage before this hotfix cannot be reconstructed. Photos still present in chat history are migrated automatically.

## Build and checks
- Kotlin PSI syntax parsing: all 22 Kotlin files passed.
- Structural bracket scan: passed.
- Static integration assertions: passed.
- Full Gradle build was not run because the archive has no executable `gradlew`, no `gradle-wrapper.jar`, and the configured Android SDK path points to the original Windows machine.
- GitHub was not updated.
