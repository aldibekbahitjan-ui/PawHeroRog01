# Step 226 Hotfix 8 — Fullscreen Camera Lifecycle Fix

## Problem
The fullscreen training UI opened, but the camera preview stayed black.

## Root cause
`MotionCameraPreview` attempted to obtain the camera lifecycle owner using:

```kotlin
val lifecycleOwner = context as? LifecycleOwner
```

Inside a fullscreen Compose `Dialog`, `LocalContext` can be a themed `ContextWrapper` rather than the activity itself. The cast therefore returned `null`, and CameraX never executed `bindToLifecycle()`.

## Fix
- Added a `Context.findLifecycleOwner()` helper that walks through nested `ContextWrapper` instances until it finds the activity/lifecycle owner.
- `MotionCameraPreview` now resolves the lifecycle owner with `remember(context) { context.findLifecycleOwner() }`.
- The fullscreen training flow, adaptive skeleton, floor detection, repetition counter, energy tasks, calendar fix and RPG loading changes remain unchanged.

## Validation
- Confirmed the old direct `context as? LifecycleOwner` cast is removed.
- Confirmed the lifecycle owner helper is present and used by CameraX.
- Confirmed `bindToLifecycle()` still receives the resolved owner.
- Checked Kotlin delimiter balance and archive integrity.
- Full Android Gradle build was not run because the project archive does not contain `gradle-wrapper.jar`.
- GitHub was not updated.
