# Step 193 — Apply Theme Mode + Home Quick Toggle

This step continues the Minimal UI Theme System from Step 192.

## Base

Based on Step 192:
- Dark / Light theme foundation is preserved.
- Profile Appearance switch is preserved.
- Home background and Bottom Navigation theme switching are preserved.
- App icon scale hotfix is preserved.

## Updated files

- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/ArcaneUi.kt`

## What changed

### 1. Home quick toggle button

Added a clickable Dark/Light toggle button directly in the top-right area of the Home screen header.

Behavior:

- In Dark mode the button shows `☀`.
- In Light mode the button shows `☾`.
- Pressing it switches the app mode instantly.

Code path:

- `HomeScreen(...)` now receives:
  - `themeMode`
  - `onThemeModeToggle`
- `SpiritPawReferenceHomeHeader(...)` now receives:
  - `themeMode`
  - `onThemeModeToggle`

### 2. Theme mode applied to more screens

Added theme mode parameters and basic background support to:

- Food AI / Oracle
- Tribe / RPG Hub
- Stats / Chronicle
- Pet screen

### 3. SpiritPawScreen supports theme mode

Updated shared wrapper:

```kotlin
SpiritPawScreen(
    themeMode = themeMode
)
```

So shared screens can use either dark or light app background.

### 4. Light mode behavior

Light mode now affects:

- App root background
- Home screen
- Profile screen
- Bottom Navigation
- Food AI screen
- Stats screen
- Pet screen
- Tribe shared background

For safety, this step mainly changes backgrounds and navigation surfaces. It does not fully recolor every internal card yet.

## Preserved behavior

No gameplay/data logic changed:

- Health Connect unchanged.
- Food AI logic unchanged.
- Profile target calculations unchanged.
- Pet state unchanged.
- RPG combat unchanged.
- Enemy/boss logic unchanged.
- Map selection unchanged.
- Damage/XP/loot unchanged.
- Crafting/equipment unchanged.

## Next recommended step

Step 194 — Minimal card cleanup for Light Mode:
- reduce dark panels in internal cards;
- make Home daily cards cleaner;
- make Pet/Stats/Food cards follow the light palette more fully.
