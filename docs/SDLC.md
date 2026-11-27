# Software Development Life Cycle (SDLC)
## Create-Fly Recipe Studio (Java 21 + JavaFX 21)

---

## 1. Модель жизненного цикла разработки

Для разработки и переноса **Create-Fly Recipe Studio** с прототипа на Tauri/Rust + React на платформу **Java 21 + JavaFX 21** применена **итеративно-инкрементальная модель SDLC** с восходящей (bottom-up) реализацией:

1. Сначала формируется и фиксируется контрактами доменная модель и ядро бизнес-логики;
2. Ядро немедленно покрывается модульными и интеграционными тестами (JUnit 5);
3. Поверх проверенного ядра наращивается реактивный слой состояния (ViewModel), слой персистентности (SQLite) и графический интерфейс (JavaFX);
4. Завершается цикл стабилизацией, сборкой автономного дистрибутива и оформлением документации.

```mermaid
flowchart LR
    P1["1. Анализ требований и аудит прототипа"] --> P2["2. Проектирование архитектуры (SDD)"]
    P2 --> P3["3. Фаза 0-1: Каркас Maven и модели"]
    P3 --> P4["4. Фаза 2: Ядро логики и JUnit-тесты"]
    P4 --> P5["5. Фаза 3-4: ViewModel и JavaFX UI"]
    P5 --> P6["6. Фаза 5: SQLite, полировка, jpackage"]
    P6 --> P7["7. Приёмка, защита и сопровождение"]
```

---

## 2. Этапы SDLC и артефакты

### Этап 1. Инициация, анализ и аудит исходной системы
- **Цель:** определить функциональные и нефункциональные требования на основе существующей кодовой базы (`src/` + `src-tauri/`), оценить пригодность проекта для курсовой работы и выбрать Java-стек.
- **Задачи:**
  - Инвентаризация 15 категорий рецептов Create-Fly и нюансов JSON-сериализации Minecraft 1.21+.
  - Проверка доступного инструментария (JDK 21.0.12 LTS, Maven 3.9.11, `jpackage` 21.0.12).
  - Подбор библиотек: JavaFX 21.0.5, Jackson Databind 2.18.2, AtlantaFX 2.0.1, SQLite JDBC 3.47.1.0, JUnit 5.11.4.
- **Выходные артефакты:** технический анализ стека, дорожная карта из 5 фаз.

### Этап 2. Проектирование (Design)
- **Цель:** спроектировать модульную структуру JVM-приложения и обеспечить обратную совместимость с форматом `.cfproj.json` и структурой выходного `.jar`.
- **Ключевые решения:**
  - Переход от разделённой архитектуры «Frontend + IPC + Backend» к монолитному десктопному приложению **MVVM** в пакете `com.createfly.studio`.
  - Использование `sealed interface RecipeData` и `record`-классов для строгой типизации и лаконичного паттерна Memento (Undo/Redo).
  - Добавление локальной БД SQLite (`recent_projects`, `recipe_presets`) для хранения истории проектов и шаблонов рецептов.
- **Выходные артефакты:** [SDD.md](file:///d:/RecipeEditor%20Create-Fly/CreateFlyRecipeStudioFX/docs/SDD.md).

### Этап 3. Реализация (Implementation) — разбивка по фазам

| Фаза | Содержание работ | Основные файлы / пакеты |
|---|---|---|
| **Фаза 0** | Создание Maven-проекта, настройка компилятора Java 21, перенос ресурсов (`Items.txt`, `Blocks.txt`, `create_fly_base_catalog.json`, `ru_ru.json`) | `pom.xml`, `src/main/resources/data/*` |
| **Фаза 1** | Доменные модели проекта, каталога, Fabric Meta и 15 категорий рецептов; утилиты (`Measurements`, `RecipeIdGenerator`, `RecipeCompatibility`) | `model/*`, `util/*` |
| **Фаза 2** | Валидатор и детектор коллизий, компилятор JSON, атомарный I/O, сборщик `.jar`, HTTP-клиент Fabric Meta, 5-шаговый резолвер каталога и сканер `.jar`, кэш иконок с обрезкой спрайтов | `validation/*`, `compiler/*`, `service/*` |
| **Фаза 3** | ViewModel-слой (`ProjectViewModel`, `CatalogViewModel`, `StatusViewModel`), 50-шаговый Undo/Redo, debounce-валидация (250 мс), двуязычность (`I18n`) | `viewmodel/*`, `util/RecipeDefaults` |
| **Фаза 4** | Главное окно `MainWindow`, `StatusBar`, `IssueConflictDrawer`, модальные диалоги (`StartupDialog`, `AddTabDialog`, `ExportJarDialog`), кастомный автодополняемый `ResourceIdField` с иконками, все 7 форм редактора (включая сетку 9×9 и конвейер `SequencedAssembly`) | `ui/*` |
| **Фаза 5** | Слой SQLite (`DatabaseManager`, `RecentProjectRepository`, `RecipePresetRepository`), CSS-стили (`studio.css`), иконки окна, скрипт автономной упаковки `package.ps1`, документация | `persistence/*`, `styles/studio.css`, `package.ps1`, `README.md`, `docs/*` |

### Этап 4. Верификация и тестирование (Testing & QA)
- **Уровни тестирования:**
  1. **Модульные тесты (Unit Tests):**
     - [IdentifierValidatorTest.java](file:///d:/RecipeEditor%20Create-Fly/CreateFlyRecipeStudioFX/src/test/java/com/createfly/studio/validation/IdentifierValidatorTest.java) (4 теста): проверка regex для входных/выходных ресурсов, тегов `#`, `mod_id`, `recipe_id`.
     - [DatabasePersistenceTest.java](file:///d:/RecipeEditor%20Create-Fly/CreateFlyRecipeStudioFX/src/test/java/com/createfly/studio/persistence/DatabasePersistenceTest.java) (2 теста): CRUD-операции в SQLite, сидинг стандартных пресетов и пользовательские шаблоны.
  2. **Интеграционные тесты (Integration Tests):**
     - [StudioIntegrationTest.java](file:///d:/RecipeEditor%20Create-Fly/CreateFlyRecipeStudioFX/src/test/java/com/createfly/studio/StudioIntegrationTest.java) (8 тестов): компиляция всех 15 категорий рецептов, выбор стабильного Fabric Loader, сборка и инспекция `.jar` через `ZipFile`, атомарная запись/чтение `.cfproj.json`, детекция дубликатов и запрещённых тегов на выходе, проверка базового каталога и русских переводов, экспорт рецептов из `saved_recipes` при закрытых вкладках, конвертеры единиц и генератор ID.
- **Критерий прохождения:** `mvn test` завершается со статусом `BUILD SUCCESS`, 14/14 тестов пройдены, 0 ошибок, 0 пропусков.

### Этап 5. Сборка и развёртывание (Packaging & Release)
- **Инструмент:** `maven-jar-plugin` + `maven-dependency-plugin` + `jpackage` (JDK 21).
- **Процесс сборки ([package.ps1](file:///d:/RecipeEditor%20Create-Fly/CreateFlyRecipeStudioFX/package.ps1)):**
  1. Полная очистка, компиляция и прогон всех JUnit 5 тестов (`mvn clean package`).
  2. Копирование основного JAR и зависимостей (`target/libs/*.jar`) в `target/jpackage-input`.
  3. Генерация автономного Windows `app-image` с привязанной JRE и иконкой `icon.ico` в `dist/CreateFlyRecipeStudio/CreateFlyRecipeStudio.exe`.
- **Преимущество для эксплуатации:** конечный пользователь запускает `.exe` без необходимости устанавливать JDK или JavaFX вручную.

### Этап 6. Сопровождение и дальнейшее развитие (Maintenance & Evolution)
Рекомендуемые направления развития после защиты курсовой работы:
1. **Расширение поддержки модлоадеров:** добавление генерации метаданных NeoForge / Forge в `JarBuilderService`.
2. **Интеграционный тест UI:** добавление TestFX-сценариев для автоматизированной проверки нажатий и заполнения форм.
3. **Упаковщик установщика:** установка WiX Toolset для генерации `.msi`-установщика в дополнение к портативному `app-image` (`jpackage --type msi`).
4. **Импорт существующих датапаков/модов:** обратный парсер рецептов из готовых `.jar` в проект `.cfproj.json`.

---

## 3. Матрица ролей, стандартов и контроля качества

| Аспект | Принятый стандарт / инструмент |
|---|---|
| Язык и рантайм | Java 21 LTS (`--release 21`, кодировка UTF-8) |
| Система сборки | Apache Maven 3.9+ |
| Обработка JSON | Jackson Databind 2.18.2 |
| Локальная БД | SQLite через JDBC (`org.xerial:sqlite-jdbc`) с `PreparedStatement` |
| Тестирование | JUnit Jupiter 5.11.4 (`maven-surefire-plugin`) |
| Потоки UI | Асинхронный `CompletableFuture` + `Platform.runLater` для JavaFX Application Thread |
| Документация | Markdown + диаграммы Mermaid (`README.md`, `docs/SDD.md`, `docs/SDLC.md`) |
