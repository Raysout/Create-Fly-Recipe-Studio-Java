# Create-Fly Recipe Studio (Java + JavaFX)

<div align="center">

### Visual Recipe IDE & Fabric `.jar` Mod Compiler for **Create-Fly**

[![Java](https://img.shields.io/badge/Java-21%20LTS-ED8B00?style=flat&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![JavaFX](https://img.shields.io/badge/JavaFX-21-4285F4?style=flat&logo=java&logoColor=white)](https://openjfx.io/)
[![Maven](https://img.shields.io/badge/Maven-3.9+-C71A36?style=flat&logo=apachemaven&logoColor=white)](https://maven.apache.org/)
[![SQLite](https://img.shields.io/badge/SQLite-JDBC-003B57?style=flat&logo=sqlite&logoColor=white)](https://www.sqlite.org/)
[![JUnit 5](https://img.shields.io/badge/Tests-14%20Passed-2EA44F?style=flat&logo=junit5&logoColor=white)](https://junit.org/junit5/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

*Desktop recipe editor, real-time validator, SQLite preset manager, and direct Fabric `.jar` compiler built with Java 21, JavaFX 21, AtlantaFX, Jackson, and SQLite.*

[English](#english) | [Русский](#русский)

</div>

---

## English

### Overview

**Create-Fly Recipe Studio (JavaFX)** is a standalone desktop IDE for designing, validating, and compiling custom recipes for the **[Create-Fly](https://github.com/ZurrTum/Create-Fly)** Minecraft Fabric mod.

Instead of hand-authoring error-prone Minecraft 1.21+ datapack JSON files, you can visually build recipes across all **15 Create-Fly categories**, inspect input conflicts in real time, reuse saved SQLite recipe templates, and export a ready-to-play Fabric mod `.jar` directly into your `mods/` folder.

### Key Features

- **All 15 Create-Fly Recipe Categories:**
  - **Processing:** Pressing, Crushing, Sawing (`create:cutting`), Splashing, Haunting, Sandpaper Polishing.
  - **Basin & Heating:** Mixing and Compacting (*None*, *Heated*, *Superheated*).
  - **Item Manipulation:** Deploying (with `keep_held_item`) and Item Application.
  - **Fluid Handling:** Filling and Draining (`create:emptying`) with Fabric droplet math ($1\text{ mB} = 81\text{ droplets}$, $1\text{ Bucket} = 81\,000\text{ droplets}$).
  - **Crafting & Assembly:**
    - **Mechanical Crafting:** Interactive configurable grid up to `9x9` with key character mapping and `accept_mirrored`.
    - **Sequenced Assembly:** Multi-step production line (`Deploying`, `Pressing`, `Cutting`, `Filling`) with loops, transitional items, and scrap/junk pools.
    - **Bulk Processing:** Bulk Blasting, Bulk Smoking, and Bulk Smelting.
- **MVVM Architecture & 50-Step Undo/Redo:**
  - Immutable Java 21 `record` and `sealed interface` domain models with `Ctrl+Z` / `Ctrl+Y` snapshot history.
  - Multi-tab workspace + **All Recipes** master tab (saved recipes are preserved even when category tabs are closed).
- **Real-Time Validation & Collision Detection:**
  - Regex validation of Minecraft identifiers, tags (`#` disallowed on outputs), counts, chances, and duplicate `(category, recipe_id)` pairs.
  - Input-signature collision warnings and click-to-jump **Issues & Conflicts** drawer.
- **Catalog, Icons & Mod `.jar` Scanning:**
  - 5-step versioned catalog resolver (`misode/mcmeta` + bundled vanilla & Create-Fly baseline + Russian/English localization).
  - Import external Fabric mod `.jar` files to index custom items, tags, and textures.
  - Async PNG icon loading with disk caching and animated sprite-sheet cropping.
- **SQLite Persistence & Direct `.jar` Compilation:**
  - Embedded SQLite database (`~/.create-fly-recipe-studio/studio.db`) storing recent projects history and reusable recipe presets.
  - Atomic project saving (`.cfproj.json`, `schema_version = 1`) and direct Fabric `.jar` compilation with live `meta.fabricmc.net` loader version resolution.
- **Bilingual UI & Themes:**
  - Instant `RU` / `EN` language switch and AtlantaFX `PrimerDark` / `PrimerLight` themes.

### Tech Stack

| Layer | Technology |
|---|---|
| Language & Runtime | Java 21 LTS (`record`, `sealed interface`, pattern matching `switch`) |
| UI & Styling | JavaFX 21 + AtlantaFX (`PrimerDark` / `PrimerLight`) + custom CSS |
| JSON Serialization | Jackson Databind 2.18 |
| Embedded Database | SQLite via `sqlite-jdbc` (JDBC + Repository/DAO) |
| Testing | JUnit 5 (14 unit & integration tests) |
| Packaging | Maven + JDK `jpackage` (standalone Windows `.exe` app-image) |

### Project Structure

```text
src/main/java/com/createfly/studio/
├── compiler/       # JSON recipe compiler for all 15 Create-Fly / Vanilla formats
├── model/          # Immutable records & sealed RecipeData / SequencedAssemblyStep
├── persistence/    # SQLite DatabaseManager, RecentProjectRepository, RecipePresetRepository
├── service/        # ProjectIoService, JarBuilderService, CatalogResolverService, IconResolverService, FabricMetaService
├── ui/             # MainWindow, StatusBar, IssueConflictDrawer, modals, ResourceIdField, 7 recipe forms
├── util/           # Measurements, RecipeIdGenerator, RecipeDefaults, RecipeCompatibility
├── validation/     # IdentifierValidator, ProjectValidator (with input collision detection)
└── viewmodel/      # ProjectViewModel (Undo/Redo, debounced validation), CatalogViewModel, StatusViewModel, I18n
```

### Documentation

- [Software Design Description (SDD)](docs/SDD.md)
- [Software Development Life Cycle (SDLC)](docs/SDLC.md)

### Quick Start

#### Prerequisites
- **JDK 21+** (with JavaFX dependencies resolved automatically via Maven)
- **Apache Maven 3.9+**

#### Run Tests
```bash
mvn test
```

#### Run Desktop Application
```bash
mvn javafx:run
```
Or run `com.createfly.studio.Launcher` directly from IntelliJ IDEA.

#### Build Standalone Windows App (`jpackage`)
```powershell
.\package.ps1
```
Generates a self-contained Windows bundle with embedded JRE at `dist/CreateFlyRecipeStudio/CreateFlyRecipeStudio.exe`.

---

## Русский

### Описание

**Create-Fly Recipe Studio (Java + JavaFX)** — настольная среда разработки (IDE) для визуального создания, валидации, хранения шаблонов и сборки `.jar`-модов рецептов для Minecraft-мода **[Create-Fly](https://github.com/ZurrTum/Create-Fly)** (Fabric).

Приложение избавляет от ручного написания JSON-файлов датапаков (формат Minecraft 1.21+), проверяет корректность идентификаторов и коллизии входов в реальном времени, сохраняет историю проектов и шаблоны рецептов в **SQLite**, а также собирает готовый Fabric-мод `.jar` в один клик.

### Основные возможности

- **Все 15 категорий рецептов Create-Fly:** прессование, дробление, распил (`create:cutting`), промывка, призрачное копчение, полировка наждачкой, смешивание и прессование в чаше (с нагревом), деплойер, применение предмета, наполнение и слив жидкостей (включая расчёт капель Fabric: $1\text{ mB} = 81\text{ droplets}$), механический верстак до `9x9`, последовательная сборка (`Sequenced Assembly`) и массовая обработка веером.
- **Архитектура MVVM и Undo/Redo (50 шагов):** иммутабельные модели на `record` и `sealed interface`, горячие клавиши `Ctrl+Z` / `Ctrl+Y`, `Ctrl+S` / `Ctrl+Shift+S`.
- **Живая валидация и детекция коллизий:** проверка всех правил, запрет тегов `#` на выходах, обнаружение пересекающихся входных ингредиентов и панель быстрого перехода к ошибкам.
- **Каталог предметов, иконки и импорт `.jar`:** встроенный базовый каталог ванили + Create-Fly (с русскими названиями), загрузка актуальных версий с `misode/mcmeta`, импорт сторонних модов `.jar` и асинхронное кэширование PNG-иконок.
- **База данных SQLite:** таблица недавних проектов (`recent_projects`) и библиотека шаблонов рецептов (`recipe_presets`).
- **Прямая компиляция в `.jar`:** генерация `fabric.mod.json` (с получением стабильной версии Fabric Loader через `meta.fabricmc.net`) и рецептов по пути `data/<mod_id>/recipe/<category>/<id>.json`.
- **Локализация и темы:** переключение языка `RU` / `EN` и тем AtlantaFX (`PrimerDark` / `PrimerLight`).

### Документация

- [Описание архитектуры и проектирования — SDD (RU)](docs/SDD.md)
- [Жизненный цикл разработки — SDLC (RU)](docs/SDLC.md)

### Быстрый старт

```bash
# Клонировать репозиторий
git clone https://github.com/Raysout/Create-Fly-Recipe-Studio-Java.git
cd Create-Fly-Recipe-Studio-Java

# Запустить автотесты (JUnit 5 — 14 тестов)
mvn test

# Запустить приложение
mvn javafx:run
```

Для сборки автономного Windows `.exe` со встроенной JRE через `jpackage`:
```powershell
.\package.ps1
```

### Keyboard Shortcuts / Горячие клавиши

| Shortcut | Action / Действие |
|---|---|
| `Ctrl + S` | Save Project / Сохранить проект (`.cfproj.json`) |
| `Ctrl + Shift + S` | Save Project As... / Сохранить как... |
| `Ctrl + Z` | Undo / Отменить (до 50 шагов) |
| `Ctrl + Y` / `Ctrl + Shift + Z` | Redo / Повторить |

---

## License

This project is licensed under the MIT License.
