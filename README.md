# Re-PackStudio

Клиентский мод для Minecraft 1.21.4, Fabric Loader 0.16.10 и Fabric API. Нужна Java 21.

Правый Ctrl открывает PackStudio. Выберите категорию и предмет. Все варианты показаны в общем списке. Поиск работает по названию варианта или коллекции.

Выберите карточку и нажмите **Взять в игру**. **Сохранить всё** применяет изменения сразу для нескольких предметов. Выбор хранится в `config/packstudio.properties`. Последняя вкладка, материал, поисковая строка и положение прокрутки сохраняются в `config/packstudio-state.properties`. Варианты AppleSkin требуют установленного AppleSkin. Иконки в навигации сохраняют исходный вид после применения скина.

В разделе «Звуки» две независимые вкладки. «Обычные удары» меняет звуки слабого, сильного и критического удара игрока. «Снесение тотема» меняет звук срабатывания тотема. Нажатие на карточку проигрывает пример. Кнопка **Взять в игру** сохраняет выбор для текущей вкладки.

Раздел «Свечение» меняет цвет контура, когда его показывает сама игра. Доступны 18 однотонных цветов и один радужный вариант. «Выкл» возвращает стандартный цвет, включая цвет команды.

## Коллекции

В каталоге 3 261 запись, в том числе 120 вариантов из 15 наборов индикации. Из Cergif взято 1 585, из Sekai — 702, из RAR — 530, включая 13 небесных панорам. Reskin добавляет правила показа 46 трезубцев для моделей из Cergif. Отдельных карточек для этих правил нет.

Встроенные 12 палитр дают ещё 324 варианта. В начале списка у инструментов, лука, арбалета, удочки, всех 15 предметов из «Прочее», динамита, древних обломков, обсидиана и воды находятся анимированные градиенты. Боссбар получает 12 вариантов цвета. Карточки хотбара показывают девять слотов с предметами, а справа виден крупный фрагмент панели. Иконки вкладок талисманов используются только для навигации.

При сборке задача `studioPalettes` формирует ресурсы из локального клиента с помощью `tools/StudioPalettes.java`. Удаление папки `build` не затрагивает исходники палитр.

Остальные совместимые текстуры и звуковые эффекты из RAR доступны в 18 дополнительных наборах MawGram через «Настройки → Наборы ресурсов». По умолчанию они выключены. Смена целого набора вызывает стандартную перезагрузку ресурсов Minecraft. Отдельные скины в PackStudio применяются сразу.

## Сборка и проверка

Проект использует локальный кэш Fabric Loom для 1.21.4 и промежуточные имена Minecraft. Импортированные ресурсы включены в исходники. Видимые названия хранятся в `src/localEditor/resources/assets/localtexturestudio/display-names.tsv` и не меняют сохранённые идентификаторы.

Для локальной проверки без ключа публикации используйте `gradlew.bat build -PsigningKeyDir=build/test-signing` и `gradlew.bat runClient -PsigningKeyDir=build/test-signing "-PtestFeed="`. Для публикации игровой версии через `Publish.ps1` необходим исходный ключ подписи, которому доверяют установленные версии.

- `gradlew.bat runClient` запускает клиент из корня проекта.
- `gradlew.bat build` собирает JAR и проверяет каталог.
- `gradlew.bat runClient -Ppreview` открывает редактор в отдельном профиле.
- `gradlew.bat runClient -Psmoke` проверяет применение и сброс в отдельном тестовом мире. Скриншоты находятся в `build/packstudio-smoke`.

## Повторный импорт

Для обычной сборки повторный импорт не нужен. Ресурсы находятся в `src/localEditor/resources`. Сведения об авторах включены в `LICENSE_cergif-skins` и `Sekai-credits.txt`.

Для импорта в чистую копию нужны Python 3 с Pillow и fonttools, Java 21, исходные архивы и локальный кэш Minecraft 1.21.4 с индексом ресурсов. В PowerShell из корня проекта выполните команды ниже. Для распаковки используйте пустой каталог `build/MawGram-rar`.

```powershell
$packs = "$HOME\Downloads\MawGram"
$client = "$env:GRADLE_USER_HOME\caches\fabric-loom\1.21.4\minecraft-client.jar"
New-Item -ItemType Directory -Force build/MawGram-rar,build/importer
tar -xf "$packs\Архив WinRAR.rar" -C build/MawGram-rar
javac -encoding UTF-8 -d build/importer tools/PackMedia.java
python -X utf8 tools/import_cergif.py "$packs\cergif-skins-obosralsya-1.21.11.jar" $client
python -X utf8 tools/import_packs.py "$packs\Sekai-Packs-2.2.0-Fabric-1.21.11.jar" build/MawGram-rar $client
java -Xmx1500m tools/ImportSkies.java build/MawGram-rar
python -X utf8 tools/import_reskin.py "$packs\reskinmod-1.21.11-unlocked.jar"
python -X utf8 tools/clean_display_names.py
.\gradlew.bat build
```
