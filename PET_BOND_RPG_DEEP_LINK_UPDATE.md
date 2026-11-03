# Step 99 — Pet Bond RPG Deep Link

Implemented deeper pet-to-RPG linkage in `SpiritSurvivorScreen.kt`.

## Combat stat mapping
Pet condition now directly affects:

- Mood → move speed, attack tempo, crit chance
- Hydration → regeneration, defense, swamp resistance, thorn resistance
- Food/Hunger → max HP and damage
- Energy → attack interval, cooldown factor, stamina-like combat tempo

## Pet Bond tiers
A new runtime bond score is calculated from pet Mood, Hydration, Food/Hunger, and Energy:

- Fractured Bond
- Weak Bond
- Stable Bond
- Spirit Bond

The bond tier is shown in the lobby and in the in-run HUD.

## Terrain and sanctuary effects
Pet condition now affects map interaction:

- Sanctuary healing is stronger when hydration/energy/bond are high.
- Swamp movement penalty is reduced by hydration and strong bond.
- Thorns movement penalty and damage are reduced by hydration/mood/bond.
- Hazard damage is reduced by hydration, food, and strong bond.

## Architecture note
No root architecture rewrite was done. Changes are contained in the RPG screen logic and preserve the existing `MainActivity`, `PhoneViewModel`, `PhoneRepository`, and current game loop approach.
