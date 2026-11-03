# Step 189 — Final UI Consistency Cleanup

This step applies a broad visual consistency cleanup across the reference-style UI work completed in Steps 176–188.

## Base

Based on Step 188:
- Map-specific background art expansion is preserved.
- Enemy / Boss floating damage numbers are preserved.
- RPG loot/status popup polish is preserved.
- RPG HUD visual pass is preserved.
- Inventory / Item Detail reference layout is preserved.
- Rift Map Selection reference layout is preserved.
- Home / Pet / Tribe / Stats / Profile / Food reference passes are preserved.

## Updated files

- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/ArcaneUi.kt`
- `mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`

## What changed

### 1. Reference alpha constants

Added shared constants in `MainActivity.kt`:

- `SpiritPawReferencePanelAlpha`
- `SpiritPawReferenceHeroAlpha`
- `SpiritPawReferenceWarmCardAlpha`

These make the new reference-style panels easier to tune consistently in future steps.

### 2. Panel opacity normalization

Normalized many new reference-style panels to use the shared alpha constants instead of scattered hardcoded values.

This affects:
- Home reference blocks
- Pet reference blocks
- Tribe reference blocks
- Rift selection cards
- Stats/Profile/Food reference blocks
- Inventory/stock/loadout reference blocks

### 3. Scene readability tuning

Adjusted full-screen scene overlay darkness so background art remains more visible while text remains readable.

### 4. Bottom navigation polish

Slightly tuned the redesigned bottom navigation:
- reduced horizontal outer padding;
- slightly stronger active state;
- warmer active indicator.

### 5. RPG run background visibility

Adjusted RPG run map background layer:
- map art is slightly more visible;
- biome color overlay remains readable;
- gameplay entities remain in front.

## Preserved behavior

No gameplay or data logic was changed:

- Health Connect is unchanged.
- Food AI is unchanged.
- profile calculations are unchanged.
- pet state is unchanged.
- RPG combat is unchanged.
- map selection is unchanged.
- boss/enemy behavior is unchanged.
- damage/XP/loot values are unchanged.
- crafting/equipment systems are unchanged.

## Notes

This is a visual cleanup pass. It does not add new features. It prepares the project for the next release-candidate style pass.

## Next recommended step

Step 190 — Build-error cleanup and release candidate pass.
