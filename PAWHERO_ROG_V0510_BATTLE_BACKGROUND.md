# PawHero Rog v0.5.10 — battle background integration

## Изменения

- Пользовательский фон `backscreen_pvp(1).png` добавлен в `drawable-nodpi` как `ph_battle_background_fortress.png`.
- Фон отображается внутри боевой арены через `ContentScale.Crop` и центральное выравнивание, без растягивания по двум осям.
- Старый светлый градиент и декоративная emoji-сцена удалены.
- Добавлен слабый затемняющий градиент для читаемости юнитов и эффектов.
- Сохранены выравнивание 1×1, размеры юнитов, death-анимация и исчезновение погибших врагов.

## Изменённые файлы

- `mobile/src/main/java/com/example/activitypet/phone/PawHeroRogBattleUi.kt`
- `mobile/src/main/res/drawable-nodpi/ph_battle_background_fortress.png`
- `mobile/build.gradle.kts`

## Версия

- versionCode: 10
- versionName: 0.5.10-battle-background
