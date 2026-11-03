# PawHero Rog v0.5.1 compile fix

Исправлена ошибка Kotlin `Redeclaration: RpgMapSelection / ResourceBundle`.

Причина: при распаковке полного обновления или ручном копировании hotfix поверх
старой папки в проекте мог сохраниться прежний `SpiritSurvivorScreen.kt`. В нём
оставались старые объявления `RpgMapSelection` и `ResourceBundle`, тогда как новые
общие модели уже находились в `RpgSharedModels.kt`.

Исправление:

- `RpgMapSelection` и `ResourceBundle` определяются только в `RpgSharedModels.kt`;
- старый Survivor-like код заменяется пустым compatibility-файлом;
- старый Dungeon Raid код также заменяется пустым compatibility-файлом;
- `MainActivity` не содержит активных ссылок на удалённые режимы;
- версия приложения: `0.5.1-full-app-61-skills-compile-fix`.

Для максимально чистой установки распакуйте полный ZIP в новую пустую папку.
