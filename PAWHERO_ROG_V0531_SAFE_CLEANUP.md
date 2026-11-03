# PawHero Rog v0.5.31 — Safe Cleanup

This pass removes only files with no runtime/static references in the current code/config plus the legacy `mobile/src/main/assets` tree, for which the current project contains no `AssetManager`, `assets.open`, `file:///android_asset`, or `getIdentifier` usage.

## Removed
- 172 unreferenced Android drawable/raw resources.
- Entire legacy `mobile/src/main/assets` tree (not referenced by current runtime code).
- 3 historical board preview PNGs from project root (FULL ZIP only; these were never part of the APK).

## Not removed
- No Kotlin gameplay functions or screens were deleted in this safe pass.
- Current Village, Farm/Garden MVP, Roguelike, combat, pet, stats, AI, Health Connect, and current map resources are preserved.
- No R8/resource shrinking settings were enabled, to avoid changing release behavior in the same pass.

## Size removed from source tree
- 63.31 MiB total source files.

Version bumped to `0.5.31-safe-cleanup` / versionCode 28.
