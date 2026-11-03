# Step 172 — Fox Animation Integration

Integrated the uploaded `foxy.zip` animation frames into the app.

## Base

This update is based on Step 171:
- Home screen visual fidelity pass is preserved.
- Existing SpiritPaw UI migration is preserved.
- RPG logic, boss chains, maps, crafting, equipment and balance are preserved.

## Added assets

Added 21 PNG frames to:

`mobile/src/main/res/drawable-nodpi/`

Files:

- `spiritpaw_pet_fox_idle_01.png`
- `spiritpaw_pet_fox_idle_02.png`
- `spiritpaw_pet_fox_idle_03.png`
- `spiritpaw_pet_fox_idle_04.png`
- `spiritpaw_pet_fox_idle_05.png`
- `spiritpaw_pet_fox_idle_06.png`
- `spiritpaw_pet_fox_idle_07.png`
- `spiritpaw_pet_fox_idle_08.png`
- `spiritpaw_pet_fox_idle_09.png`
- `spiritpaw_pet_fox_idle_10.png`
- `spiritpaw_pet_fox_idle_11.png`
- `spiritpaw_pet_fox_idle_12.png`
- `spiritpaw_pet_fox_idle_13.png`
- `spiritpaw_pet_fox_idle_14.png`
- `spiritpaw_pet_fox_idle_15.png`
- `spiritpaw_pet_fox_idle_16.png`
- `spiritpaw_pet_fox_idle_17.png`
- `spiritpaw_pet_fox_idle_18.png`
- `spiritpaw_pet_fox_idle_19.png`
- `spiritpaw_pet_fox_idle_20.png`
- `spiritpaw_pet_fox_idle_21.png`

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Added code

Added:

- `SpiritPawFoxIdleFrameCount`
- `spiritPawFoxIdleFrameRes(frameIndex)`
- `Int.floorMod(modulus)`
- `SpiritPawAnimatedFoxIdleImage(...)`

## Integration behavior

`FoxEvolutionAvatar` now uses the new animated fox frames when the fox has 1 tail.

For higher tail evolutions, the app still uses the existing static evolution assets:

- `pet_fox_tail_2`
- `pet_fox_tail_3`
- ...
- `pet_fox_tail_9`

This keeps the existing evolution system safe.

## Where it appears

Because `FoxEvolutionAvatar` is reused, the new animation appears in:

- Home hero card
- Pet hero card
- Any other screen that uses `FoxEvolutionAvatar`

## Preserved logic

No gameplay logic was changed:

- pet state logic is unchanged;
- Health Connect is unchanged;
- Food AI is unchanged;
- RPG logic is unchanged;
- tail evolution logic is unchanged;
- only the visual rendering of the 1-tail fox was upgraded.

## Note

The animation is implemented as lightweight Compose frame playback using `LaunchedEffect` and `delay`.
The frame duration is currently `145 ms`.
