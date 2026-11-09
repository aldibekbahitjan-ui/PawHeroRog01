# Реальная проверка PawHero 0.11

Кадры и деревья доступности получены из установленного Android-приложения; видео — оригинальные записи Android screenrecord.

- [Общий обзор](haven-01-living-overview.png), [разговор с садовницей](haven-03-resident-dialogue.png), [герой после подхода](haven-03b-resident-approach.png).
- [Ходьба к кузнице](village-02-walking-to-forge.png), [открытая кузница](village-03-forge-open.png), [нижний берег после возврата](village-06-ground-arrival.png).
- [Короткая запись живой деревни](haven-living-world.mp4): H.264, 720×1280, 6.791 с. Команда screenrecord запрошена на 8 с; указана фактическая длительность контейнера.
- [Герой и враг лицом друг к другу](rog-combat-facing.png), [восстановленный бой](rog-checkpoint-restored.png), [запись боя](rog-animation.mp4).
- [Полный отчёт сценария](report.json), [проверка ZIP и digest](release-verification.json), [потоковые хеши загрузчика](uploader-evidence.json), [манифест](SHA256SUMS.txt).

Успешный native run: [42546570279](https://github.com/aldibekbahitjan-ui/PawHeroRog22/actions/runs/42546570279). Код APK — `0d4b5de5ecdfea77ae0a924e7d02a356cd245b76`, точные исходники архива/тега — `40fd048e4de790f0b15dd535961a01af59def4ef`; между ними изменён только порядок проверки координат после закрытия диалога. Артефакт `13643734003` проверен по SHA256/CRC, оригинальные evidence-файлы скопированы без изменения.

Полные результаты и пределы — [VALIDATION-0.11.md](../../../VALIDATION-0.11.md). Производительность физических телефонов, камера, Health Connect и сопряжение Wear этим прогоном не измерялись.
