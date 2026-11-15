package com.createfly.studio.viewmodel;

import com.createfly.studio.model.project.*;
import com.createfly.studio.model.recipe.RecipeCategory;
import com.createfly.studio.service.*;
import com.createfly.studio.validation.ProjectValidator;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.util.Duration;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class ProjectViewModel {
    public static final String ALL_RECIPES_TAB_ID = "__all_recipes__";
    private static final int MAX_HISTORY = 50;

    private final ProjectIoService projectIo;
    private final FabricMetaService fabricMeta;
    private final SettingsService settings;
    private final CatalogViewModel catalogVm;
    private final StatusViewModel statusVm;
    private final I18n i18n;

    private final ObjectProperty<ProjectFile> project = new SimpleObjectProperty<>();
    private final ObjectProperty<Path> currentPath = new SimpleObjectProperty<>();
    private final BooleanProperty dirty = new SimpleBooleanProperty(false);
    private final StringProperty activeTabId = new SimpleStringProperty(ALL_RECIPES_TAB_ID);
    private final StringProperty selectedRecipeId = new SimpleStringProperty(null);
    private final StringProperty theme = new SimpleStringProperty("dark");
    private final ObservableList<ValidationIssue> liveValidationIssues = FXCollections.observableArrayList();
    private final BooleanProperty issuesDrawerOpen = new SimpleBooleanProperty(false);

    private final BooleanProperty canUndo = new SimpleBooleanProperty(false);
    private final BooleanProperty canRedo = new SimpleBooleanProperty(false);
    private final Deque<ProjectFile> past = new ArrayDeque<>();
    private final Deque<ProjectFile> future = new ArrayDeque<>();

    private final PauseTransition validationDebouncer = new PauseTransition(Duration.millis(250));

    public ProjectViewModel(
            ProjectIoService projectIo,
            FabricMetaService fabricMeta,
            SettingsService settings,
            CatalogViewModel catalogVm,
            StatusViewModel statusVm,
            I18n i18n
    ) {
        this.projectIo = projectIo;
        this.fabricMeta = fabricMeta;
        this.settings = settings;
        this.catalogVm = catalogVm;
        this.statusVm = statusVm;
        this.i18n = i18n;
        this.theme.set(settings.getTheme());

        this.validationDebouncer.setOnFinished(e -> triggerValidation());
    }

    public void createNewProject() {
        ProjectFile empty = ProjectFile.createEmpty();
        past.clear();
        future.clear();
        updateHistoryFlags();
        project.set(empty);
        currentPath.set(null);
        dirty.set(false);
        activeTabId.set(ALL_RECIPES_TAB_ID);
        selectedRecipeId.set(null);
        liveValidationIssues.clear();
        onMinecraftVersionLoaded(empty.minecraftVersion());
    }

    public void loadProject(ProjectFile loaded, Path path) {
        List<RecipeEntry> saved = new ArrayList<>(loaded.savedRecipes());
        Set<String> seen = new HashSet<>();
        saved.forEach(r -> seen.add(r.id()));
        for (TabEntry tab : loaded.tabs()) {
            for (RecipeEntry r : tab.recipes()) {
                if (seen.add(r.id())) {
                    saved.add(r);
                }
            }
        }

        ProjectFile normalized = new ProjectFile(
                loaded.schemaVersion(),
                loaded.modMetadata(),
                loaded.minecraftVersion(),
                loaded.tabs(),
                saved
        );

        past.clear();
        future.clear();
        updateHistoryFlags();
        project.set(normalized);
        currentPath.set(path);
        dirty.set(false);
        activeTabId.set(!normalized.tabs().isEmpty() ? normalized.tabs().getFirst().id() : ALL_RECIPES_TAB_ID);
        selectedRecipeId.set(null);
        if (path != null) {
            settings.setLastProjectPath(path.toString());
        }
        triggerValidation();
        onMinecraftVersionLoaded(normalized.minecraftVersion());
    }

    public void saveToPath(Path path) {
        ProjectFile current = project.get();
        if (current == null || path == null) return;
        projectIo.writeProjectFileAtomic(path, current);
        currentPath.set(path);
        dirty.set(false);
        settings.setLastProjectPath(path.toString());
        statusVm.setStatus(i18n.tr("Проект сохранён: " + path.getFileName(), "Saved project: " + path.getFileName()),
                StatusViewModel.Severity.SUCCESS);
    }

    public void updateMetadata(ModMetadata newMeta) {
        mutateProject(p -> new ProjectFile(p.schemaVersion(), newMeta, p.minecraftVersion(), p.tabs(), p.savedRecipes()));
    }

    public void setMinecraftVersion(String version) {
        ProjectFile current = project.get();
        if (current == null || Objects.equals(current.minecraftVersion(), version)) return;
        mutateProject(p -> new ProjectFile(p.schemaVersion(), p.modMetadata(), version, p.tabs(), p.savedRecipes()));
        onMinecraftVersionLoaded(version);
    }

    public void addTab(String title, RecipeCategory category) {
        TabEntry newTab = new TabEntry(UUID.randomUUID().toString(), title, category.id(), List.of());
        mutateProject(p -> {
            List<TabEntry> tabs = new ArrayList<>(p.tabs());
            tabs.add(newTab);
            return new ProjectFile(p.schemaVersion(), p.modMetadata(), p.minecraftVersion(), tabs, p.savedRecipes());
        });
        activeTabId.set(newTab.id());
        selectedRecipeId.set(null);
    }

    public void closeTab(String tabId) {
        ProjectFile current = project.get();
        if (current == null) return;
        mutateProject(p -> {
            List<TabEntry> remaining = p.tabs().stream().filter(t -> !t.id().equals(tabId)).toList();
            return new ProjectFile(p.schemaVersion(), p.modMetadata(), p.minecraftVersion(), remaining, p.savedRecipes());
        });
        if (tabId.equals(activeTabId.get())) {
            ProjectFile updated = project.get();
            activeTabId.set(!updated.tabs().isEmpty() ? updated.tabs().getFirst().id() : ALL_RECIPES_TAB_ID);
            selectedRecipeId.set(null);
        }
    }

    public void addOrUpdateRecipe(String tabId, RecipeEntry entry) {
        mutateProject(p -> {
            List<TabEntry> updatedTabs = new ArrayList<>();
            for (TabEntry tab : p.tabs()) {
                if (!tab.id().equals(tabId)) {
                    updatedTabs.add(tab);
                    continue;
                }
                List<RecipeEntry> list = new ArrayList<>(tab.recipes());
                int idx = -1;
                for (int i = 0; i < list.size(); i++) {
                    if (list.get(i).id().equals(entry.id())) {
                        idx = i;
                        break;
                    }
                }
                if (idx >= 0) list.set(idx, entry);
                else list.add(entry);
                updatedTabs.add(new TabEntry(tab.id(), tab.title(), tab.category(), list));
            }

            List<RecipeEntry> saved = new ArrayList<>(p.savedRecipes());
            int savedIdx = -1;
            for (int i = 0; i < saved.size(); i++) {
                if (saved.get(i).id().equals(entry.id())) {
                    savedIdx = i;
                    break;
                }
            }
            if (savedIdx >= 0) saved.set(savedIdx, entry);
            else saved.add(entry);

            return new ProjectFile(p.schemaVersion(), p.modMetadata(), p.minecraftVersion(), updatedTabs, saved);
        });
    }

    public void deleteRecipe(String recipeId, String tabId) {
        mutateProject(p -> {
            List<TabEntry> updatedTabs = new ArrayList<>();
            for (TabEntry tab : p.tabs()) {
                if (tabId == null || tab.id().equals(tabId)) {
                    List<RecipeEntry> filtered = tab.recipes().stream()
                            .filter(r -> !r.id().equals(recipeId))
                            .toList();
                    updatedTabs.add(new TabEntry(tab.id(), tab.title(), tab.category(), filtered));
                } else {
                    updatedTabs.add(tab);
                }
            }
            List<RecipeEntry> saved = p.savedRecipes().stream()
                    .filter(r -> !r.id().equals(recipeId))
                    .toList();
            return new ProjectFile(p.schemaVersion(), p.modMetadata(), p.minecraftVersion(), updatedTabs, saved);
        });
        if (recipeId.equals(selectedRecipeId.get())) {
            selectedRecipeId.set(null);
        }
    }

    public void clearTab(String tabId) {
        mutateProject(p -> {
            List<TabEntry> updatedTabs = p.tabs().stream()
                    .map(t -> t.id().equals(tabId)
                            ? new TabEntry(t.id(), t.title(), t.category(), List.of())
                            : t)
                    .toList();
            return new ProjectFile(p.schemaVersion(), p.modMetadata(), p.minecraftVersion(), updatedTabs, p.savedRecipes());
        });
        selectedRecipeId.set(null);
    }

    public void openRecipeInEditor(String recipeId) {
        ProjectFile current = project.get();
        if (current == null) return;

        for (TabEntry tab : current.tabs()) {
            if (tab.recipes().stream().anyMatch(r -> r.id().equals(recipeId))) {
                activeTabId.set(tab.id());
                selectedRecipeId.set(recipeId);
                return;
            }
        }

        Optional<RecipeEntry> savedOpt = current.savedRecipes().stream()
                .filter(r -> r.id().equals(recipeId))
                .findFirst();
        if (savedOpt.isEmpty()) return;

        RecipeEntry entry = savedOpt.get();
        RecipeCategory cat = entry.data().category();

        Optional<TabEntry> matchingTab = current.tabs().stream()
                .filter(t -> t.category().equals(cat.id()))
                .findFirst();

        if (matchingTab.isPresent()) {
            TabEntry target = matchingTab.get();
            addOrUpdateRecipe(target.id(), entry);
            activeTabId.set(target.id());
            selectedRecipeId.set(recipeId);
        } else {
            String tabTitle = i18n.categoryName(cat);
            TabEntry newTab = new TabEntry(UUID.randomUUID().toString(), tabTitle, cat.id(), List.of(entry));
            mutateProject(p -> {
                List<TabEntry> tabs = new ArrayList<>(p.tabs());
                tabs.add(newTab);
                return new ProjectFile(p.schemaVersion(), p.modMetadata(), p.minecraftVersion(), tabs, p.savedRecipes());
            });
            activeTabId.set(newTab.id());
            selectedRecipeId.set(recipeId);
        }
    }

    public List<RecipeEntry> getAllSavedRecipes() {
        ProjectFile current = project.get();
        if (current == null) return List.of();
        Map<String, RecipeEntry> map = new LinkedHashMap<>();
        current.savedRecipes().forEach(r -> map.put(r.id(), r));
        for (TabEntry tab : current.tabs()) {
            tab.recipes().forEach(r -> map.put(r.id(), r));
        }
        return List.copyOf(map.values());
    }

    public TabEntry getActiveTab() {
        ProjectFile current = project.get();
        String id = activeTabId.get();
        if (current == null || id == null) return null;
        return current.tabs().stream().filter(t -> t.id().equals(id)).findFirst().orElse(null);
    }

    public void undo() {
        ProjectFile current = project.get();
        if (past.isEmpty() || current == null) return;
        future.addFirst(current);
        if (future.size() > MAX_HISTORY) future.removeLast();
        ProjectFile previous = past.removeLast();
        project.set(previous);
        dirty.set(true);
        updateHistoryFlags();
        scheduleValidation();
    }

    public void redo() {
        ProjectFile current = project.get();
        if (future.isEmpty() || current == null) return;
        past.addLast(current);
        if (past.size() > MAX_HISTORY) past.removeFirst();
        ProjectFile next = future.removeFirst();
        project.set(next);
        dirty.set(true);
        updateHistoryFlags();
        scheduleValidation();
    }

    public void triggerValidation() {
        ProjectFile current = project.get();
        if (current == null) {
            liveValidationIssues.clear();
            return;
        }
        ValidationReport report = ProjectValidator.validateProject(current);
        liveValidationIssues.setAll(report.issues());
    }

    public void setTheme(String newTheme) {
        String normalized = "light".equals(newTheme) ? "light" : "dark";
        theme.set(normalized);
        settings.setTheme(normalized);
    }

    public void toggleTheme() {
        setTheme("dark".equals(theme.get()) ? "light" : "dark");
    }

    public void refreshLoaderAndCatalog(boolean force) {
        ProjectFile current = project.get();
        if (current == null || current.minecraftVersion().isBlank()) return;
        String mc = current.minecraftVersion();
        statusVm.setLoaderStatus(statusVm.resolvedLoaderProperty().get(), true, null);
        CompletableFuture.supplyAsync(() -> fabricMeta.resolveFabricLoader(mc, force))
                .whenComplete((info, err) -> Platform.runLater(() -> {
                    if (err != null) {
                        statusVm.setLoaderStatus(null, false, err.getMessage());
                    } else {
                        statusVm.setLoaderStatus(info.loaderVersion(), false, null);
                    }
                }));
        catalogVm.loadCatalogAsync(mc, force);
    }

    private void onMinecraftVersionLoaded(String mcVersion) {
        if (mcVersion == null || mcVersion.isBlank()) return;
        statusVm.setLoaderStatus(null, true, null);
        CompletableFuture.supplyAsync(() -> fabricMeta.resolveFabricLoader(mcVersion, false))
                .whenComplete((info, err) -> Platform.runLater(() -> {
                    if (err != null) {
                        statusVm.setLoaderStatus(null, false, err.getMessage());
                    } else {
                        statusVm.setLoaderStatus(info.loaderVersion(), false, null);
                    }
                }));
        catalogVm.loadCatalogAsync(mcVersion, false);
    }

    private void mutateProject(java.util.function.UnaryOperator<ProjectFile> mutator) {
        ProjectFile current = project.get();
        if (current == null) return;
        past.addLast(current);
        if (past.size() > MAX_HISTORY) past.removeFirst();
        future.clear();
        project.set(mutator.apply(current));
        dirty.set(true);
        updateHistoryFlags();
        scheduleValidation();
    }

    private void scheduleValidation() {
        validationDebouncer.playFromStart();
    }

    private void updateHistoryFlags() {
        canUndo.set(!past.isEmpty());
        canRedo.set(!future.isEmpty());
    }

    public ObjectProperty<ProjectFile> projectProperty() { return project; }
    public ObjectProperty<Path> currentPathProperty() { return currentPath; }
    public BooleanProperty dirtyProperty() { return dirty; }
    public StringProperty activeTabIdProperty() { return activeTabId; }
    public StringProperty selectedRecipeIdProperty() { return selectedRecipeId; }
    public StringProperty themeProperty() { return theme; }
    public ObservableList<ValidationIssue> getLiveValidationIssues() { return liveValidationIssues; }
    public BooleanProperty issuesDrawerOpenProperty() { return issuesDrawerOpen; }
    public BooleanProperty canUndoProperty() { return canUndo; }
    public BooleanProperty canRedoProperty() { return canRedo; }
}
