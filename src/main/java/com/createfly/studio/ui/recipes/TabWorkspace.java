package com.createfly.studio.ui.recipes;

import com.createfly.studio.model.project.RecipeEntry;
import com.createfly.studio.model.project.TabEntry;
import com.createfly.studio.model.project.ValidationIssue;
import com.createfly.studio.model.recipe.RecipeCategory;
import com.createfly.studio.model.recipe.RecipeData;
import com.createfly.studio.persistence.RecipePresetRepository.RecipePreset;
import com.createfly.studio.ui.StudioContext;
import com.createfly.studio.util.RecipeDefaults;
import com.createfly.studio.util.RecipeIdGenerator;
import com.createfly.studio.validation.ProjectValidator;
import com.createfly.studio.viewmodel.I18n;
import com.createfly.studio.viewmodel.ProjectViewModel;
import com.createfly.studio.viewmodel.StatusViewModel;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;

public class TabWorkspace extends SplitPane {
    private final StudioContext ctx;
    private final TabEntry tab;
    private final RecipeCategory category;

    private RecipeData draftData;
    private String draftId = "";
    private boolean autoId = true;
    private boolean editingExisting = false;

    private final TextField idField = new TextField();
    private final CheckBox autoIdCheck = new CheckBox();
    private final VBox formContainer = new VBox();
    private final VBox issuesBox = new VBox(4);
    private final Button saveBtn = new Button();
    private final Button newBlankBtn = new Button();
    private final ListView<RecipeEntry> recipeListView = new ListView<>();

    public TabWorkspace(StudioContext ctx, TabEntry tab) {
        this.ctx = ctx;
        this.tab = tab;
        this.category = RecipeCategory.fromId(tab.category());
        this.draftData = RecipeDefaults.createEmptyRecipeData(category);

        I18n i18n = ctx.getI18n();
        ProjectViewModel pvm = ctx.getProjectVm();

        // Left: Editor ScrollPane
        VBox editorPane = new VBox(14);
        editorPane.setPadding(new Insets(16));

        Label modeTitle = new Label(i18n.categoryName(category));
        modeTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        autoIdCheck.setText(i18n.tr("Авто-ID", "Auto-generate ID"));
        autoIdCheck.setSelected(true);
        autoIdCheck.selectedProperty().addListener((o, a, val) -> {
            autoId = val;
            idField.setDisable(val);
            if (val) {
                draftId = RecipeIdGenerator.generateRecipeId(draftData);
                idField.setText(draftId);
            }
        });

        idField.setPromptText("my_recipe_id");
        idField.setDisable(true);
        idField.textProperty().addListener((o, a, val) -> {
            if (!autoId) {
                draftId = val == null ? "" : val.trim();
                refreshDraftIssues();
            }
        });

        HBox idRow = new HBox(8, idField, autoIdCheck);
        HBox.setHgrow(idField, Priority.ALWAYS);
        idRow.setAlignment(Pos.CENTER_LEFT);

        saveBtn.setText(i18n.tr("Добавить рецепт", "Add Recipe"));
        saveBtn.getStyleClass().add("accent");
        saveBtn.setOnAction(e -> handleSaveRecipe());

        newBlankBtn.setText(i18n.tr("Новый / Сбросить", "New / Reset"));
        newBlankBtn.setOnAction(e -> resetToNewBlank());

        HBox actionRow = new HBox(10, saveBtn, newBlankBtn);

        // SQLite Presets bar
        ComboBox<RecipePreset> presetBox = new ComboBox<>();
        presetBox.setPromptText(i18n.tr("Загрузить шаблон...", "Load Preset..."));
        presetBox.getItems().setAll(ctx.getPresetRepo().findByCategory(category));
        presetBox.setPrefWidth(220);

        Button applyPresetBtn = new Button(i18n.tr("Применить", "Apply"));
        applyPresetBtn.setOnAction(e -> {
            RecipePreset selected = presetBox.getValue();
            if (selected != null) {
                this.draftData = selected.data();
                if (autoId) {
                    this.draftId = RecipeIdGenerator.generateRecipeId(draftData);
                    this.idField.setText(draftId);
                }
                rebuildForm();
                refreshDraftIssues();
            }
        });

        Button savePresetBtn = new Button(i18n.tr("Сохранить как шаблон", "Save as Preset"));
        savePresetBtn.setOnAction(e -> {
            TextInputDialog dialog = new TextInputDialog(draftId.isBlank() ? i18n.categoryName(category) : draftId);
            dialog.setTitle(i18n.tr("Сохранить шаблон рецепта", "Save Recipe Preset"));
            dialog.setHeaderText(i18n.tr("Сохранение шаблона в локальную БД (SQLite)", "Save reusable preset to SQLite database"));
            dialog.setContentText(i18n.tr("Название шаблона:", "Preset name:"));
            dialog.showAndWait().ifPresent(name -> {
                if (!name.isBlank()) {
                    ctx.getPresetRepo().savePreset(name, draftData);
                    presetBox.getItems().setAll(ctx.getPresetRepo().findByCategory(category));
                    ctx.getStatusVm().setStatus(
                            i18n.tr("Шаблон сохранён: " + name, "Saved preset: " + name),
                            StatusViewModel.Severity.SUCCESS
                    );
                }
            });
        });

        HBox presetRow = new HBox(8, presetBox, applyPresetBtn, savePresetBtn);
        presetRow.setAlignment(Pos.CENTER_LEFT);

        editorPane.getChildren().addAll(
                modeTitle,
                presetRow,
                new Label(i18n.tr("Идентификатор рецепта (имя JSON-файла):", "Recipe Identifier (Filename):")),
                idRow,
                new Separator(),
                formContainer,
                issuesBox,
                actionRow
        );

        ScrollPane leftScroll = new ScrollPane(editorPane);
        leftScroll.setFitToWidth(true);

        // Right: Recipe List in Tab
        VBox rightPane = new VBox(10);
        rightPane.setPadding(new Insets(16));

        Label listHeader = new Label(i18n.tr("Рецепты во вкладке (" + tab.recipes().size() + ")",
                "Recipes in Tab (" + tab.recipes().size() + ")"));
        listHeader.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");

        Button clearBtn = new Button(i18n.tr("Очистить вкладку", "Clear Tab"));
        clearBtn.setOnAction(e -> pvm.clearTab(tab.id()));

        HBox listTop = new HBox(10, listHeader, new Region(), clearBtn);
        HBox.setHgrow(listTop.getChildren().get(1), Priority.ALWAYS);
        listTop.setAlignment(Pos.CENTER_LEFT);

        recipeListView.getItems().setAll(tab.recipes());
        VBox.setVgrow(recipeListView, Priority.ALWAYS);
        recipeListView.setPlaceholder(new Label(i18n.tr(
                "Рецептов пока нет. Заполните форму слева и нажмите «Добавить рецепт».",
                "No recipes yet. Fill the form on the left and click Add Recipe."
        )));

        recipeListView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(RecipeEntry item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    Label idLbl = new Label(item.id());
                    idLbl.setStyle("-fx-font-weight: bold;");
                    Button del = new Button("✕");
                    del.setOnAction(e -> {
                        e.consume();
                        pvm.deleteRecipe(item.id(), tab.id());
                    });
                    HBox row = new HBox(8, idLbl, new Region(), del);
                    HBox.setHgrow(row.getChildren().get(1), Priority.ALWAYS);
                    row.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(row);
                }
            }
        });

        recipeListView.getSelectionModel().selectedItemProperty().addListener((o, a, selected) -> {
            if (selected != null) {
                loadRecipeIntoEditor(selected);
                pvm.selectedRecipeIdProperty().set(selected.id());
            }
        });

        rightPane.getChildren().addAll(listTop, recipeListView);

        getItems().addAll(leftScroll, rightPane);
        setDividerPositions(0.62);

        String preselectedId = pvm.selectedRecipeIdProperty().get();
        if (preselectedId != null) {
            tab.recipes().stream()
                    .filter(r -> r.id().equals(preselectedId))
                    .findFirst()
                    .ifPresent(this::loadRecipeIntoEditor);
        } else {
            resetToNewBlank();
        }
    }

    private void loadRecipeIntoEditor(RecipeEntry entry) {
        this.draftData = entry.data();
        this.draftId = entry.id();
        this.editingExisting = true;
        this.autoId = false;
        this.autoIdCheck.setSelected(false);
        this.idField.setDisable(false);
        this.idField.setText(entry.id());
        this.saveBtn.setText(ctx.getI18n().tr("Обновить выбранный", "Update Selected"));
        rebuildForm();
        refreshDraftIssues();
    }

    private void resetToNewBlank() {
        this.draftData = RecipeDefaults.createEmptyRecipeData(category);
        this.editingExisting = false;
        this.autoId = true;
        this.autoIdCheck.setSelected(true);
        this.idField.setDisable(true);
        this.draftId = RecipeIdGenerator.generateRecipeId(draftData);
        this.idField.setText(draftId);
        this.saveBtn.setText(ctx.getI18n().tr("Добавить рецепт", "Add Recipe"));
        recipeListView.getSelectionModel().clearSelection();
        ctx.getProjectVm().selectedRecipeIdProperty().set(null);
        rebuildForm();
        refreshDraftIssues();
    }

    private void rebuildForm() {
        formContainer.getChildren().setAll(RecipeFormRouter.createForm(
                ctx.getCatalogVm(),
                ctx.getI18n(),
                draftData,
                updated -> {
                    this.draftData = updated;
                    if (autoId) {
                        this.draftId = RecipeIdGenerator.generateRecipeId(updated);
                        this.idField.setText(draftId);
                    }
                    refreshDraftIssues();
                }
        ));
    }

    private void refreshDraftIssues() {
        issuesBox.getChildren().clear();
        List<ValidationIssue> issues = ProjectValidator.validateRecipeEntry(
                new RecipeEntry(draftId, draftData), tab.id()
        );
        for (ValidationIssue issue : issues) {
            Label lbl = new Label("• " + issue.message());
            lbl.setStyle("-fx-text-fill: #e5484d; -fx-font-size: 11px;");
            lbl.setWrapText(true);
            issuesBox.getChildren().add(lbl);
        }
    }

    private void handleSaveRecipe() {
        String finalId = draftId == null ? "" : draftId.trim();
        if (finalId.isEmpty()) {
            finalId = RecipeIdGenerator.generateRecipeId(draftData);
        }
        RecipeEntry entry = new RecipeEntry(finalId, draftData);
        ctx.getProjectVm().addOrUpdateRecipe(tab.id(), entry);
        ctx.getStatusVm().setStatus(
                ctx.getI18n().tr(
                        (editingExisting ? "Обновлён рецепт: " : "Добавлен рецепт: ") + finalId,
                        (editingExisting ? "Updated recipe: " : "Added recipe: ") + finalId
                ),
                StatusViewModel.Severity.SUCCESS
        );
        resetToNewBlank();
    }
}
