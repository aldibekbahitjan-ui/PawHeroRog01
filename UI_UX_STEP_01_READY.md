# UI/UX Step 01 — Arcane Fitness Console Foundation

Готовая версия №1 для ActivityPet.

## Что внедрено

1. Добавлен новый файл:
   - `mobile/src/main/java/com/example/activitypet/phone/ArcaneUi.kt`

2. Внедрён единый premium dark shell:
   - `ArcaneColors`
   - `ArcaneScreenShell`
   - `ArcanePanel`
   - `ArcanePageTitle`
   - `RiftButton`
   - `ArcaneBottomNavigation`
   - `RealmSwitcher`

3. Обновлён `MainActivity.kt`:
   - приложение переведено на тёмный `darkColorScheme`
   - заменена стандартная нижняя навигация на premium game-style navigation
   - общий фон приложения теперь единый dark fantasy / soft sci-fi
   - экран `Conquest` получил новый Realm Switcher вместо обычных FilterChip
   - `Calendar`, `Profile`, `Pet` получили тёмный shell и новые заголовки

## Что НЕ трогалось

- `PhoneViewModel`
- `PhoneRepository`
- `FoodAiService`
- Wear OS sync
- Health Connect logic
- RPG data flow
- pet stat mapping
- Canvas gameplay в `SpiritSurvivorScreen.kt`

## Почему это первый шаг

Эта версия создаёт единый UI foundation. После неё безопасно делать следующие версии:

- Step 02 — Home Command Deck redesign
- Step 03 — RPG / Spirit Survival HUD redesign
- Step 04 — Profile / Pet / Calendar full dark conversion
- Step 05 — AI Food Oracle Chamber redesign

## Как открыть

Открой папку проекта в Android Studio:

`raid5_stage1`

Если Android Studio попросит Sync Gradle — нажми Sync.

## Важно

В архив намеренно не включены папки `.gradle` и `build`, чтобы проект был легче и не переносил старые кэши сборки.
