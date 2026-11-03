# PawHero Rog v0.5.30 — Garden Asset Integration

## Что обновлено
- Интегрированы новые изометрические ассеты грядок в окно фермы.
- Пустая грядка теперь использует отдельный art-asset.
- Для 3 игровых типов семян подключены 4 визуальные стадии роста:
  - moon -> лунный росток
  - blood -> алый цветок
  - frost -> кристальный росток
- В ресурсы проекта также добавлены дополнительные наборы ассетов:
  - pumpkin (4 стадии)
  - wheat (4 стадии)
- Обновлён визуал карточек грядок: изображение ассета + компактные overlay-статусы + кнопка сбора.

## Изменённые файлы
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/src/main/res/drawable-nodpi/garden_bed_empty.png`
- `mobile/src/main/res/drawable-nodpi/garden_moon_stage1..4.png`
- `mobile/src/main/res/drawable-nodpi/garden_blood_stage1..4.png`
- `mobile/src/main/res/drawable-nodpi/garden_frost_stage1..4.png`
- `mobile/src/main/res/drawable-nodpi/garden_pumpkin_stage1..4.png`
- `mobile/src/main/res/drawable-nodpi/garden_wheat_stage1..4.png`

## Примечание
- Игровая логика фарма осталась совместимой с текущим MVP (3 типа семян).
- Дополнительные ассеты pumpkin/wheat уже лежат в проекте и готовы для следующего шага — если потребуется расширить механику до 5 типов культур.
