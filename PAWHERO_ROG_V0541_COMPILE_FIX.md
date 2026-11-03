# PawHero Rog v0.5.4.1 — Compose compile fix

Исправлена ошибка Kotlin в `PawHeroRogBattleUi.kt`:

```
Val cannot be reassigned
```

Причина: внутри `Modifier.graphicsLayer { ... }` существовал локальный `val alpha`, поэтому выражение `alpha = 0.23f` разрешалось как попытка переназначить локальную неизменяемую переменную.

Исправление:

```kotlin
.graphicsLayer { this.alpha = 0.23f }
```

Изменение затрагивает только прозрачность следа при `DODGE`. Боевая логика, 61 способность, спрайты, урон, щит, дебаффы, parry и контратаки не изменены.
