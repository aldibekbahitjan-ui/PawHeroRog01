# PawHero Rog v0.5.33 — Dead Lake enemies

## Добавлено
- В Dead Lake теперь используется отдельный набор врагов вместо лесных мобов.
- Обычные мобы:
  - Zombie / Зомби
  - Skeleton / Скелет
  - Banshi / Банши
- Боссы:
  - Grave Warden / Страж могил — boss encounter на специальном броске 30.
  - Rune Lich / Рунный лич — финальный boss encounter на специальном броске 40.
- Первая карта и её набор врагов не изменены.

## Анимации
Из `death_lake_sprites.zip` интегрированы пользовательские attack / hit анимации всех пяти персонажей.
Для Grave Warden и Rune Lich также подключены cast-анимации.
Все кадры нормализованы на прозрачный canvas 512×512 и сохранены как lossless WebP, чтобы не добавлять исходные ~36 MB PNG без оптимизации.

## Файлы кода
- `mobile/src/main/java/com/example/activitypet/phone/PawHeroRogActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/PawHeroRogSprites.kt`
- `mobile/src/main/java/com/example/activitypet/phone/PawHeroRogBattleUi.kt`
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/build.gradle.kts`

## Resources
- `mobile/src/main/res/drawable-nodpi/ph_deadlake_*`
