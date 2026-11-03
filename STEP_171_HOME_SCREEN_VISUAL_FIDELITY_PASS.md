# Step 171 — Home Screen 1:1 Visual Fidelity Pass

Started Variant A: full visual fidelity rebuild toward the approved SpiritPaw reference.

## Base

This update is based on Step 170:
- Home screen already used the first SpiritPaw UI adaptation.
- Bottom navigation uses SpiritPaw UI.
- Pet / Tribe / Rift / Stats / Profile / Food AI / Inventory screens use SpiritPaw UI.
- RPG logic, boss chains, maps, crafting, equipment and balance are preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. Home screen rebuilt toward the reference

`HomeScreen` was restructured to match the reference composition more closely:

- greeting/profile header;
- premium fox hero card;
- fox speech bubble;
- compact daily progress block;
- 2x2 daily metric cards;
- cleaner Spirit State block;
- compact quick action deck.

### 2. Added new Home-specific UI components

Added:

- `SpiritPawHomeGreetingCard`
- `SpiritPawHomeHeroCard`
- `SpiritPawHomeProgressPanel`
- `SpiritPawDashboardMetricCard`
- `SpiritPawHomeSpiritStatePanel`
- `SpiritPawStateBar`
- `SpiritPawHomeActionDeck`
- `SpiritPawTinyBadge`

### 3. Closer to reference

This pass improves:

- spacing;
- hierarchy;
- card composition;
- warm beige metric cards;
- premium hero block;
- compact goal progress;
- fox companion dialogue section;
- overall dashboard feeling.

## Important limitation

This is a code-level fidelity pass. It still cannot be fully identical to the visual reference until we add more custom assets, such as:

- illustrated Home background;
- custom fox portrait/background scene;
- decorative card frames;
- custom icons;
- refined typography resources.

So this step is not a full pixel-perfect clone yet, but it is the first real 1:1-direction rebuild.

## Preserved logic

No logic was changed:

- Health Connect linking is unchanged.
- Water / meal / sleep / steps actions are unchanged.
- Sync action is unchanged.
- Pet state calculations are unchanged.
- Daily targets are unchanged.
- RPG logic is unchanged.
- Bosses, maps, equipment and crafting are unchanged.

## Next recommended steps

- Step 172 — Pet Screen Visual Fidelity Pass
- Step 173 — Tribe Screen Visual Fidelity Pass
- Step 174 — Stats + Profile Visual Fidelity Pass
- Step 175 — Food + Inventory + Rift Visual Fidelity Pass
