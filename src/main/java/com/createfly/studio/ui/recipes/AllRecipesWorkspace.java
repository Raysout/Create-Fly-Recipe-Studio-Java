package com.createfly.studio.ui.recipes;

import com.createfly.studio.model.project.RecipeEntry;
import com.createfly.studio.ui.StudioContext;
import com.createfly.studio.viewmodel.I18n;
import com.createfly.studio.viewmodel.ProjectViewModel;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Locale;

public class AllRecipesWorkspace extends VBox {
    private final StudioContext ctx;
    private final TextField searchField = new TextField();
    private final TableView<RecipeEntry> table = new TableView<>();

    public AllRecipesWorkspace(StudioContext ctx, Runnable onOpenAddTab) {
        this.ctx = ctx;
        I18n i18n = ctx.getI18n();
        ProjectViewModel pvm = ctx.getProjectVm();

        setSpacing(12);
        setPadding(new Insets(16));

        Label title = new Label(i18n.tr("Все сохранённые рецепты проекта", "All Saved Project Recipes"));
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        searchField.setPromptText(i18n.tr("Поиск по ID или категории...", "Filter by recipe ID or category..."));
        searchField.setPrefWidth(280);
        searchField.textProperty().addListener((o, a, b) -> refreshRows());

        Button addTabBtn = new Button("+ " + i18n.tr("Добавить вкладку", "Add Tab"));
        addTabBtn.getStyleClass().add("accent");
        addTabBtn.setOnAction(e -> onOpenAddTab.run());

        HBox topBar = new HBox(10, title, new Region(), searchField, addTabBtn);
        HBox.setHgrow(topBar.getChildren().get(1), Priority.ALWAYS);
        topBar.setAlignment(Pos.CENTER_LEFT);

        TableColumn<RecipeEntry, String> idCol = new TableColumn<>(i18n.tr("ID рецепта", "Recipe ID"));
        idCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().id()));
        idCol.setPrefWidth(260);

        TableColumn<RecipeEntry, String> catCol = new TableColumn<>(i18n.tr("Категория", "Category"));
        catCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().data() != null ? i18n.categoryName(c.getValue().data().category()) : ""
        ));
        catCol.setPrefWidth(240);

        TableColumn<RecipeEntry, Void> actionCol = new TableColumn<>(i18n.tr("Действия", "Actions"));
        actionCol.setPrefWidth(220);
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button(i18n.tr("Открыть", "Edit"));
            private final Button delBtn = new Button(i18n.tr("Удалить", "Delete"));
            private final HBox box = new HBox(6, editBtn, delBtn);

            {
                editBtn.setOnAction(e -> {
                    RecipeEntry entry = getTableView().getItems().get(getIndex());
                    pvm.openRecipeInEditor(entry.id());
                });
                delBtn.setOnAction(e -> {
                    RecipeEntry entry = getTableView().getItems().get(getIndex());
                    pvm.deleteRecipe(entry.id(), null);
                    refreshRows();
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        table.getColumns().setAll(List.of(idCol, catCol, actionCol));
        table.setPlaceholder(new Label(i18n.tr(
                "В проекте пока нет сохранённых рецептов. Создайте вкладку и добавьте первый рецепт.",
                "No saved recipes yet. Add a tab and create your first recipe."
        )));
        VBox.setVgrow(table, Priority.ALWAYS);

        getChildren().addAll(topBar, table);
        refreshRows();
    }

    public void refreshRows() {
        String q = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        List<RecipeEntry> all = ctx.getProjectVm().getAllSavedRecipes();
        List<RecipeEntry> filtered = q.isEmpty()
                ? all
                : all.stream()
                .filter(r -> r.id().toLowerCase(Locale.ROOT).contains(q)
                        || (r.data() != null && r.data().category().id().toLowerCase(Locale.ROOT).contains(q)))
                .toList();
        table.getItems().setAll(filtered);
    }
}
