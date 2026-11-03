# Step 31 — Smart Water Reminder Notifications

Implemented:
- Water reminders from 10:00 to 20:00.
- Remaining daily water target is divided into 200 ml portions.
- Notification action `+200 ml` adds water directly to the app.
- Water added from notification updates pet hydration, daily stats and Day Archive through existing repository state.
- Runtime notification permission is requested on first app launch and again when the Water action tile is pressed if permission is missing.

Changed files:
- mobile/build.gradle.kts
- mobile/src/main/AndroidManifest.xml
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt

New files:
- mobile/src/main/java/com/example/activitypet/phone/WaterReminderScheduler.kt
- mobile/src/main/java/com/example/activitypet/phone/WaterReminderWorker.kt
- mobile/src/main/java/com/example/activitypet/phone/WaterReminderReceiver.kt
