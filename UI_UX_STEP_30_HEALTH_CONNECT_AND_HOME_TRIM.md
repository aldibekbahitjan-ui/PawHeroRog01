# Step 30 — Health Connect Steps/Sleep + Home Hero Trim

## UI changes
- Removed the lower pet mood hint text from the Home hero card.
- The hero card now ends right after the tail progress area, matching the requested green-line boundary.

## Health Connect changes
- Steps and sleep are now treated as Health Connect source values when permissions are granted.
- Permission check now requires both READ_STEPS and READ_SLEEP_SESSION instead of accepting any non-empty Health Connect permission set.
- Steps are read from today 00:00 until now.
- Sleep is read from the previous evening window through now to catch overnight sleep sessions.
- When Health Connect permissions are granted, synced steps/sleep replace old placeholder/manual values for those fields.

## Updated files
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
- mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt
