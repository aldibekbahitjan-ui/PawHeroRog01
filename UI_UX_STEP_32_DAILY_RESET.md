Step 32 — Daily Reset without Streak Reset

What changed:
- Added stronger daily normalization in PhoneRepository.
- Every new calendar day now starts with a clean DailyStats object:
  - steps = 0 until Health Connect syncs today's steps
  - waterMl = 0
  - sleepHours = 0 until Health Connect syncs the current sleep window
  - caloriesEaten = 0
  - protein/carbs/fat = 0
- Today Quest now reflects only the current day's values.
- Pet stat cards now evaluate only the current day's stats.
- The previous day's DailyStats is archived into statHistory.
- The previous day's daily score is archived into history.
- Streak, level, XP, evolution/tails, RPG meta and chat history are preserved.
- Health Connect sync now checks/reset day before reading steps/sleep, so stale yesterday values cannot leak into the new day.

Updated file:
- mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt
