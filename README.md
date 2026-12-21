<div align="center">

![Re:IF — Android Reader](docs/images/hero-banner.jpg)

# Re:IF — Android Reader

**Нативное Android-приложение для чтения альтернативных историй Re:Zero (IF Stories)**  
**Жадность (Kasaneru · 強欲)** и **Гордыня (Ayamatsu · 傲慢)** на **Kotlin + Jetpack Compose + Material Design 3 Expressive**

[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/wdfazik/re.if/releases/latest)
[![Kotlin 2.3](https://img.shields.io/badge/Kotlin-2.3.20-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Material 3 Expressive](https://img.shields.io/badge/Material%203-Expressive-5DD4A2?style=for-the-badge&logo=materialdesign&logoColor=052015)](https://m3.material.io/)
[![Latest Release](https://img.shields.io/github/v/release/wdfazik/re.if?style=for-the-badge&color=E85D44&label=Скачать%20APK)](https://github.com/wdfazik/re.if/releases/latest)
[![Build Status](https://img.shields.io/github/actions/workflow/status/wdfazik/re.if/build-apk.yml?style=for-the-badge&label=CI%20Build)](https://github.com/wdfazik/re.if/actions)

[**Скачать последний релиз (APK)**](https://github.com/wdfazik/re.if/releases/latest) · [**Сайт Kasaneru (Жадность)**](https://wdfazik.github.io/rezero.kasaneru/) · [**Сайт Ayamatsu (Гордыня)**](https://wdfazik.github.io/rezero.ayamatsu/)

</div>

---

## Две ветки IF в одном приложении

**Re:IF** синхронизируется напрямую с GitHub Pages обоих переводов, хранит отдельный прогресс чтения, закладки и офлайн-кэш для каждой ветки и мгновенно перестраивает цветовую палитру Material Design 3 под выбранную историю:

| Ветка | Название | Печать | Цветовая палитра | Источник |
| :--- | :--- | :---: | :--- | :--- |
| **Жадность (Greed IF)** | **Kasaneru** (*重ねる*) | `強欲` | Обсидиан + изумруд (`#5DD4A2`) + кармин (`#D4566B`) | [rezero.kasaneru](https://wdfazik.github.io/rezero.kasaneru/) |
| **Гордыня (Pride IF)** | **Ayamatsu** (*過つ*) | `傲慢` | Уголь + тлеющий багрянец (`#E85D44`) + золото (`#D69E4E`) | [rezero.ayamatsu](https://wdfazik.github.io/rezero.ayamatsu/) |

---

## Темы оформления и дизайн Material Design 3 Expressive

<div align="center">
  <img src="docs/images/themes-showcase.jpg" alt="Витрина тем оформления Re:IF: Сепия, Ночь и Гордыня (Ayamatsu)" width="100%" />
</div>

Интерфейс построен на **Material Design 3 Expressive** (непрозрачные тональные островки `surfaceContainerHigh`, нижняя панель управления под большой палец, пружинная физика M3E и адаптивная двухколоночная вёрстка для планшетов):

- **5 тем оформления:**
  - **Авто (Material You / Dynamic Color)** — подстраивается под системную палитру Android 12+.
  - **Ночь** — глубокий обсидиан с высокой читаемостью и мягким контрастом.
  - **OLED (`#000000`)** — истинный чёрный фон для экономии заряда и ночного чтения.
  - **Бумага** — тёплый книжный светлый фон.
  - **Сепия** — состаренный пергамент с высококонтрастными акцентами.
- **Книжная типографика:** встроенные шрифты **PT Serif** и **PT Sans**, настройка кегля, межстрочного интервала, межабзацного отступа, выравнивания по ширине, красной строки, боковых полей, скорости чтения (слов/мин) и независимой яркости в читалке.

---

## Встроенный саундтрек (OST), закладки и студия цитат

<div align="center">
  <img src="docs/images/features-showcase.jpg" alt="Встроенный саундтрек OST и студия карточек цитат PNG" width="100%" />
</div>

### Саундтрек (OST) для ветки Жадности
- **12 встроенных композиций** прямо внутри APK — работают полностью офлайн без сети.
- **Автоматическая смена треков по сценам и абзацам** с плавным синусоидальным кроссфейдом.
- **Выделенный фоновый аудио-актор** (`Dispatchers.IO.limitedParallelism(1)`): переключение треков и фейды не нагружают UI-поток и не вызывают микрофризов при прокрутке.
- **Гибкий пульт управления:** пауза/воспроизведение, переключение треков, ползунок перемотки, громкость, длительность кроссфейда, автопауза при сворачивании и возврат к автопереключению.

### Чтение, навигация и работа с цитатами
- **Удобное управление в главе:**
  - Интерактивный нижний скраббер по абзацам с метками разделов, быстрым переходом к началу и кнопкой возврата на прежнее место чтения (**«Назад»**).
  - **Автопрокрутка** (hands-free) с плавающей панелью `HorizontalFloatingToolbar` и регулировкой скорости.
  - Листание экранов **кнопками громкости**, **зонами нажатия** (верх/низ) и клавиатурными сочетаниями (`Space`, `J`/`K`, `/`, `B`, `T`).
  - Полноэкранный **иммерсивный режим** и просмотр иллюстраций в зум-лайтбоксе.
- **Закладки и Студия карточек цитат:**
  - Долгое нажатие на любой абзац открывает меню действий: добавление закладки с личной заметкой, копирование цитаты с атрибуцией, быстрая отправка или генерация **стилизованной PNG-карточки цитаты** (3 настроения: *Ветка / Пергамент / Чернила* с печатью кандзи).
- **Поиск и офлайн-режим:**
  - Полнотекстовый поиск внутри текущей главы (с подсветкой совпадений) и по всем скачанным главам на главном экране.
  - Массовая загрузка всех глав для чтения без интернета + точечное управление кэшем отдельной главы.
  - Экспорт и импорт **резервной копии (JSON)** прогресса, закладок и настроек.
  - Периодическая фоновая проверка новых глав через **WorkManager** (раз в 12 часов) с push-уведомлениями.

---

## Производительность

Приложение оптимизировано для стабильных **60–120 FPS** даже на длинных главах:
- Полное отсутствие фоновой рекомпозиции в покое (**0 FPS idle**).
- Фоновый парсинг разметки и классификация абзацев (`Dispatchers.Default`), упрощённый `StaticLayout` без тяжёлых переносов, легковесный fast-path для обычных абзацев без закладок и `contentType` во всех `LazyColumn`.
- Ограниченный по памяти кэш иллюстраций (до 32 МБ) с аппаратным декодированием `ALLOCATOR_HARDWARE`, дедупликацией запросов и автоматической очисткой в `onTrimMemory`.
- Релизная сборка с **R8 Full Mode** и сокращением ресурсов (`isShrinkResources = true`).

---

## Стек и архитектура

| Категория | Технологии |
| :--- | :--- |
| **Язык и UI** | Kotlin 2.3.20 · Jetpack Compose (BOM `2026.11.01`) · Material 3 Expressive |
| **Навигация** | AndroidX Navigation 3 (`navigation3-runtime` / `navigation3-ui`) |
| **Состояние и данные** | `ViewModel` + `StateFlow` · Jetpack DataStore Preferences · `kotlinx.serialization` |
| **Фон и аудио** | WorkManager (`CoroutineWorker`) · `MediaPlayer` + `AudioFocusRequest` actor |
| **Сборка** | Android Gradle Plugin 9.1.1 · JDK 17 · R8 Full Mode · GitHub Actions CI/CD |

```text
app/src/main/kotlin/dev/wdfazik/kasaneru/
├── MainActivity.kt               # Edge-to-edge, deep-links, volume-key paging, onTrimMemory
├── Navigation.kt                 # Navigation 3 NavDisplay + M3 shared-axis & lateral transitions
├── NavigationKeys.kt             # @Serializable NavKey routes (Home, Reader)
├── audio/
│   └── OstPlayerManager.kt       # Однопоточный фоновый аудио-актор для OST
├── data/
│   ├── Models.kt & OstModels.kt  # @Immutable / @Serializable модели каталога, глав и OST
│   ├── KasaneruRepository.kt     # Синхронизация с GitHub Pages, атомарный кэш, полнотекстовый поиск
│   ├── PrefsStore.kt             # DataStore настроек, прогресса, закладок и JSON-бэкапов
│   ├── IllustrationCache.kt      # Byte-bounded LRU + ALLOCATOR_HARDWARE кэш иллюстраций
│   ├── TextFormatting.kt         # Разметка абзацев, «Отзвук Петли» в заголовках, утилиты
│   └── NewChaptersWorker.kt      # WorkManager-проверка новых глав с уведомлениями
└── ui/
    ├── KasaneruViewModel.kt      # Единый StateFlow-контроллер приложения
    ├── home/HomeScreen.kt        # Главный экран: переключатель веток, каталог, закладки, нижний док
    ├── reader/ReaderScreen.kt    # Читалка: скраббер, автопрокрутка, поиск, оглавление, лайтбокс
    ├── components/               # LiquidGlassIsland (M3 Surface), SettingsSheet, OstSettingsSheet, QuoteCardSheet
    └── theme/                    # Палитры Kasaneru & Ayamatsu, типографика, формы и M3E MotionScheme
```

---

## Установка и сборка

### Готовый APK
1. Перейдите в раздел [**Releases**](https://github.com/wdfazik/re.if/releases/latest) и скачайте файл `Re-IF-v*.apk`.
2. Установите APK на устройство с **Android 8.0 (API 26)** или выше.

### Локальная сборка из исходников
Требуется **JDK 17+** и **Android SDK**:

```powershell
# Windows (PowerShell)
.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease
```

```bash
# Linux / macOS
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

Готовый подписанный APK появится в `app/build/outputs/apk/release/app-release.apk`.  
Для выпуска нового релиза достаточно запушить git-тег вида `v1.0.1` — workflow [release.yml](.github/workflows/release.yml) автоматически прогонит тесты, соберёт релизный APK и опубликует GitHub Release.

---

<div align="center">
  <sub>Неофициальное фанатское приложение для чтения переводов Re:Zero · Greed IF (Kasaneru) и Pride IF (Ayamatsu). Оригинальная серия Re:Zero и её персонажи принадлежат Таппэю Нагацуки и KADOKAWA.</sub>
</div>
