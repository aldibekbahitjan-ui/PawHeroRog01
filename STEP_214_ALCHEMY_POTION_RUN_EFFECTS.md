# Step 214 — Alchemy Potion Run Effects

Base archive: `activitypet_step_213_equipment_loadout_v2.zip`

## What changed

### 1. Alchemy potions are now active in Rift runs
Prepared potion types from Alchemy are converted into run effects when a Rift run starts.

Active effects:

- **Minor Healing Flask** — auto-heals once when HP drops low.
- **Swamp Walker Elixir** — reduces swamp movement penalty and softens slows.
- **Thorn Guard Draught** — reduces thorn and hazard damage.
- **Hunter's Brew** — grants +10% movement speed during the run.
- **Focus Potion** — shortens skill cooldowns during the run.

### 2. Potion consumption rule
One potion of each prepared type is consumed when a saved run finishes.

Example:

- If the pouch has `Minor Healing Flask x3`, one flask is consumed for the run and two remain.
- If the pouch has `Focus Potion x1`, it is consumed after the run is saved.

### 3. Preparation UI copy updated
Potion text now explains that potions auto-activate on the next Rift run instead of being only a future placeholder.

### 4. Gameplay HUD feedback
When potions are active, the run status can show compact potion labels such as:

- `Heal`
- `Swamp`
- `Guard`
- `Speed`
- `Focus`

After Minor Healing Flask triggers, the HUD can show `Heal used`.

## Files changed

- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`
- `mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt`

## Validation

Gradle was not run because the archive does not include `gradlew`, and system `gradle` is not available in this environment.
Static checks were performed for Kotlin bracket/brace/parenthesis balance in the changed files.
