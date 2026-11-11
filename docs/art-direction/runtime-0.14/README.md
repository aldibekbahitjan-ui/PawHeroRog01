# PawHero 0.14 · реальные проверки Android

APK: `bf5c00effc12a86f6e815dc7fe0f3daf1a76946f`. Архив и тег: `fa5b43337451df57016f657bdc3be07d08508756`; дерево приложений между ними идентично.

- Сборка телефона/Wear, unsigned AAB, 131 unit-тест (103 shared и 28 mobile), 17 AI gateway-тестов, lint телефона и Wear прошли.
- 11 проверок геометрии UI и 15 проверок управления, захвата кадра и возобновления тренировочного боя прошли.
- На свежем Android 29-эмуляторе прошли все четыре сценария: основной, тренер/дневник, UI мира, шесть стражей survivor-like. Все пять флагов combined-report true, baseline_reused false.
- Для каждого стража подтверждены живой босс с настоящими HP, атака/предупреждение, видимые объекты, замороженное состояние на паузе и продолжение симуляции. Допустимым продолжением считается рост часов живого боя либо явно показанное тренировочное поражение с переходом положительного HP героя к нулю; вид наблюдения записан в отчёте.
- RPG-инвентарь и прогресс сверены после каждой тренировки и выхода из списка стражей: без наград и расходования зелий. Состояние, здоровье и ответы AI не подставлялись.
- Реальные байты скачанных APK и Android Studio ZIP совпали с SHA256SUMS, metadata GitHub и потоками загрузки; содержимое ZIP проверено по точному коммиту. BUILD-VERIFICATION.json извлечён из поставляемого архива.

Сборка: https://github.com/aldibekbahitjan-ui/PawHeroRog22/actions/runs/42913039065/job/130168331343. Native: https://github.com/aldibekbahitjan-ui/PawHeroRog22/actions/runs/42960458439.

SHA-256 APK: `bbdaa4fc02635ba0617c61185e722a180ccce82e32ff3e3cff3f3e9e59693044`. SHA-256 ZIP: `7f4d2c01035e48657bbdc402da2e72218b0e23980834564ad866e32b015d183d`.

Снимки боя находятся в survivor/*-attack-*.png; первоначальные *-live.png из полного артефакта могут содержать переход с экрана выбора, поэтому не используются как доказательство боя. Статичные снимки не подтверждают плавность всех анимаций, все фазы/смерти боссов, FPS или полный баланс. Физические Health Connect, камера и часы в этот прогон не входят.

Релиз: https://github.com/aldibekbahitjan-ui/PawHeroRog22/releases/tag/v0.14.0-survivor-world. Это приватная тестовая версия для Android Studio; публикации в Google Play нет. Перед обновлением используйте [перенос прогресса](../../../docs/UPGRADE.md).

Проверенные игровые кадры:

- [Банши](survivor/guardian-01-banshi-attack-1.png)
- [Могильный страж](survivor/guardian-02-grave_warden-attack-1.png)
- [Болотная матриархиня](survivor/guardian-03-swamp_matriarch-attack-1.png)
- [Крысиный король](survivor/guardian-04-rat_lord-attack-1.png)
- [Рунический лич](survivor/guardian-05-rune_lich-attack-1.png)
- [Лунный охотник](survivor/guardian-06-moonfang_hunter-attack-1.png)
- [Выбор стража](survivor/guardians-00-public-roster.png)
- [Объекты в обычном забеге](baseline/05-survivor.png)
