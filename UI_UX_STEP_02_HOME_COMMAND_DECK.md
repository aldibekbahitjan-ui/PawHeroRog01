# UI/UX Step 02 — Home Command Deck

## Что сделано

Этот этап усиливает главный экран Home до более коммерческого premium game-shell вида.

Изменения внесены точечно в:
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

Архитектура не изменялась:
- `PhoneViewModel` не тронут
- `PhoneRepository` не тронут
- `FoodAiService` не тронут
- Wear OS sync не тронут
- Health Connect flow не тронут
- RPG mapping не изменён

## Что изменено на Home

1. Старый Home-блок заменён на Command Deck.
2. Добавлен premium header:
   - имя пользователя
   - дата
   - Health sync/link pill
3. Добавлен Hero-блок питомца:
   - уровень
   - streak
   - readiness score
   - XP
   - короткая подсказка по текущему состоянию
4. Добавлена сетка 4 stat-runes:
   - Mood → speed + crit
   - Hydration → regen + defense
   - Food → HP + damage
   - Energy → attack speed + cooldown
5. Добавлен Today Quest panel:
   - steps
   - water
   - sleep
   - calories
6. Добавлены thumb-friendly Command Actions:
   - Water
   - Meal
   - Sleep
   - Steps
   - Sync
   - Connect Health

## Важные ограничения соблюдены

- Не добавлены новые игровые статы.
- Не изменён stat mapping.
- Не используются `remember { painterResource(...) }`.
- Не используется `remember { listOf(painterResource(...)) }`.
- Не требуется новых drawable assets.
- Canvas / RPG экран не тронут.
- Нижняя навигация из Step 01 сохранена.

## Как проверить

1. Открой проект в Android Studio.
2. Sync Gradle.
3. Запусти mobile app.
4. Проверь вкладку Home.
5. Проверь кнопки:
   - Water
   - Meal
   - Sleep
   - Steps
   - Sync
   - Connect

## Следующий этап

Step 03 — RPG / Conquest Hub + Spirit Survival Lobby polish:
- заменить обычный lobby на premium combat lobby
- усилить Realm Switcher
- улучшить pre-run screen
- добавить более игровой HUD overlay без ломки Canvas
