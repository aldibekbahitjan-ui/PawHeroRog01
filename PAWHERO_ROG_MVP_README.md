# PawHero Rog MVP — Turn-Based Expansion

- Separate Android app ID: `com.pawhero.rog`
- App label: `PawHero Rog`
- Version: `0.2-turn-based-mvp`
- Survivor-like mode is hidden; launcher opens PawHero Rog directly.
- Offline test build only. The new flow does not use a server.

## New run structure

- 5 regions.
- 12 stages per region.
- 60 stages in one full expedition.
- Every region contains normal battles, elite battles, treasure nodes, camps and a boss.
- Dice movement is limited to 1–3 stages and always stops at the regional boss, so bosses cannot be skipped.

## Automatic turn-based combat

- The fox always takes the first turn.
- Hero and enemy perform exactly one action at a time.
- The combat loop changes turns automatically; there are no Attack or Skill buttons.
- Skills obtained through exercise challenges activate automatically:
  - Rift Blade: every second hero attack.
  - Frost Mark: every third hero attack and skips the enemy's next turn.
  - Spirit Guard: barrier every third round.
  - Chain Spark: extra damage every fourth hero attack.
- Skill level and rarity increase automatic effect strength.
- Combat log displays the latest actions.

## Exercise reward flow

- Level up opens the exercise wheel.
- CameraX + ML Kit tracker verifies repetitions locally.
- Challenge duration: 90 seconds.
- Reward thresholds:
  - 3 reps: common
  - 6 reps: rare
  - 10 reps: epic
  - 15 reps: mythic
- The exercise tracker remains intentionally unchanged in this update and can be calibrated separately later.

## Build

Open the project in Android Studio, let Gradle Sync finish, then run the `mobile` configuration.

Command-line debug build:

`./gradlew :mobile:assembleDebug`
