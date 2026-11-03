# Step 51 — Cast Effects 0.15 sec

Adjusted Survivor-like cast VFX lifetime so the effects disappear after 0.15 sec.

What changed:
- Rift cast effect lifetime -> 0.15 sec
- Fireball rune / cast effect lifetime -> 0.15 sec
- Push wave / cast effect lifetime -> 0.15 sec
- Fireball and Push area VFX overlays were also shortened to 0.15 sec
- Fox cast glow was tuned to match the shorter timing

Changed file:
- `mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`
