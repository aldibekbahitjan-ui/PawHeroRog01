# PawHero Rog — Bonus Exercise D6 MVP

Version: `0.3-bonus-exercise-d6`

## Added

- Four bonus cells per 12-stage region.
- A bonus cell offers two choices: accept the physical challenge or skip it.
- Accepting opens a single six-sided die roll.
- The die result from 1 to 6 sets the exact number of repetitions.
- The same die result sets skill rarity:
  - 1–2: Common
  - 3–4: Rare
  - 5: Epic
  - 6: Mythic
- The exercise and the rewarded automatic skill are selected randomly.
- The immediately previous exercise is excluded from the next random selection.
- A successful camera-tracked challenge grants or upgrades the selected skill.
- Finishing early or reaching the 90-second timeout without the required repetitions gives no skill.
- Level-up now increases base combat power and maximum HP; exercise rewards are concentrated on bonus cells.

## Existing behavior retained

- Offline-only MVP.
- Separate Android application ID: `com.pawhero.rog`.
- Survivor-like mode remains hidden from the PawHero Rog flow.
- Automatic alternating turn combat.
- Local CameraX + ML Kit pose tracking.
- 90-second exercise timer.
