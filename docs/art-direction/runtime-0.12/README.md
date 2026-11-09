# Реальная проверка PawHero 0.12

Оригинальные PNG и деревья доступности получены из установленного Android-приложения. Новые мастерские проверены в [успешном native run 42676954176](https://github.com/aldibekbahitjan-ui/PawHeroRog22/actions/runs/42676954176).

- [Общий отчёт](combined-report.json), [свежий запуск](setup/report.json), [мастерские и добыча](workshop/report.json).
- Настоящий бой без подстановки ресурсов: [четыре победы и подобранная руна](workshop/earned-01-real-survivor-loot.png). Первая попытка с одним убийством и без подбора отдельно записана в отчёте и на кадре `earned-empty-survivor-attempt-1.png`.
- Явно обозначенная проверка на тестовом запасе материалов: [каталог мага](workshop/fixture-02-mage-catalogue.png), [созданное оружие II уровня](workshop/fixture-03-crafted-upgraded-equipped.png), [хранилище](workshop/fixture-04-storage.png), [урожай](workshop/fixture-05-garden-harvest.png), [выбранное зелье](workshop/fixture-06-potion-prepared.png).
- Однократный расход бутылки и восстановление того же забега проверены в сохранении и записаны в отчёте. Кадр `fixture-08-rog-snapshot-restored.png` снят сразу после возврата Activity, до отрисовки игры; он показывает Home и не является визуальным доказательством восстановленного боя.
- Полный ранее пройденный базовый сценарий того же неизменяемого APK: [отчёт](baseline/report.json), [provenance](baseline-provenance.json), [возврат из кузницы](baseline/village-04-return-from-forge.png), [направление бойцов](baseline/rog-combat-facing.png), [восстановленный бой](baseline/rog-checkpoint-restored.png). Это сохранённое доказательство, а не повторное исполнение всего базового сценария в последнем run.
- [Проверка архива и четырёх файлов релиза](release-verification.json), [потоковые хеши загрузчика](uploader-evidence.json), [манифест релиза](SHA256SUMS.txt), [доказательство из скачанного архива](BUILD-VERIFICATION.json), [локальные проверки](local-checks.json).

APK собран из `053930e5a2e8fcfbf96502f5bdba32064d485bea`, исходники архива/тег — `186338188b7bcd82c61b09b660738ffd644d7432`. Между ними изменялись только инструменты проверки и документация. Исходный native-артефакт `13702540300` проверен по SHA256 `d7431fab124fcd4afdc17f2f86727b011a90f8e2f4aeee47e3c57ffdedc75911`, размеру и CRC; доказательства скопированы без изменения.

Подробности и пределы испытаний: [VALIDATION-0.12.md](../../../VALIDATION-0.12.md). Производительность и физические интеграции этот прогон не подтверждает.
