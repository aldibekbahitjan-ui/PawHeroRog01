# Hotfix 21 — Elite / Champion role correction

## Banshi
- Soul Echoes now summons real `EnemyKind.ELITE` units.
- Phase 1: 2 Elite.
- Phase 2: 2 Elite.
- Phase 3: 3 Elite.
- Elite units appear only when the Soul Echoes circle successfully hits the player.
- The temporary Minotaur implementation and its special contact-stun behavior were removed.

## Swamp Matriarch
- The counter mechanic is explicitly triggered only by the standard `EnemyKind.CHAMPION` area attack.
- Elite attacks do not trigger the Matriarch counter mechanic.
- A successful Champion strike still deals 10% of Matriarch max HP and stuns her for 1 second.

## Test Lab
- Starting Swamp Matriarch now also creates one standard Champion so the mechanic can be tested.
- This Test Lab helper Champion is removed when switching bosses and defeated when Matriarch dies.
- Starting Banshi allows Soul Echoes to generate the required Elite units naturally.

## Version
- versionCode: 5
- versionName: 1.0-hotfix21
