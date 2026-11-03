# PawHero Rog v0.5.35 — Yoga exit crash fix

## Fixed

- Prevented MoveNet Thunder's native interpreter from closing while a camera
  frame is still being analyzed.
- CameraX now stops accepting frames and clears its analyzer before the camera
  is unbound.
- MoveNet cleanup is queued on the same single-thread executor, guaranteeing
  that any in-flight inference finishes first.
- Delayed CameraX provider callbacks and pose-result callbacks are ignored after
  the Yoga screen has been closed.

## Expected behavior

Stopping an active Yoga pose, completing a pose, or leaving the Yoga screen no
longer races CameraX against the LiteRT interpreter and should return to the
training screen without terminating the app.
