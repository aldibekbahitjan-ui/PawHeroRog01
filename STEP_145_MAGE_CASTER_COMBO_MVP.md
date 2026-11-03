# Step 145 — Mage Caster Combo MVP

Applied on top of Step 143/144 equipment foundation.

## Test access
- Mage Caster can be enabled immediately for testing.
- Final progression rule remains planned: full Apprentice Mage Set should require Forge Lv.3.

## Mage Caster skill kit
When `CombatKit.MAGE_CASTER` is active, the combat buttons become:

1. **Flame Rune** — adds Flame to the current spell sequence.
2. **Frost Rune** — adds Frost to the current spell sequence.
3. **Cast Spell** — casts the current rune combination.

The rune sequence keeps the last 2 runes.

## Spell combinations
| Combo | Spell | Effect |
|---|---|---|
| no runes | Arcane Spark | fast simple magic projectile |
| Flame | Fire Bolt | fast fire projectile, medium damage |
| Frost | Frost Bolt | projectile with slow |
| Flame + Flame | Flame Lance | stronger straight projectile |
| Frost + Frost | Ice Prison | AoE damage + enemy slow |
| Flame + Frost | Steam Burst | AoE around target |
| Frost + Flame | Shatter Bolt | damage projectile + slow |

## Notes
- Default Spirit kit remains unchanged: Rift / Fireball / Push.
- Mage spell status appears in HUD as current runes and next spell.
- Enemy slow support was added through `Enemy.slowTimer`.
