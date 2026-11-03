# Step 222 — Hunter NPC + Resource Training

Base: `activitypet_step_221_recruit_npc_roster_druid_moonfang_unlock.zip`

## Added

- Hunter is now a real Recruit Hall NPC instead of a future placeholder.
- Hunter unlock condition:
  - Defeat `Rat Lord`.
- Persistent RPG state additions:
  - `ratLordDefeated`
  - `hunterTrainingLevel`
- Rat Lord boss defeat is now saved after a Rift run.
- Recruit Hall now opens Hunter interaction when the NPC is available.

## Hunter Lodge

Added a new Hunter interaction dialog:

- Shows locked state before Rat Lord is defeated.
- Shows current training level after unlock.
- Shows current bonus and next bonus.
- Shows all five training tiers.
- Allows training Hunter levels with material costs.

## Hunter Training Levels

1. Basic Skinning
   - Improves normal material drop chance.
2. Sharp Harvest
   - Further improves normal material drop chance.
3. Trophy Hunter
   - Bosses drop extra trophy-style materials.
4. Herbal Tracking
   - Nature/toxic boss drops improve.
5. Master Tracker
   - Rare boss harvests can produce extra shards.

## Gameplay integration

Hunter training is passed into `SpiritSurvivorScreen` and affects run rewards:

- Normal enemy material drop chance increases by Hunter level.
- Boss drops gain extra resources at higher Hunter levels.
- Hunter training also adds a small amount of preparation power.

## UI integration

- Recruit Hall Hunter card now shows:
  - Locked before Rat Lord.
  - Training level after unlock.
  - Opens Hunter Lodge when available.
- Run Preparation / Battle Prep now includes a Hunter slot.
- Test resource grant now also unlocks Rat Lord / Moonfang progression for faster testing.

## Not changed

- Druid unlock still requires Moonfang Hunter.
- Druid Rift Pacts remain unchanged.
- Forge, Alchemy, Enchanter, Storage logic remains unchanged.
- Core gameplay movement/combat was not redesigned.

## Build note

Gradle build was not run in this environment because the project ZIP does not include an executable `gradlew`, and system `gradle` is not available. Static bracket/structure checks were performed on the edited Kotlin files.
