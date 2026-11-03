# UI/UX Step 03 — RPG / Spirit Survival Polish

This build applies the third commercial UI/UX pass for ActivityPet.

## Scope

Focused only on the RPG layer:

- `SpiritSurvivorScreen.kt`

## What changed

### Spirit Survival Lobby

Reworked the lobby into a premium dark game-shell:

- new rift hero header
- readiness indicator based on the 4 existing fixed scores
- selected spirit console
- improved spirit selector cards
- biome intel card with premium styling
- Today → Combat Matrix card
- start CTA now uses the shared `RiftButton`

### Run HUD

Reworked the in-run HUD without touching Canvas or gameplay logic:

- compact HP/EXP panel in the top-left
- wave/time/kills/crystals cluster in the top-right
- pause/lobby actions moved lower for thumb-friendly use
- large bottom-right Spirit Skill rune with circular charge indicator
- cleaner pause overlay

### Safety / architecture

Not changed:

- `MainActivity.kt` root architecture
- `PhoneViewModel`
- `PhoneRepository`
- `FoodAiService`
- Wear OS sync
- Health Connect data flow
- RPG stat mapping
- Canvas world rendering
- enemy/projectile/pickup systems
- leveling logic

## Fixed while editing

- Removed the old default Material `Button` usage from the Spirit Survival lobby/HUD.
- Removed a duplicate named argument in the minimap shrine drawing block that could cause Kotlin compile issues.

## Next recommended step

Step 04 should be:

**Pet Sanctum redesign**

Goal: make the Pet screen look like a living companion chamber/customization bay instead of a standard settings screen.
