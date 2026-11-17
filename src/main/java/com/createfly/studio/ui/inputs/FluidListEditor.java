package com.createfly.studio.ui.inputs;

import com.createfly.studio.model.recipe.FluidIngredientData;
import com.createfly.studio.model.recipe.FluidResultData;
import com.createfly.studio.util.Measurements;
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

public class FluidListEditor extends VBox {
    private final CatalogViewModel catalogVm;
    private final I18n i18n;
    private final boolean isOutput;
    private final int maxItems;
    private final VBox rowsBox = new VBox(8);
    private final Label emptyLabel = new Label();
    private final Button addBtn = new Button();

    private List<FluidRow> rows = new ArrayList<>();
    private Consumer<List<FluidIngredientData>> onIngredientChange;
    private Consumer<List<FluidResultData>> onResultChange;

    private record FluidRow(String fluid, int amountDroplets) {}

    public FluidListEditor(CatalogViewModel catalogVm, I18n i18n, String titleText, boolean isOutput, int maxItems) {
        this.catalogVm = catalogVm;
        this.i18n = i18n;
        this.isOutput = isOutput;
        this.maxItems = maxItems;

        setSpacing(8);

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label(titleText);
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        HBox spacer = new HBox();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        addBtn.setText("+ " + i18n.tr("Добавить жидкость", "Add Fluid"));
        addBtn.setOnAction(e -> {
            if (rows.size() >= maxItems) return;
            rows.add(new FluidRow("", Measurements.DROPLETS_PER_BUCKET));
            rebuildRows();
            fireChange();
        });

        header.getChildren().addAll(title, spacer, addBtn);

        emptyLabel.setText(i18n.tr("Жидкости не добавлены.", "No fluids added."));
        emptyLabel.setStyle("-fx-font-size: 12px; -fx-opacity: 0.65;");

        getChildren().addAll(header, rowsBox, emptyLabel);
        rebuildRows();
    }

    public void setFluidIngredients(List<FluidIngredientData> list) {
        this.rows = new ArrayList<>();
        if (list != null) {
            list.forEach(f -> rows.add(new FluidRow(f.fluid(), f.amount())));
        }
        rebuildRows();
    }

    public void setFluidResults(List<FluidResultData> list) {
        this.rows = new ArrayList<>();
        if (list != null) {
            list.forEach(f -> rows.add(new FluidRow(f.fluid(), f.amount())));
        }
        rebuildRows();
    }

    public void setOnIngredientChange(Consumer<List<FluidIngredientData>> listener) {
        this.onIngredientChange = listener;
    }

    public void setOnResultChange(Consumer<List<FluidResultData>> listener) {
        this.onResultChange = listener;
    }

    private void rebuildRows() {
        rowsBox.getChildren().clear();
        boolean isEmpty = rows.isEmpty();
        emptyLabel.setVisible(isEmpty);
        emptyLabel.setManaged(isEmpty);
        addBtn.setDisable(rows.size() >= maxItems);

        for (int i = 0; i < rows.size(); i++) {
            final int idx = i;
            FluidRow item = rows.get(i);

            HBox row = new HBox(8);
            row.setAlignment(Pos.TOP_LEFT);

            ResourceIdField idField = new ResourceIdField(
                    catalogVm,
                    i18n,
                    isOutput ? ResourceIdField.Mode.FLUID_OUTPUT : ResourceIdField.Mode.FLUID_INGREDIENT,
                    "minecraft:water"
            );
            idField.setValue(item.fluid());
            HBox.setHgrow(idField, Priority.ALWAYS);
            idField.setOnValueChanged(newId -> {
                rows.set(idx, new FluidRow(newId, rows.get(idx).amountDroplets()));
                fireChange();
            });

            int mbInitial = Math.max(1, Measurements.dropletsToMb(item.amountDroplets()));
            Spinner<Integer> mbSpinner = new Spinner<>(1, 100_000, mbInitial, 50);
            mbSpinner.setEditable(true);
            mbSpinner.setPrefWidth(100);
            mbSpinner.valueProperty().addListener((obs, oldV, newV) -> {
                if (newV != null) {
                    rows.set(idx, new FluidRow(rows.get(idx).fluid(), Measurements.mbToDroplets(newV)));
                    fireChange();
                }
            });

            Label mbLabel = new Label("mB");
            mbLabel.setStyle("-fx-padding: 6 0 0 0;");

            Button removeBtn = new Button("✕");
            removeBtn.setOnAction(e -> {
                rows.remove(idx);
                rebuildRows();
                fireChange();
            });

            row.getChildren().addAll(idField, mbSpinner, mbLabel, removeBtn);
            rowsBox.getChildren().add(row);
        }
    }

    private void fireChange() {
        if (isOutput && onResultChange != null) {
            onResultChange.accept(rows.stream().map(r -> new FluidResultData(r.fluid(), r.amountDroplets())).toList());
        } else if (!isOutput && onIngredientChange != null) {
            onIngredientChange.accept(rows.stream().map(r -> new FluidIngredientData(r.fluid(), r.amountDroplets())).toList());
        }
    }
}
