package com.createfly.studio.ui.modals;

import com.createfly.studio.model.project.*;
import com.createfly.studio.ui.StudioContext;
import com.createfly.studio.viewmodel.I18n;
import com.createfly.studio.viewmodel.ProjectViewModel;
import com.createfly.studio.viewmodel.StatusViewModel;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;
import java.util.Arrays;
import java.util.List;

public class ExportJarDialog {
    private static final List<String> SUPPORTED_MC_VERSIONS = List.of("1.21.8", "1.21.11", "26.1.2", "26.2", "26.3");

    private ExportJarDialog() {}

    public static void show(Window owner, StudioContext ctx) {
        ProjectViewModel pvm = ctx.getProjectVm();
        StatusViewModel svm = ctx.getStatusVm();
        I18n i18n = ctx.getI18n();
        ProjectFile initial = pvm.projectProperty().get();
        if (initial == null) return;

        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) stage.initOwner(owner);
        stage.setTitle(i18n.tr("Экспорт мода Fabric (.jar)", "Export Fabric Mod (.jar)"));

        VBox root = new VBox(14);
        root.setPadding(new Insets(20));
        root.setPrefWidth(620);

        // Metadata grid
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);

        TextField modIdField = new TextField(initial.modMetadata().modId());
        modIdField.setPromptText("my_custom_recipes");
        TextField nameField = new TextField(initial.modMetadata().name());
        nameField.setPromptText("My Custom Recipes");
        TextField versionField = new TextField(initial.modMetadata().version());
        TextField authorsField = new TextField(String.join(", ", initial.modMetadata().authors()));
        authorsField.setPromptText("Author1, Author2");
        TextField descField = new TextField(initial.modMetadata().description());

        ComboBox<String> mcBox = new ComboBox<>();
        mcBox.getItems().setAll(SUPPORTED_MC_VERSIONS);
        mcBox.setEditable(true);
        mcBox.setValue(initial.minecraftVersion());

        grid.addRow(0, new Label("Mod ID *:"), modIdField, new Label("Version *:"), versionField);
        grid.addRow(1, new Label(i18n.tr("Название *:", "Name *:")), nameField, new Label("Minecraft *:"), mcBox);
        grid.addRow(2, new Label(i18n.tr("Авторы:", "Authors:")), authorsField, new Label(i18n.tr("Описание:", "Description:")), descField);
        GridPane.setHgrow(modIdField, Priority.ALWAYS);
        GridPane.setHgrow(nameField, Priority.ALWAYS);
        GridPane.setHgrow(authorsField, Priority.ALWAYS);
        GridPane.setHgrow(descField, Priority.ALWAYS);

        // Live sync metadata back to project
        Runnable syncMeta = () -> {
            List<String> authors = Arrays.stream(authorsField.getText().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
            pvm.updateMetadata(new ModMetadata(
                    modIdField.getText().trim(),
                    nameField.getText().trim(),
                    versionField.getText().trim(),
                    descField.getText().trim(),
                    authors
            ));
        };
        modIdField.textProperty().addListener((o, a, b) -> syncMeta.run());
        nameField.textProperty().addListener((o, a, b) -> syncMeta.run());
        versionField.textProperty().addListener((o, a, b) -> syncMeta.run());
        authorsField.textProperty().addListener((o, a, b) -> syncMeta.run());
        descField.textProperty().addListener((o, a, b) -> syncMeta.run());
        mcBox.valueProperty().addListener((o, a, newMc) -> {
            if (newMc != null && !newMc.isBlank()) {
                pvm.setMinecraftVersion(newMc.trim());
            }
        });

        // Fabric Loader row
        Label loaderStatusLbl = new Label();
        Button refreshLoaderBtn = new Button(i18n.tr("Обновить", "Refresh"));
        refreshLoaderBtn.setOnAction(e -> pvm.refreshLoaderAndCatalog(true));
        Runnable updateLoaderLbl = () -> {
            if (svm.resolvingLoaderProperty().get()) {
                loaderStatusLbl.setText(i18n.tr("Поиск стабильной версии Fabric Loader...", "Resolving Fabric Loader..."));
                loaderStatusLbl.setStyle("-fx-opacity: 0.8;");
            } else if (svm.resolvedLoaderProperty().get() != null) {
                loaderStatusLbl.setText("Fabric Loader: >= " + svm.resolvedLoaderProperty().get());
                loaderStatusLbl.setStyle("-fx-text-fill: #30a46c; -fx-font-weight: bold;");
            } else {
                loaderStatusLbl.setText(i18n.tr("Ошибка Fabric Loader: ", "Fabric Loader error: ") + svm.loaderErrorProperty().get());
                loaderStatusLbl.setStyle("-fx-text-fill: #e5484d;");
            }
        };
        updateLoaderLbl.run();
        svm.resolvedLoaderProperty().addListener((o, a, b) -> updateLoaderLbl.run());
        svm.resolvingLoaderProperty().addListener((o, a, b) -> updateLoaderLbl.run());
        svm.loaderErrorProperty().addListener((o, a, b) -> updateLoaderLbl.run());

        HBox loaderBox = new HBox(10, loaderStatusLbl, new Region(), refreshLoaderBtn);
        HBox.setHgrow(loaderBox.getChildren().get(1), Priority.ALWAYS);
        loaderBox.setAlignment(Pos.CENTER_LEFT);

        // Validation list
        pvm.triggerValidation();
        ListView<ValidationIssue> issuesList = new ListView<>(pvm.getLiveValidationIssues());
        issuesList.setPrefHeight(160);
        issuesList.setPlaceholder(new Label(i18n.tr("Ошибок валидации не найдено — проект готов к экспорту!",
                "No validation issues — ready to build .jar!")));
        issuesList.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(ValidationIssue item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    String prefix = item.recipeId() != null ? "[" + item.recipeId() + "] " : "[Project] ";
                    setText(prefix + item.message());
                    setStyle("-fx-text-fill: #e5484d;");
                }
            }
        });
        issuesList.setOnMouseClicked(e -> {
            ValidationIssue selected = issuesList.getSelectionModel().getSelectedItem();
            if (selected != null && selected.recipeId() != null) {
                pvm.openRecipeInEditor(selected.recipeId());
                stage.close();
            }
        });

        Button cancelBtn = new Button(i18n.tr("Отмена", "Cancel"));
        cancelBtn.setOnAction(e -> stage.close());

        Button exportBtn = new Button(i18n.tr("Собрать .JAR мод...", "Build .JAR Mod..."));
        exportBtn.getStyleClass().add("accent");
        exportBtn.setOnAction(e -> {
            pvm.triggerValidation();
            if (!pvm.getLiveValidationIssues().isEmpty()) {
                svm.setStatus(i18n.tr("Исправьте ошибки валидации перед экспортом", "Fix validation issues before exporting"),
                        StatusViewModel.Severity.ERROR);
                return;
            }
            String loaderVer = svm.resolvedLoaderProperty().get();
            if (loaderVer == null || loaderVer.isBlank()) {
                svm.setStatus(i18n.tr("Не определена версия Fabric Loader", "Fabric Loader version not resolved"),
                        StatusViewModel.Severity.ERROR);
                return;
            }

            ProjectFile proj = pvm.projectProperty().get();
            FileChooser chooser = new FileChooser();
            chooser.setTitle(i18n.tr("Сохранить Fabric-мод (.jar)", "Save Fabric Mod (.jar)"));
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Fabric Mod JAR (*.jar)", "*.jar"));
            chooser.setInitialFileName(proj.modMetadata().modId() + "-" + proj.modMetadata().version() + ".jar");
            File target = chooser.showSaveDialog(stage);
            if (target == null) return;

            try {
                ExportResult res = ctx.getJarBuilder().buildModJar(proj, target.toPath(), loaderVer);
                svm.setStatus(i18n.tr(
                        "Собран мод " + target.getName() + " (" + res.recipeCount() + " рец.)",
                        "Built mod " + target.getName() + " (" + res.recipeCount() + " recipes)"
                ), StatusViewModel.Severity.SUCCESS);
                stage.close();
            } catch (Exception ex) {
                svm.setStatus(ex.getMessage(), StatusViewModel.Severity.ERROR);
            }
        });

        HBox footer = new HBox(10, cancelBtn, exportBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(
                grid,
                new Separator(),
                loaderBox,
                new Label(i18n.tr("Проверка проекта (кликните по ошибке для перехода):", "Validation Check (click issue to jump):")),
                issuesList,
                footer
        );

        stage.setScene(new Scene(root));
        stage.showAndWait();
    }
}
