# Step 226 Hotfix 12 — Abs / Crunch Counter Reliability Fix

- Fixed crunches staying at 0 despite visible torso movement.
- Uses shoulder, hip, knee and ankle from the same body side instead of mixing left/right landmarks.
- Supports compact crunches as well as larger sit-ups using both hip angle and normalized shoulder rise.
- Relaxed start/active thresholds with hysteresis: lowered position around 146°+, lifted position around 128° or clear shoulder rise.
- Reduced the confidence gate for the abs detector only.
- Floor detection remains visible as a positioning aid but no longer blocks a valid crunch when hip/foot landmarks briefly disappear.
- Relaxed side-view and bent-knee setup validation for low floor-level phone placement.
