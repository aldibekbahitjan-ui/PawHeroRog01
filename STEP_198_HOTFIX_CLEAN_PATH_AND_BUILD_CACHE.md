# Step 198 Hotfix — Clean Path and Build Cache

## Problem

The build failed in `:wear:compileDebugKotlin` with:

```text
FileNotFoundException:
...\198!\shared\build\intermediates\...\classes.jar!/shared/build/.../classes.jar!/META-INF/shared_debug.kotlin_module
```

## Real cause

This is not a Kotlin source-code error in `MainActivity.kt`.

The project was placed in a folder with an exclamation mark:

```text
C:\Users\aldib\Desktop\198!\
```

The `!` character is used internally in Java/Kotlin JAR paths as a separator, for example:

```text
classes.jar!/META-INF/...
```

Because the Windows folder also contains `!`, the Kotlin compiler can misread the path and produce a broken nested JAR path.

## Required fix

Extract this project into a folder without `!`.

Good example:

```text
C:\Users\aldib\Desktop\ActivityPet198
```

Bad example:

```text
C:\Users\aldib\Desktop\198!
```

## Cleanup steps

After extracting:

1. Open the new folder.
2. Run:

```text
CLEAN_REBUILD_AFTER_EXTRACT.bat
```

3. Open Android Studio.
4. Use:
   - File → Sync Project with Gradle Files
   - Build → Clean Project
   - Build → Rebuild Project

## What this hotfix changed

No app logic was changed.

The archive was cleaned from generated Gradle/Kotlin cache folders and includes a cleanup script.

## Preserved

- Step 198 Motion Recognition.
- CameraX preview.
- ML Kit Pose Detection.
- AI Assistant tabs.
- Calories tab.
- Motion Training tab.
- RPG/Pet/Health logic.
