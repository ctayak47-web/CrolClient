# CrolClient — Прогресс по `docs/TZ_v3.md`

Окружение: в офлайн-песочнице нет интернет-доступа и установлен только Java 17 (проект требует Java 21 + Gradle cache для Fabric 1.21.11), поэтому `./gradlew build` необходимо выполнить локально на машине пользователя или в CI.

## Выполнено

### Этап 1. Краш (срочно)
- `src/client/java/crolclient/client/media/LocalAudioPlayer.java`:
  - Убраны оба ручных вызова `ChannelHandle.release()` (в `releaseHandle()` и `thenAccept` внутри `startChannel()`).
  - Добавлен безопасный `stopHandleSafely(h)` через `h.execute(ch -> { if (ch != null) { ch.play(); ch.stop(); } })`.
  - В `thenAccept` добавлена проверка `h == null` и `closeQuietly(stream)` (включая `exceptionally` и ранний выход при `access == null`).
  - Реализована реальная перемотка `seek()`: O(1) пропуск байт в `WavAudioStream.skipSeconds()`, асинхронный пропуск PCM-фреймов для `.ogg` в фоновом потоке `CrolClient-AudioSeek` с проверкой `generation`.

### Этап 2. Производительность
- `src/client/resources/assets/crolclient/shaders/post/weather_sky.fsh`:
  - 5-шаговый 3D volumetric raymarch с `valueNoise3` (до ~120+ 3D-хэшей на пиксель) заменён на быстрый 2-октавный 2D-слой облаков (`valueNoise2`).
  - Добавлен флаг режима `Lite` (`Params2_4.w > 0.5`), полностью отключающий облака и дымку.
  - Ранний выход при `amount <= 0.001`.
- `src/client/java/crolclient/client/render/sky/SkyPass.java`:
  - Убраны покадровые аллокации `float[]` и `SkyPreset.Keyframe` (переиспользуемые статические буферы).
  - Передаётся флаг `Theme.quality == Theme.Quality.LITE ? 1.0f : 0.0f` в `Params2_4.w`.
- `src/client/java/crolclient/client/theme/Draw.java`:
  - В режиме `Lite` отключены `shadow()`, `glow()`, `SdfRenderer.glass()` (blur) и лишние `gradient()` sheen-проходы.

### Этап 3. Меню ClickGUI
- `src/client/java/crolclient/client/gui/ClickGuiScreen.java`:
  - ЛКМ / тап по карточке модуля теперь только включает/выключает функцию (кроме зоны бинда).
  - ПКМ (`button == 1`) по карточке открывает/закрывает настройки без переключения функции.
- `src/client/java/crolclient/client/mixin/ChatScreenMixin.java`:
  - Добавлено перетаскивание HUD-элементов мышью и тачем прямо при открытом чате (`T`) с автосохранением позиции в JSON через `HudManager.editorRelease()`.

### Этап 3.1. Функции, которые не работают
- `AspectRatio` (`AspectRatioModule.java`, `GameRendererMixin.java`):
  - Диапазон расширен до `0.8 - 2.5`; добавлена инъекция в `GameRenderer.getProjectionMatrix` (`require = 0`), масштабирующая `m00` матрицы проекции на `nativeAspect / targetAspect`. Полосы вынесены в опцию `Letterbox Bars` (выкл. по умолчанию).
- `Fog` (`FogModule.java`, `FogRendererMixin.java`):
  - Сверен с `asura_2.zip :: asura 2/src/client/java/asura/client/mixin/FogRendererMixin.java`.
  - Добавлена инъекция `computeFogColor` (`require = 0`).
  - Добавлены `Follow Render Dist` (привязка к `options.getEffectiveRenderDistance() * 16`) и `Density`, чтобы туман был заметным даже при 2 чанках (32 блока).
- `SwingAnimations` (`SwingAnimationsModule.java`):
  - Переработаны режимы (`Smooth`, `Swipe`, `Bonk`, `Spin`, `Punch`, `Exhibition`, `Vanilla`) с заметно разными амплитудами и траекториями.
  - Переиспользуется статический `Quaternionf` без покадровых аллокаций.

### Этап 3.2. Остальной интерфейс
- `WatermarkModule.java`:
  - `RollingText` обновляется до замера ширины, расчёт `measuredW` совпадает с фактическими сдвигами `x` + запас справа (устранено обрезание FPS/TPS).
- `CrolTitleScreen.java`:
  - Два перекрывающихся градиента фона объединены в один непрерывный (устранён шов на фоне).
  - Высота карточки уменьшена с `186f` до `158f` (убрано пустое место внизу карточки).
- Дефолтные позиции HUD (`GuiToggleButtonModule`, `ArmorHudModule`, `KeystrokesModule`, `CommandBindModule`) разведены, чтобы не перекрывать друг друга, чат и кнопки лаунчера.
- Причина лишней плашки `"CrolClient"` и головы игрока в центре экрана найдена: `FakePlayerModule.java:234` (`Draw.head(...)`).

### Этап 4. Субтитры
- `src/client/java/crolclient/client/media/LyricsManager.java`:
  - Добавлен `parseFilename(...)`: поддерживает `"Исполнитель - Название"` и составные имена вида `"VILLIAN_-madk1d-ДИНАСТИЯ"`, очищает `(Official Video)`, `[HQ]`, номера треков.
  - Порядок поиска: `.lrc/.srt` рядом с файлом -> кэш -> LRCLIB `/api/get` -> `/api/search?q=`.
  - Из поиска берутся только синхронные субтитры (`syncedLyrics`) с совпадающим названием и длительностью `±3` с.
  - Убрано искусственное растягивание `plainLyrics` по 4 с на строку.
  - Добавлен статус (`idle` / `ищу...` / `найдено (...)` / `не найдено`) и игнорирование устаревших ответов через `REQUEST_GEN`.

## Что проверить локально и в игре
1. Выполнить `./gradlew build` с Java 21 (проверить компиляцию всех изменённых файлов и миксинов).
2. В Zalith Launcher (MobileGlues):
   - Загрузить мир с активной музыкой: убедиться, что нет краша `Tried to release unknown channel` и NPE в Sound executor.
   - Проверить перемотку `.wav` и `.ogg`.
   - Замерить FPS с включённым `CustomSky` (и в режиме `Lite` vs `Balanced`).
   - Проверить `AspectRatio` (растяжение 3D-картинки), `Fog` на 2 чанках, все режимы `SwingAnimations`.
   - Проверить `ClickGUI` (ЛКМ = toggle, ПКМ = настройки, кнопка `Edit HUD`), перетаскивание HUD в открытом чате (`T`).
   - Проверить `Watermark`, позиции HUD, `CrolTitleScreen` (фон без шва, компактная карточка).
   - Проверить загрузку субтитров для треков с составным именем файла.
