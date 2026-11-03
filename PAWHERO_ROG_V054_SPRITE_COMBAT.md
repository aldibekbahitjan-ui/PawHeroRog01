# PawHero Rog v0.5.4 — Sprite Combat

## Реализовано

Новый `AutomaticCombatScreen` заменяет карточки с emoji полноценной боевой сценой Jetpack Compose. Герой расположен слева, противники — справа. Экран адаптируется по высоте через `BoxWithConstraints` и не содержит `verticalScroll`, `horizontalScroll`, `LazyColumn` или `LazyRow`.

## Подключённые спрайты

Всего подключено 171 PNG-кадр в 17 наборах:

- Fox: idle 16, attack 16, cast 10, hit 6, die 10.
- Ant: attack 10, cast 10, hit 10.
- Rat Lord: attack 10, cast 10, hit 10.
- Goblin: attack 10, hit 10.
- Slime: attack 10, hit 6.
- Wolf: attack 10, hit 7.

Все кадры приведены к прозрачному холсту 512×512 и выровнены по нижней центральной точке. Белый фон новой анимации `fox_takes_dmg` удалён при подготовке ресурсов.

## Состояния боя

- `ATTACK`: покадровая атака с движением к цели.
- `CAST`: используется ультой героя, магическими массовыми эффектами и особыми атаками Ant/Rat Lord.
- `HIT`: отдельная анимация получения урона героя и противников.
- `DIE`: полноценная анимация героя; для врагов — последовательность hit с падением/затуханием.
- `DODGE`: герой смещается назад на 34 dp, появляется полупрозрачный след.
- `PARRY`: герой смещается вперёд на 30 dp, запускается ускоренная `fox_attack`, появляется вспышка парирования.
- `STUN`: враг остаётся на первом кадре и отображает индикатор контроля.

## Связь с боевой логикой

Расчёты выполняются прежними `resolveHeroTurn` и `resolveEnemyPhase`. В них добавлен только побочный список `CombatVisualEvent`, описывающий уже рассчитанное действие. Визуальный таймлайн не определяет урон, шанс уклонения, парирование, дебаффы или выбор цели.

Сохранены:

- 61 способность: 14 Basic, 19 Rare, 19 Epic, 9 Mythic;
- крит, дополнительные атаки, щит, уклонение, парирование и контратака;
- BLEED, POISON, BURN, FROST и STUN;
- АОЕ и бой с группами;
- ограничения против рекурсивных цепочек;
- контроль элит и боссов;
- 48 клеток и финальный бой на 40-м броске.

## Противники

- Обычные встречи: Goblin, Wolf, Slime.
- Elite: Goblin leader + обычный противник.
- Epic: Rat Lord + два обычных противника.
- Mini-boss: Ancient Forest Guardian (Ant) + два обычных противника.
- Final boss: Rat King + два обычных противника.

## Изменённые файлы

- `mobile/build.gradle.kts`
- `mobile/src/main/java/com/example/activitypet/phone/PawHeroRogActivity.kt`
- `mobile/src/main/java/com/example/activitypet/phone/PawHeroRogBattleUi.kt`
- `mobile/src/main/java/com/example/activitypet/phone/PawHeroRogSprites.kt`
- `mobile/src/main/res/drawable-nodpi/ph_*.png` — 171 файл

## Проверка

`PAWHERO_ROG_V054_STATIC_PRECHECK.json` подтверждает:

- каталог из 61 способности не изменён относительно v0.5.3;
- все 171 ссылки на drawable разрешаются в существующие PNG;
- все кадры декодируются, имеют размер 512×512 и прозрачные углы;
- отсутствуют ссылки на Run Preparation, Survivor-like и Dungeon Raid;
- отсутствуют прокручиваемые контейнеры в roguelike UI;
- Kotlin parser не обнаружил незакрытых конструкций или ошибок вида `expecting`.

Полный Android Gradle Build не выполнялся из-за отсутствия wrapper binary и Android SDK в среде.
