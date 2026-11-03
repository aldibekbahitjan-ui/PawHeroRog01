# Step 113 — Health Connect Android 13 Partial Permission Fix

## Problem
On Android 13, after requesting Health Connect permissions, the app showed:
"Разрешены не все данные. Проверьте настройки Health Connect."

This happened when the user granted only part of the requested data types, for example Steps but not Sleep.

## Fix
- Partial Health Connect access is now treated as a valid connection.
- The app no longer requires all requested Health Connect permissions to be granted at once.
- Existing sync logic is preserved: it reads steps only if Steps permission is granted, and sleep only if Sleep permission is granted.
- If no Health Connect permission is granted, the app now shows a clearer message.

## Files changed
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt`

## Preserved
- Existing architecture
- Health Connect sync flow
- UI style
- Grave Warden sprite and wave 2 changes
- Previous crash and sprite-alignment fixes
