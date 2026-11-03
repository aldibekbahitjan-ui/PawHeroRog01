# Step 123 — Boss Skills v2 MVP

Applied over Step 122.

## Boss combat changes

### Grave Warden
- Added HP phase logic.
- Grave Slam now becomes chained slams after 50% HP.
- Slam leaves a short cracked-ground slow zone.
- Spectral Chains now fires aimed chain bolts.
- Chain pattern increases in later phases.
- Grave Guards are limited by boss-fight minion budget.
- Warden Rush becomes stronger/faster under 25% HP.

### Swamp Matriarch
- Added HP phase logic.
- Swamp Bloom now leaves slow/damage swamp puddles.
- Bloom count increases after 50% HP and again under 25% HP.
- Spore Ring gains extra wave after 50% HP.
- Added Root Snare delayed root zones.
- Swamp Brood summon count is limited by boss-fight minion budget.

### Rune Lich
- Added HP phase logic.
- Rune Blast double-casts after 50% HP.
- Arcane Fan scales from 5 to 7 bolts.
- Under 25% HP Arcane Fan becomes a double fan.
- Rune Prison now creates a slow/damage field.
- Added Phase Step / blink away when player is close, followed by arcane bolts.
- Rune Thralls are limited by boss-fight minion budget.

## Performance / overload control

When a boss appears:
- Existing normal enemies are trimmed down.
- Enemy spawn cap is lowered during boss fights.
- Random enemy spawn pressure is reduced to 35% while a boss is active.
- Only one boss remains active at the same time.

Test boss waves remain:
- Grave Warden: wave 2
- Swamp Matriarch: wave 4
- Rune Lich: wave 6
