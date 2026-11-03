# Step 197 Hotfix 2 — Full Guava for CameraX ListenableFuture

This hotfix fixes the repeated Android Studio compile error:

```text
Cannot access class 'com.google.common.util.concurrent.ListenableFuture'
Unresolved reference: addListener
```

## Cause

The previous hotfix used:

```kotlin
implementation("com.google.guava:listenablefuture:9999.0-empty-to-avoid-conflict-with-guava")
```

That artifact is intentionally empty and does not contain the real `ListenableFuture` class.

## Fix

Removed the empty artifact and added full Guava Android:

```kotlin
implementation("com.google.guava:guava:33.2.1-android")
```

## Preserved

- CameraX Preview remains.
- Motion Training UI remains.
- Camera permission flow remains.
- ML Kit pose dependency remains.
- No app logic changed.
