# Техническое задание: Визуальный клиент `CrolClient` (Minecraft 1.21.11 · Fabric · Zalith Launcher / Android)

Документ составлен для поэтапной реализации через **Freebuff**.  
Положите этот файл в репозиторий как `docs/TZ.md` и давайте Freebuff задачи строго **по фазам (Фаза 0 → Фаза 6)**, после каждой требуя успешный `./gradlew build`.

---

## 1. Общие требования и стек

| Параметр | Значение |
|---|---|
| Название клиента | **CrolClient** (`modid`: `crolclient`) |
| Игра | Minecraft `1.21.11` |
| Целевая платформа | **Android · Zalith Launcher** (основной рендерер: **MobileGlues** поверх OpenGL ES 3.0–3.2) |
| Загрузчик | Fabric Loader `0.18.1+` |
| Инструменты | Fabric Loom `1.14+`, Gradle Wrapper, Java `21` |
| Маппинги | Yarn `1.21.11+build.6` (или актуальный билд) |
| API | Fabric API для `1.21.11` |
| Среда | Строго клиентская (`"environment": "client"` в `fabric.mod.json`) |
| Ограничения | Только визуалы, UI, цветокор, атмосфера, звуки интерфейса и медиа. Никаких чит/PvP-преимуществ. |

### 1.1 Критические правила под Zalith Launcher / MobileGlues
- **Шейдеры (GLSL):** при адаптации найденных шейдеров из архива (`#version 150`) под MobileGlues:
  - Добавить явную точность: `precision highp float; precision highp int;`.
  - Заменить целочисленные литералы в арифметике с `vec4`/`float` на float-литералы (`4` → `4.0`, `8` → `8.0`, `1` → `1.0` — иначе строгие GLSL ES драйверы выдадут ошибку компиляции).
  - Переименовать пользовательскую функцию `distance(...)` в `roundedBoxSDF(...)` в `blurred_rect.fsh`, чтобы не затенять встроенную GLSL-функцию `distance`.
  - Не использовать `layout(binding = ...)` и desktop-only расширения.
- **Производительность (GPU телефона):**
  - Dual Kawase Blur считать на уменьшенном FBO (`0.5x` или `0.25x` от экрана) в `1–2` прохода.
  - Не пересоздавать FBO каждый кадр (только при изменении размера экрана).
  - Переключатель **Quality Mode**: `Ultra` / `Balanced` / `Lite`.
- **Сенсорное управление (Touch-first):**
  - Увеличенные зоны нажатия (`32–40px` в scaled-пикселях).
  - Перетаскиваемая стеклянная кнопка открытия ClickGUI на экране (`GuiToggleButtonHud`), так как на телефоне нет физической `Right Shift`.
- **Рендер мира 1.21.11:** соблюдать разделение **extraction** и **rendering** в `World Render Events` Fabric API.

---

## 2. Дизайн-система: Liquid Glass (Dark Emerald / Clear) + Цветокор

- **Базовый стиль:** прозрачное жидкое стекло с мягким Dual Kawase Blur, тонким Fresnel-бликом (`1px` верх/лево ярче) и аккуратной тенью.
- **Стиль по умолчанию — Dark Emerald Glass** (под тёмно-зелёный стеклянный логотип `CrolClient`):
  - `glassTint`: `#061812` (альфа `0.26–0.36`)
  - `accentStart`: `#1E6F50` (глубокий тёмно-зелёный)
  - `accentEnd`: `#5FD3A2` (мягкий изумрудный блик)
  - `borderHighlight`: `#A6F4D0` (тонкая прозрачная грань)
- **Пресеты тем (переключаются в меню `Themes`):**
  1. **Dark Emerald** *(по умолчанию)* — тёмно-зелёное прозрачное стекло.
  2. **Clear Ice** — чистое белое/ледяное стекло `#E8F4FF`.
  3. **Frost Cyan** — холодный бирюзово-голубой `#6FE7FF → #7AA2FF`.
  4. **Prism Violet** — фиолетово-розовый перелив `#A78BFA → #F472B6`.
  5. **Obsidian Glass** — затемнённое дымчатое стекло.
  6. **Custom** — полностью пользовательская настройка цветов через color picker.

### 2.1 Модуль цветокора (`ColorGrading`)
Работает как лёгкий post-processing проход (включается/выключается в меню `World` / `Themes`):
- **Режим пресета:** `Dark Emerald` *(по умолчанию)*, `Warm Film`, `Cold Clear`, `Monochrome`, `Custom`.
- **Пользовательские ползунки:**
  - `Tint Color` (произвольный цвет тонировки, по умолчанию тёмно-зелёный `#103D2B`)
  - `Tint Strength` (`0.0 – 0.6`, по умолчанию `0.18`)
  - `Saturation` (`0.0 – 1.8`, по умолчанию `0.92`)
  - `Contrast` (`0.7 – 1.5`, по умолчанию `1.06`)
  - `Brightness` (`-0.25 – +0.25`, по умолчанию `0.0`)
  - `Vignette` (`0.0 – 0.5`, мягкое затемнение краёв, по умолчанию `0.15`)

---

## 3. Используемые ассеты (уже найдены пользователем)

Все ресурсы из переданного архива перенести с переименованием пространства имён `assets/catlean/` → `assets/crolclient/` и обновлением всех путей внутри `.json` шейдеров (`catlean:` → `crolclient:`).

- **Логотип (`assets/crolclient/icons/logo.png`):** загруженный тёмно-зелёный стеклянный логотип «C» (убрать чёрный фон в прозрачность RGBA при конвертации в PNG).
- **Шрифты (`assets/crolclient/fonts/`):**
  - `sf_regular.ttf`, `sf_medium.ttf`, `sf_semibold.ttf`, `sf_bold.ttf` (полный набор UI-начертаний).
  - `icons.ttf` (иконки категорий и элементов).
- **Шейдеры (`assets/crolclient/shaders/`):**
  - `core/rect/`: `rect`, `blurred_rect`, `textured_rect` (адаптировать под GLSL ES / MobileGlues).
  - `post/kawase/`: `downscale`, `upscale` (Dual Kawase Blur).
  - `post/bloom/`: `bloom` (мягкое свечение, опционально в `Ultra` режиме).
  - `post/default/`, `post/multidefault/`, `post/mirrorhand/`, `post/select/`.
  - **Добавить:** `post/colorgrade/colorgrade.fsh` (+ `.vsh`/`.json`) для настраиваемого цветокора (`Tint`, `Saturation`, `Contrast`, `Brightness`, `Vignette`).
- **Партиклы (`assets/crolclient/textures/particles/`):**
  - `circle.png`, `firefly.png`, `firefly_alt.png`, `star.png`, `snowflake.png`, `heart.png`, `hitbubble.png`, `drop.png`, `dollar.png`.
- **Иконки UI (`assets/crolclient/textures/ui/`):**
  - `widgets/icons/`: `fps.png`, `ping.png`, `tps.png`, `coords.png`, `memory.png`, `speedometer.png`, `chest.png`, `connection.png`, `proxy.png`, `server.png`, `sword.png`.
  - `ingame/`: `capture.png`, `triangle.png`; `windows/config.png`; `vector/panels/*.svg`.
- **Звуки UI и событий (`assets/crolclient/sounds/`):**
  - `startup.ogg`, `first-launch.ogg`, `shutdown.ogg`, `enable.ogg`, `disable.ogg`, `switch-left.ogg`, `switch-right.ogg`, `settings-open.ogg`, `settings-close.ogg`, `config-load.ogg`, `config-save.ogg`, `armor-alert.ogg`, `totem-pop.ogg`, `chat-mention.ogg`, `private-message.ogg`, `kill1..6.ogg` (прописать в `sounds.json`, добавить тумблер громкости UI-звуков).
- **Локализация (`assets/crolclient/lang/`):** `ru_ru.json`, `en_us.json` (заменить упоминания старого названия на `CrolClient`).

---

## 4. Архитектура кода

```text
src/main/java/<package>/crolclient/
├── CrolClient.java               # ClientModInitializer
├── core/
│   ├── module/                   # Module, Category, ModuleManager
│   ├── setting/                  # BooleanSetting, NumberSetting, ModeSetting, ColorSetting, StringSetting
│   ├── config/                   # ConfigManager (JSON в config/crolclient/)
│   ├── sound/                    # SoundManager (UI-звуки из assets/crolclient/sounds/)
│   └── anim/                     # Animation (easing / spring по deltaTime)
├── render/
│   ├── shader/                   # ShaderManager, BlurPipeline, ColorGradingPipeline
│   ├── draw/                     # GlassRenderer, WorldRenderHelper
│   └── font/                     # FontManager (sf_*.ttf + icons.ttf, кириллица)
├── media/
│   ├── MediaTrack.java
│   ├── MediaManager.java         # Local → Spotify Web API
│   ├── LocalAudioPlayer.java     # config/crolclient/music/ (.ogg / .wav)
│   ├── SpotifyWebBridge.java     # Spotify Web API (PKCE OAuth)
│   ├── LyricsManager.java        # .lrc/.srt + автозагрузка LRCLIB API + кэш
│   └── LyricLine.java
├── ui/
│   ├── screen/
│   │   ├── CrolTitleScreen.java  # Главное меню (Liquid Glass Dark Emerald)
│   │   ├── CrolPauseScreen.java  # Экран паузы + мини-плеер
│   │   └── ClickGuiScreen.java   # Настройки модулей, тем и цветокора
│   ├── hud/
│   │   ├── HudEditor.java        # Перетаскивание HUD мышью/тачем
│   │   ├── DynamicIslandHud.java
│   │   ├── GuiToggleButtonHud.java # Плавающая кнопка для телефона
│   │   ├── KeystrokesHud.java
│   │   ├── ArmorHud.java
│   │   └── SkyLyricsRenderer.java  # 3D-субтитры на небе
│   └── component/                # GlassButton, GlassSlider, GlassToggle, GlassColorPicker
├── modules/
│   ├── hud/
│   ├── render/
│   ├── world/                    # Включая ColorGrading, CustomSky, Fog
│   └── media/
└── mixin/
```

---

## 5. Функциональные модули

- **Экраны:** `CrolTitleScreen`, `CrolPauseScreen` (с мини-плеером), `ClickGuiScreen` (по `Right Shift` и по плавающей кнопке `GuiToggleButtonHud`).
- **HUD:** `Dynamic Island` (с музыкой, прогрессом и строкой субтитров), `Watermark/Stats` (иконки `fps/ping/tps/coords/memory`), `Keystrokes`, `Armor HUD`, `GuiToggleButton`.
- **Музыка и субтитры (Android-совместимо):**
  - Локальные файлы в `config/crolclient/music/` + `.lrc`/`.srt`.
  - **Spotify Web API** (`/v1/me/player/currently-playing` в фоновом потоке).
  - Автоподгрузка синхронных субтитров через **LRCLIB API** (`https://lrclib.net/api/get?artist_name=...&track_name=...`) с кэшем.
  - Вывод субтитров: **Dynamic Island**, **на небе (Sky Lyrics)**, опциональная плавающая карточка.
- **Атмосфера и мир (`World`):** `ColorGrading` (тёмно-зелёный по умолчанию + настраиваемый пользователем), `Custom Sky`, `Fog & Atmosphere`.
- **3D и камера (`Render`):** `JumpCircle` (`circle.png`), `Trails`, `TargetESP`, `HitParticles` (`firefly.png`, `star.png`, `hitbubble.png`, `heart.png`, `snowflake.png`), `SwingAnimations`, `ViewModel`, `Zoom`, `AspectRatio`.
- **Звуки клиента:** включение/выключение модулей (`enable.ogg`/`disable.ogg`), открытие/закрытие меню (`settings-open.ogg`/`settings-close.ogg`), запуск (`startup.ogg`), сохранение/загрузка конфига.

---

## 6. Фазы разработки для Freebuff

| Фаза | Задача | Проверка |
|---|---|---|
| **Фаза 0** | Скелет Fabric `1.21.11` для `CrolClient`, перенос ассетов (`catlean` → `crolclient`), `sounds.json`, `lang`, `ModuleManager`, `Settings`, `ConfigManager` | `./gradlew build` зелёный |
| **Фаза 1** | Адаптация шейдеров (`rect`, `blurred_rect`, `kawase`) под **MobileGlues / GLSL ES**, `ShaderManager`, `BlurPipeline`, `ColorGradingPipeline`, `FontManager` (`sf_*.ttf` + `icons.ttf`) | Стеклянная панель, кириллица и тёмно-зелёный цветокор работают без GL-ошибок |
| **Фаза 2** | `ClickGuiScreen` (touch-friendly + `GlassColorPicker`), `GuiToggleButtonHud`, `HudEditor`, `DynamicIslandHud`, `KeystrokesHud`, `ArmorHud`, `Watermark`, `SoundManager` | Меню открывается кнопкой, темы и цветокор переключаются в реальном времени |
| **Фаза 3** | `CrolTitleScreen` (с логотипом `logo.png`) и `CrolPauseScreen` с мини-плеером | Все экраны в стиле Dark Emerald Liquid Glass |
| **Фаза 4** | `ColorGrading`, `Custom Sky`, `Fog`, `JumpCircle`, `Trails`, `TargetESP`, `HitParticles`, `SwingAnimations`, `ViewModel`, `Zoom`, `AspectRatio` | Разделение extraction/rendering в 1.21.11 соблюдено |
| **Фаза 5** | `MediaManager`, `LocalAudioPlayer`, `.lrc/.srt` + `LRCLIB`, `SpotifyWebBridge`, `SkyLyricsRenderer` + субтитры в `Dynamic Island` | Треки и субтитры отображаются в острове и на небе |
| **Фаза 6** | Оптимизация FBO под Android GPU, тесты в Zalith Launcher (MobileGlues), финальный `.jar` | Стабильный FPS, чистый лог без крашей |
