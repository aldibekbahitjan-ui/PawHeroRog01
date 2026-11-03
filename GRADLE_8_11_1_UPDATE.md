# Gradle 8.11.1 update

PawHero Rog v0.5.45 PawHealth 0.1 is configured to use Gradle 8.11.1.

Current build toolchain:
- Gradle: 8.11.1
- Android Gradle Plugin: 8.6.1
- Kotlin: 1.9.25
- Java/Kotlin JVM target: 17
- compileSdk / targetSdk: 35

The source archive does not contain gradle-wrapper.jar or the canonical gradlew/gradlew.bat wrapper scripts. If Android Studio is configured to use a local Gradle 8.11.1 installation, it can use that installation directly. If canonical Wrapper execution is required, regenerate wrapper files from a working Gradle 8.11.1 installation with:

    gradle wrapper --gradle-version 8.11.1 --distribution-type bin

No PawHealth source code was changed by this toolchain update.
