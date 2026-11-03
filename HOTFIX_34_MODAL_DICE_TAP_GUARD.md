# HOTFIX 34 — Modal Dice Tap Guard

Fixes an input leak in Roguelike board UI where taps on modal screens (Shop, Skill Choice, rewards, etc.) could reach the hidden board Dice button underneath. On the final roll this could incorrectly end the run.

Changes:
- `rollAndMove()` now exits unless `phase == RogPhase.BOARD`.
- Dice is disabled while any non-board phase or Skill Book modal is active.
- `BoardModalOverlay` scrim now consumes background taps so they do not pass through to BoardScreen.
- Bonus Roll screen remains independent and continues to use its own challenge dice action.

Version: `0.5.31.1-modal-roll-guard` (`versionCode 29`).
