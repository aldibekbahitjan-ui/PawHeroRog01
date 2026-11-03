Step 09 — Calm Premium Palette

What changed:
1. Unified the core palette into a calmer dark indigo/slate direction.
2. Reduced saturation for Mood / Hydration / Food / Energy semantic accents.
3. Reduced glow and shadow intensity in ArcanePanel, RiftButton and bottom navigation.
4. Reduced accent tint strength in panel backgrounds.
5. Softened selected-tab states in the bottom nav.
6. Replaced the hot pink PET accent with the muted Energy accent.
7. Softened RealmSwitcher cards to match the calmer premium direction.
8. Replaced remaining hot pink usage in MainActivity with the muted palette.

Files updated:
- mobile/src/main/java/com/example/activitypet/phone/ArcaneUi.kt
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt

What was NOT changed:
- PhoneViewModel
- PhoneRepository
- FoodAiService
- Wear OS sync
- Health Connect
- RPG stat mapping
- Pet stat mapping
- Gameplay logic / Canvas world rendering
