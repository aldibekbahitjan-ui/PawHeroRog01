# Step 221 — Recruit NPC Roster + Druid Moonfang Unlock

Base: `activitypet_step_220_druid_rift_pacts.zip`

## What changed

### 1. Druid unlock condition
- Druid is no longer available immediately.
- Druid unlocks only after defeating `Moonfang Hunter`.
- A persistent `moonfangHunterDefeated` flag was added to `RpgMetaState`.
- When Moonfang is defeated during a Rift run, the run summary passes this flag into `saveRpgRun(...)`.
- The repository stores the unlock permanently.

### 2. Locked Druid state
- The village Druid hotspot now shows a locked state before Moonfang is defeated.
- Rift Gate and Run Preparation show `Grove Sleeping` / `Druid locked` instead of allowing pact switching.
- Opening the Druid before unlock shows a locked dialog explaining the condition.

### 3. Recruit Hall NPC roster
- The `Recruit` building is no longer just `Coming soon`.
- It now opens a Recruit Hall roster with NPC cards:
  - Druid — Rift Pact Keeper, opens Druid Grove after Moonfang is defeated.
  - Hunter — future NPC for resource training / skinning / trophy handling.
  - Blacksmith — Forge Master status based on Grave Warden materials.
  - Alchemist — Potion Brewer status based on swamp/toxic materials.
  - Enchanter — Rune Mentor status based on Lich Sigil.

### 4. Future Hunter foundation
- Added the narrative and UI placeholder for Hunter.
- Future role: upgrades resource loot by teaching tracking, skinning and trophy handling.

## Notes
- Gameplay balance was not heavily changed.
- Existing Rift Pact effects remain from Step 220.
- Druid Pact selection is forcibly treated as `Druid Guidance` until Druid unlocks.
- Gradle build was not run because no executable `gradlew` is present and system `gradle` is unavailable.
