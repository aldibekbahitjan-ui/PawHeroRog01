# Step 200 — Strict Exercise Validation

This step fixes false counting in AI Assistant → Motion Training.

## Problem

Step 199 counted too easily because it used broad movement phases. For example, when Push-ups were selected, any strong elbow bend could be treated as a push-up phase even if the user was sitting or moving casually.

## Main fix

Added strict exercise setup validation before counting.

A repetition is now counted only when:

```text
valid exercise setup → START phase → ACTIVE phase → START phase = +1 rep
```

If the current body position does not match the selected exercise, the counter resets and ignores movement.

## Added gates

### Push-ups

Now requires:

- shoulder, elbow, wrist, hip, knee, ankle visible;
- side-view body line;
- body approximately straight;
- wrist positioned like hands on floor.

This prevents seated/random arm movement from counting as push-ups.

### Squats

Now requires:

- shoulders, hips, knees, feet visible;
- upright lower-body order:
  - shoulder above hip;
  - hip above knee;
  - knee above ankle.

### Abs / crunches

Now requires:

- side-view body setup;
- bent knees;
- shoulders, hips, knees, feet visible.

### Pull-ups

Now requires:

- wrists clearly above shoulders;
- upper body visible.

### Dumbbell curls

Now requires:

- shoulder, elbow, wrist, torso visible;
- elbow stays near torso.

## Counter changes

- Added `validForExercise` flag.
- Added `hasSeenStartPhase`.
- Counting now needs `START → ACTIVE → START`.
- Confidence threshold raised from `0.48` to `0.72`.
- Double-count cooldown raised from `850ms` to `1100ms`.

## Expected result

The app should no longer count:

- sitting movement as push-ups;
- random arm movement as push-ups;
- random body movement as squats;
- unclear partial movement as reps.

## Important

Still extract the project into a folder without `!`.

Good:

```text
C:\Users\aldib\Desktop\ActivityPet200
```

Bad:

```text
C:\Users\aldib\Desktop\200!
```
