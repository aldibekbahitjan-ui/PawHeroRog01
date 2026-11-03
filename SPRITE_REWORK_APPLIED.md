Sprite rework applied on 2026-04-16

What changed:
- Player render upgraded to a more sprite-like silhouette with aura, shadow, and spirit-specific details.
- Enemy render upgraded for scout/caster/tank/elite with stronger shapes and readability.
- Projectile render changed from circles to directional arrow-like shots with trails.
- XP pickup render changed from a simple diamond to a glowing orb.
- No overlay-based Compose imports were used, so earlier errors around friendly/offset/graphicsLayer are avoided.

Main file changed:
- mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt
