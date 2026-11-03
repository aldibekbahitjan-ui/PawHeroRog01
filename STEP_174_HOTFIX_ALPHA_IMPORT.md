# Step 174 Hotfix — alpha import fix

Fixed Android Studio compile errors:

`Unresolved reference: alpha`

## Cause

Step 174 added `.alpha(...)` modifiers for decorative UI assets, but `MainActivity.kt` was missing the required Compose import.

## Fix

Added:

`import androidx.compose.ui.draw.alpha`

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Logic changes

None.

Only the missing import was added.
