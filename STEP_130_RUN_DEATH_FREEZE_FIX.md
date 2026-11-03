# Step 130 — Run Death Finish / Camera Shake Fix

Fixes a runtime issue after the hero dies in Spirit Survival:

- The run now ends immediately when HP reaches 0.
- `screenShake` is reset on death so scenery/obstacles/decor do not appear to fly around.
- Player slow/stun timers are reset when the run finishes.
- The run summary is saved once and returns the player to the lobby.
- Fixed a duplicated `x =` named argument in `toScreen()`.

Previous Step 129 Tribe Economy / runResources compile fix is preserved.
