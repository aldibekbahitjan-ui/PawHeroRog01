# Проверка PawHero 0.14.1

Портал открывает выбор Roguelike / Survivor-like. Старое окно «Врата Разлома» заменено подготовкой приключения в общем рисованном стиле. У стационарных объектов survivor-like физические основания; ходьба, рывок и наземное движение врагов проверяют весь путь. Лечебный алтарь, добыча и эффекты остаются проходимыми. Графика и геометрия карты убежища сохранены.

APK: `ce81bb06eb5e03698703f633c0461e4588190642`. Архив и тег: `ce81bb06eb5e03698703f633c0461e4588190642`; дерево приложений между ними идентично.

- Сборка телефона/Wear, unsigned AAB, 140 unit-тестов (103 shared и 37 mobile), gateway-тесты и lint обоих модулей прошли. Фактические числа взяты из JUnit XML сборки; skipped: 0.
- Отдельно локально прошли 14 pure JUnit-тестов коллизий.
- Прошли 8 проверок native-инструментов и 11 проверок геометрии UI.
- На свежем Android 29-эмуляторе прошли все четыре сценария: основной, тренер/дневник, UI мира, портал/коллизии. Все пять флагов combined-report true, baseline_reused false.
- Через обычный UI проверены выбор режима, отмена и Back, запуск Roguelike и Survivor-like, возврат из подготовки арены в мир. Открытие/отмена выбора не меняют инвентарь и прогресс.
- Настоящая ходьба упирается в основание объекта, оставляя героя снаружи. Обычный рывок запрошен через объект к свободной конечной точке, но разрешённая позиция остаётся снаружи: проверены фактические координаты и счётчик столкновения. Здоровье, координаты, инвентарь и ответы AI не подставлялись; invulnerability отключена.
- Тренировочная проверка коллизий не выдала награды и не израсходовала зелья: RPG-инвентарь и прогресс сверены до/после.
- Подпись скачанного APK, package `com.pawhero.rog` и версия `141 / 0.14.1-portal-collision` проверены. Реальные APK и Android Studio ZIP совпали с SHA256SUMS, metadata GitHub и потоками загрузки; все исходники ZIP сверены с точным коммитом. BUILD-VERIFICATION.json извлечён из поставляемого архива.

Сборка: https://github.com/aldibekbahitjan-ui/PawHeroRog22/actions/runs/43475091977. Native: https://github.com/aldibekbahitjan-ui/PawHeroRog22/actions/runs/43475091977.

SHA-256 APK: `90e1de4034ab31f5833621c17f5c5965b7d0aa2ed0101e9a1b0f953dadd5cbb1`. SHA-256 ZIP: `bce0fb9a0ce4d71c2f8a81c86e2c5a10bd4efda21ca9fd140c755f349055570e`.

Проходимость лечебного алтаря покрыта чистыми тестами физики и его исключением из списка препятствий. Отдельный эксперимент лечения на живой арене не выполнялся. Повторная проверка всех шести боссов версии 0.14, FPS, всех анимаций/фаз, полного баланса и физических Health Connect, камеры и часов в этот прогон не входит. Статичные снимки подтверждают только показанные кадры.

Релиз: https://github.com/aldibekbahitjan-ui/PawHeroRog22/releases/tag/v0.14.1-portal-collision. Это приватная тестовая версия для Android Studio; публикации в Google Play нет. Перед заменой установленного debug-APK используйте [перенос прогресса](docs/UPGRADE.md).

[Все снимки и отчёты](docs/art-direction/runtime-0.14.1/README.md).

Проверенные реальные кадры:

- [portal-01-mode-chooser](docs/art-direction/runtime-0.14.1/portal/portal-01-mode-chooser.png)
- [portal-02-rog-preparation](docs/art-direction/runtime-0.14.1/portal/portal-02-rog-preparation.png)
- [portal-04-survivor-lobby](docs/art-direction/runtime-0.14.1/portal/portal-04-survivor-lobby.png)
- [collision-02-walk-5](docs/art-direction/runtime-0.14.1/portal/collision-02-walk-5.png)
- [collision-03-dash-solid](docs/art-direction/runtime-0.14.1/portal/collision-03-dash-solid.png)
