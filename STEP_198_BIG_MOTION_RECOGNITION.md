# Step 198 — Big Motion Recognition

This step adds real ML Kit Pose Detection analysis to AI Assistant → Motion Training.

## Base

Based on:

`activitypet_step_197_hotfix2_full_guava_camerax.zip`

## Updated file

- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What was added

### 1. CameraX ImageAnalysis

Camera preview now also sends frames to an analyzer:

```kotlin
ImageAnalysis.Builder()
    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
```

This keeps performance safer by analyzing only the latest frame.

### 2. ML Kit Pose Detection

Added live pose processing:

```kotlin
PoseDetection.getClient(
    PoseDetectorOptions.Builder()
        .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
        .build()
)
```

Frames are converted with:

```kotlin
InputImage.fromMediaImage(...)
```

### 3. Big movement recognition

Added recognition for large movement phases that match our planned exercises:

- Squats:
  - Standing phase
  - Squat down detected

- Push-ups:
  - Arms straight
  - Push-up down detected

- Abs / crunches:
  - Start position
  - Crunch up detected

- Pull-ups:
  - Bottom hang detected
  - Pull-up lift detected

- Dumbbell curls:
  - Arm extended
  - Curl up detected

### 4. Detection UI

Added:

```kotlin
MotionDetectionUi
MotionDetectionOverlay(...)
MotionDetectionStatusCard(...)
```

The Motion Training camera card now shows:

- detected movement title;
- phase;
- confidence percent;
- visible pose points;
- feedback for camera/body position.

## Important

This step recognizes motion phases.

It does **not yet auto-count repetitions**.

The next step should convert phase changes into rep counting, for example:

```text
Standing → Squat down → Standing = +1 squat
Arms straight → Push-up down → Arms straight = +1 push-up
```

## Safety/UX note

The app only gives soft feedback, such as:

- step back from the phone;
- keep full body visible;
- use side camera angle;
- keep key joints visible.

It does not provide medical diagnosis or risky training advice.
