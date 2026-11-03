# Step 225 Hotfix 7 — Full Multilanguage UI + Kazakh

## База

Изменение выполнено на базе:

`activitypet_step_225_hotfix_6_rest_day_streak_protection.zip`

GitHub не обновлялся.

## Поддерживаемые языки

В приложении теперь доступны семь языков:

1. English — `EN`
2. Русский — `RU`
3. Қазақша — `KK`
4. 中文 — `ZH`
5. Español — `ES`
6. 日本語 — `JA`
7. Français — `FR`

Казахский добавлен в `AppLanguage`, первичную настройку профиля и экран Settings. Старые названия enum не изменялись, поэтому существующие сохранения на EN/RU/ZH/ES/JA/FR остаются совместимыми.

## Что локализовано

Добавлен единый слой локализации `UiLocalization.kt`. Все строковые вызовы Compose `Text` в мобильном модуле проходят через текущий язык приложения. Каталог содержит 859 многоязычных записей и поддерживает перевод динамических строк с числами, именами, уровнями и единицами измерения.

Перевод охватывает:

- onboarding и первоначальную настройку профиля;
- главную страницу, показатели питомца, дневные цели, серию и защищённые выходные;
- нижнюю навигацию;
- AI-помощник, Food AI, результаты КБЖУ и сообщения Gemini;
- тренировки, CameraX, статусы распознавания позы, инструкции и упражнения;
- статистику, недельный график, календарь активности и Day Archive;
- профиль, Settings, Avatar Forge, параметры тела, цели и тему;
- RPG Village, здания, NPC, Guild, Recruit, Forge, Alchemy, Enchanter, Storage и Druid;
- Rift Gate, выбор карты, Run Preparation, Battle Prep, экипировку, зелья и руны;
- игровой HUD, паузу, награды, противников, боссов, эффекты и боевые статусы;
- Dungeon Raid, Codex, Inventory и Conquest/GPS;
- ошибки, диалоги, snackbars, уведомления и accessibility descriptions.

Технические идентификаторы, имена файлов, resource IDs, JSON-ключи и внутренние логи намеренно не переводятся.

## Локализованные даты и единицы

- Даты и названия месяцев используют locale выбранного языка.
- Подписи дней недели локализуются.
- Поддержаны динамические единицы: дни, часы, литры, миллилитры, граммы и килокалории.

## Gemini AI

`FoodAiService` получает выбранный `AppLanguage`. Системный prompt требует отвечать на выбранном языке и возвращать локализованное название блюда. Ошибки API и стандартные результаты анализа также проходят через локализацию.

## Уведомления

Напоминания о воде используют сохранённый язык пользователя:

- название канала;
- описание канала;
- заголовок и текст уведомления;
- действие быстрого добавления воды.

## Wear OS

Язык передаётся в `WatchPetStatePayload`. На часах локализованы основные показатели, экран отсутствия синхронизации, питание, сон, калории и кнопка синхронизации.

## Изменённые файлы

- `shared/src/main/java/com/example/activitypet/engine/PetGameEngine.kt`
- `shared/src/main/java/com/example/activitypet/sync/PetSyncModels.kt`
- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/ArcaneUi.kt`
- `mobile/src/main/java/com/example/activitypet/phone/FriendlyReferenceUi.kt`
- `mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt`
- `mobile/src/main/java/com/example/activitypet/phone/DungeonRaidScreen.kt`
- `mobile/src/main/java/com/example/activitypet/phone/FoodAiService.kt`
- `mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt`
- `mobile/src/main/java/com/example/activitypet/phone/WaterReminderScheduler.kt`
- `wear/src/main/java/com/example/activitypet/watch/MainActivity.kt`

## Новые файлы

- `mobile/src/main/java/com/example/activitypet/phone/UiLocalization.kt`
- `wear/src/main/java/com/example/activitypet/watch/WatchUiLocalization.kt`
- `STEP_225_HOTFIX_7_FULL_MULTILANGUAGE_KAZAKH.md`
- `STEP_225_HOTFIX_7_STATIC_PRECHECK_REPORT.json`

## Проверки

- Выполнена лексическая проверка баланса скобок всех Kotlin-файлов.
- Выполнена syntax-only проверка изменённых крупных Kotlin-файлов через `kotlinc`; критических ошибок вида `expecting`, `unexpected`, `unclosed` и `illegal escape` не найдено.
- Автономно скомпилировано и проверено ядро каталога переводов для всех семи языков.
- Проверено наличие ветки `KK` в основных language-switch блоках.
- Проверено, что мобильные String-based Compose `Text` вызовы используют общий локализующий wrapper.
- Проверена локализация дат, динамических единиц, Gemini, уведомлений и Wear OS.
- Gradle build не запускался: в архиве нет исполняемого `gradlew` и `gradle-wrapper.jar`, системный Gradle недоступен.
