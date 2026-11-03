# Step 190 — Build-error Cleanup and Release Candidate Pass

This step prepares the project as a release-candidate ZIP after the large UI/reference-layout sequence.

## Base

Based on Step 189:
- Final UI consistency cleanup is preserved.
- Map-specific background art expansion is preserved.
- Enemy / Boss damage floating numbers are preserved.
- RPG loot/status popup polish is preserved.
- RPG HUD visual pass is preserved.
- Inventory / Item Detail reference layout is preserved.
- Rift Map Selection reference layout is preserved.
- Enemy / Boss Codex reference layout is preserved.
- Home / Pet / Tribe / Stats / Profile / Food reference passes are preserved.

## Static checks performed

Created:

`STEP_190_STATIC_PRECHECK_REPORT.json`

The report checks:

- balanced braces in key Kotlin files;
- missing `R.drawable.*` references;
- known previous risky symbols:
  - `TribeBuildingCost`;
  - incorrect `PetAppearance.color`;
  - `copy(color = ...)`;
  - `nextLevelXp`;
  - duplicate `CardWarm.copy(...).copy(...)`.

## Results

Static precheck summary:

- `MainActivity.kt` braces balanced.
- `ArcaneUi.kt` braces balanced.
- `SpiritSurvivorScreen.kt` braces balanced.
- All referenced drawables exist.
- Known earlier compile-risk symbols are absent.

## Updated / included files

- `STEP_190_STATIC_PRECHECK_REPORT.json`
- `STEP_190_BUILD_ERROR_CLEANUP_RELEASE_CANDIDATE.md`

## Logic changes

No gameplay or data logic was changed in this step.

This is a cleanup / verification / release-candidate packaging step.

## Important note

I could not run a full Android Gradle build inside this environment because the project archive does not include an executable Gradle wrapper (`gradlew`) and the environment does not have Gradle installed. The step therefore performs static project checks and prepares a clean RC package for Android Studio build testing.

## Recommended next action

Import this ZIP into Android Studio and run:

- Build > Make Project
- or `:mobile:assembleDebug`

If Android Studio shows any remaining compile errors, fix them as a small hotfix step before continuing with new features.
