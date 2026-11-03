# Step 207 — Compact RPG HUD

## Request

The in-run RPG HUD blocks were covering too much of the map.

Requested changes:

- reduce HP / XP block;
- reduce spacing between HP and XP;
- place HP / XP labels beside the bars;
- make the left stats block smaller;
- remove `Nine-Tailed Fox` name from the active combat HUD;
- do not wrap wave/time/kills/gems labels in large outlined boxes during active run;
- show expanded character details when the game is paused.

## Changed

### HP / XP block

- width reduced to `172.dp`;
- padding reduced;
- gap between HP and XP reduced;
- labels are now placed at the side of each bar:

```text
HP [bar] 95/100
XP [bar] Lv 1
```

### Left run stats block

Active combat mode now uses compact inline stats:

```text
W 1   T 2s   K 3   G 0
```

No large boxed cards around wave/time/kills/gems in active run.

### Character name behavior

Active combat HUD no longer shows the character name and bond line.

When paused, the stats block expands and shows:

- character name;
- bond name and percent;
- detailed stat tiles;
- loot panel.

## Preserved

- Pause / Lobby buttons.
- Minimap.
- Ability buttons.
- RPG real maps only.
- Profile Pet/User rework.
- Motion Training.
- Exercise reps → pet state.
