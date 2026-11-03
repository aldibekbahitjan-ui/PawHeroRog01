# Step 185 — Enemy / Boss Codex Reference Layout

Added a reference-style Enemy Codex block to the Rift Gate map-selection flow.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

- Added `RiftReferenceBossCodex`.
- Added `RiftReferenceBossChip`.
- Added `RiftCodexEntry`.
- Added `riftCodexEntries(...)`.
- Added `riftMobPreview(...)`.

## Behavior

No gameplay logic was changed. The codex is informational UI only. It displays boss wave chain and common enemy previews for the selected Rift map.
