# PawHero 0.13.1 · реальные экраны Android

Снимки PNG и деревья доступности XML получены на свежем Android 29-эмуляторе из APK `131 / 0.13.1-world-ui`. Данные воды и питания введены через интерфейс; состояние приложения и ответы AI не подставлялись.

- [Мир](world/world-01-new-interface.png), [обзор](world/world-02-overview.png), [список мест](world/world-03-destinations.png), [масштаб](world/world-04-zoom.png).
- [Диалог жителя](baseline/haven-03-resident-dialogue.png), [кузница](baseline/village-03-forge-open.png).
- [Направления в бою](baseline/rog-combat-facing.png), [атака](baseline/rog-combat-attack.png), [восстановление](baseline/rog-checkpoint-restored.png).
- [Тренер](storybook/coach-01-lumi-chat.png), [дневник после перезапуска](storybook/journal-06-restored.png).

Все три native-сценария прошли заново: общий, тренер/дневник, интерфейс мира. В `combined-report.json` все четыре флага успеха true, baseline_reused false. Обзор и zoom изменяют камеру, сохраняя координаты героя. Счётчики полностью видны; промежутки панелей подтверждены `visual-review.json`.

APK собран из `1d94f1ffc68a3d59c54012656931ab135352d55a`. Архив исходников и тег: `fcfc212b2f978fe97fbd15af61779b308e6d7872`; дерево приложений между ними идентично. Сборка: https://github.com/aldibekbahitjan-ui/PawHeroRog22/actions/runs/42853094624/job/129958787198. Native: https://github.com/aldibekbahitjan-ui/PawHeroRog22/actions/runs/42859360957.

SHA-256 APK: `88e6e699ce88ef641a366ef443ac5c93f1e6428a0cfa990fbe850f6a77fd11f1`. SHA-256 архива: `f12ea745bf6b18c35f4b30ca2ce53151a5b5b3a058f67064cab0adb430331135`. Четыре файла проверены по потоку загрузки, GitHub metadata и SHA256SUMS; CRC архива и 1179 файлов исходников совпали с коммитом. `BUILD-VERIFICATION.json` извлечён из поставляемого ZIP.

Релиз: https://github.com/aldibekbahitjan-ui/PawHeroRog22/releases/tag/v0.13.1-world-ui. Проверка физических Health Connect, камеры, часов, FPS и игрового баланса в этот прогон не входит.
