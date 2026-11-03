# PawHero Rog v0.5.12 — Castle board full update

## Visual board

- Integrated the dark vertical castle background `ph_rog_board_castle_background.png`.
- Integrated all cell assets supplied in `cellule.zip`.
- Rebuilt the route using 55 exact normalized positions extracted from the approved user layout.
- The route starts from the lower central paw cell and proceeds clockwise.
- The hero marker is rendered above the current cell.
- On rolls 10, 20, 30 and 40 the active encounter cell is rendered with the crown asset.

## New-run generation

- The route coordinates remain fixed.
- Cell types are generated again for every new run.
- Exactly 2 campfires are fixed at route positions 1 and 29.
- Exactly 8 training cells are placed randomly.
- Portal, treasure, gold, elixir, shop and magic-orb counts vary by run.
- The generated layout is saved through configuration recreation and does not reshuffle during the active run.
- The static route generator rejects layouts containing 4 adjacent battle cells.

## Cell mechanics

- Campfire: restores 40% of maximum HP.
- Training: optional exercise challenge and skill strengthening, with no penalty for skipping.
- Portal: optional hidden weighted event; it can lead to battle, elite battle, training, healing, gold, treasure, elixir, shop or foresight.
- Gold cell: 200–250 gold.
- Treasure cell: 300–400 gold.
- Elixir: choose 40% healing or +12 maximum HP.
- Shop: 3 skills, with exact rarity pricing for a new skill and an upgrade.
- Magic orb: +20% dodge chance for the next 2 battles, capped by the existing 70% total-dodge limit.
- Crown: elite/boss-class encounter on the configured roll milestones.

## Progression and rewards

- Before a run, the player chooses 1 of 3 ordinary skills that has a valid advanced-skill synergy path.
- Normal victory: 40–60% of the current level XP requirement.
- Elite/boss-class victory: 100% of the current level XP requirement.
- Every victory: 100–130 gold.
- Elite/boss-class victory: choose 1 of 3 mythic skills.
- XP overflow carries into the next level.
- Mythic reward and level-up order is preserved for the final boss.

## Battle-chain protection

- The player cannot start a fourth consecutive battle.
- If a normal, elite or boss battle would become the fourth battle, a mandatory non-mythic skill upgrade appears first.
- After the upgrade, the deferred encounter starts.
- Portal battle outcomes are disabled when three consecutive battles have already been completed.
- Level-up and mythic rewards reset the consecutive-battle chain because they are upgrades.

## Shop prices

| Rarity | New skill | Existing skill upgrade |
|---|---:|---:|
| Basic | 200 | 150 |
| Rare | 350 | 275 |
| Epic | 550 | 425 |
| Mythic | 850 | 650 |

## Version

- `versionCode = 12`
- `versionName = 0.5.12-castle-board-full-update`
