package com.createfly.studio.ui.layout;

import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import com.createfly.studio.model.project.ProjectFile;
import com.createfly.studio.model.project.TabEntry;
import com.createfly.studio.ui.StudioContext;
import com.createfly.studio.ui.modals.AddTabDialog;
import com.createfly.studio.ui.modals.ExportJarDialog;
import com.createfly.studio.ui.modals.StartupDialog;
import com.createfly.studio.ui.recipes.AllRecipesWorkspace;
import com.createfly.studio.ui.recipes.TabWorkspace;
import com.createfly.studio.viewmodel.I18n;
import com.createfly.studio.viewmodel.ProjectViewModel;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.*;
import javafx.stage.Window;

public class MainWindow extends BorderPane {
    private final StudioContext ctx;
    private final HBox tabStrip = new HBox(4);
    private final StackPane workspaceHost = new StackPane();

    private final Button startBtn = new Button();
    private final Button openBtn = new Button();
    private final Button saveBtn = new Button();
    private final Button saveAsBtn = new Button();
    private final Button undoBtn = new Button();
    private final Button redoBtn = new Button();
    private final Button importModBtn = new Button();
    private final Button themeBtn = new Button();
    private final Button langBtn = new Button();
    private final Button exportBtn = new Button();
    private final Label projectTitleLbl = new Label();

    public MainWindow(StudioContext ctx) {
        this.ctx = ctx;

        VBox topArea = new VBox(buildTopBar(), buildTabBar());
        setTop(topArea);
        setCenter(workspaceHost);
        setRight(new IssueConflictDrawer(ctx));
        setBottom(new StatusBar(ctx));

        wireListeners();
        applyTheme();
        refreshLocalizedLabels();
        rebuildTabsAndWorkspace();
    }

    public void installShortcuts(Scene scene) {
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN),
                () -> ctx.saveProject(getWindow())
        );
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.S, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_DOWN),
                () -> ctx.saveProjectAs(getWindow())
        );
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.Z, KeyCombination.CONTROL_DOWN),
                () -> ctx.getProjectVm().undo()
        );
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.Y, KeyCombination.CONTROL_DOWN),
                () -> ctx.getProjectVm().redo()
        );
        scene.getAccelerators().put(
                new KeyCodeCombination(KeyCode.Z, KeyCombination.CONTROL_DOWN, KeyCombination.SHIFT_DOWN),
                () -> ctx.getProjectVm().redo()
        );
    }

    private HBox buildTopBar() {
        ProjectViewModel pvm = ctx.getProjectVm();

        projectTitleLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        startBtn.setOnAction(e -> StartupDialog.show(getWindow(), ctx));
        openBtn.setOnAction(e -> ctx.openProjectWithDialog(getWindow()));
        saveBtn.setOnAction(e -> ctx.saveProject(getWindow()));
        saveAsBtn.setOnAction(e -> ctx.saveProjectAs(getWindow()));

        undoBtn.disableProperty().bind(pvm.canUndoProperty().not());
        undoBtn.setOnAction(e -> pvm.undo());
        redoBtn.disableProperty().bind(pvm.canRedoProperty().not());
        redoBtn.setOnAction(e -> pvm.redo());

        importModBtn.setOnAction(e -> ctx.importModJarsWithDialog(getWindow()));
        themeBtn.setOnAction(e -> pvm.toggleTheme());
        langBtn.setOnAction(e -> ctx.getI18n().toggleLanguage());

        exportBtn.getStyleClass().add("accent");
        exportBtn.setOnAction(e -> ExportJarDialog.show(getWindow(), ctx));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar = new HBox(6,
                projectTitleLbl,
                new Separator(javafx.geometry.Orientation.VERTICAL),
                startBtn, openBtn, saveBtn, saveAsBtn,
                new Separator(javafx.geometry.Orientation.VERTICAL),
                undoBtn, redoBtn,
                new Separator(javafx.geometry.Orientation.VERTICAL),
                importModBtn,
                spacer,
                themeBtn, langBtn, exportBtn
        );
        bar.setPadding(new Insets(8, 12, 8, 12));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle("-fx-border-color: rgba(128,128,128,0.28); -fx-border-width: 0 0 1 0;");
        return bar;
    }

    private HBox buildTabBar() {
        tabStrip.setAlignment(Pos.CENTER_LEFT);
        ScrollPane scroller = new ScrollPane(tabStrip);
        scroller.setFitToHeight(true);
        scroller.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroller.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroller.setStyle("-fx-background-color: transparent; -fx-border-width: 0;");
        HBox.setHgrow(scroller, Priority.ALWAYS);

        Button addTabBtn = new Button("+");
        addTabBtn.setTooltip(new Tooltip(ctx.getI18n().tr("Добавить вкладку", "Add Tab")));
        addTabBtn.setOnAction(e -> AddTabDialog.show(getWindow(), ctx));

        HBox bar = new HBox(8, scroller, addTabBtn);
        bar.setPadding(new Insets(6, 12, 6, 12));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle("-fx-border-color: rgba(128,128,128,0.28); -fx-border-width: 0 0 1 0;");
        return bar;
    }

    private void wireListeners() {
        ProjectViewModel pvm = ctx.getProjectVm();
        pvm.projectProperty().addListener((o, a, b) -> {
            refreshLocalizedLabels();
            rebuildTabsAndWorkspace();
        });
        pvm.dirtyProperty().addListener((o, a, b) -> refreshLocalizedLabels());
        pvm.currentPathProperty().addListener((o, a, b) -> refreshLocalizedLabels());
        pvm.activeTabIdProperty().addListener((o, a, b) -> rebuildTabsAndWorkspace());
        pvm.themeProperty().addListener((o, a, b) -> {
            applyTheme();
            refreshLocalizedLabels();
        });
        ctx.getI18n().languageProperty().addListener((o, a, b) -> {
            refreshLocalizedLabels();
            rebuildTabsAndWorkspace();
        });
    }

    private void applyTheme() {
        String theme = ctx.getProjectVm().themeProperty().get();
        if ("light".equals(theme)) {
            Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        } else {
            Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
        }
    }

    private void refreshLocalizedLabels() {
        I18n i18n = ctx.getI18n();
        ProjectViewModel pvm = ctx.getProjectVm();
        ProjectFile proj = pvm.projectProperty().get();

        String name = (proj == null || proj.modMetadata().name().isBlank())
                ? i18n.tr("Без названия", "Untitled Project")
                : proj.modMetadata().name();
        String dirtyMark = pvm.dirtyProperty().get() ? " *" : "";
        projectTitleLbl.setText("Create-Fly Studio — " + name + dirtyMark);

        startBtn.setText(i18n.tr("Старт", "Start"));
        openBtn.setText(i18n.tr("Открыть", "Open"));
        saveBtn.setText(i18n.tr("Сохранить", "Save"));
        saveAsBtn.setText(i18n.tr("Сохр. как", "Save As"));
        undoBtn.setText("↶");
        undoBtn.setTooltip(new Tooltip(i18n.tr("Отменить (Ctrl+Z)", "Undo (Ctrl+Z)")));
        redoBtn.setText("↷");
        redoBtn.setTooltip(new Tooltip(i18n.tr("Повторить (Ctrl+Y)", "Redo (Ctrl+Y)")));
        importModBtn.setText(i18n.tr("+ Мод (.jar)", "+ Mod (.jar)"));
        themeBtn.setText("dark".equals(pvm.themeProperty().get()) ? "☀" : "🌙");
        langBtn.setText(i18n.isRu() ? "EN" : "RU");
        exportBtn.setText(i18n.tr("Экспорт .JAR", "Export .JAR"));
    }

    private void rebuildTabsAndWorkspace() {
        ProjectViewModel pvm = ctx.getProjectVm();
        I18n i18n = ctx.getI18n();
        ProjectFile proj = pvm.projectProperty().get();

        tabStrip.getChildren().clear();
        if (proj == null) {
            workspaceHost.getChildren().setAll(new Label(i18n.tr("Загрузка проекта...", "Loading project...")));
            return;
        }

        String activeId = pvm.activeTabIdProperty().get();

        // Permanent master tab: All Saved Recipes
        int savedCount = pvm.getAllSavedRecipes().size();
        Button allBtn = new Button(i18n.tr("Все рецепты (" + savedCount + ")", "All Recipes (" + savedCount + ")"));
        if (ProjectViewModel.ALL_RECIPES_TAB_ID.equals(activeId)) {
            allBtn.getStyleClass().add("accent");
        }
        allBtn.setOnAction(e -> pvm.activeTabIdProperty().set(ProjectViewModel.ALL_RECIPES_TAB_ID));
        tabStrip.getChildren().add(allBtn);

        // User category tabs
        for (TabEntry tab : proj.tabs()) {
            Button tabBtn = new Button(tab.title() + " (" + tab.recipes().size() + ")");
            boolean isActive = tab.id().equals(activeId);
            if (isActive) {
                tabBtn.getStyleClass().add("accent");
            }
            tabBtn.setOnAction(e -> pvm.activeTabIdProperty().set(tab.id()));

            Button closeBtn = new Button("×");
            closeBtn.setOnAction(e -> pvm.closeTab(tab.id()));

            HBox tabPill = new HBox(2, tabBtn, closeBtn);
            tabPill.setAlignment(Pos.CENTER_LEFT);
            tabStrip.getChildren().add(tabPill);
        }

        // Workspace content
        if (ProjectViewModel.ALL_RECIPES_TAB_ID.equals(activeId)) {
            workspaceHost.getChildren().setAll(
                    new AllRecipesWorkspace(ctx, () -> AddTabDialog.show(getWindow(), ctx))
            );
        } else {
            TabEntry activeTab = pvm.getActiveTab();
            if (activeTab != null) {
                workspaceHost.getChildren().setAll(new TabWorkspace(ctx, activeTab));
            } else {
                VBox empty = new VBox(10);
                empty.setAlignment(Pos.CENTER);
                Label title = new Label(i18n.tr("Нет открытых вкладок рецептов", "No Recipe Tabs Open"));
                title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
                Button addFirst = new Button("+ " + i18n.tr("Добавить первую вкладку", "Add First Recipe Tab"));
                addFirst.getStyleClass().add("accent");
                addFirst.setOnAction(e -> AddTabDialog.show(getWindow(), ctx));
                empty.getChildren().addAll(title, addFirst);
                workspaceHost.getChildren().setAll(empty);
            }
        }
    }

    private Window getWindow() {
        return getScene() != null ? getScene().getWindow() : null;
    }
}
