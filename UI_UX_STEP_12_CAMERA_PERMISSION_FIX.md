Step 12 — Camera Permission Fix

Issue fixed:
- The app could crash when pressing the camera button in Oracle Chamber / AI Food Analysis if CAMERA permission was not granted.

What changed:
1. Added runtime permission request flow for android.permission.CAMERA.
2. Camera button now checks CAMERA permission before launching the camera preview.
3. If permission is granted, the camera opens normally.
4. If permission is denied, the app shows a Toast instead of crashing.
5. Camera launch is wrapped in a safe runCatching block to avoid crashes on devices/emulators where camera cannot be opened.

Files updated:
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt

What was NOT changed:
- FoodAiService
- Gemini API logic
- PhoneViewModel
- PhoneRepository
- Health Connect
- Wear OS sync
- RPG stat mapping
- Pet stat mapping
- UI icon assets
- Gameplay logic

How to test:
1. Install the app fresh or clear app data.
2. Open AI / Oracle Chamber.
3. Press the camera button.
4. Android should show a camera permission request.
5. Allow permission: camera preview should open.
6. Deny permission: app should not crash; it should show a short message.
