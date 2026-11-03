# Step 56 — Caster sprite + fox replacement + non-scrolling frame animation

What was added:
- integrated new caster walk sprite strips
- replaced fox walk strips with new fox sprite strips
- kept frame-by-frame switching (no strip scrolling)
- frame detection uses transparent gaps / real visible frame bounds instead of only image.width / frameCount

Changed:
- mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt
- mobile/src/main/res/drawable-nodpi/fox_walk_*.png
- mobile/src/main/res/drawable-nodpi/caster_walk_*.png
