# Step 27.1 — Compile Fix

Fixed Kotlin smart cast error in `TailEvolutionProgress`.

## Cause
`evolution.stageLength` was accessed directly after a null-check. Kotlin cannot smart cast properties that may have custom/open getters.

## Fix
Cached nullable properties into local immutable values:

```kotlin
val nextStageAt = evolution.nextStageAt
val stageLength = evolution.stageLength
```

Then used `stageLength` inside the non-null branch.

## Changed file
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

No gameplay, repository, AI, diary, Wear OS, or pet stat mapping logic was changed.
