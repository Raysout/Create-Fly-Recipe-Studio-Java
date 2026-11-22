package com.createfly.studio.ui.layout;

import com.createfly.studio.model.catalog.ItemCatalog;
import com.createfly.studio.ui.StudioContext;
import com.createfly.studio.viewmodel.*;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

public class StatusBar extends HBox {
    public StatusBar(StudioContext ctx) {
        I18n i18n = ctx.getI18n();
        StatusViewModel svm = ctx.getStatusVm();
        CatalogViewModel cvm = ctx.getCatalogVm();
        ProjectViewModel pvm = ctx.getProjectVm();

        setPadding(new Insets(6, 12, 6, 12));
        setSpacing(14);
        setAlignment(Pos.CENTER_LEFT);
        setStyle("-fx-border-color: rgba(128,128,128,0.28); -fx-border-width: 1 0 0 0; -fx-font-size: 12px;");

        Label statusLbl = new Label();
        Label catalogLbl = new Label();
        Label loaderLbl = new Label();
        Button issuesBtn = new Button();

        issuesBtn.setOnAction(e -> pvm.issuesDrawerOpenProperty().set(!pvm.issuesDrawerOpenProperty().get()));

        Runnable refreshStatus = () -> {
            statusLbl.setText(svm.statusMessageProperty().get());
            StatusViewModel.Severity sev = svm.statusSeverityProperty().get();
            String color = switch (sev) {
                case SUCCESS -> "-fx-text-fill: #30a46c;";
                case WARNING -> "-fx-text-fill: #f5a524;";
                case ERROR -> "-fx-text-fill: #e5484d;";
                case INFO -> "-fx-opacity: 0.85;";
            };
            statusLbl.setStyle(color);
        };

        Runnable refreshCatalog = () -> {
            if (cvm.loadingProperty().get()) {
                catalogLbl.setText(i18n.tr("Каталог: загрузка...", "Catalog: loading..."));
            } else {
                ItemCatalog cat = cvm.catalogProperty().get();
                if (cat != null) {
                    catalogLbl.setText(i18n.tr("Каталог: ", "Catalog: ") + cat.items().size() + " " + i18n.tr("предм.", "items"));
                } else {
                    catalogLbl.setText(i18n.tr("Каталог: нет", "Catalog: none"));
                }
            }
        };

        Runnable refreshLoader = () -> {
            if (svm.resolvingLoaderProperty().get()) {
                loaderLbl.setText("Fabric: ...");
            } else if (svm.resolvedLoaderProperty().get() != null) {
                loaderLbl.setText("Fabric >= " + svm.resolvedLoaderProperty().get());
            } else {
                loaderLbl.setText("Fabric: offline");
            }
        };

        Runnable refreshIssues = () -> {
            int count = pvm.getLiveValidationIssues().size();
            issuesBtn.setText(i18n.tr("Проблемы: ", "Issues: ") + count);
            issuesBtn.setStyle(count > 0 ? "-fx-text-fill: #e5484d; -fx-font-weight: bold;" : "-fx-text-fill: #30a46c;");
        };

        svm.statusMessageProperty().addListener((o, a, b) -> refreshStatus.run());
        svm.statusSeverityProperty().addListener((o, a, b) -> refreshStatus.run());
        cvm.loadingProperty().addListener((o, a, b) -> refreshCatalog.run());
        cvm.catalogProperty().addListener((o, a, b) -> refreshCatalog.run());
        svm.resolvingLoaderProperty().addListener((o, a, b) -> refreshLoader.run());
        svm.resolvedLoaderProperty().addListener((o, a, b) -> refreshLoader.run());
        pvm.getLiveValidationIssues().addListener((ListChangeListener<com.createfly.studio.model.project.ValidationIssue>) c -> refreshIssues.run());
        i18n.languageProperty().addListener((o, a, b) -> {
            refreshCatalog.run();
            refreshIssues.run();
        });

        refreshStatus.run();
        refreshCatalog.run();
        refreshLoader.run();
        refreshIssues.run();

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        getChildren().addAll(statusLbl, spacer, catalogLbl, loaderLbl, issuesBtn);
    }
}
