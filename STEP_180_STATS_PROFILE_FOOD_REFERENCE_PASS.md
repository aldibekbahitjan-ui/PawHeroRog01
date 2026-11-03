# Step 180 — Stats / Profile / Food Reference Pass

This step applies the reference visual direction to the remaining core non-RPG screens: Stats/Chronicle, Profile/Avatar Forge, and Food AI/Oracle.

## Base

Based on Step 179:
- Home reference layout is preserved.
- Pet reference layout is preserved.
- Tribe Village Hub reference layout is preserved.
- Bottom navigation redesign is preserved.
- Scene background integration is preserved.
- Fox animation timing is preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. Food AI / Oracle

Updated:
- `OracleHeader`
- `EmptyOracleState`

The Oracle screen now uses:
- a lighter reference-style header;
- warm icon card;
- cleaner Clear action;
- beige empty-state card;
- clearer camera/gallery actions.

### 2. Stats / Chronicle

Updated:
- `ChronicleHeroCard`
- `ChronicleSignalRow`

Added:
- `ChronicleReferenceMetricTile`

The Chronicle screen now uses:
- warmer hero card;
- circular readiness progress;
- decorative frame asset;
- beige metric tiles;
- clearer readiness/consistency summary.

### 3. Profile / Avatar Forge

Updated:
- `AvatarForgeHero`

The Profile hero now uses:
- warmer reference-style card;
- large avatar medallion;
- compact personal summary chips;
- BMI pill;
- clearer target-calculation explanation.

## Preserved behavior

No data/gameplay logic was changed:

- Food AI logic is unchanged.
- Camera/gallery behavior is unchanged.
- Chat messages are unchanged.
- Daily archive logic is unchanged.
- Profile target calculations are unchanged.
- Health Connect is unchanged.
- RPG logic, maps, bosses, crafting and equipment are unchanged.

## Next recommended steps

- Step 181 — Rift Map Selection Reference Layout
- Step 182 — Inventory / Item Detail Reference Layout
- Step 183 — RPG Gameplay HUD Visual Pass
