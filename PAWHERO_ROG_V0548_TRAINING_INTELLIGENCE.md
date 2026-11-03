# PawHero Rog v0.5.48 — Training Intelligence

## Added
- PawHealth algorithm v0.3.0.
- Training Load v1 based on currently available PawHero aggregate data: active minutes, exercise points, yoga activity, and steps.
- Daily training load and rolling 7-day acute load.
- Personal 28-day weekly-load baseline after enough recorded history exists.
- Load status: LOW / BALANCED / HIGH / VERY_HIGH.
- Load Balance score integrated into Training Readiness.
- Estimated Recovery Time (0–48 h) based on today's load + Recovery + Sleep + physiological stress.
- Specific workout recommendation: Rest, Recovery Yoga, Easy Walk, Easy Cardio, Standard Workout, Strength, or Interval Cardio.
- Recommendation duration.
- PawHealth Dashboard Training Intelligence card and Training Load trend.
- Training load added to "Why this score".
- Existing daily training plan now uses PawHealth's specific recommendation and recovery estimate.
- Wear OS sync now includes load, recovery time, and recommendation metadata.

## Important scope
Training Load v1 is not an HR-zone/TRIMP model. The current project does not yet persist continuous workout heart-rate zones, so v1 intentionally uses only measurements actually available in the app. A future version can replace this layer with HR-zone/TRIMP without changing the PawHealth UI contract.

## Build
- mobile versionCode: 49
- mobile versionName: 0.5.48-training-intelligence
- Wear versionCode: 5
- Wear versionName: 1.2-training-intelligence-sync
- Gradle: 8.11.1
- AGP: 8.10.1
- compileSdk: 36
- targetSdk: 35
