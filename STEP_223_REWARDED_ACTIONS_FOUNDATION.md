# Step 223 — Rewarded Actions Foundation

Base: `activitypet_step_222_hunter_npc_resource_training.zip`

## Goal
Create a shared rewarded-action foundation without an `AI Credit` economy.

The design is direct service-for-action:

- AI Assistant: user watches an ad, then the app immediately runs Gemini meal analysis.
- Hunter: user watches a scout report, then Hunter activates a reward buff for the next Rift Run.

This avoids making AI feel like a paid currency system.

## Added

### 1. AI Assistant rewarded meal analysis
- Added `RewardedAiAnalysisNotice` in the Calories tab.
- User flow is now:
  1. add meal photo or description;
  2. tap `Watch & Analyze` or send;
  3. rewarded-ad dev dialog appears;
  4. after `Watch Ad`, Gemini analysis starts.
- Camera capture now stores the photo for review instead of immediately calling Gemini.
- No AI credits, no balance, no stored AI currency.

### 2. Rewarded action dev dialog
- Added reusable `RewardedActionDevDialog`.
- It currently works as a development stub.
- Later it can be replaced with a real AdMob Rewarded Ad callback.

### 3. Hunter Scout Contract
- Hunter Lodge now has a `Scout Contract` block.
- If Hunter is unlocked, user can activate `Hunter Scout Mark`.
- `Hunter Scout Mark` gives +25% material drop chance for the next Rift Run.
- The buff is consumed after the next saved run.

### 4. Shared rewarded action tracking
- Added simple daily rewarded-action counter:
  - `rewardedActionDate`
  - `rewardedActionsWatchedToday`
- Used for AI and Hunter displays.

### 5. RPG run integration
- `hunterScoutBuffActive` is stored in `RpgMetaState`.
- Run Preparation shows Hunter Scout Mark when active.
- SpiritSurvivorScreen applies the extra loot multiplier.
- HUD can show `Hunter Scout: +25% loot`.
- Run summary mentions the Hunter Scout bonus.

## Files changed
- `shared/src/main/java/com/example/activitypet/engine/PetGameEngine.kt`
- `mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt`
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`

## Notes
- Real AdMob SDK is not connected in this step.
- This step intentionally uses a dev stub so UI, state and gameplay flow can be tested safely first.
- Next step can replace `RewardedActionDevDialog` completion with a real rewarded-ad callback.
