# Step 202 — Home Pet State Dashboard

This step changes the Home screen layout.

## User request

The main Home block should not show:

- Steps
- Water
- Calories
- Sleep

Instead, the main cards should show pet state:

- Mood
- Energy
- Food
- Hydration

The real metrics should stay below as compact progress scales.

## Changed

### Main Home dashboard

The old large cards:

```text
Steps / Water / Calories / Sleep
```

were replaced with:

```text
Mood / Energy / Food / Hydration
```

These values come from:

```kotlin
engineResult.petState
```

Mapping:

```text
Mood      -> pet.mood
Energy    -> pet.energy
Food      -> pet.hunger
Hydration -> pet.hydration
```

### Compact real action scales

The real metrics are still visible below the pet state cards as small scales:

```text
Steps
Water
Calories
Sleep
```

They remain clickable, so the quick actions still work.

## Preserved

- Step 201 exercise reps → pet state logic.
- CameraX.
- ML Kit pose detection.
- Motion Training.
- Calories AI tab.
- RPG and Pet logic.
