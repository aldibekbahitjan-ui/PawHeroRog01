# Step 166 — Profile / Settings Screen SpiritPaw Redesign

Applied the SpiritPaw UI direction to the Profile / Settings screen.

## Base

This update is based on Step 165:
- Home screen uses SpiritPaw UI.
- Bottom navigation uses SpiritPaw UI.
- Pet screen uses SpiritPaw UI.
- Tribe / RPG Hub uses SpiritPaw UI.
- Rift Map Selection uses SpiritPaw UI.
- Stats / Calendar uses SpiritPaw UI.
- SpiritPaw UI Kit is present.
- FPS/RAM optimization from Step 158 rollback build is preserved.
- Gameplay balance from Step 157 is preserved.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## What changed

### 1. Profile screen shell

`ProfileScreen` now uses:

- `SpiritPawUi.appBackground()`
- `SpiritPawHeader`
- `SpiritPawPanel`
- `SpiritPawSectionTitle`

instead of the older Arcane screen/header style.

### 2. Profile hero card

`AvatarForgeHero` was redesigned:

- dark fantasy profile core panel;
- goal-colored avatar core;
- BMI pill;
- build label pill;
- gender and goal line.

### 3. Language section

The language selector is now wrapped in a SpiritPaw panel while preserving the existing language selection logic.

### 4. Body parameters

The body parameter section was redesigned:

- Age
- Height
- Weight

`ProfileStepper` now uses the SpiritPaw visual style.

### 5. Identity and goal

Gender and goal chips now use the new SpiritPaw-style `ProfileChoiceChip`.

### 6. Daily target matrix

Target cards were redesigned:

- Calories
- Water
- Steps
- Sleep

`TargetForgeCard` now uses warm beige SpiritPaw cards.

### 7. Nutrition split

Macros now use the new profile styling:

- Protein
- Fat
- Carbs

### 8. Preserved logic

No profile or target logic was changed:

- age update is unchanged;
- height update is unchanged;
- weight update is unchanged;
- gender update is unchanged;
- goal update is unchanged;
- language update is unchanged;
- daily target calculation is unchanged;
- nutrition target calculation is unchanged.

## Preserved systems

- Step 160 Home redesign
- Step 161 Bottom navigation redesign
- Step 162 Pet redesign
- Step 163 Tribe / RPG Hub redesign
- Step 164 Rift Map Selection redesign
- Step 165 Stats / Calendar redesign
- Step 158 FPS/RAM optimization rollback build
- Dead Lake boss chain
- Nightmare Forest boss chain with Rat Lord
