# Step 114 — Health Connect Permission State Fix

Fixed Android 13 Health Connect permission UX and sync handling.

Changes:
- The permission launcher now uses the granted permissions returned by the Health Connect contract.
- Added a short delayed re-check to avoid false empty permission state immediately after the dialog.
- Partial Health Connect permission remains valid: Steps-only or Sleep-only is enough to mark Health Connect as connected.
- Sync skips Health Connect reads when no permission is granted instead of showing a misleading state.
- Steps and Sleep reads are isolated with separate try/catch blocks so one denied/missing data type does not break the other.
- Previous Grave Warden sprite, crash, and wave-2 fixes are preserved.
