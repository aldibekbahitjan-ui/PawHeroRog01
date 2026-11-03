# PawHero v0.5.46 — API 36 / Health Connect build fix

This patch fixes `:mobile:checkDebugAarMetadata` caused by `androidx.health.connect:connect-client:1.1.0` requiring compileSdk 36.

## Build toolchain
- Gradle: 8.11.1
- Android Gradle Plugin: 8.10.1
- JDK: 17
- compileSdk: 36 (mobile, wear, shared)
- targetSdk: 35 (unchanged)
- minSdk: unchanged
- Health Connect: 1.1.0

## Required local SDK
Install Android SDK Platform 36 in Android Studio:
Tools > SDK Manager > SDK Platforms > Android 16 / API 36.

`targetSdk` intentionally remains 35. Raising compileSdk only makes API 36 symbols available to the build and does not opt the app into Android 16 runtime behavior changes.
