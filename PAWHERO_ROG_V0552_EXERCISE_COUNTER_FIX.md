# PawHero Rog v0.5.5.2 — Exercise Counter Runtime Fix

## Исправленная проблема

В игровом испытании ML Kit корректно показывал скелет и названия фаз движения, но повторения не увеличивали счётчик.

Причина: `RogCameraPreview` запускал `ImageAnalysis` на отдельном `newSingleThreadExecutor()`. Из callback этого потока одновременно изменялись Compose-состояния `detection`, `status`, `hasSeenStart`, `hasSeenActive` и выполнялся `onRepDetected`. В результате визуальный overlay обновлялся, однако автомат цикла `START → ACTIVE → START` не сохранялся надёжно.

## Изменения

1. Игровой CameraX-анализатор переведён на `ContextCompat.getMainExecutor(viewContext)` — ту же модель исполнения использует трекер тренировок основного приложения.
2. Удалены локальный `Executors.newSingleThreadExecutor()` и его shutdown.
3. Callback подтверждённого повторения теперь напрямую увеличивает `reps` и ограничивает результат `targetReps`.
4. Сохранены:
   - скелет ML Kit;
   - адаптивная линия пола;
   - фронтальное зеркалирование;
   - распознавание полной планки и отжиманий с колен;
   - защита фаз от кратковременной потери суставов;
   - добровольное завершение испытания.

## Изменённые файлы

- `mobile/src/main/java/com/example/activitypet/phone/RogExerciseTracker.kt`
- `mobile/src/main/java/com/example/activitypet/phone/PawHeroRogActivity.kt`

Каталог 61 способности и боевая логика не изменялись.
