# Step 155 — Rat Lord integration for Nightmare Forest

Integrated **Rat Lord** as a new boss for the Nightmare Forest / Безумный лес route.

## Assets
Added 8 directional sprite sheets with 7 frames each to:

`mobile/src/main/res/drawable-nodpi/`

- `rat_lord_walk_up.png`
- `rat_lord_walk_up_right.png`
- `rat_lord_walk_right.png`
- `rat_lord_walk_down_right.png`
- `rat_lord_walk_down.png`
- `rat_lord_walk_down_left.png`
- `rat_lord_walk_left.png`
- `rat_lord_walk_up_left.png`

Direction convention preserved:

- up = back view
- up-right = back-right view
- right = right profile
- down-right = front-right view
- down = front view
- down-left = front-left view
- left = left profile
- up-left = back-left view

## Boss ID
Added:

`BossId.RAT_LORD`

## Nightmare Forest boss chain
For `BiomeType.NIGHTMARE`, the boss schedule is now:

| Wave | Boss |
|---:|---|
| 15 | Swamp Matriarch |
| 30 | Rat Lord |
| 50 | Moonfang Hunter |

Grave Warden and Rune Lich remain outside the Nightmare Forest chain and are still preserved for Dead Lake.

## Rat Lord skills
Added a first-pass Rat Lord skill kit:

1. **Plague Swarm** — summons fast scout-style rat/minion pressure.
2. **Toxic Cloud** — creates lingering poison/slow zones.
3. **Verminous Scepter** — shoots a plague bolt fan.
4. **Royal Command** — AoE pressure pulse and short reposition when player is too close.

## Rewards
Rat Lord rewards:

- Toxic Spores
- Rune Dust
- Spirit Shard
- Crystals / XP via boss kill rewards

## Map selection update
Added **Nightmare Forest** as a selectable Rift Gate map option.
