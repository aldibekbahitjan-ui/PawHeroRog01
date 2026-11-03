PAWHERO ROG v0.5.18.1 — launch crash hotfix

Observed behavior:
- the game closes immediately after opening from Rift Gate.

Source-level root cause fixed:
- v0.5.18 added verticalScroll to GameCard while the start skill modal and skill book already contained their own verticalScroll containers.
- the START_SKILL modal is rendered immediately on launch, so Compose could measure nested vertical scrollables with unbounded height and throw an IllegalStateException.

Changes:
- removed verticalScroll from the shared GameCard container;
- retained scrolling only in bounded content areas;
- skill-choice list and ability-book list now use weight(1f) with a single verticalScroll;
- preserved fullscreen HUD, HP/EXP bars, gold display, skill book, dimmed centered modals, camera and combat changes;
- updated Android version to 0.5.18.1-launch-crash-fix, versionCode 18.
