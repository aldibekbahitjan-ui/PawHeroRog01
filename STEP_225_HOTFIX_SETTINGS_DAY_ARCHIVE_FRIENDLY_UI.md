# Step 225 Hotfix — Settings + Day Archive Friendly UI

## База

`activitypet_step_225_profile_rift_training_friendly_ui.zip`

## Причина hotfix

Два вложенных интерфейса всё ещё использовали старую тёмную SpiritPaw/Arcane-композицию:

- Profile → Settings / Avatar Forge;
- Statistics → Calendar → Day Archive bottom sheet.

Из-за этого они визуально отличались от нового светлого friendly UI главных экранов.

## Что изменено

### Settings / Avatar Forge

- старый тёмный градиентный фон заменён на `FriendlyUi.appBackground()`;
- верхняя панель заменена на светлый `FriendlyHeader`;
- Avatar Forge оформлен как белая hero-card с мягкими pastel accents;
- язык, внешний вид, параметры тела, пол и цель разделены на понятные светлые секции;
- переключатели, stepper-кнопки, дневные цели и макросы переведены на Friendly UI;
- сохранены все существующие callbacks изменения языка, темы, возраста, роста, веса, пола и цели.

### Day Archive

- тёмный фон bottom sheet заменён на светлый canvas;
- заголовок, четыре дневных показателя, макросы и фотодневник переведены на Friendly UI;
- добавлен внутренний `LazyColumn`, чтобы содержимое корректно прокручивалось на небольших экранах;
- сохранено чтение `DayDetails`, статистики и фотографий еды.

## Не изменялось

- репозиторий и игровая логика;
- расчёт BMI и дневных целей;
- язык/тема/profile persistence;
- Stats calendar и открытие выбранного дня;
- Food Diary data;
- GitHub.

## Проверки

- проверен баланс фигурных скобок во всех Kotlin-файлах;
- проверено наличие новых Friendly UI компонентов и отсутствие старых SpiritPaw-панелей в двух заменённых функциях;
- `kotlinc` использован как parser smoke-check: синтаксических ошибок `expecting/unexpected tokens` не найдено;
- полный Gradle/Android build не запускался: в архиве нет рабочего Gradle Wrapper и Android classpath в среде недоступен;
- ZIP проверяется после упаковки отдельной командой.
