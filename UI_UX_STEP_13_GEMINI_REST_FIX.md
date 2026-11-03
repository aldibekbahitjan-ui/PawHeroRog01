Step 13 — Gemini 2.5 Flash REST Fix

What changed:
1. Replaced the old Android Generative AI SDK call inside FoodAiService with a direct Gemini REST request.
2. Uses the official Gemini 2.5 Flash endpoint:
   https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent
3. Supports both text-only chat and image + text food analysis.
4. Adds a default food-analysis prompt when the user sends only a camera image.
5. Adds clear user-facing error messages instead of silently returning null.
6. Detects missing GEMINI_API_KEY and tells the user to add it to local.properties.
7. Parses Gemini API error responses and shows the real status/message in the chat.
8. Keeps the same FoodAiResponse model and UI flow.

Important local setup:
Add this line to the project-level local.properties file on your PC:
GEMINI_API_KEY=your_google_ai_studio_api_key_here

Then rebuild the app.

Files changed:
- mobile/src/main/java/com/example/activitypet/phone/FoodAiService.kt

What was NOT changed:
- MainActivity.kt
- PhoneViewModel
- PhoneRepository
- Health Connect
- Wear OS sync
- RPG mapping
- Pet mapping
- UI icons
- Gameplay
