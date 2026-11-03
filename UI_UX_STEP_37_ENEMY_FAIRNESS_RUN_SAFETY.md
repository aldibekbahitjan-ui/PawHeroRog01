Step 37 — Enemy Fairness + Skillshot Collision + Run Safety

Changes included:
- Boss AoE no longer auto-hits.
- Boss now creates a red telegraph zone first.
- Boss AoE damage is applied only after 0.5 sec.
- If the player leaves the telegraph zone before explosion, no damage is applied.
- Boss AoE radius reduced compared to player Fireball.
- Caster skillshots are slower.
- Caster skillshots are destroyed when they hit walls/obstacles.
- Bottom navigation is hidden only during an active Survivor run, so accidental tab taps no longer close the game.
- Bottom navigation returns in the Survivor lobby.
- Added level-up upgrades:
  - Rift Tuning: -0.2s Rift cooldown, minimum cooldown 2 sec.
  - Fire Core: -0.2s Fireball cooldown, minimum cooldown 4 sec.

Updated files:
- mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
