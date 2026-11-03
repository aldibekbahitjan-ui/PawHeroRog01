# Step 220 — Druid Rift Pacts

Base archive: `activitypet_step_219_hades_flow_polish_compact_ux.zip`.

## Goal
Add the Rift Pact / run modifier system, but justify it through an in-world NPC: the village Druid.

## What changed

### 1. Druid NPC in RPG Village
- Added a clickable `Druid` hotspot in the village lobby.
- The hotspot shows the currently selected pact short label.
- Opening the Druid shows the new pact selection screen.

### 2. Druid Grove / Rift Pact UI
- Added `DruidRiftPactDialog`.
- The Druid explains why the system exists in the world.
- Player can choose one active pact before the run.

### 3. Available pacts
- `Druid Guidance` — safe neutral run.
- `Pact of Swarms` — more enemy pressure, better material farming.
- `Pact of Venom` — more hazard risk, better toxic/nature drops.
- `Hunter's Mark` — higher danger, better boss/elite material farming.
- `Wild Roots Blessing` — safer movement and exploration, lower bonus loot.

### 4. Rift Gate integration
- Rift Gate now shows the currently selected Druid Pact.
- Added compact Druid Pact card in Rift Gate.
- Added `Druid` button in Rift Gate footer.

### 5. Run Preparation integration
- Run Preparation now shows Druid Pact as a compact card.
- Recommended power changes based on the selected pact.
- Pact label appears in the run prep subtitle.

### 6. Gameplay hook
- Passed selected pact into `SpiritSurvivorScreen`.
- Pacts now affect actual run behavior lightly:
  - enemy spawn pressure;
  - material drop chance;
  - movement speed for Wild Roots;
  - hazard / incoming danger modifiers.
- HUD can show active Druid Pact label.
- Run summary includes pact label.

## Files changed
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`

## Build notes
Gradle build was not run in this environment because there is no executable `gradlew` and system `gradle` is unavailable. Static bracket balance checks were performed for modified Kotlin files.
