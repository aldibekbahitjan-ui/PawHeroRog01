# Step 194 — Home Light/Dark Visual Rebalance

This step fixes the first visual result of the Dark/Light mode system.

## Problem observed

The user tested Step 193 and found:

1. Dark mode looked almost unchanged.
2. Light mode looked like one large beige fill.
3. Home cards were not balanced for both modes.

## Updated files

- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/ArcaneUi.kt`

## What changed

### 1. Dark mode Home cleanup

Removed the heavy scenic backdrop from Home in Dark mode.

Result:
- cleaner dark mode;
- less fantasy clutter;
- more minimal look;
- cards are easier to read.

### 2. Light mode background rebalance

Changed Light mode app background from heavy beige to a more neutral warm off-white / soft gray palette.

Old direction:
- too beige;
- looked like one solid fill.

New direction:
- `#F7F7F4`
- `#F0EEE8`
- `#E7E4DB`

### 3. Light bottom navigation rebalance

Bottom navigation Light mode is now cleaner:
- more white / ivory;
- less yellow-beige saturation;
- better separation from background.

### 4. Home Hero theme awareness

`SpiritPawReferenceHomeHero(...)` now receives `themeMode`.

It now changes:
- panel color;
- frame opacity;
- text color;
- coach bubble color;
- decorative intensity.

### 5. Daily Progress theme awareness

`SpiritPawReferenceDailyDashboard(...)` now receives `themeMode`.

It now changes:
- outer panel color;
- title text color;
- subtitle text color;
- border opacity.

### 6. Metric card theme awareness

`SpiritPawReferenceMetricCard(...)` now receives `themeMode`.

In Light mode:
- metric cards become clean white cards;
- less beige saturation;
- better contrast against the outer panel.

In Dark mode:
- cards remain warm but slightly calmer.

## Preserved behavior

No logic was changed:

- Health Connect unchanged.
- Food AI unchanged.
- Profile calculations unchanged.
- Pet state unchanged.
- RPG combat unchanged.
- Enemy/Boss logic unchanged.
- Map selection unchanged.
- Damage/XP/Loot unchanged.
- Crafting/equipment unchanged.

## Next recommended step

Step 195 — Apply the same Light/Dark visual rebalance to:
- Pet screen cards
- Stats cards
- Food AI cards
- Tribe cards
