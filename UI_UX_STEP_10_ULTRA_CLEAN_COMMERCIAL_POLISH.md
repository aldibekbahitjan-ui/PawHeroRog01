Step 10 — Ultra Clean Commercial Polish

Goal:
Make the UI feel calmer, more commercial and less concept-art-like while keeping the existing screen structure and architecture intact.

What changed:
1. Unified bottom navigation accents into one restrained indigo accent.
2. Reduced global saturation again across the Arcane UI palette.
3. Reduced colored glow and card tint intensity.
4. Reduced large shadow elevations that made the UI feel too bright/heavy.
5. Made CTA gradients more neutral and consistent instead of changing strongly by screen/stat.
6. Softened RealmSwitcher cards so Conquest no longer feels orange/purple-heavy.
7. Reduced accent opacity across custom cards, chips, buttons, stat blocks and pet controls.
8. Replaced remaining bright hardcoded HP red with ArcaneColors.Danger.
9. Kept stat colors, but made them semantic micro-accents instead of full visual themes.

Files updated:
- mobile/src/main/java/com/example/activitypet/phone/ArcaneUi.kt
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
- mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt

What was NOT changed:
- MainActivity root flow
- PhoneViewModel
- PhoneRepository
- FoodAiService
- Wear OS sync
- Health Connect
- RPG stat mapping
- Pet stat mapping
- Gameplay logic
- Canvas world rendering

Recommended check in Android Studio:
1. Sync Gradle.
2. Run mobile app.
3. Check Home / AI / RPG / Stats / Profile / Pet.
4. Compare with Step 09: Step 10 should feel calmer, darker and more commercial.
