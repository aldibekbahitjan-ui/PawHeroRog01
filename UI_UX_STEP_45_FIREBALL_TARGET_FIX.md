# Step 45 — Survival Fireball Target Fix

Fixed Fireball targeting in Spirit Survivor mode.

What changed:
- Fireball aim overlay is now drawn above the HUD, so the next tap is reliably captured.
- Fireball casts directly to the exact tapped world position.
- No enemy tap is required.
- No hidden range check is used; only world bounds are clamped.
- The delayed `fireballRequest` flow is cleared after direct cast to avoid missed/alternating casts.

Updated file:
- `mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`
