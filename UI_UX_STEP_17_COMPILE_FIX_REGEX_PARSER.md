Step 17 — Compile Fix / Regex Parser Stabilization

What changed:
1. Fixed broken Kotlin regex strings in FoodAiService.kt.
2. Fixed the same broken Kotlin regex strings in MainActivity.kt.
3. This resolves compiler errors:
   - Expecting ')'
   - Unexpected tokens
   - Unresolved reference: groupValues
   - return is not allowed here

Files updated:
- mobile/src/main/java/com/example/activitypet/phone/FoodAiService.kt
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt

What was NOT changed:
- UI layout from Step 16
- Gemini REST integration logic
- PhoneViewModel
- PhoneRepository
- Health Connect
- Wear OS sync
- RPG mapping
- Pet mapping
- Gameplay logic
