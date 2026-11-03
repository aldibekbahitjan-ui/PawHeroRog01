# Step 174 — Pet Screen Visual Fidelity + UI Assets Pass

Applied the next Variant A visual fidelity pass to the Pet screen using the integrated SpiritPaw UI assets.

## Base

This update is based on Step 173:
- UI assets from `assets.zip` are integrated and renamed.
- Fox idle animation from Step 172 is preserved.
- Home visual fidelity from Step 171 is preserved.
- Core SpiritPaw UI migration is preserved.
- RPG logic, boss chains, maps, crafting, equipment and balance are preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. Pet screen structure

`PetScreen` was reorganized closer to the reference direction:

- premium top header;
- decorative divider;
- larger companion hero scene;
- companion state panel;
- evolution panel;
- name / color / accessory customization sections.

### 2. Added new Pet-specific visual components

Added:

- `SpiritPawPetTopHeader`
- `SpiritPawPetDecorativeDivider`
- `SpiritPawPetStateAssetRow`

### 3. Hero card visual fidelity pass

`SpiritPawPetHeroCard` now uses:

- larger scene frame;
- gold corner frame asset;
- sparkle ornament asset;
- moon/cloud ornament asset;
- fox medallion speech bubble;
- 1-tail animated fox from Step 172 through `FoxEvolutionAvatar`;
- premium tag row for level / streak / readiness.

### 4. Companion state assets

`SpiritPawPetVitalsPanel` now uses decorative medallion/badge assets:

- Mood → `spiritpaw_badge_heart_purple`
- Hydration → `spiritpaw_badge_crystal_blue`
- Food → `spiritpaw_badge_star_gold`
- Energy → `spiritpaw_medallion_moon_gold`

### 5. Evolution panel assets

`SpiritPawPetEvolutionPanel` now uses:

- `spiritpaw_pendant_moon_gold_01`
- `spiritpaw_divider_long_moon_gold_01`
- `spiritpaw_medallion_fox_gold`
- `spiritpaw_badge_star_blue`

## Preserved logic

No gameplay or data logic was changed:

- pet state calculations are unchanged;
- tail evolution calculation is unchanged;
- name update is unchanged;
- color customization is unchanged;
- accessory customization is unchanged;
- visual-only rule for customization is preserved;
- Health Connect is unchanged;
- Food AI is unchanged;
- RPG logic is unchanged.

## Notes

This is a visual fidelity pass, not a new gameplay feature. The Pet screen is now much closer to the reference style, but full pixel-perfect parity still depends on future background scene assets and final typography tuning.
