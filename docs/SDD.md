# Software Design Description (SDD)
## Create-Fly Recipe Studio (Java 21 + JavaFX 21)

---

## 1. Введение

### 1.1. Назначение документа
Настоящий документ (Software Design Description, **SDD**) описывает архитектуру, структуру модулей, модели данных, алгоритмы валидации, компиляции и сборки артефактов, а также проектирование пользовательского интерфейса настольного приложения **Create-Fly Recipe Studio** на платформе **Java 21 + JavaFX 21**.

### 1.2. Назначение системы
**Create-Fly Recipe Studio** — кроссплатформенная настольная среда визуального проектирования, проверки целостности и компиляции декларативных рецептов для модификации **Create-Fly** (экосистема Minecraft / Fabric). Система исключает необходимость ручного написания JSON-файлов рецептов и формирует готовый к запуску архив мода `.jar`.

### 1.3. Область применения и ограничения
- **Целевая платформа:** JVM (Java 21 LTS), ОС Windows (автономный дистрибутив через `jpackage`) и любые ОС с поддержкой JavaFX 21.
- **Поддерживаемые версии Minecraft:** `1.21.8`, `1.21.11`, `26.1.2`, `26.2`, `26.3` (плюс произвольный ввод версии).
- **Формат проекта:** JSON-схема `.cfproj.json` (`schema_version = 1`), совместимая с исходной версией на Tauri/Rust.
- **Локальное хранилище:** встраиваемая СУБД SQLite (`~/.create-fly-recipe-studio/studio.db`) и файловый кэш (`~/.create-fly-recipe-studio/cache/`).

---

## 2. Архитектура системы

### 2.1. Архитектурный стиль
Система построена по многослойной архитектуре **MVVM (Model–View–ViewModel)** с выделенным сервисным слоем и слоем доступа к данным (**Repository / DAO**):

```mermaid
flowchart TD
    UI["UI Layer (JavaFX Views, Dialogs, Custom Controls)"] --> VM["ViewModel Layer (ProjectViewModel, CatalogViewModel, StatusViewModel, I18n)"]
    VM --> Services["Service Layer (Compiler, Validator, JarBuilder, CatalogResolver, IconResolver, FabricMeta, ProjectIo)"]
    VM --> Persistence["Persistence Layer (DatabaseManager, RecentProjectRepository, RecipePresetRepository)"]
    Services --> Model["Domain Model (ProjectFile, RecipeData sealed hierarchy, ItemCatalog)"]
    Persistence --> SQLite[("SQLite studio.db")]
    Services --> FS[("File System: .cfproj.json, .jar, Disk Cache")]
    Services --> Net["External APIs: meta.fabricmc.net, raw.githubusercontent.com"]
```

### 2.2. Применяемые шаблоны проектирования (Design Patterns)
| Паттерн | Где применён | Назначение |
|---|---|---|
| **MVVM** | `ui/*` ↔ `viewmodel/*` ↔ `model/*` | Отделение декларативного/императивного UI JavaFX от состояния и бизнес-логики |
| **Algebraic Data Types (`sealed` + `record`)** | `RecipeData`, `SequencedAssemblyStep` | Типобезопасное представление 15 категорий рецептов и 4 типов шагов сборки с исчерпывающим `switch` |
| **Memento (Снимок состояния)** | `ProjectViewModel` (`past` / `future` `ArrayDeque<ProjectFile>`) | Механизм Undo/Redo до 50 шагов поверх иммутабельных `record`-моделей без глубокого клонирования |
| **Strategy / Router** | `RecipeCompiler`, `ProjectValidator`, `RecipeFormRouter` | Единая точка маршрутизации компиляции, валидации и построения UI-формы по конкретному варианту `RecipeData` |
| **Repository (DAO)** | `RecentProjectRepository`, `RecipePresetRepository` | Изоляция SQL-запросов JDBC к SQLite от остального приложения |
| **Dependency Container** | `StudioContext` | Централизованная сборка и передача сервисов и ViewModel в UI-компоненты |

### 2.3. Структура пакетов (`com.createfly.studio`)
| Пакет | Состав | Ответственность |
|---|---|---|
| `com.createfly.studio` | `Launcher`, `CreateFlyStudioApp` | Точка входа JVM и инициализация JavaFX `Stage` |
| `...model.project` | `ProjectFile`, `ModMetadata`, `TabEntry`, `RecipeEntry`, `ValidationIssue`, `ValidationReport`, `LastProjectInfo`, `SaveResult`, `ExportResult` | Модели файла проекта, вкладок и результатов операций |
| `...model.recipe` | `RecipeCategory`, `RecipeData`, `BasinRecipeData`, `ProcessingRecipeData`, `DeployingRecipeData`, `FluidHandlingRecipeData`, `MechanicalCraftingRecipeData`, `SequencedAssemblyRecipeData`, `SequencedAssemblyStep`, `BulkProcessingRecipeData`, DTO ингредиентов/результатов | Иерархия всех 15 категорий рецептов |
| `...model.catalog` | `ItemCatalog`, `CatalogItem`, `CatalogTag`, `CatalogSource`, `CatalogOverlay` | Каталог предметов, жидкостей, тегов и оверлеев модов |
| `...model.fabric` | `FabricLoaderInfo` | DTO для ответов `meta.fabricmc.net` |
| `...validation` | `IdentifierValidator`, `ProjectValidator` | Проверка идентификаторов, ограничений категорий и поиск коллизий |
| `...compiler` | `RecipeCompiler` | Генерация JSON-файлов рецептов формата Create-Fly / Minecraft 1.21+ |
| `...persistence` | `DatabaseManager`, `RecentProjectRepository`, `RecipePresetRepository` | Схема и доступ к SQLite |
| `...service` | `StudioState`, `JsonMapper`, `ProjectIoService`, `JarBuilderService`, `FabricMetaService`, `CatalogResolverService`, `IconResolverService`, `SettingsService` | Файловый I/O, сборка `.jar`, HTTP-интеграции, кэш |
| `...viewmodel` | `ProjectViewModel`, `CatalogViewModel`, `StatusViewModel`, `I18n` | Реактивное состояние, Undo/Redo, отложенная валидация, RU/EN-локализация |
| `...util` | `Measurements`, `RecipeDefaults`, `RecipeIdGenerator`, `RecipeCompatibility` | Конвертация единиц (`ticks`/`seconds`, `mB`/`droplets`), генерация ID |
| `...ui.*` | `StudioContext`, `layout/*`, `modals/*`, `inputs/*`, `recipes/*` | Графический интерфейс JavaFX |

---

## 3. Проектирование данных

### 3.1. Доменная модель рецептов
15 категорий `RecipeCategory` отображаются на 7 специализированных иммутабельных структур (`RecipeData`):
1. `BasinRecipeData` → `mixing`, `compacting` (до 9 предметных и 2 жидких входов, нагрев `none | heated | superheated`).
2. `ProcessingRecipeData` → `crushing`, `pressing`, `sawing`, `sandpaper_polishing`, `splashing`, `haunting`.
3. `DeployingRecipeData` → `deploying`, `item_application` (флаг `keep_held_item`).
4. `FluidHandlingRecipeData` → `filling`, `draining` (расчёт капель Fabric: $1\text{ mB} = 81\text{ droplets}$, $1\text{ ведро} = 81\,000\text{ droplets}$).
5. `MechanicalCraftingRecipeData` → `mechanical_crafting` (матрица паттерна до $9 \times 9$, карта символов `key`, флаг `accept_mirrored`).
6. `SequencedAssemblyRecipeData` → `sequenced_assembly` (промежуточный предмет `transitional_item`, число циклов `loops`, список шагов `SequencedAssemblyStep`: `DeployingStep`, `PressingStep`, `CuttingStep`, `FillingStep`, пул брака `junks`).
7. `BulkProcessingRecipeData` → `bulk_processing` (режимы `bulk_blasting`, `bulk_smoking`, `bulk_smelting`, время и опыт).

Полиморфная десериализация реализована в `RecipeData.RecipeDataDeserializer` по дискриминатору `"category"` без дублирования классов.

### 3.2. Схема базы данных SQLite (`studio.db`)

```mermaid
erDiagram
    recent_projects {
        TEXT path PK
        TEXT mod_name
        TEXT minecraft_version
        INTEGER recipe_count
        TEXT last_opened_at
    }
    recipe_presets {
        INTEGER id PK
        TEXT name
        TEXT category
        TEXT recipe_json
        TEXT created_at
    }
```

- `recent_projects` — хранит историю открытых/сохранённых проектов `.cfproj.json` с метаданными для быстрого запуска в `StartupDialog`.
- `recipe_presets` — хранит переиспользуемые шаблоны рецептов в JSON-представлении, при первом запуске автоматически заполняется 4 базовыми шаблонами Create-Fly (`seedDefaultsIfEmpty()`).

### 3.3. Настройки и дисковый кэш
- `SettingsService` (`java.util.prefs.Preferences`): хранит последний открытый путь, выбранный язык (`ru`/`en`) и тему (`dark`/`light`).
- Дисковый кэш в `~/.create-fly-recipe-studio/cache/`:
  - `catalogs/<mc_version>.json` — кэш каталога предметов/жидкостей/тегов;
  - `icons/<mc_version>/<kind>/<namespace>/<path>.png` — кэш текстур с автоматической обрезкой вертикальных анимированных спрайт-листов (`height > width`) до верхнего кадра `width x width`.

---

## 4. Детальное проектирование ключевых подсистем

### 4.1. Валидация и поиск коллизий (`IdentifierValidator`, `ProjectValidator`)
1. **Проверка идентификаторов:**
   - Входы: `^#?[a-z0-9_.-]+:[a-z0-9_./-]+$` (допускаются теги `#`);
   - Выходы: `^[a-z0-9_.-]+:[a-z0-9_./-]+$` (теги `#` запрещены);
   - `mod_id` (Fabric): `^[a-z][a-z0-9_-]{1,63}$`;
   - `recipe_id`: `^[a-z0-9_./-]+$`.
2. **Обнаружение конфликтов:**
   - Проверка уникальности пары `(category, recipe_id)` по всем вкладкам `tabs` и списку `saved_recipes`.
   - Детекция коллизий входов через каноническую сигнатуру `extractInputSignature(RecipeData)` (с сортировкой ингредиентов для `mixing`/`compacting`).
3. **Фоновая отложенная проверка:** `ProjectViewModel` запускает `PauseTransition(250 ms)` после каждой мутации проекта, обновляя `ObservableList<ValidationIssue>` для `StatusBar` и `IssueConflictDrawer`.

### 4.2. Компиляция рецептов и сборка `.jar` (`RecipeCompiler`, `JarBuilderService`)

```mermaid
sequenceDiagram
    actor User
    participant Dialog as ExportJarDialog
    participant Val as ProjectValidator
    participant Comp as RecipeCompiler
    participant Jar as JarBuilderService
    participant FS as FileSystem (.tmp -> .jar)

    User->>Dialog: Нажимает "Собрать .JAR мод"
    Dialog->>Val: validateProject(project)
    Val-->>Dialog: ValidationReport(valid=true)
    Dialog->>Jar: buildModJar(project, outputPath, loaderVersion)
    Jar->>FS: Создание .tmp через ZipOutputStream
    Jar->>FS: Запись fabric.mod.json
    loop Для каждого уникального рецепта (tabs + saved_recipes)
        Jar->>Comp: compileRecipeJson(recipe.data)
        Comp-->>Jar: ObjectNode (JSON Create-Fly / Vanilla)
        Jar->>FS: Запись data/<mod_id>/recipe/<category>/<id>.json
    end
    Jar->>FS: Атомарное перемещение .tmp -> .jar
    Jar-->>Dialog: ExportResult(jarPath, recipeCount)
```

Ключевые правила маппинга в `RecipeCompiler`:
- `sawing` → `"type": "create:cutting"`;
- `draining` → `"type": "create:emptying"`;
- `bulk_processing` → `"minecraft:blasting" | "minecraft:smoking" | "minecraft:smelting"`;
- в `mixing`/`compacting` предметные ингредиенты с `count > 1` разворачиваются в массиве `"ingredients"`;
- в `sequenced_assembly` этапы используют плейсхолдеры `"$ingredient"` и `"$result"`.

### 4.3. Разрешение каталога, иконок и Fabric Loader
- **FabricMetaService:** запрос к `https://meta.fabricmc.net/v2/versions/loader/{mc_version}` (поиск первого элемента со `stable == true`), при недоступности — fallback на глобальный эндпоинт `/v2/versions/loader`. Результаты кэшируются в `StudioState.loaderCache`.
- **CatalogResolverService (5-шаговый пайплайн):**
  1. Кэш в памяти (`StudioState.catalogCache`);
  2. Дисковый кэш `catalogs/{mc_version}.json`;
  3. Параллельная загрузка 6 JSON из `misode/mcmeta` (`CompletableFuture.allOf`);
  4. Слияние со встроенным базовым каталогом (`Items.txt`, `Blocks.txt`, `create_fly_base_catalog.json`, `ru_ru.json`) или fallback на baseline при отсутствии сети;
  5. Атомарная запись в дисковый кэш + сканирование внешних `.jar`-модов (`scanModJars`) с извлечением `fabric.mod.json`, моделей, текстур, тегов и `en_us.json`.
- **IconResolverService:** negative-кэш отсутствующих иконок → дисковый кэш → зарегистрированные `.jar`-моды → GitHub `ZurrTum/Create-Fly` → `misode/mcmeta`, асинхронно вне JavaFX Application Thread.

---

## 5. Проектирование пользовательского интерфейса (UI)
- **Главное окно (`MainWindow`):** `BorderPane` с верхней панелью действий и полосой вкладок (постоянная мастер-вкладка «Все рецепты» + закрываемые вкладки категорий), центральной областью `TabWorkspace` / `AllRecipesWorkspace`, выдвижной правой панелью ошибок `IssueConflictDrawer` и нижней строкой состояния `StatusBar`.
- **Горячие клавиши:** `Ctrl+S`, `Ctrl+Shift+S`, `Ctrl+Z`, `Ctrl+Y`, `Ctrl+Shift+Z`.
- **Темы и локализация:** AtlantaFX `PrimerDark` / `PrimerLight` + [studio.css](file:///d:/RecipeEditor%20Create-Fly/CreateFlyRecipeStudioFX/src/main/resources/styles/studio.css); мгновенное переключение `RU` / `EN`.
- **Интеллектуальное поле ввода (`ResourceIdField`):** `Popup` с `ListView`, мгновенной фильтрацией по ID, английскому и русскому названию, отображением иконок через `ItemIconView` и цветовой индикацией ошибок.

---

## 6. Обработка ошибок и многопоточность
- **Исключения:** иерархия `StudioException` с перечислением `Kind` (`IO`, `INVALID_PROJECT_SCHEMA`, `NETWORK`, `VALIDATION_FAILED`, `JAR_BUILD`).
- **Атомарность записи:** сохранение `.cfproj.json`, дискового кэша и экспорт `.jar` выполняются во временный файл `.tmp` с последующим `Files.move(..., ATOMIC_MOVE, REPLACE_EXISTING)`.
- **Потокобезопасность UI:** сетевые запросы, сканирование ZIP и декодирование PNG выполняются в `CompletableFuture.supplyAsync(...)`, а обновление компонентов JavaFX — строго через `Platform.runLater(...)`.
