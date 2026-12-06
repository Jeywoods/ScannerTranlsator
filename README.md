# Сканер-переводчик

Android-приложение: наведите камеру на печатный текст, приложение распознаёт его на устройстве, переводит через API и сохраняет историю. Распознавание работает без сети, для перевода есть кеш и офлайн-словарь.

## Возможности

- Съёмка текста камерой и выбор готового изображения из галереи.
- Распознавание печатного текста на устройстве через ML Kit — работает в авиарежиме.
- Автоматическое определение языка оригинала.
- Перевод через MyMemory без API-ключа; выбор языковой пары.
- Редактирование распознанного текста перед переводом.
- Перевод отдельного блока по нажатию и озвучка через системный TTS.
- История переводов с миниатюрами, избранным, копированием, отправкой и удалением.
- Экран просмотра сохранённой записи.
- Кеш переводов в Room и офлайн-словарь EN→RU при сбое сети.
- Тёмная и светлая темы, spotlight-обучение при первом запуске.

## Соответствие требованиям

| Пункт | Реализация |
|---|---|
| F1 | Съёмка/галерея → OCR → автоперевод; выбор пар EN/DE/ES/FR/IT → RU/EN |
| F2 | История в Room, миниатюры, избранное, копирование, отправка, удаление |
| F3 | Тап по блоку переводит только его; озвучка блока и полного перевода |
| T1 | ML Kit OCR bundled, авиарежим; текст редактируется до перевода |
| T2 | CameraX preview, фонарик, фокус по тапу, портрет/ландшафт, галерея, отказ в разрешении |
| T3 | ML Kit Language ID, корутины, отмена запросов, ошибки сети/таймаута/429/5xx |
| S2 | Room-кеш на 30 дней + офлайн-словарь EN→RU с пометкой «приблизительно» |


## Стек

| Слой | Технологии |
|---|---|
| UI | Kotlin, Jetpack Compose, Material 3, Navigation Compose |
| Камера | CameraX 1.6.2 (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`) |
| OCR | ML Kit Text Recognition v2, bundled `16.0.1` |
| Язык | ML Kit Language Identification `17.0.6` |
| Перевод | MyMemory API, OkHttp 4.12.0 |
| Хранение | Room 2.8.5, SharedPreferences, файлы JPEG |
| Изображения | Coil 3.3.0 |
| Озвучка | системный Android `TextToSpeech` |
| Сборка | AGP 9.2.1, Kotlin 2.2.10, KSP, Compose BOM 2026.02.01, JDK 21 |

`minSdk 24`, `targetSdk 36`, `compileSdk 37`.

## Архитектура

MVVM + слои `ui → domain → data`, односторонний поток данных, ручной DI через `AppContainer`.

```text
Compose UI
   │ StateFlow / события
   ▼
ViewModel
   ▼
domain: модели, интерфейсы репозиториев, use case
   ▼
data:
  ├─ MlKitOcrEngine            — OCR на устройстве
  ├─ MlKitLanguageDetector     — определение языка
  ├─ MyMemoryTranslationProvider — перевод по сети
  ├─ TranslationRepositoryImpl — сеть → кеш → словарь
  ├─ Room: история + кеш
  ├─ ScanStorage               — снимки и миниатюры
  ├─ OfflineDictionary         — EN→RU из assets
  └─ TtsController             — системная озвучка
```

Ключевые решения:

- `domain` не зависит от Android и сетевых библиотек.
- `TranslationProvider` позволяет заменить провайдера перевода без изменения UI.
- `SpeechSynthesizer` и `ThumbnailCreator` — интерфейсы для тестируемости.
- Флаги онбординга и подсказок хранятся в `SharedPreferences`.

## Как работает перевод

1. Пользователь снимает текст или выбирает изображение.
2. Изображение сохраняется во внутреннее хранилище.
3. ML Kit распознаёт блоки и текст, Language ID определяет язык.
4. Текст отправляется в MyMemory; длинный текст режется на куски до 450 символов.
5. При успехе перевод кешируется в Room на 30 дней.
6. При ошибке сети/лимита/сервера: кеш → офлайн-словарь EN→RU → понятная ошибка.
7. Результат сохраняется в историю, доступен просмотр, избранное, копирование и отправка.


## Сборка и запуск

Требования: Android Studio с JDK 21, Android SDK 37, подключённый телефон или эмулятор.

Windows (PowerShell):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:installDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

Ключи не нужны: MyMemory работает без ключа. `local.properties` не коммитится и содержит только путь к SDK. Если позже понадобится другой провайдер, он подключается через `TranslationProvider`; сейчас в проекте только MyMemory.

## Тестирование

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

68 JVM-тестов, 0 падений. Покрыты:

- MyMemory: успех, 401/403, 429, 500, лимит, битый JSON, HTML-сущности, параметры запроса.
- Репозиторий перевода: сеть → кеш → словарь, чанкинг, ошибки, origin.
- Room-кеш: ключ, TTL, очистка.
- История: добавление, маппинг, обновление, удаление файлов.
- `ResultViewModel`: автоперевод, правка, блоки, ошибки, TTS, отмена.
- `HistoryViewModel`, `HistoryDetailViewModel`: фильтры, избранное, загрузка.
- `TextChunker`, `OfflineDictionary`, `HtmlEntities`, `Language`, `LanguageDetection`.

Вручную проверены камера, фонарик, фокус, ориентация, галерея, отказ в разрешении, авиарежим, кеш, офлайн-словарь, история, избранное, отправка, удаление, онбординг и клавиатура.

## Структура проекта

```text
app/src/main/java/com/example/scannertranslator/
├── core/                  AppContainer, AppResult, TextChunker, ImageUtils
├── data/
│   ├── lang/              ML Kit Language ID
│   ├── local/             Room, история, кеш, снимки, SharedPreferences
│   ├── ocr/               ML Kit OCR
│   ├── remote/            OkHttp
│   └── translate/         MyMemory, офлайн-словарь, репозиторий
├── domain/
│   ├── model/             Language, ScanResult, TextBlock, HistoryItem…
│   └── repository/        интерфейсы
├── tts/                   TtsController, SpeechSynthesizer
└── ui/
    ├── camera/            камера, CameraX, съёмка
    ├── history/           история и карточка записи
    ├── navigation/        NavHost
    ├── onboarding/        spotlight-обучение
    ├── result/            результат, блоки, перевод
    └── theme/             Material 3 палитра
```

`app/src/test` — JVM unit-тесты, `app/src/androidTest` — зарезервировано под instrumented-тесты.

## Ограничения

- OCR охватывает латиницу; русский используется как целевой язык.
- Офлайн-словарь EN→RU небольшой и даёт приблизительный пословный перевод.
- MyMemory имеет бесплатный дневной лимит; ошибки 429 обрабатываются в UI.
- Озвучка зависит от установленного системного голоса.
- История, кеш и изображения хранятся только на устройстве.

## Приватность

- Фотографии не отправляются в облако: OCR выполняется на устройстве.
- В API перевода уходит только текст.
