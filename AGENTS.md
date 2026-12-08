# Motion Studies (ComposeEnigma)

Это Android-приложение и каталог интерактивных экспериментов с анимацией, жестами, переходами и визуальными эффектами. Имя Gradle-проекта — `MotionStudies`. Приложение состоит из одного модуля `:app` на Kotlin, Jetpack Compose, Material 3 и Navigation 3. Идентификатор приложения и корневой пакет — `com.neniukov.composeenigma`.

## С чего начинать задачу

- Используй этот файл как карту проекта. Начинай с каталога нужного демо и относящейся к нему документации. Расширяй поиск, когда задача затрагивает общие компоненты, навигацию или соседние демо.
- Исходники лежат в `app/src/main/java/com/neniukov/composeenigma/`. `MainActivity.kt` запускает `ui/MotionApp.kt`, где зарегистрированы маршруты Navigation 3. Стартовый экран — `ui/catalog/AnimationCatalogScreen.kt`, а состав каталога задан в `ui/catalog/AnimationDemo.kt`. Ключи маршрутов лежат в подпакетах `navigation/` соответствующих демо.
- Общие темы и палитры находятся в `ui/theme/`. Строки и изображения лежат в `app/src/main/res/`, данные просмотра комнат — в `app/src/main/assets/`. Настройки приложения находятся в `app/build.gradle.kts`, версии зависимостей — в `gradle/libs.versions.toml`.
- Следуй существующей структуре того демо, которое меняешь. При добавлении демо проверь его регистрацию в каталоге и навигации. При изменении карты проекта обнови соответствующий раздел этого файла.

## Карта демо

Пути в таблице указаны относительно корневого пакета исходников. [README](README.md) содержит обзор демо, а в [docs/](docs/) есть заметки об отдельных реализациях.

| Демо | Пакет | Документация |
| --- | --- | --- |
| The Next Door | `ui/nextdoor/` | [Заметки](docs/the-next-door.md) |
| Night Express | `ui/express/` | |
| Darkroom | `ui/darkroom/` | |
| Forma Studio | `ui/furniture/`, `ui/alba/` | |
| Scanned Room | `ui/roomscan/` | |
| Apartment Tour | `ui/apartment/` | |
| Floorplan Studio | `ui/floorplan/` | |
| Video Trim Timeline | `ui/trim/` | |
| Signal Lock | `ui/signal/` | |
| Splice the Page | `ui/splice/` | |
| Sand Pendulum | `ui/sand/` | |
| Neural Cosmos | `ui/cosmos/` | [Заметки](docs/neural-cosmos.md) |
| Paper Worlds | `ui/paper/` | [Заметки](docs/paper-worlds.md) |
| Hello, Android | `ui/droid/` | [Заметки](docs/hello-android.md) |
| Kinetic Vinyl | `ui/vinyl/` | [Заметки](docs/kinetic-vinyl.md) |
| Liquid Portal | `ui/portal/` | [Заметки](docs/liquid-portal.md) |
| Journey | `ui/journey/` | [Заметки](docs/journey.md) |

## Проверки

- Сборка debug: `./gradlew :app:assembleDebug`.
- Локальные тесты: `./gradlew :app:testDebugUnitTest`. Тесты лежат в `app/src/test/` и повторяют структуру пакетов приложения.
- Lint: `./gradlew :app:lintDebug`. Настройки CI и используемые версии JDK и Android SDK указаны в [android.yml](.github/workflows/android.yml).
- Для изменений в анимации или жестах проверь взаимодействие через каталог на устройстве или эмуляторе.
