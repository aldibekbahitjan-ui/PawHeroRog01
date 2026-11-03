# Step 159 — SpiritPaw UI Kit

Added a reusable Jetpack Compose UI kit for the approved full-app direction.

## UI direction

- dark fantasy / cozy RPG
- less “girly”, more neutral
- dark navy / graphite background
- warm beige cards
- thin gold borders
- purple reserved for Rift / magic
- green for activity / health
- blue for water
- orange for calories / fire
- purple for sleep / energy

## File updated

`mobile/src/main/java/com/example/activitypet/phone/ArcaneUi.kt`

The new UI-kit is added at the bottom of the file so existing screens are not broken.

## Added design tokens

- `SpiritPawUi`
- `SpiritPawTone`
- `spiritPawAccent()`

## Added reusable components

### Layout
- `SpiritPawScreen`
- `SpiritPawPanel`
- `SpiritPawWarmCard`
- `SpiritPawHeader`
- `SpiritPawSectionTitle`

### Buttons
- `SpiritPawPrimaryButton`
- `SpiritPawSecondaryButton`
- `SpiritPawTinyButton`

### Fitness / status
- `SpiritPawMetricCard`
- `SpiritPawStatRow`

### RPG / Tribe / Inventory
- `SpiritPawBuildingCard`
- `SpiritPawInventoryItemCard`
- `SpiritPawMapCard`
- `SpiritPawTagRow`

### Navigation / states
- `SpiritPawBottomBar`
- `SpiritPawNavItem`
- `SpiritPawEmptyState`

## Intended screen usage

### Home
Use:
- `SpiritPawScreen`
- `SpiritPawHeader`
- `SpiritPawMetricCard`
- `SpiritPawStatRow`

### Pet
Use:
- `SpiritPawPanel`
- `SpiritPawStatRow`
- `SpiritPawWarmCard`

### Tribe
Use:
- `SpiritPawBuildingCard`
- `SpiritPawPanel`
- `SpiritPawPrimaryButton`

### Forge / Alchemy / Enchanter / Storage
Use:
- `SpiritPawHeader`
- `SpiritPawPanel`
- `SpiritPawInventoryItemCard`
- `SpiritPawPrimaryButton`

### Inventory
Use:
- `SpiritPawInventoryItemCard`
- `SpiritPawTagRow`

### Rift Map Selection
Use:
- `SpiritPawMapCard`
- `SpiritPawPrimaryButton`

## Preserved

This step does not change gameplay, balance, bosses, map selection, FPS/RAM optimizations or project architecture.
It only adds a shared UI kit for future screen refactoring.
