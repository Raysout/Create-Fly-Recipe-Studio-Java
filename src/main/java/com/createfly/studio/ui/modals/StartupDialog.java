package com.createfly.studio.ui.modals;

import com.createfly.studio.persistence.RecentProjectRepository.RecentProjectRecord;
import com.createfly.studio.ui.StudioContext;
import com.createfly.studio.viewmodel.I18n;
import com.createfly.studio.viewmodel.StatusViewModel;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.nio.file.Path;
import java.util.List;

public class StartupDialog {
    private StartupDialog() {}

    public static void show(Window owner, StudioContext ctx) {
        I18n i18n = ctx.getI18n();
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) stage.initOwner(owner);
        stage.setTitle("Create-Fly Recipe Studio");
        stage.setResizable(false);

        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setPrefWidth(520);

        Label title = new Label("Create-Fly Recipe Studio");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        Label subtitle = new Label(i18n.tr(
                "Визуальный редактор и компилятор модов рецептов Create-Fly (.jar)",
                "Visual recipe authoring & Fabric .jar compiler for Create-Fly"
        ));
        subtitle.setWrapText(true);
        subtitle.setStyle("-fx-opacity: 0.78;");

        Button newBtn = new Button(i18n.tr("Создать новый проект", "Create New Project"));
        newBtn.setMaxWidth(Double.MAX_VALUE);
        newBtn.getStyleClass().add("accent");
        newBtn.setStyle("-fx-padding: 10 14; -fx-font-weight: bold;");
        newBtn.setOnAction(e -> {
            ctx.getProjectVm().createNewProject();
            ctx.getStatusVm().setStatus(
                    i18n.tr("Создан новый пустой проект", "Created new empty project"),
                    StatusViewModel.Severity.INFO
            );
            stage.close();
        });

        Button openBtn = new Button(i18n.tr("Открыть файл проекта (.cfproj.json)...", "Open Project File (.cfproj.json)..."));
        openBtn.setMaxWidth(Double.MAX_VALUE);
        openBtn.setStyle("-fx-padding: 10 14;");
        openBtn.setOnAction(e -> {
            if (ctx.openProjectWithDialog(stage)) {
                stage.close();
            }
        });

        root.getChildren().addAll(title, subtitle, newBtn, openBtn);

        List<RecentProjectRecord> recent = ctx.getRecentProjectRepo().findRecent(5);
        if (!recent.isEmpty()) {
            Label recentTitle = new Label(i18n.tr("Недавние проекты (SQLite):", "Recent Projects (SQLite):"));
            recentTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12px; -fx-opacity: 0.85;");

            ListView<RecentProjectRecord> recentList = new ListView<>();
            recentList.getItems().setAll(recent);
            recentList.setPrefHeight(165);
            recentList.setCellFactory(lv -> new ListCell<>() {
                @Override
                protected void updateItem(RecentProjectRecord item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setGraphic(null);
                        setText(null);
                    } else {
                        String displayName = item.modName().isBlank()
                                ? Path.of(item.path()).getFileName().toString()
                                : item.modName();
                        Label nameLbl = new Label(displayName + "  •  MC " + item.minecraftVersion() + " (" + item.recipeCount() + ")");
                        nameLbl.setStyle("-fx-font-weight: bold;");
                        Label pathLbl = new Label(item.path());
                        pathLbl.setStyle("-fx-font-size: 11px; -fx-opacity: 0.65;");
                        VBox info = new VBox(2, nameLbl, pathLbl);
                        HBox.setHgrow(info, Priority.ALWAYS);

                        Button openItemBtn = new Button(i18n.tr("Открыть", "Open"));
                        openItemBtn.setDisable(!item.existsOnDisk());
                        openItemBtn.setOnAction(e -> {
                            if (ctx.openProjectFromPath(Path.of(item.path()))) {
                                stage.close();
                            }
                        });

                        Button delItemBtn = new Button("✕");
                        delItemBtn.setOnAction(e -> {
                            ctx.getRecentProjectRepo().deleteByPath(item.path());
                            recentList.getItems().remove(item);
                        });

                        HBox row = new HBox(8, info, openItemBtn, delItemBtn);
                        row.setAlignment(Pos.CENTER_LEFT);
                        setGraphic(row);
                    }
                }
            });

            root.getChildren().addAll(new Separator(), recentTitle, recentList);
        }

        HBox footer = new HBox(new Region());
        HBox.setHgrow(footer.getChildren().getFirst(), Priority.ALWAYS);
        Button closeBtn = new Button(i18n.tr("Закрыть", "Close"));
        closeBtn.setOnAction(e -> {
            if (ctx.getProjectVm().projectProperty().get() == null) {
                ctx.getProjectVm().createNewProject();
            }
            stage.close();
        });
        footer.getChildren().add(closeBtn);
        root.getChildren().add(footer);

        stage.setScene(new Scene(root));
        stage.showAndWait();
    }
}
