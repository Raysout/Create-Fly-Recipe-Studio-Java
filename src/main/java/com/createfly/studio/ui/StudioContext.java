package com.createfly.studio.ui;

import com.createfly.studio.model.catalog.CatalogOverlay;
import com.createfly.studio.model.project.ProjectFile;
import com.createfly.studio.persistence.DatabaseManager;
import com.createfly.studio.persistence.RecentProjectRepository;
import com.createfly.studio.persistence.RecipePresetRepository;
import com.createfly.studio.service.*;
import com.createfly.studio.viewmodel.*;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

public class StudioContext {
    private final StudioState state;
    private final SettingsService settings;
    private final DatabaseManager databaseManager;
    private final RecentProjectRepository recentProjectRepo;
    private final RecipePresetRepository presetRepo;
    private final ProjectIoService projectIo;
    private final JarBuilderService jarBuilder;
    private final FabricMetaService fabricMeta;
    private final CatalogResolverService catalogResolver;
    private final IconResolverService iconResolver;
    private final I18n i18n;
    private final StatusViewModel statusVm;
    private final CatalogViewModel catalogVm;
    private final ProjectViewModel projectVm;

    public StudioContext() {
        this.state = new StudioState();
        this.settings = new SettingsService();
        this.databaseManager = new DatabaseManager();
        this.recentProjectRepo = new RecentProjectRepository(databaseManager);
        this.presetRepo = new RecipePresetRepository(databaseManager);
        this.projectIo = new ProjectIoService();
        this.jarBuilder = new JarBuilderService();
        this.fabricMeta = new FabricMetaService(state);
        this.catalogResolver = new CatalogResolverService(state);
        this.iconResolver = new IconResolverService(state);
        this.i18n = new I18n(settings);
        this.statusVm = new StatusViewModel();
        this.catalogVm = new CatalogViewModel(catalogResolver, iconResolver, i18n);
        this.projectVm = new ProjectViewModel(projectIo, fabricMeta, settings, catalogVm, statusVm, i18n);
    }

    public boolean openProjectFromPath(Path path) {
        try {
            ProjectFile loaded = projectIo.readProjectFile(path);
            projectVm.loadProject(loaded, path);
            recentProjectRepo.upsert(loaded, path);
            statusVm.setStatus(i18n.tr("Загружен проект: " + path.getFileName(), "Loaded project: " + path.getFileName()),
                    StatusViewModel.Severity.SUCCESS);
            return true;
        } catch (Exception ex) {
            statusVm.setStatus(i18n.tr("Ошибка открытия: " + ex.getMessage(), "Failed to open project: " + ex.getMessage()),
                    StatusViewModel.Severity.ERROR);
            return false;
        }
    }

    public boolean openProjectWithDialog(Window owner) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(i18n.tr("Открыть проект Create-Fly", "Open Create-Fly Project"));
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Create-Fly Project (*.cfproj.json)", "*.cfproj.json", "*.json"),
                new FileChooser.ExtensionFilter("All Files", "*.*")
        );
        File file = chooser.showOpenDialog(owner);
        if (file == null) return false;
        return openProjectFromPath(file.toPath());
    }

    public void saveProject(Window owner) {
        Path existing = projectVm.currentPathProperty().get();
        if (existing != null) {
            try {
                projectVm.saveToPath(existing);
                recentProjectRepo.upsert(projectVm.projectProperty().get(), existing);
            } catch (Exception ex) {
                statusVm.setStatus(i18n.tr("Ошибка сохранения: " + ex.getMessage(), "Save failed: " + ex.getMessage()),
                        StatusViewModel.Severity.ERROR);
            }
        } else {
            saveProjectAs(owner);
        }
    }

    public void saveProjectAs(Window owner) {
        ProjectFile current = projectVm.projectProperty().get();
        if (current == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle(i18n.tr("Сохранить проект как...", "Save Project As..."));
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Create-Fly Project (*.cfproj.json)", "*.cfproj.json")
        );
        String defaultName = current.modMetadata().modId().isBlank()
                ? "my_recipes.cfproj.json"
                : current.modMetadata().modId() + ".cfproj.json";
        chooser.setInitialFileName(defaultName);
        File file = chooser.showSaveDialog(owner);
        if (file == null) return;
        Path target = file.toPath();
        if (!target.getFileName().toString().endsWith(".cfproj.json")) {
            target = target.resolveSibling(target.getFileName() + ".cfproj.json");
        }
        try {
            projectVm.saveToPath(target);
            recentProjectRepo.upsert(projectVm.projectProperty().get(), target);
        } catch (Exception ex) {
            statusVm.setStatus(i18n.tr("Ошибка сохранения: " + ex.getMessage(), "Save failed: " + ex.getMessage()),
                    StatusViewModel.Severity.ERROR);
        }
    }

    public void importModJarsWithDialog(Window owner) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(i18n.tr("Импорт модов (.jar) в каталог", "Import Mod JARs into Catalog"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Minecraft Mod JAR (*.jar)", "*.jar"));
        List<File> files = chooser.showOpenMultipleDialog(owner);
        if (files == null || files.isEmpty()) return;

        List<Path> paths = files.stream().map(File::toPath).toList();
        statusVm.setStatus(i18n.tr("Сканирование модов...", "Scanning mod JARs..."), StatusViewModel.Severity.INFO);
        catalogVm.scanAndMergeModJarsAsync(paths).whenComplete((CatalogOverlay overlay, Throwable err) ->
                javafx.application.Platform.runLater(() -> {
                    if (err != null) {
                        statusVm.setStatus(i18n.tr("Ошибка сканирования JAR: " + err.getMessage(),
                                "JAR scan failed: " + err.getMessage()), StatusViewModel.Severity.ERROR);
                    } else {
                        statusVm.setStatus(i18n.tr(
                                "Импортировано предметов: " + overlay.items().size() + ", тегов: " + overlay.itemTags().size(),
                                "Imported " + overlay.items().size() + " items and " + overlay.itemTags().size() + " tags"
                        ), StatusViewModel.Severity.SUCCESS);
                    }
                })
        );
    }

    public StudioState getState() { return state; }
    public SettingsService getSettings() { return settings; }
    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public RecentProjectRepository getRecentProjectRepo() { return recentProjectRepo; }
    public RecipePresetRepository getPresetRepo() { return presetRepo; }
    public ProjectIoService getProjectIo() { return projectIo; }
    public JarBuilderService getJarBuilder() { return jarBuilder; }
    public FabricMetaService getFabricMeta() { return fabricMeta; }
    public I18n getI18n() { return i18n; }
    public StatusViewModel getStatusVm() { return statusVm; }
    public CatalogViewModel getCatalogVm() { return catalogVm; }
    public ProjectViewModel getProjectVm() { return projectVm; }
}
