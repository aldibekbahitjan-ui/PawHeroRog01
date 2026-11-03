# Step 190 Hotfix — mapBackground scope fix

Fixed Android Studio compile error:

`Unresolved reference: mapBackground`

## Cause

`mapBackground` was created in the outer `SpiritSurvivorScreen(...)` scope, but the drawing code that used it is inside `SpiritRunView(...)`.

## Fix

Passed the bitmap into `SpiritRunView(...)` explicitly.

### Updated call

Added:

`mapBackground = mapBackground`

### Updated function signature

Added parameter:

`mapBackground: ImageBitmap`

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`

## Logic changes

None. This is only a scope/compile fix for the map background image.
