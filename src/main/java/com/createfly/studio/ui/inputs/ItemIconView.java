package com.createfly.studio.ui.inputs;

import com.createfly.studio.viewmodel.CatalogViewModel;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

public class ItemIconView extends StackPane {
    private final CatalogViewModel catalogVm;
    private final ImageView imageView = new ImageView();
    private final Label fallbackLabel = new Label();
    private String currentKey = "";

    public ItemIconView(CatalogViewModel catalogVm, int size) {
        this.catalogVm = catalogVm;
        setMinSize(size, size);
        setPrefSize(size, size);
        setMaxSize(size, size);
        setAlignment(Pos.CENTER);

        imageView.setFitWidth(size);
        imageView.setFitHeight(size);
        imageView.setPreserveRatio(true);
        imageView.setSmooth(false);

        fallbackLabel.setStyle("-fx-font-size: " + Math.max(9, size / 2) + "px; -fx-font-weight: bold; -fx-opacity: 0.7;");
        getChildren().addAll(fallbackLabel, imageView);
    }

    public void setResource(String kind, String resourceId) {
        String key = kind + ":" + (resourceId == null ? "" : resourceId);
        if (key.equals(currentKey)) return;
        currentKey = key;

        imageView.setImage(null);
        imageView.setVisible(false);

        if (resourceId == null || resourceId.isBlank()) {
            fallbackLabel.setText("?");
            fallbackLabel.setVisible(true);
            return;
        }

        if (resourceId.startsWith("#")) {
            fallbackLabel.setText("#");
            fallbackLabel.setVisible(true);
            return;
        }

        fallbackLabel.setText(resourceId.contains(":")
                ? resourceId.substring(resourceId.indexOf(':') + 1, Math.min(resourceId.length(), resourceId.indexOf(':') + 3)).toUpperCase()
                : "?");
        fallbackLabel.setVisible(true);

        catalogVm.loadIconAsync(kind, resourceId, img -> {
            if (!key.equals(currentKey)) return;
            if (img != null) {
                imageView.setImage(img);
                imageView.setVisible(true);
                fallbackLabel.setVisible(false);
            }
        });
    }
}
