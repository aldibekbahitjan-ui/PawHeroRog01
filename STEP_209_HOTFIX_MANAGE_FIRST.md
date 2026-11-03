# Step 209 Hotfix — Manage First Building Flow

## Goal
Building taps in the RPG Village Lobby should prioritize daily usage instead of upgrades.

Players usually open buildings to craft, brew, enchant, or check storage more often than they upgrade the building itself.

## Change
For already-built camp buildings:

- Storage tap opens the Storage management panel directly.
- Forge tap opens the Forge management/crafting panel directly.
- Alchemy tap opens the Alchemy management/brewing panel directly.
- Enchanter tap opens the Enchanter management/enchanting panel directly.

For buildings that are not built yet:

- The Step 209 upgrade/build dialog still opens first.
- This keeps Build / Upgrade available when it is actually needed.

## Files changed

- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Notes

- Guild and Recruit still open their info/planning dialogs because they do not have active management panels yet.
- Bottom navigation, lobby background, building hotspots, and Enter Rift Gate button were not changed.
