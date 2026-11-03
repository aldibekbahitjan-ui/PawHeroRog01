# PawHero Rog v0.5.5.1 — Compose compatibility fix

Исправлена ошибка компиляции:
`Unresolved reference: matchParentSize`

Изменения:
- удалён несовместимый импорт `androidx.compose.foundation.layout.matchParentSize`;
- два вызова `Modifier.matchParentSize()` заменены на `Modifier.fillMaxSize()`;
- камера, ML Kit skeleton overlay и линия пола продолжают занимать всю область превью;
- логика распознавания повторений и боевая система не изменялись.
