# Step 204 — Push-up Anti-False-Count Guard

This step fixes the false counting caused by Step 203 push-up close mode.

## Problem

Step 203 allowed push-up detection when only these landmarks were visible:

```text
shoulder
elbow
wrist
```

That was too permissive. It could count random arm movement if the user was in the frame.

## New logic

Push-ups now need a torso anchor.

### Full-body mode

If these are visible:

```text
shoulder + elbow + wrist + hip + knee + ankle
```

the app uses full-body push-up validation.

### Close-up mode

If feet or head are outside the frame, the app can still count, but it now requires:

```text
shoulder + hip + elbow + wrist
```

This means:

- feet can be outside the frame;
- head can be outside the frame;
- but the torso must be visible;
- random arm-only movement is rejected.

## Anti-false-count checks

Close-up push-up mode now checks:

- same-side landmarks are used together, not mixed left/right;
- shoulder, elbow and wrist have reliable confidence;
- hip is visible as a torso anchor;
- torso is not vertical;
- body is diagonal/side-like, not just standing/sitting;
- wrist and elbow are positioned like a floor push-up setup;
- arm points are far enough apart to avoid noisy small movements.

## Preserved

- Camera Front / Back switch.
- FIT_CENTER preview.
- Home Pet State Dashboard.
- Exercise reps → pet state.
- Other exercise recognition.
- CameraX.
- ML Kit Pose Detection.
