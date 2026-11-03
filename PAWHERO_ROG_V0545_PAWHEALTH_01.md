# PawHero Rog v0.5.45 — PawHealth 0.1

This update adds the first production-oriented PawHealth layer without replacing the existing pet/RPG energy economy.

## Added

- `shared/.../PawHealthEngine.kt`
  - 21-day personal baseline window
  - Sleep Score (0–100)
  - Recovery Score (0–100)
  - Paw Energy (0–100)
  - Physiological Stress estimate (0–100)
  - Training Readiness (0–100)
  - confidence level: LOW / MEDIUM / HIGH
  - REST / EASY / MODERATE / HARD recommendation
  - algorithm versioning (`0.1.0`)
  - daily PawHealth history for future baseline/model upgrades

- Health Connect integration
  - Steps
  - Sleep sessions
  - available sleep-stage data for sleep duration / awake time / efficiency
  - HRV RMSSD
  - Resting Heart Rate
  - missing HRV/RHR stays missing; PawHealth lowers confidence instead of inventing values

- Mobile UI
  - PawHealth overview card on Home
  - Home readiness now uses PawHealth Readiness
  - detailed PawHealth dialog with Sleep / Recovery / Energy / Stress
  - HRV and resting-HR values
  - 21-day baseline learning progress
  - wellness/non-diagnostic disclaimer

- Wear OS sync
  - Sleep Score
  - Recovery
  - Paw Energy
  - Stress
  - Readiness
  - HRV / Resting HR
  - confidence metadata

## Compatibility

Existing serialized app state remains readable because all PawHealth fields have defaults.
The previous `PetGameEngine.energy` calculation is intentionally retained for pet/RPG compatibility; PawHealth is a parallel health state layer in this release.

## Current 0.1 limitations

- Stress is a conservative physiological-strain estimate, not psychological-stress detection.
- Paw Energy is an MVP dynamic score based on recovery/sleep/current activity; a future version can add a true time-series charge/drain model.
- Training load is structurally supported by the engine but is not yet populated from a dedicated workout-load history.
- Sleep stages are consumed only if the Health Connect source provides them. PawHealth does not generate its own REM/Deep classifier yet.
- No medical claims; scores are wellness/fitness estimates.

## Build note

The supplied source archive does not contain `gradlew` or `gradle-wrapper.jar`, so a full Gradle Android build could not be executed inside this package. The new shared PawHealth engine was compiled independently with `kotlinc`, its functional smoke test passed, Android/Wear Kotlin syntax was checked, and both manifests parse successfully.
