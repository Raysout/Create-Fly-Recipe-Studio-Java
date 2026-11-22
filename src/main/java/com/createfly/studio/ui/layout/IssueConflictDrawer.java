package com.createfly.studio.ui.layout;

import com.createfly.studio.model.project.ValidationIssue;
import com.createfly.studio.ui.StudioContext;
import com.createfly.studio.viewmodel.I18n;
import com.createfly.studio.viewmodel.ProjectViewModel;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class IssueConflictDrawer extends VBox {
    public IssueConflictDrawer(StudioContext ctx) {
        I18n i18n = ctx.getI18n();
        ProjectViewModel pvm = ctx.getProjectVm();

        setPrefWidth(340);
        setPadding(new Insets(12));
        setSpacing(10);
        setStyle("-fx-border-color: rgba(128,128,128,0.28); -fx-border-width: 0 0 0 1;");

        Label title = new Label();
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");

        Button closeBtn = new Button("✕");
        closeBtn.setOnAction(e -> pvm.issuesDrawerOpenProperty().set(false));

        HBox header = new HBox(8, title, new Region(), closeBtn);
        HBox.setHgrow(header.getChildren().get(1), Priority.ALWAYS);
        header.setAlignment(Pos.CENTER_LEFT);

        ListView<ValidationIssue> listView = new ListView<>(pvm.getLiveValidationIssues());
        VBox.setVgrow(listView, Priority.ALWAYS);
        listView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(ValidationIssue item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    String prefix = item.recipeId() != null ? "[" + item.recipeId() + "] " : "[Project] ";
                    setText(prefix + item.message());
                    setWrapText(true);
                    setPrefWidth(290);
                    setStyle("conflict".equals(item.field())
                            ? "-fx-text-fill: #f5a524;"
                            : "-fx-text-fill: #e5484d;");
                }
            }
        });

        listView.setOnMouseClicked(e -> {
            ValidationIssue selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null && selected.recipeId() != null) {
                pvm.openRecipeInEditor(selected.recipeId());
            }
        });

        Runnable updateTexts = () -> {
            title.setText(i18n.tr("Проблемы и коллизии", "Issues & Conflicts"));
            listView.setPlaceholder(new Label(i18n.tr("Ошибок и коллизий не обнаружено.", "No issues or conflicts found.")));
        };
        updateTexts.run();
        i18n.languageProperty().addListener((o, a, b) -> updateTexts.run());

        getChildren().addAll(header, listView);

        visibleProperty().bind(pvm.issuesDrawerOpenProperty());
        managedProperty().bind(pvm.issuesDrawerOpenProperty());
    }
}
