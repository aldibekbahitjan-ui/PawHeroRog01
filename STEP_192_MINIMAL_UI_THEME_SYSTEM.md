# Step 192 — Minimal UI Theme System

This step adds the first safe version of a two-mode UI system: Dark and Light.

## Base

Based on Step 191 Hotfix:
- App launcher icon scale fix is preserved.
- Step 190 mapBackground scope hotfix is preserved.
- All RPG and UI work from previous steps is preserved.

## Updated files

- `mobile/src/main/java/com/example/activitypet/phone/ArcaneUi.kt`
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Added

### 1. Theme mode enum

Added:

```kotlin
enum class SpiritPawThemeMode {
    DARK,
    LIGHT
}
```

### 2. Shared theme helper functions

Added:

```kotlin
spiritPawAppBackground(themeMode)
spiritPawNavBackground(themeMode)
spiritPawPrimaryText(themeMode)
spiritPawMutedText(themeMode)
```

### 3. App-level theme state

Added local app state:

```kotlin
var themeMode by rememberSaveable { mutableStateOf(SpiritPawThemeMode.DARK) }
```

This keeps the selected mode during normal Compose state save/restore.

### 4. Profile switch

Added a new `Appearance` panel in Profile:

- Dark
- Light

### 5. Applied safely to first screens

Applied to:

- Home background
- Profile background
- Bottom Navigation background/text

## Current scope

This is the foundation step. It does not yet recolor every single card in every screen.

Dark mode:
- keeps the current dark premium style.

Light mode:
- switches the main app background to warm ivory/beige;
- removes heavy scenic Home/Profile backdrop;
- changes bottom navigation to a light warm surface.

## Preserved behavior

No gameplay or data logic was changed:

- Health Connect unchanged.
- Food AI unchanged.
- Profile calculations unchanged.
- Pet state unchanged.
- RPG combat unchanged.
- Map selection unchanged.
- Boss/enemy behavior unchanged.
- Damage/XP/loot unchanged.
- Crafting/equipment unchanged.

## Next recommended step

Step 193 — Apply Minimal Dark/Light Theme to Pet, Stats, Food AI and Tribe.
