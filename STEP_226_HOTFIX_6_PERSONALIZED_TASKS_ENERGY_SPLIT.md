# Step 226 Hotfix 6 — Personalized Tasks and 50/50 Energy Split

## Summary
This update converts the Home quick actions **Nutrition** and **Training** into personalized daily plan dialogs and changes pet energy into two independent daily sources:

- Sleep/recovery: up to 50 energy
- Completed daily tasks: up to 50 energy

No recipe system was added.

## Energy model
- `0..50` sleep energy is calculated against the user's age-based sleep target.
- When no sleep data is available, the app temporarily uses a neutral `25/50` sleep value.
- The user may enter a manual sleep estimate of 5, 7 or 8 hours.
- Health Connect sleep records replace the manual estimate when real records are available.
- Health Connect no longer overwrites a manual estimate with zero when no sleep record exists.
- Daily task energy is capped at `50/50`.
- A task reward can be claimed only once per day.
- Task progress and completion reset with the normal daily `DailyStats` rollover.

## Nutrition plan
The Nutrition quick action now opens a free personalized screen containing:
- Current advice based on water, meal logging, protein progress, age and targets
- Five measurable daily tasks
- Per-task progress
- Energy rewards
- A link to the existing food diary / AI food screen

Recipes are intentionally not included.

Nutrition tasks include:
- Reach half of the water goal
- Log a meal
- Reach half of the protein guide
- Reach 60% of the calorie, protein and water guides
- Complete the daily water goal

## Training plan
The Training quick action and the main Start Workout button now open a personalized training plan before entering camera training.

The plan adapts its recommendation using:
- User goal type
- Age
- Sleep energy
- Current steps
- Active minutes
- Exercise repetitions and exercise points

Training tasks include:
- Five-minute warm-up
- Ten camera-detected repetitions
- Fifteen active minutes
- Seventy-five percent of the step goal
- Complete the daily activity-minute goal or earn 200 exercise points

## Energy details
Tapping the Energy card now opens a breakdown:
- Sleep energy `/50`
- Task energy `/50`
- Total energy `/100`
- Manual sleep check-in buttons
- Explanation that this is a game-readiness estimate, not a medical assessment

## Persistence changes
`DailyStats` now stores:
- `taskEnergy`
- `completedTaskIds`

Both fields have safe defaults, so older saved state can be decoded through the existing `ignoreUnknownKeys`, `encodeDefaults`, and default-value migration behavior.

## Files changed
- `shared/src/main/java/com/example/activitypet/engine/PetGameEngine.kt`
- `mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt`
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Validation
- Shared engine compiled successfully with `kotlinc` using a local serialization annotation stub.
- Personalized plan generation functions compiled successfully with isolated Kotlin stubs.
- Verified energy cases:
  - no sleep + no tasks = 25
  - full sleep + no tasks = 50
  - full sleep + full tasks = 100
  - no sleep data + full tasks = 75
- Checked balanced braces, brackets, parentheses, strings and comments in all changed Kotlin files.
- Checked repository source for syntax-level parser errors.
- Full Android Gradle build was not run because the project archive does not contain `gradlew` or `gradle-wrapper.jar`.
- GitHub was not updated.
