# Step 197 — CameraX Motion Preview Foundation

This step adds the first real camera foundation for Motion Training inside AI Assistant.

## Base

Based on Step 196:
- AI Assistant now has two tabs:
  - Calories
  - Motion Training
- Motion Training exercise selection is preserved.
- Manual test rep counter is preserved.

## Updated files

- `mobile/build.gradle.kts`
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Added dependencies

CameraX:

```kotlin
implementation("androidx.camera:camera-core:1.3.4")
implementation("androidx.camera:camera-camera2:1.3.4")
implementation("androidx.camera:camera-lifecycle:1.3.4")
implementation("androidx.camera:camera-view:1.3.4")
```

Pose detection foundation:

```kotlin
implementation("com.google.mlkit:pose-detection:18.0.0-beta5")
```

## What changed in Motion Training

Added a live camera preview card:

- checks camera permission;
- asks for permission if needed;
- displays live CameraX preview when permission is granted;
- uses front camera first;
- falls back to back camera if front camera binding fails.

## New UI components

Added:

```kotlin
MotionCameraPreviewCard(...)
MotionCameraPreview(...)
```

## Important

This step does not yet count reps automatically.

It prepares:

- CameraX preview
- camera permission flow
- ML Kit pose dependency

The next step should connect `ImageAnalysis` + ML Kit Pose Detection and draw pose landmarks.

## Preserved behavior

No existing logic was changed:

- calories AI chat is unchanged;
- Gemini Food AI is unchanged;
- manual `+1 test` counter is unchanged;
- RPG is unchanged;
- Pet state is unchanged;
- Health Connect is unchanged.
