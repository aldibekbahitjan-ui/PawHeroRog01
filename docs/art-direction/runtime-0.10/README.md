# Нативная проверка PawHero 0.10

Оригинальные экраны установленного `com.pawhero.rog`, версия100 /0.10.0-product, Android API29. PNG не редактировались.

- [Успешный run42518249560](https://github.com/aldibekbahitjan-ui/PawHeroRog22/actions/runs/42518249560), job128845898304. APK из d52b4de33e4a41c491dbde11471b1439d6565ce0 собран в run42490171963; 71 unit-тест, 17 gateway-тестов, phone/Wear, release AAB и lint прошли.
- [report.json](report.json): вода/цель после force-stop, деревня/отмена/кузница, обычный бой, пауза, восстановление того же события/акторов после завершения процесса, атака, survivor/пауза.
- [product-settings.png](product-settings.png) и [XML](product-settings.xml): сохранённая цель2250мл. [product-restarted.png](product-restarted.png) и [XML](product-restarted.xml): 250/2250мл после перезапуска.
- [rog-combat-facing.png](rog-combat-facing.png) и [XML](rog-combat-facing.xml): встречное направление. [rog-checkpoint-restored.png](rog-checkpoint-restored.png) и [XML](rog-checkpoint-restored.xml): то же событие и акторы после force-stop. [rog-combat-attack.png](rog-combat-attack.png) и [XML](rog-combat-attack.xml): атака героя.
- [village-walking.png](village-walking.png): прогулка к кузнице. [survivor-paused.png](survivor-paused.png) и [XML](survivor-paused.xml): survivor/пауза.
- [rog-animation.mp4](rog-animation.mp4): исходная запись Android H.264 720×1280, 12,02с; пауза и продолжение боя, не полный забег или измерение FPS.
- [release-verification.json](release-verification.json): скачанный обратно ZIP, SHA256/CRC/1040 записей, модули, версия, точный исходный код и четыре digest.

Тег v0.10.0-product зафиксирован на d531a1da0a16a265284a92a3c294569f628aee62. Android/backend совпадают с проверенным APK; дополнительные изменения относятся к сценарию обзора деревни и экспорту старой установки. Эти доказательства добавлены после выпуска без изменения тега.

Экспорт дополнительно проверен 18 fixture-тестами; реальные пользовательские данные и устройства не использовались. Физические Health Connect/камера/Wear, AI identity/provider, длительный баланс и производительность не проверены. Нативно пройден вход/пауза survivor, не полный цикл его наград или эхо; соответствующие модели проверены unit-тестами.
