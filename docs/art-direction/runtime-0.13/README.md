# Реальные экраны PawHero 0.13

PNG и деревья доступности получены из установленного Android-приложения. Это снимки работающего интерфейса, не художественные макеты.

- [Главная](baseline/02-home.png), [вода](baseline/product-01-water-added.png), [настройки](baseline/product-02-settings-saved.png).
- [Луми и чат](storybook/coach-01-lumi-chat.png), [настоящий черновик](storybook/coach-02-draft-input.png), [техника упражнений](storybook/coach-03-technique-training.png), [возврат из действия фото](storybook/coach-05-camera-return.png).
- [Дневник](storybook/journal-01-overview.png), [форма еды](storybook/journal-03-manual-meal.png), [сохранённая запись](storybook/journal-04-saved-record.png), [историческая дата](storybook/journal-05-historical-selection.png), [после перезапуска](storybook/journal-06-restored.png).
- [Кузница](baseline/village-03-forge-open.png), [прежняя карта в режиме обзора](baseline/haven-01-living-overview.png), [разговор с жителем](baseline/haven-03-resident-dialogue.png), [возврат героя из кузницы](baseline/village-04-return-from-forge.png).
- [Бойцы лицом друг к другу](baseline/rog-combat-facing.png), [восстановленный бой](baseline/rog-checkpoint-restored.png), [лобби порталов](baseline/04-portal-lobby.png), [пауза survivor](baseline/06-survivor-paused.png).

[Полный свежий Android-прогон 42736834828](https://github.com/aldibekbahitjan-ui/PawHeroRog22/actions/runs/42736834828) успешен. [Общий отчёт](combined-report.json), [базовые проверки](baseline/report.json), [проверки тренера и дневника](storybook/report.json), [проверка файлов релиза](release-verification.json), [потоковые хеши](uploader-evidence.json), [манифест релиза](SHA256SUMS.txt), [доказательство из скачанного проекта](BUILD-VERIFICATION.json).

В дневник обычными действиями добавлены 250 мл воды и `Oatmeal`, 420 ккал. Проверены реальные сохранённые данные и тот же ID записи после завершения процесса. Состояние профиля/здоровья не подставлялось, запрос внешнему AI-провайдеру не отправлялся. Нулевые шаги и отсутствие записей на снимках отражают изолированный тестовый профиль.

APK собран из `810c21b218dbf03e350f6ce2afd477393acb8aff`. Исходники архива и тег — `bb457f5f69c186e1838f54c4e125c5f872b34e78`; последующие изменения касались только сценариев проверки. SHA256 APK: `fae5f8927d304c35d5658d431fe9edf2033559f6802c565ed9159ed8e5ff6a68`. Полный базовый сценарий выполнялся заново на этом APK; доказательства 0.12 не использовались вместо нового прогона.

Артефакт `13727454258` проверен по SHA256 `edbe8931ecbb6efa8bcf0a4da0abb9990eb32c428f7a317b19aaadad9c2eb986`, размеру и CRC. Доказательства скопированы без изменения. [Исходники карты и боевой логики](source-invariants.json) сопоставлены с предыдущей версией отдельно. Производительность физических телефонов, камера, Health Connect, сопряжение Wear и live AI этим прогоном не подтверждаются. Подробности — [VALIDATION-0.13.md](../../../VALIDATION-0.13.md).
