# UI/UX Step 07 — Food AI / Oracle Chamber

## Цель
Перевести AI/Food Analysis экран из обычного светлого chat UI в единый premium game-shell стиль проекта: dark fantasy + soft sci-fi + cozy pet loop.

## Что изменено
- `AiAssistantScreen` переделан в `Oracle Chamber`.
- Добавлен premium header с message count и image status.
- Добавлен `Meal Scan Protocol` с быстрыми prompt chips.
- История чата теперь находится внутри `ArcanePanel`.
- Empty state заменён на игровой Oracle-state с CTA для камеры и галереи.
- Нижний input переделан в `OracleInputDock`.
- Выбранное изображение теперь отображается в тёмной панели с border/glow.
- Chat bubbles переделаны под game-shell.
- Meal analysis content заменён на macro cards:
  - KCAL
  - PROTEIN
  - FAT
  - CARBS
- Кнопка `Add to Diary` теперь использует `RiftButton`.

## Что НЕ трогалось
- `FoodAiService`
- Gemini API вызовы
- `PhoneViewModel`
- `PhoneRepository`
- Food diary save flow
- RPG mapping
- Pet stat mapping
- Wear OS sync
- Health Connect

## Проверка в Android Studio
1. Открыть проект в Android Studio.
2. Sync Gradle.
3. Запустить mobile app.
4. Открыть вкладку AI.
5. Проверить:
   - отправку текста;
   - выбор изображения из галереи;
   - фото через камеру;
   - добавление результата в diary.

## Следующий шаг
Step 08 — Final Visual QA + compile-fix pass: пройти по всем UI-экранам после редизайна, исправить возможные compile issues, дубли, конфликтующие компоненты и визуальные несостыковки.
