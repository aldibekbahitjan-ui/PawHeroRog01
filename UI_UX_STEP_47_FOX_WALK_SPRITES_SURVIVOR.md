# Step 47 — Fox Walking Sprites in Survivor Mode

Applied update:
- Added the uploaded fox walking sprite strips to `res/drawable-nodpi`.
- Integrated walking sprites into `SpiritSurvivorScreen.kt`.
- When the selected spirit is FOX, the old procedural hero drawing is replaced by the fox walking sprite.
- Sprite direction now follows the joystick direction:
  - up
  - down
  - left
  - right
  - up-left
  - up-right
  - down-left
  - down-right
- Walking animation advances only while the joystick is moving.
- When the fox is idle, it keeps the first frame of the last movement direction.
- Dragon/Wukong/non-fox spirits still use the previous procedural player drawing.

Added drawable assets:
- `fox_walk_down.png`
- `fox_walk_down_left.png`
- `fox_walk_down_right.png`
- `fox_walk_left.png`
- `fox_walk_right.png`
- `fox_walk_up.png`
- `fox_walk_up_left.png`
- `fox_walk_up_right.png`
- `fox_walk_sheet_reference.png`

Changed file:
- `mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`
