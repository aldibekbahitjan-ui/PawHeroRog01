# Spirit Survivor update

Что добавлено:
- новый режим Spirit Survival внутри вкладки Conquest
- 3 духа как игровые стили: Nine-Tailed Fox, Moon Dragon, Sun Wukong
- фитнес-статы продолжают влиять только на силу героя, а не на выбор духа
- seed-based procedural arena layout
- сохранение RPG-меты: выбранный дух, best time, runs, kills, crystals, best wave

Что пока сделано упрощённо:
- вместо рисованных моделей используются стилизованные Canvas-формы и VFX
- активки духов срабатывают автоматически
- препятствия карты пока визуально-процедурные и не имеют сложной физики коллизий

Файлы:
- shared/src/main/java/com/example/activitypet/engine/PetGameEngine.kt
- mobile/src/main/java/com/example/activitypet/phone/PhoneRepository.kt
- mobile/src/main/java/com/example/activitypet/phone/MainActivity.kt
- mobile/src/main/java/com/example/activitypet/phone/SpiritSurvivorScreen.kt
