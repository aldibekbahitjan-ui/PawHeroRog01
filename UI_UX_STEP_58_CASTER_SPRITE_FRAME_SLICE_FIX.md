# UI/UX Step 58 — Caster Sprite Frame Slice Fix

Fixed the ice caster sprite rendering issue where the character appeared to scroll across the sprite strip instead of switching animation frames.

## What changed
- `detectFoxFrameRanges()` now accepts sprite strips with fewer than 8 detected frames.
- This supports the current caster strips, which contain 7 visible frame islands per direction.
- Frame selection now wraps by the detected frame count instead of clamping to the last frame.

## Result
- Caster walk animation now switches between real frames.
- The staff and body animation no longer slide through the sprite sheet crop.
- Existing fox sprite logic and enemy systems are preserved.
