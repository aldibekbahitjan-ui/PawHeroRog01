# PawHero Rog v0.5.13 — Pet boost and route-gap fix

## Pet characteristics → hero

The influence of the current pet characteristics on the roguelike hero is now doubled compared with v0.5.12:

- Activity: up to +10% dodge and +10% chain-attack chance.
- Hydration: starting shield up to 16% of maximum HP in every battle.
- Nutrition: up to +16 maximum HP and approximately +6 attack.
- Energy: up to +10 ultimate gain and +10% counterattack chance.

Low scores still do not apply a negative penalty. They only reduce the available positive bonus.

## Board route

- The route now contains 57 cells instead of 55.
- Two new route positions were inserted into the lower-right section shown by the user.
- The previous two oversized gaps were reduced from approximately 99–109 px to a maximum route gap of about 70 px on the 941 × 1672 reference background.
- Both inserted positions participate in the normal random cell generator; their type is not fixed.
- The two fixed campfires remain fixed at the same visual locations. Their route indices are now 1 and 31 because of the inserted cells.
- Existing 55-cell saved layouts are regenerated once as 57-cell layouts when the updated version is opened.

## Preserved gameplay rules

- Exactly 2 fixed campfires.
- Exactly 8 randomly positioned training cells.
- Random counts for portals, treasures, gold, elixirs, shops and magic orbs.
- No fourth consecutive battle.
- Random layout remains stable during an active run.

## Version

- `versionCode = 13`
- `versionName = 0.5.13-pet-boost-route-gap-fix`
