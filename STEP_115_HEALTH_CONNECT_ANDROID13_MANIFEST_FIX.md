# Step 115 — Health Connect Android 13 Manifest Fix

Fixed Health Connect integration for Android 13 devices where Activity Pet did not appear in the Health Connect app list.

Changes:
- Replaced incorrect Android 13 rationale action `androidx.health.connect.action.SHOW_PERMISSIONS_RATIONALE` with official `androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE`.
- Added dedicated `HealthConnectRationaleActivity` to show the app data usage rationale.
- Added Android 14+ `ViewPermissionUsageActivity` alias with `android.permission.START_VIEW_PERMISSION_USAGE`.
- Removed old fake/legacy `androidx.health.permission.*` permission declarations and kept official `android.permission.health.READ_STEPS` / `READ_SLEEP`.
- Kept partial permission behavior: Steps-only access is valid and sync continues even if Sleep is not granted.
- Preserved previous Grave Warden fixes and Health Connect partial-permission sync logic.
