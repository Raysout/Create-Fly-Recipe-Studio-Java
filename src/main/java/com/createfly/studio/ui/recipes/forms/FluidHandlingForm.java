package com.createfly.studio.ui.recipes.forms;

import com.createfly.studio.model.recipe.*;
import com.createfly.studio.ui.inputs.ResourceIdField;
import com.createfly.studio.util.Measurements;
import com.createfly.studio.viewmodel.CatalogViewModel;
import com.createfly.studio.viewmodel.I18n;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class FluidHandlingForm extends VBox {
    public FluidHandlingForm(
            CatalogViewModel catalogVm,
            I18n i18n,
            FluidHandlingRecipeData initial,
            Consumer<RecipeData> onChange
    ) {
        setSpacing(14);
        final FluidHandlingRecipeData[] current = { initial };
        boolean isFilling = initial.category() == RecipeCategory.FILLING;

        Label itemInLbl = new Label(isFilling
                ? i18n.tr("Предмет для наполнения (базовый)", "Item to Fill (Base Container)")
                : i18n.tr("Предмет для слива (полный контейнер)", "Item to Drain (Filled Container)"));
        itemInLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        ResourceIdField itemInField = new ResourceIdField(
                catalogVm, i18n, ResourceIdField.Mode.ITEM_INGREDIENT, "minecraft:glass_bottle"
        );
        itemInField.setValue(initial.ingredient() != null ? initial.ingredient().item() : "");
        itemInField.setOnValueChanged(newId -> {
            current[0] = new FluidHandlingRecipeData(
                    current[0].category(),
                    new ItemIngredient(newId, 1),
                    current[0].result(),
                    current[0].fluidIngredient(),
                    current[0].fluidResult()
            );
            onChange.accept(current[0]);
        });

        Label fluidLbl = new Label(isFilling
                ? i18n.tr("Заливаемая жидкость", "Fluid Ingredient to Pour")
                : i18n.tr("Извлекаемая жидкость", "Extracted Fluid Result"));
        fluidLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        ResourceIdField fluidField = new ResourceIdField(
                catalogVm,
                i18n,
                isFilling ? ResourceIdField.Mode.FLUID_INGREDIENT : ResourceIdField.Mode.FLUID_OUTPUT,
                "minecraft:water"
        );
        String initFluid = isFilling
                ? (initial.fluidIngredient() != null ? initial.fluidIngredient().fluid() : "")
                : (initial.fluidResult() != null ? initial.fluidResult().fluid() : "");
        int initDroplets = isFilling
                ? (initial.fluidIngredient() != null ? initial.fluidIngredient().amount() : Measurements.DROPLETS_PER_BUCKET)
                : (initial.fluidResult() != null ? initial.fluidResult().amount() : Measurements.DROPLETS_PER_BUCKET);
        fluidField.setValue(initFluid);

        int initMb = Math.max(1, Measurements.dropletsToMb(initDroplets));
        Spinner<Integer> mbSpinner = new Spinner<>(1, 100_000, initMb, 50);
        mbSpinner.setEditable(true);
        mbSpinner.setPrefWidth(110);
        Label dropletHint = new Label("(" + initDroplets + " droplets)");
        dropletHint.setStyle("-fx-opacity: 0.7; -fx-font-size: 12px;");

        Runnable syncFluid = () -> {
            String flId = fluidField.getValue();
            int mb = mbSpinner.getValue() == null ? 1000 : mbSpinner.getValue();
            int droplets = Measurements.mbToDroplets(mb);
            dropletHint.setText("(" + droplets + " droplets)");
            if (isFilling) {
                current[0] = new FluidHandlingRecipeData(
                        current[0].category(),
                        current[0].ingredient(),
                        current[0].result(),
                        new FluidIngredientData(flId, droplets),
                        null
                );
            } else {
                current[0] = new FluidHandlingRecipeData(
                        current[0].category(),
                        current[0].ingredient(),
                        current[0].result(),
                        null,
                        new FluidResultData(flId, droplets)
                );
            }
            onChange.accept(current[0]);
        };

        fluidField.setOnValueChanged(id -> syncFluid.run());
        mbSpinner.valueProperty().addListener((o, a, b) -> syncFluid.run());

        Button preset250 = new Button("250 mB");
        preset250.setOnAction(e -> mbSpinner.getValueFactory().setValue(250));
        Button preset500 = new Button("500 mB");
        preset500.setOnAction(e -> mbSpinner.getValueFactory().setValue(500));
        Button preset1000 = new Button("1000 mB (1B)");
        preset1000.setOnAction(e -> mbSpinner.getValueFactory().setValue(1000));

        HBox amountRow = new HBox(8, mbSpinner, new Label("mB"), dropletHint, preset250, preset500, preset1000);
        amountRow.setAlignment(Pos.CENTER_LEFT);

        Label itemOutLbl = new Label(isFilling
                ? i18n.tr("Итоговый предмет", "Filled Output Item")
                : i18n.tr("Пустой контейнер на выходе", "Empty Container Output"));
        itemOutLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        ResourceIdField itemOutField = new ResourceIdField(
                catalogVm, i18n, ResourceIdField.Mode.ITEM_OUTPUT, "create:blaze_cake"
        );
        itemOutField.setValue(initial.result() != null ? initial.result().item() : "");
        itemOutField.setOnValueChanged(newId -> {
            current[0] = new FluidHandlingRecipeData(
                    current[0].category(),
                    current[0].ingredient(),
                    new ItemResultData(newId, 1, null),
                    current[0].fluidIngredient(),
                    current[0].fluidResult()
            );
            onChange.accept(current[0]);
        });

        getChildren().addAll(itemInLbl, itemInField, fluidLbl, fluidField, amountRow, itemOutLbl, itemOutField);
    }
}
