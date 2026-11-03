# Step 152 — Dead Lake Banshi Boss Integration

## Что добавлено

- Добавлен новый boss-id: `BossId.BANSHI`.
- Добавлены 8 направлений спрайтов Banshi по стандарту проекта:
  - `banshi_walk_up.png`
  - `banshi_walk_up_right.png`
  - `banshi_walk_right.png`
  - `banshi_walk_down_right.png`
  - `banshi_walk_down.png`
  - `banshi_walk_down_left.png`
  - `banshi_walk_left.png`
  - `banshi_walk_up_left.png`
- Каждый sprite sheet содержит 7 кадров в одной горизонтальной полосе.
- Спрайты добавлены в `mobile/src/main/res/drawable-nodpi/`.

## Dead Lake boss schedule

Для биома `BiomeType.DEAD_LAKE` теперь используется отдельная тематическая цепочка боссов:

| Wave | Boss |
|---:|---|
| 15 | Banshi |
| 30 | Grave Warden |
| 50 | Rune Lich |

В Dead Lake больше не запускается Swamp Matriarch на 15-й волне и Moonfang Hunter на 70-й волне.

## Поведение Banshi

Banshi добавлена как полноценный `EnemyKind.BOSS` с отдельными параметрами:

- spectral/cyan boss color;
- 7-frame animated sprite rendering;
- boss HP/XP/crystal rewards;
- boss resource drop: rune dust + spirit shards;
- defeated-state tracking for fallen boss logic.

## Навыки Banshi

Добавлены отдельные boss skills:

1. `Soul Wail` — круги проклятого крика по маршруту игрока.
2. `Wailing Shards` — веер холодных spectral projectiles.
3. `Soul Echoes` — призыв fragile spirits/minions.
4. `Mourning Drift` — cursed echo + phase step/blink.

## Важное

- Dead Lake decor из прошлого шага остаётся без collision.
- Banshi сама является боевым boss-entity, collision/контактный урон работает через enemy radius.
- Grave Warden и Rune Lich сохранены как боссы Dead Lake на волнах 30 и 50.
