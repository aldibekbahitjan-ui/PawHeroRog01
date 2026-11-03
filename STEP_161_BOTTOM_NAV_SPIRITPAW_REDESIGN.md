# Step 161 — Bottom Navigation SpiritPaw Redesign

Applied the SpiritPaw UI direction to the app bottom navigation.

## Base

This update is based on Step 160:
- Home screen already uses SpiritPaw UI.
- SpiritPaw UI Kit is present.
- FPS/RAM optimization from Step 158 rollback build is preserved.
- Gameplay balance from Step 157 is preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/ArcaneUi.kt`

## What changed

### 1. Reworked `ArcaneBottomNavigation`

The old bottom navigation component was replaced internally with a SpiritPaw-styled version while preserving the same public function signature:

```kotlin
ArcaneBottomNavigation(
    selectedTab = selectedTab,
    onTabSelected = { selectedTab = it },
    language = lang
)
```

This means `MainActivity.kt` navigation logic was not changed.

### 2. New visual style

The new bottom bar uses:

- dark navy / graphite panel;
- soft top-rounded shape;
- subtle gold border;
- warm selected tab glow;
- smaller neutral fantasy icon containers;
- readable compact labels.

### 3. Semantic tab colors

Updated `tabAccent()`:

- Home — Gold
- AI Assistant — Rift Purple
- RPG / Conquest — Fire Orange
- Stats / Calendar — Health Green
- Profile — Gold Soft
- Pet — Water Blue

### 4. Preserved logic

No navigation logic was changed:
- same `PhoneTab` enum;
- same selected tab state;
- same tab click behavior;
- same language-aware short labels;
- same hiding behavior during active Spirit Survivor run.

## Preserved systems

- Home redesign from Step 160
- UI Kit from Step 159
- FPS/RAM optimization from Step 158 rollback build
- Tribe subpanels from Step 157
- Rift map selection
- Mage Set equip / unequip
- Dead Lake bosses and blocking objects
- Nightmare Forest boss chain with Rat Lord
