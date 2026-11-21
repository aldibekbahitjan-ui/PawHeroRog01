# Лес шёпотов · исходники ассетов

Модели, материалы, камеры и свет сохранены в редактируемых сценах Blender 4.3. В проект Android входят PNG из `mobile/src/main/res/drawable-nodpi` с префиксом `ph_ww_`.

- `pawhero_forest_props.blend` содержит два дерева, мшистые скалы и мост. Ракурс спрайтов 55°.
- `whisperwood_ground.blend` содержит бесшовную лесную почву, каменную тропу и плитку арены. Камеры смотрят сверху.
- `moon_gate.blend` содержит ворота. Кадр 1 показывает закрытые створки, кадр 31 открытые.
- `broken_column.blend`, `ruin_wall.blend` и `lunar_seal.blend` содержат периметр арены и напольную печать.

Скрипты создают сцены и рендерят их в выбранный каталог. Файлы с координатами привязки указывают, какая точка спрайта соответствует точке на земле.

```sh
blender -b --factory-startup --python-exit-code 1 -P make_forest_props.py -- ./exports/forest
blender -b --factory-startup --python-exit-code 1 -P build_tiles.py -- --output ./exports/tiles --size 384
blender -b --factory-startup --python-exit-code 1 -P build_moon_ruins.py -- ./exports/arena
```
