# Step 206 — RPG Real Maps Only

## Request

Remove all non-existing RPG maps. Real maps are only:

- Nightmare Forest / Лес безумия
- Death Lake

## Changed

### Map selection dialog

The map selector now shows only:

```text
Nightmare Forest
Death Lake
```

Removed from selection:

```text
Auto Rift
Balanced Grove
Sunburnt Dunes
Stagnation Swamp
Hollow Chamber
```

### Default map

Default selected map changed from:

```kotlin
RpgMapSelection.AUTO
```

to:

```kotlin
RpgMapSelection.NIGHTMARE
```

### Runtime safety

If an old saved value or internal call still passes a non-real map, the game now falls back to a real map:

- AUTO / BALANCED / DESERT / SWAMP / HOLLOW → Nightmare Forest
- DEAD_LAKE → Death Lake
- NIGHTMARE → Nightmare Forest

### Backgrounds

Non-real map backgrounds are no longer selected at runtime. They fallback to Nightmare Forest.

## Preserved

- RPG run logic.
- Boss chains for Nightmare Forest and Death Lake.
- Profile Pet/User rework.
- Motion Training.
- Exercise reps → pet state.
- CameraX and ML Kit.
