# Step 186 Hotfix — Tribe compile errors fix

Fixed Android Studio compile errors in `MainActivity.kt`.

## Errors fixed

### 1. Unresolved reference: TribeBuildingCost

Cause:
`TribeReferenceBuildingGrid` used a non-existing type:

`TribeBuildingCost`

Actual existing type in the project:

`TribeBuildCost`

Fix:
Replaced all `TribeBuildingCost` usages with `TribeBuildCost`.

### 2. PetAppearance color field error

Cause:
The new Pet reference customization panel used:

`appearance.color`

and:

`appearance.copy(color = color)`

Actual existing field is:

`colorLabel`

Fix:
Changed to:

`appearance.colorLabel`

and:

`appearance.copy(colorLabel = colorLabel)`

## Updated file

`mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Logic changes

None. This hotfix only corrects names to match existing project models.
