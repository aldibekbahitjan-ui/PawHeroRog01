# Step 195 — Dark Minimal Tabs Rebalance

This step applies the approved minimal Home dark style to the other main tabs.

## User request

The approved Home version should be used as the visual direction for:

- AI
- RPG
- Stats
- Profile
- Pet

The decorative fox-top/card ornament can remain.

## Updated files

- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/ArcaneUi.kt`

## What changed

### 1. Removed full-screen scenic backgrounds from tabs

Removed the heavy scenic backdrop from:

- AI / Oracle
- RPG / Tribe Settlement
- Stats / Chronicle
- Profile
- Pet

This makes these screens visually closer to the approved Home version:
- clean dark background;
- less fantasy clutter;
- more minimal premium look.

### 2. Preserved fox/card decoration

The decorative frame and upper fox card ornaments were not removed.

This means:
- Pet fox decorative card details remain;
- the upper fox visual style stays intact;
- only full-screen background clutter was removed.

### 3. Rebalanced shared panel style

Updated the shared `SpiritPawPanel` style in `ArcaneUi.kt`:

- panel background is less opaque;
- shadow is reduced;
- border is calmer;
- cards feel closer to the Home style.

### 4. RPG / Tribe cleanup

The RPG hub no longer uses the large scenic village background behind the entire screen.

Rift map dialog was also made less heavy by removing its full scenic backdrop.

## Preserved behavior

No app logic was changed:

- Health Connect unchanged.
- Food AI unchanged.
- Profile calculations unchanged.
- Pet state unchanged.
- RPG combat unchanged.
- Enemy/Boss logic unchanged.
- Map selection unchanged.
- Damage/XP/Loot unchanged.
- Crafting/equipment unchanged.
- Dark/Light switch logic unchanged.

## Static precheck

Added:

`STEP_195_STATIC_PRECHECK_REPORT.json`

Checks:
- Kotlin brace balance for key files;
- drawable references;
- scene backdrop cleanup;
- shared panel rebalance;
- fox/card decor preservation.
