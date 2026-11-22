package com.createfly.studio.ui.modals;

import com.createfly.studio.model.recipe.RecipeCategory;
import com.createfly.studio.ui.StudioContext;
import com.createfly.studio.viewmodel.I18n;
import com.createfly.studio.viewmodel.StatusViewModel;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.List;

public class AddTabDialog {
    private static final List<RecipeCategory> CORE_CATEGORIES = List.of(
            RecipeCategory.MIXING,
            RecipeCategory.COMPACTING,
            RecipeCategory.CRUSHING,
            RecipeCategory.PRESSING,
            RecipeCategory.SAWING,
            RecipeCategory.SANDPAPER_POLISHING,
            RecipeCategory.MECHANICAL_CRAFTING,
            RecipeCategory.SPLASHING,
            RecipeCategory.HAUNTING,
            RecipeCategory.BULK_PROCESSING
    );

    private static final List<RecipeCategory> EXPERIMENTAL_CATEGORIES = List.of(
            RecipeCategory.DEPLOYING,
            RecipeCategory.ITEM_APPLICATION,
            RecipeCategory.FILLING,
            RecipeCategory.DRAINING,
            RecipeCategory.SEQUENCED_ASSEMBLY
    );

    private AddTabDialog() {}

    public static void show(Window owner, StudioContext ctx) {
        I18n i18n = ctx.getI18n();
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) stage.initOwner(owner);
        stage.setTitle(i18n.tr("Добавить вкладку рецептов", "Add Recipe Tab"));

        VBox root = new VBox(14);
        root.setPadding(new Insets(20));
        root.setPrefWidth(560);
        root.setPrefHeight(500);

        Label header = new Label(i18n.tr(
                "Выберите категорию для новой рабочей вкладки рецептов",
                "Choose a category to create a new dedicated recipe workspace tab"
        ));
        header.setStyle("-fx-opacity: 0.8;");

        TextField titleField = new TextField();
        titleField.setPromptText(i18n.tr("Название вкладки (необязательно)", "Tab Title (optional)"));

        ToggleGroup group = new ToggleGroup();
        ToggleButton coreToggle = new ToggleButton(i18n.tr("Основные (10)", "Core (10)"));
        coreToggle.setToggleGroup(group);
        coreToggle.setSelected(true);
        ToggleButton expToggle = new ToggleButton(i18n.tr("Жидкости / Рука / Сборка (5)", "Fluid / Hand / Assembly (5)"));
        expToggle.setToggleGroup(group);

        HBox groupBar = new HBox(8, coreToggle, expToggle);

        ListView<RecipeCategory> categoryList = new ListView<>();
        categoryList.getItems().setAll(CORE_CATEGORIES);
        categoryList.getSelectionModel().selectFirst();
        VBox.setVgrow(categoryList, Priority.ALWAYS);

        categoryList.setCellFactory(lv -> new ListCell<>() {
            private final Label nameLbl = new Label();
            private final Label descLbl = new Label();
            private final VBox box = new VBox(2, nameLbl, descLbl);

            {
                nameLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
                descLbl.setStyle("-fx-font-size: 11px; -fx-opacity: 0.72;");
                descLbl.setWrapText(true);
            }

            @Override
            protected void updateItem(RecipeCategory cat, boolean empty) {
                super.updateItem(cat, empty);
                if (empty || cat == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    nameLbl.setText(i18n.categoryName(cat));
                    descLbl.setText(i18n.categoryDescription(cat));
                    setGraphic(box);
                }
            }
        });

        coreToggle.setOnAction(e -> {
            categoryList.getItems().setAll(CORE_CATEGORIES);
            categoryList.getSelectionModel().selectFirst();
        });
        expToggle.setOnAction(e -> {
            categoryList.getItems().setAll(EXPERIMENTAL_CATEGORIES);
            categoryList.getSelectionModel().selectFirst();
        });

        Button cancelBtn = new Button(i18n.tr("Отмена", "Cancel"));
        cancelBtn.setOnAction(e -> stage.close());

        Button createBtn = new Button(i18n.tr("Добавить вкладку", "Add Tab"));
        createBtn.getStyleClass().add("accent");
        createBtn.setDefaultButton(true);
        createBtn.setOnAction(e -> {
            RecipeCategory selected = categoryList.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            String title = titleField.getText() == null || titleField.getText().isBlank()
                    ? i18n.categoryName(selected)
                    : titleField.getText().trim();
            ctx.getProjectVm().addTab(title, selected);
            ctx.getStatusVm().setStatus(
                    i18n.tr("Создана новая вкладка: «" + title + "»", "Created new recipe tab: \"" + title + "\""),
                    StatusViewModel.Severity.SUCCESS
            );
            stage.close();
        });

        HBox footer = new HBox(10, cancelBtn, createBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(header, titleField, groupBar, categoryList, footer);
        stage.setScene(new Scene(root));
        stage.showAndWait();
    }
}
