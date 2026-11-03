# UI/UX Step 05 — Profile / Avatar Forge redesign

## Цель

Переделать экран `Profile` из обычной анкеты в premium game-shell экран **Avatar Forge**, сохранив существующую архитектуру и расчёт целей.

## Что изменено

- `ProfileScreen(...)` полностью переведён в тёмный Arcane shell.
- Добавлен hero-блок **Avatar Forge Core**:
  - имя пользователя;
  - avatar type;
  - goal phase;
  - BMI;
  - build label.
- Блок параметров тела заменён на game-style steppers:
  - Age;
  - Height;
  - Weight.
- Gender / Goal selection заменены на premium choice chips.
- Daily Targets теперь отображаются как **Daily Target Matrix**:
  - Calories;
  - Water;
  - Steps;
  - Sleep.
- Macro targets вынесены в отдельный блок **Nutrition Split**:
  - Protein;
  - Fat;
  - Carbs.
- Добавлен поясняющий блок `Forge note`, чтобы было ясно: изменения профиля влияют на daily targets, но не ломают RPG stat mapping.

## Что НЕ тронуто

- `PhoneViewModel`
- `PhoneRepository`
- `FoodAiService`
- Wear OS sync
- Health Connect
- RPG stat mapping
- Pet state mapping
- Бизнес-логика расчёта целей

## Изменённые файлы

- `mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt`

## Проверка в Android Studio

1. Открой проект `raid5_stage5`.
2. Нажми `Sync Gradle`.
3. Запусти mobile app.
4. Проверь вкладку `Profile`.
5. Измени age / height / weight / gender / goal и убедись, что daily targets обновляются как раньше.

## Следующий шаг

Step 06 — Stats / Calendar Chronicle redesign.
