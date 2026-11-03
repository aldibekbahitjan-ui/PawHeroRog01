# UI/UX Step 04 — Pet Sanctum Redesign

## Goal
This step upgrades the Pet screen into the same commercial-ready Arcane Fitness Console language introduced in the previous UI steps.

## Changed
- Reworked `PetScreen` into a dark premium `Spirit Sanctum` screen.
- Replaced light `GlassCard` pet panels with `ArcanePanel` blocks.
- Added a large central companion chamber with aura glow.
- Added spirit badges for level, streak, and aura.
- Added `Name Sigil` rename panel using dark input styling and `RiftButton`.
- Added `Evolution Core` panel with visual progress indication.
- Reworked color selection into large aura orb cards.
- Reworked accessory selection into premium sanctum chips.

## Not changed
- No ViewModel changes.
- No Repository changes.
- No FoodAiService changes.
- No Wear OS sync changes.
- No RPG stat mapping changes.
- No gameplay balance changes.
- Color and accessory remain visual/cosmetic only.

## Main file changed
`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Notes
This step is intentionally limited to the Pet tab. The next recommended step is Profile / Avatar Forge redesign.
