# Step 177 — Pet Reference Layout Rebuild

This step rebuilds the Pet screen layout toward the approved SpiritPaw reference.

## Base

Based on Step 176:
- Home reference layout rebuild is preserved.
- Scene background integration is preserved.
- Fox animation timing is preserved.
- UI assets from `assets.zip` are preserved.
- RPG logic, maps, bosses, crafting and equipment are preserved.

## Main goal

The previous Pet screen still felt like a standard dark Compose-card layout.
Step 177 makes Pet feel more like a companion sanctuary / fox spirit screen.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. Pet screen structure

`PetScreen` now uses a new reference-style structure:

- compact top header;
- large scenic hero card;
- animated fox focus area;
- speech/info panel inside the scene;
- compact 2x2 companion state cards;
- evolution panel with warm cards;
- simplified customization panel.

### 2. New Pet-specific reference components

Added:

- `SpiritPawPetReferenceHeader`
- `SpiritPawPetReferenceHeroCard`
- `SpiritPawPetReferenceVitalsPanel`
- `SpiritPawPetReferenceStatCard`
- `SpiritPawPetReferenceEvolutionPanel`
- `SpiritPawPetReferenceEvolutionRow`
- `SpiritPawPetReferenceCustomizePanel`
- `SpiritPawReferenceChoiceChip`

### 3. Stronger use of background scene

The hero card now directly uses:

`R.drawable.spiritpaw_bg_pet_shrine_01`

inside the card, not only as the full-screen backdrop.

This makes the Pet screen visibly closer to the reference.

### 4. Warmer cards

The companion state and evolution rows now use warm beige cards closer to the original mockup style.

### 5. Preserved behavior

No gameplay/data logic was changed:

- pet state calculations are unchanged;
- fox evolution is unchanged;
- animated fox rendering is unchanged;
- name change still works;
- color selection still works;
- accessory selection still works;
- all customization remains cosmetic/visual-only;
- Health Connect is unchanged;
- RPG logic is unchanged.

## Next recommended steps

- Step 178 — Tribe Village Hub Reference Layout Rebuild
- Step 179 — Bottom Navigation Final Redesign
- Step 180 — Stats / Profile / Food / Inventory Reference Pass
