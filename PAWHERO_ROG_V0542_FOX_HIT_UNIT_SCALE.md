# PawHero Rog v0.5.4.2 — Fox hit sprite and unit scale update

## Changes

- Replaced all 6 frames of the hero damage animation with the supplied `fox_takes_dmg` set.
- Normalized the new frames to the existing transparent 512×512 combat canvas.
- Preserved a shared foot baseline so the fox does not jump vertically when switching to HIT.
- Added adaptive enemy scaling for encounters with 1, 2, or 3 enemies.
- Goblin, Slime, Rat Lord, and the fox now render at approximately the same visual size.
- Ant and Wolf render slightly larger than the fox.
- Scale uses a bottom-center transform origin, so enlarged units remain attached to the ground.
- Three-enemy formations use a small vertical stagger and controlled overlap.

## Unchanged

- All 61 skills.
- Automatic combat calculations.
- Damage, shield, dodge, parry, counterattack, AOE, status effects, elite and boss rules.
- Direct Rift Gate → map selection → PawHero Rog route.
- Survivor-like, Dungeon Raid, and Run Preparation remain disabled.

## Main changed files

- `mobile/src/main/java/com/example/activitypet/phone/PawHeroRogBattleUi.kt`
- `mobile/src/main/res/drawable-nodpi/ph_fox_hit_01.png` … `ph_fox_hit_06.png`
