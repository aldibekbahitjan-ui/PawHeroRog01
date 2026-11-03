# Hotfix 29 — Enemy Surrounding AI

## Implemented

- Normal enemies receive a stable tactical role when spawned: direct pressure, left flank, right flank, or interception.
- Flankers move toward positions to the sides of the player's current movement direction.
- Interceptors aim ahead of the player's movement to reduce safe circular kiting.
- Enemies blend tactical movement with direct pursuit and close in normally at melee range.
- Local separation keeps nearby enemies from stacking on a single point.
- Surrounding pressure grows gradually with the wave and is capped to avoid sudden unfair difficulty spikes.
- Boss movement, telegraphed dashes, casts, and scripted mechanics remain unchanged.

## Balance values

- Scouts flank and intercept most often.
- Tanks favor direct pressure.
- Casters prefer side approaches.
- Elite and Champion enemies use a balanced role distribution.
- Separation checks are limited to eight nearby units per enemy for runtime safety.
