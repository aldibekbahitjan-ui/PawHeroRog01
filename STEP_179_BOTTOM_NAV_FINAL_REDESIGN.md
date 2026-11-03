# Step 179 — Bottom Navigation Final Redesign

This step redesigns the bottom navigation bar to better match the approved SpiritPaw reference.

## Base

Based on Step 178:
- Home reference layout is preserved.
- Pet reference layout is preserved.
- Tribe Village Hub reference layout is preserved.
- Scene background integration is preserved.
- Fox animation timing is preserved.
- UI assets are preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/ArcaneUi.kt`

## What changed

### 1. Lighter bottom navigation

The bottom bar was reduced from a heavy, tall RPG-style dock into a lighter reference-style navigation strip.

Changed:
- height reduced from 82 dp to 66 dp;
- corner radius softened;
- shadow reduced;
- border made thinner visually;
- internal padding reduced;
- active state made calmer.

### 2. Smaller tab item visuals

Each nav item now uses:
- smaller icons;
- less heavy selected background;
- no large square icon capsule;
- thinner active underline;
- more compact label style.

### 3. Preserved behavior

No navigation logic was changed:

- tab list is unchanged;
- selected tab logic is unchanged;
- click behavior is unchanged;
- hiding bottom nav during active RPG run is unchanged;
- language labels are unchanged.

## Screens affected

All screens using the main app bottom navigation:

- Home
- AI
- RPG / Tribe
- Stats
- Profile
- Pet

## Next recommended steps

- Step 180 — Stats / Profile / Food Reference Pass
- Step 181 — Rift Map Selection Reference Layout
- Step 182 — Inventory Reference Layout
