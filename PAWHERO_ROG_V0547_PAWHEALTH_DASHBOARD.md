# PawHero Rog v0.5.47 — PawHealth Dashboard

Built on v0.5.46 (Gradle 8.11.1 / AGP 8.10.1 / compileSdk 36).

## Added
- Full-screen PawHealth dashboard opened from the Home PawHealth card.
- Readiness hero score with confidence and personal-baseline status.
- Sleep, Recovery, Paw Energy and physiological Stress summary cards.
- Today recommendation card linked to the existing training plan.
- “Why this score” explanation using sleep, HRV vs personal baseline, resting HR vs baseline and physiological stress.
- 7-day / 30-day trend switch.
- Real-history sparklines for Readiness, Recovery, Sleep, Paw Energy and HRV. Missing HRV values remain missing rather than being fabricated.
- Personal baseline panel (HRV, resting HR, sleep, learning progress).
- Health Connect connection banner when permissions are unavailable.
- Back handling and bottom-navigation suppression while the dashboard is open.

## Build config
- Gradle wrapper distribution: 8.11.1
- Android Gradle Plugin: 8.10.1
- compileSdk: 36
- targetSdk: 35
- versionCode: 48
- versionName: 0.5.47-pawhealth-dashboard

## Notes
PawHealth remains a wellness/fitness feature. The v0.1 scoring engine is preserved; this update focuses on product UI, transparency and history visualization.
