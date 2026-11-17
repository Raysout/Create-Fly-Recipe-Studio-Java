package com.createfly.studio.ui.inputs;

import com.createfly.studio.model.recipe.ItemIngredient;
import com.createfly.studio.viewmodel.CatalogViewModel;
import com.createfly.studio.viewmodel.I18n;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class IngredientListEditor extends VBox {
    private final CatalogViewModel catalogVm;
    private final I18n i18n;
    private final int maxItems;
    private final VBox rowsBox = new VBox(8);
    private final Label emptyLabel = new Label();
    private final Button addBtn = new Button();

    private List<ItemIngredient> items = new ArrayList<>();
    private Consumer<List<ItemIngredient>> onChange;

    public IngredientListEditor(CatalogViewModel catalogVm, I18n i18n, int maxItems) {
        this.catalogVm = catalogVm;
        this.i18n = i18n;
        this.maxItems = maxItems;

        setSpacing(8);

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label(i18n.tr("Предметные ингредиенты", "Item Ingredients"));
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        addBtn.setText("+ " + i18n.tr("Добавить предмет", "Add Item"));
        addBtn.setOnAction(e -> {
            if (items.size() >= maxItems) return;
            items.add(new ItemIngredient("", 1));
            rebuildRows();
            fireChange();
        });

        header.getChildren().addAll(title, spacer, addBtn);

        emptyLabel.setText(i18n.tr("Ингредиенты не добавлены.", "No item ingredients added."));
        emptyLabel.setStyle("-fx-font-size: 12px; -fx-opacity: 0.65;");

        getChildren().addAll(header, rowsBox, emptyLabel);
        rebuildRows();
    }

    public void setItems(List<ItemIngredient> list) {
        this.items = list == null ? new ArrayList<>() : new ArrayList<>(list);
        rebuildRows();
    }

    public void setOnChange(Consumer<List<ItemIngredient>> onChange) {
        this.onChange = onChange;
    }

    private void rebuildRows() {
        rowsBox.getChildren().clear();
        boolean isEmpty = items.isEmpty();
        emptyLabel.setVisible(isEmpty);
        emptyLabel.setManaged(isEmpty);
        addBtn.setDisable(items.size() >= maxItems);

        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            ItemIngredient ing = items.get(i);

            HBox row = new HBox(8);
            row.setAlignment(Pos.TOP_LEFT);

            ResourceIdField idField = new ResourceIdField(
                    catalogVm, i18n, ResourceIdField.Mode.ITEM_INGREDIENT, "minecraft:iron_ingot / #c:ingots/iron"
            );
            idField.setValue(ing.item());
            HBox.setHgrow(idField, Priority.ALWAYS);
            idField.setOnValueChanged(newId -> {
                items.set(idx, new ItemIngredient(newId, items.get(idx).count()));
                fireChange();
            });

            Spinner<Integer> countSpinner = new Spinner<>(1, 64, Math.max(1, ing.count()));
            countSpinner.setEditable(true);
            countSpinner.setPrefWidth(78);
            countSpinner.valueProperty().addListener((obs, oldV, newV) -> {
                if (newV != null) {
                    items.set(idx, new ItemIngredient(items.get(idx).item(), newV));
                    fireChange();
                }
            });

            Button removeBtn = new Button("✕");
            removeBtn.setOnAction(e -> {
                items.remove(idx);
                rebuildRows();
                fireChange();
            });

            row.getChildren().addAll(idField, countSpinner, removeBtn);
            rowsBox.getChildren().add(row);
        }
    }

    private void fireChange() {
        if (onChange != null) {
            onChange.accept(List.copyOf(items));
        }
    }
}
