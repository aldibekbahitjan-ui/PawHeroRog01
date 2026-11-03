# Step 197 Hotfix — CameraX ListenableFuture + Bind Fix

This hotfix fixes Android Studio compile errors from Step 197.

## Fixed errors

### 1. Missing ListenableFuture class

Error:

```text
Cannot access class 'com.google.common.util.concurrent.ListenableFuture'
```

Fix:

Added explicit dependency:

```kotlin
implementation("com.google.guava:listenablefuture:9999.0-empty-to-avoid-conflict-with-guava")
```

### 2. addListener unresolved / classpath issue

The missing `ListenableFuture` dependency also caused:

```text
Unresolved reference: addListener
```

The dependency above fixes the classpath for this method.

### 3. Kotlin if expression issue

Error:

```text
'if' must have both main and 'else' branches if used as an expression
```

Fix:

Rewrote camera binding from:

```kotlin
if (lifecycleOwner != null) { ... }
```

to:

```kotlin
val owner = lifecycleOwner ?: return@AndroidView
```

and used `runCatching` for front-camera binding with back-camera fallback.

## Preserved behavior

- Camera permission flow unchanged.
- Motion Training UI unchanged.
- CameraX preview remains inside AI → Motion Training.
- Pose detection dependency remains for next step.
- No RPG / pet / food AI logic changed.
