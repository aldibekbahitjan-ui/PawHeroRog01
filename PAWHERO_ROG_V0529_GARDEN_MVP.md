# PawHero Rog v0.5.29 — Garden / Farm Beds MVP

## Implemented
- Tapping the Farm in Village opens a dedicated Magic Farm window.
- 6 large soil beds in a 2 × 3 layout.
- Existing garden persistence/mechanics preserved: Moon Herb, Bloodflower, Frost Root.
- Empty beds allow direct planting from available seed inventory.
- Growth remains tied to completed Rift runs, not real-time waiting.
- Beds display simple visual growth stages (sprout → growing → ready).
- Ready crops receive a highlighted border and a Harvest action.
- Seed counters and number of ready plots are shown in the compact header.
- Harvest inventory is shown at the bottom.
- Removed Alchemy potion management from the Farm window UI so Farm stays focused on planting and harvesting; existing potion mechanics remain in the project.

## Files changed
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/build.gradle.kts`
