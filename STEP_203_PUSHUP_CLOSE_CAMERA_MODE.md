# Step 203 — Push-up Close Camera Mode

This step fixes the main push-up tracking problem from small indoor rooms and front camera framing.

## Problem

The previous push-up validation required a full-body side view:

- shoulder
- elbow
- wrist
- hip
- knee
- ankle

In a normal room, the front camera often cannot fit the full push-up pose, so valid reps were missed.

## What changed

### 1. Front / Back camera switch

Added a camera selector in AI Assistant → Motion Training:

```text
Front
Back / Wide
```

Back camera is recommended for push-ups because it usually gives more usable space.

### 2. Preview no longer crops as aggressively

Changed:

```kotlin
PreviewView.ScaleType.FILL_CENTER
```

to:

```kotlin
PreviewView.ScaleType.FIT_CENTER
```

This helps show more of the camera frame in the preview.

### 3. Push-up close upper-body mode

Push-ups can now be recognized with only:

```text
shoulder
elbow
wrist
```

Feet and head are optional.

If hip/knee/ankle are visible, the app still uses full-body validation.
If they are not visible, it falls back to close upper-body validation.

### 4. Less strict full-body angle

The app no longer requires the body to be perfectly horizontal in the camera frame. Diagonal/side angles are accepted more flexibly.

## Counting logic preserved

The rep is still counted only by:

```text
START → ACTIVE → START = +1
```

For push-ups:

```text
arms straight → arms bent → arms straight = +1
```

## Why this helps

The app can now count push-ups even when:

- feet are outside the camera frame;
- head is outside the camera frame;
- the body is diagonal to the camera;
- only upper body is clearly visible.

## Preserved

- Step 202 Home Pet State Dashboard.
- Step 201 exercise reps → pet state.
- strict validation for other exercises.
- CameraX.
- ML Kit Pose Detection.
- Motion Training.
- AI Calories.
