# Step 174 Hotfix — Fox Animation Speed

Changed the fox idle animation speed.

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Change

In `SpiritPawAnimatedFoxIdleImage(...)`, changed:

`frameDurationMs: Long = 145L`

to:

`frameDurationMs: Long = 2000L`

## Result

The fox animation now changes frame once every 2 seconds.

## Logic changes

None. This is only a visual timing adjustment.
