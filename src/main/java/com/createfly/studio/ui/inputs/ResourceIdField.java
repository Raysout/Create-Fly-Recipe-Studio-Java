package com.createfly.studio.ui.inputs;

import com.createfly.studio.model.catalog.CatalogItem;
import com.createfly.studio.model.catalog.CatalogTag;
import com.createfly.studio.model.catalog.ItemCatalog;
import com.createfly.studio.validation.IdentifierValidator;
import com.createfly.studio.viewmodel.CatalogViewModel;
import com.createfly.studio.viewmodel.I18n;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class ResourceIdField extends VBox {
    public enum Mode {
        ITEM_INGREDIENT,
        ITEM_OUTPUT,
        FLUID_INGREDIENT,
        FLUID_OUTPUT
    }

    private record SuggestionEntry(String id, String label, String labelRu, String modId, boolean isTag, String iconKind) {}

    private final CatalogViewModel catalogVm;
    private final I18n i18n;
    private final Mode mode;
    private final TextField textField = new TextField();
    private final ItemIconView iconView;
    private final Label statusHint = new Label();
    private final Popup popup = new Popup();
    private final ListView<SuggestionEntry> listView = new ListView<>();

    private Consumer<String> onValueChanged;
    private boolean updatingInternally = false;

    public ResourceIdField(CatalogViewModel catalogVm, I18n i18n, Mode mode, String placeholder) {
        this.catalogVm = catalogVm;
        this.i18n = i18n;
        this.mode = mode;
        this.iconView = new ItemIconView(catalogVm, 20);

        setSpacing(2);

        HBox inputRow = new HBox(6);
        inputRow.setAlignment(Pos.CENTER_LEFT);
        textField.setPromptText(placeholder);
        HBox.setHgrow(textField, Priority.ALWAYS);

        Button dropdownBtn = new Button("▾");
        dropdownBtn.setFocusTraversable(false);
        dropdownBtn.setOnAction(e -> {
            if (popup.isShowing()) {
                popup.hide();
            } else {
                refreshSuggestions(textField.getText());
                showPopup();
            }
        });

        inputRow.getChildren().addAll(iconView, textField, dropdownBtn);

        statusHint.setStyle("-fx-font-size: 11px;");
        statusHint.setManaged(false);
        statusHint.setVisible(false);

        getChildren().addAll(inputRow, statusHint);

        configurePopup();
        wireEvents();
    }

    public void setValue(String value) {
        updatingInternally = true;
        textField.setText(value == null ? "" : value);
        updatingInternally = false;
        updateVisualFeedback(value == null ? "" : value);
    }

    public String getValue() {
        return textField.getText() == null ? "" : textField.getText().trim();
    }

    public void setOnValueChanged(Consumer<String> listener) {
        this.onValueChanged = listener;
    }

    private void configurePopup() {
        popup.setAutoHide(true);
        listView.setPrefWidth(400);
        listView.setPrefHeight(260);
        listView.setCellFactory(lv -> new ListCell<>() {
            private final ItemIconView cellIcon = new ItemIconView(catalogVm, 20);
            private final Label titleLbl = new Label();
            private final Label idLbl = new Label();
            private final VBox textBox = new VBox(1, titleLbl, idLbl);
            private final HBox row = new HBox(8, cellIcon, textBox);

            {
                row.setAlignment(Pos.CENTER_LEFT);
                titleLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
                idLbl.setStyle("-fx-font-size: 11px; -fx-opacity: 0.7;");
            }

            @Override
            protected void updateItem(SuggestionEntry item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else {
                    cellIcon.setResource(item.iconKind(), item.id());
                    String display = (i18n.isRu() && item.labelRu() != null && !item.labelRu().isEmpty())
                            ? item.labelRu()
                            : item.label();
                    titleLbl.setText(display);
                    idLbl.setText(item.id() + "  [" + item.modId() + "]");
                    setGraphic(row);
                }
            }
        });

        listView.setOnMouseClicked(e -> {
            SuggestionEntry selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                applySelection(selected.id());
            }
        });

        listView.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                SuggestionEntry selected = listView.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    applySelection(selected.id());
                    e.consume();
                }
            } else if (e.getCode() == KeyCode.ESCAPE) {
                popup.hide();
                e.consume();
            }
        });

        popup.getContent().add(listView);
    }

    private void wireEvents() {
        textField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (updatingInternally) return;
            String val = newVal == null ? "" : newVal;
            updateVisualFeedback(val);
            if (onValueChanged != null) {
                onValueChanged.accept(val.trim());
            }
            if (textField.isFocused()) {
                refreshSuggestions(val);
                if (!listView.getItems().isEmpty()) {
                    showPopup();
                } else {
                    popup.hide();
                }
            }
        });

        textField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DOWN && popup.isShowing()) {
                listView.requestFocus();
                listView.getSelectionModel().selectFirst();
                e.consume();
            } else if (e.getCode() == KeyCode.ESCAPE) {
                popup.hide();
            }
        });
    }

    private void applySelection(String id) {
        setValue(id);
        popup.hide();
        if (onValueChanged != null) {
            onValueChanged.accept(id);
        }
    }

    private void showPopup() {
        if (getScene() == null || getScene().getWindow() == null) return;
        Bounds bounds = textField.localToScreen(textField.getBoundsInLocal());
        if (bounds == null) return;
        listView.setPrefWidth(Math.max(360, textField.getWidth() + 36));
        popup.show(getScene().getWindow(), bounds.getMinX(), bounds.getMaxY() + 2);
    }

    private void refreshSuggestions(String queryRaw) {
        ItemCatalog cat = catalogVm.catalogProperty().get();
        if (cat == null) {
            listView.getItems().clear();
            return;
        }

        String q = queryRaw == null ? "" : queryRaw.trim().toLowerCase(Locale.ROOT);
        boolean isFluid = mode == Mode.FLUID_INGREDIENT || mode == Mode.FLUID_OUTPUT;
        boolean allowTags = mode == Mode.ITEM_INGREDIENT || mode == Mode.FLUID_INGREDIENT;
        String iconKind = isFluid ? "fluid" : "item";

        List<SuggestionEntry> matches = new ArrayList<>(60);

        if (isFluid) {
            for (CatalogTag fl : cat.fluids()) {
                if (matchesQuery(fl.id(), fl.label(), fl.labelRu(), q)) {
                    matches.add(new SuggestionEntry(fl.id(), fl.label(), fl.labelRu(), fl.modId(), false, iconKind));
                    if (matches.size() >= 60) break;
                }
            }
            if (allowTags && matches.size() < 60) {
                for (CatalogTag tag : cat.fluidTags()) {
                    if (matchesQuery(tag.id(), tag.label(), tag.labelRu(), q)) {
                        matches.add(new SuggestionEntry(tag.id(), tag.label(), tag.labelRu(), tag.modId(), true, iconKind));
                        if (matches.size() >= 60) break;
                    }
                }
            }
        } else {
            for (CatalogItem it : cat.items()) {
                if (matchesQuery(it.id(), it.label(), it.labelRu(), q)) {
                    matches.add(new SuggestionEntry(it.id(), it.label(), it.labelRu(), it.modId(), false, iconKind));
                    if (matches.size() >= 60) break;
                }
            }
            if (allowTags && matches.size() < 60) {
                for (CatalogTag tag : cat.itemTags()) {
                    if (matchesQuery(tag.id(), tag.label(), tag.labelRu(), q)) {
                        matches.add(new SuggestionEntry(tag.id(), tag.label(), tag.labelRu(), tag.modId(), true, iconKind));
                        if (matches.size() >= 60) break;
                    }
                }
            }
        }

        listView.getItems().setAll(matches);
    }

    private static boolean matchesQuery(String id, String label, String labelRu, String q) {
        if (q.isEmpty()) return true;
        if (id != null && id.toLowerCase(Locale.ROOT).contains(q)) return true;
        if (label != null && label.toLowerCase(Locale.ROOT).contains(q)) return true;
        return labelRu != null && labelRu.toLowerCase(Locale.ROOT).contains(q);
    }

    private void updateVisualFeedback(String value) {
        String iconKind = (mode == Mode.FLUID_INGREDIENT || mode == Mode.FLUID_OUTPUT) ? "fluid" : "item";
        iconView.setResource(iconKind, value);

        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            textField.setStyle("");
            statusHint.setVisible(false);
            statusHint.setManaged(false);
            return;
        }

        boolean validFormat = (mode == Mode.ITEM_OUTPUT || mode == Mode.FLUID_OUTPUT)
                ? IdentifierValidator.isValidOutputId(trimmed)
                : IdentifierValidator.isValidIngredientId(trimmed);

        if (!validFormat) {
            textField.setStyle("-fx-border-color: #e5484d; -fx-border-radius: 4;");
            statusHint.setText(i18n.tr(
                    mode == Mode.ITEM_OUTPUT || mode == Mode.FLUID_OUTPUT
                            ? "Неверный ID выхода (теги # запрещены)"
                            : "Неверный формат ID (нужно namespace:id)",
                    mode == Mode.ITEM_OUTPUT || mode == Mode.FLUID_OUTPUT
                            ? "Invalid output ID (tags # not allowed)"
                            : "Invalid ID format (expected namespace:id)"
            ));
            statusHint.setStyle("-fx-font-size: 11px; -fx-text-fill: #e5484d;");
            statusHint.setVisible(true);
            statusHint.setManaged(true);
        } else if (!catalogVm.isItemKnown(trimmed)) {
            textField.setStyle("-fx-border-color: #f5a524; -fx-border-radius: 4;");
            statusHint.setText(i18n.tr("Не найдено в каталоге (можно использовать)", "Not in loaded catalog (still valid)"));
            statusHint.setStyle("-fx-font-size: 11px; -fx-text-fill: #f5a524;");
            statusHint.setVisible(true);
            statusHint.setManaged(true);
        } else {
            textField.setStyle("");
            String display = catalogVm.getDisplayName(trimmed);
            statusHint.setText(display);
            statusHint.setStyle("-fx-font-size: 11px; -fx-opacity: 0.7;");
            statusHint.setVisible(true);
            statusHint.setManaged(true);
        }
    }
}
