# Step 223 Hotfix — Hunter Scout onClick Compile Fix

Fixed Kotlin compile error in `MainActivity.kt`:

```text
Type mismatch: inferred type is Any but () -> Unit was expected
```

Cause:

```kotlin
onClick = if (active) {} else onWatchScoutReport
```

Kotlin inferred the active branch as a block expression instead of a `() -> Unit` lambda.

Fix:

```kotlin
onClick = if (active) ({ }) else onWatchScoutReport
```

No gameplay, UI, Rewarded Actions, Hunter, AI Assistant, or RPG logic was changed.
