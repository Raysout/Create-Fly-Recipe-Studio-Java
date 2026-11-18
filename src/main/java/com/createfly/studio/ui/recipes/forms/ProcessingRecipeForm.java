package com.createfly.studio.ui.recipes.forms;

import com.createfly.studio.model.recipe.*;
import com.createfly.studio.ui.inputs.ResourceIdField;
import com.createfly.studio.ui.inputs.ResultListEditor;
import com.createfly.studio.util.Measurements;
import com.createfly.studio.viewmodel.CatalogViewModel;
import com.createfly.studio.viewmodel.I18n;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class ProcessingRecipeForm extends VBox {
    public ProcessingRecipeForm(
            CatalogViewModel catalogVm,
            I18n i18n,
            ProcessingRecipeData initial,
            Consumer<RecipeData> onChange
    ) {
        setSpacing(14);
        final ProcessingRecipeData[] current = { initial };

        Label ingLbl = new Label(i18n.tr("Входной ингредиент", "Input Ingredient"));
        ingLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");

        ResourceIdField ingField = new ResourceIdField(
                catalogVm, i18n, ResourceIdField.Mode.ITEM_INGREDIENT, "minecraft:iron_ingot / #c:ingots/iron"
        );
        ingField.setValue(initial.ingredient() != null ? initial.ingredient().item() : "");
        ingField.setOnValueChanged(newId -> {
            current[0] = new ProcessingRecipeData(
                    current[0].category(),
                    new ItemIngredient(newId, 1),
                    current[0].results(),
                    current[0].processingTime()
            );
            onChange.accept(current[0]);
        });

        getChildren().addAll(ingLbl, ingField);

        boolean supportsTime = initial.category() == RecipeCategory.CRUSHING || initial.category() == RecipeCategory.SAWING;
        if (supportsTime) {
            int defaultTicks = initial.processingTime() != null
                    ? initial.processingTime()
                    : (initial.category() == RecipeCategory.CRUSHING ? 150 : 200);
            double initSeconds = Math.max(0.5, Measurements.ticksToSeconds(defaultTicks));

            Spinner<Double> secSpinner = new Spinner<>(0.5, 600.0, initSeconds, 0.5);
            secSpinner.setEditable(true);
            secSpinner.setPrefWidth(110);

            Label ticksHint = new Label("(" + defaultTicks + " " + i18n.tr("тиков", "ticks") + ")");
            ticksHint.setStyle("-fx-opacity: 0.7; -fx-font-size: 12px;");

            secSpinner.valueProperty().addListener((obs, oldV, newSec) -> {
                if (newSec != null) {
                    int ticks = Measurements.secondsToTicks(newSec);
                    ticksHint.setText("(" + ticks + " " + i18n.tr("тиков", "ticks") + ")");
                    current[0] = new ProcessingRecipeData(
                            current[0].category(),
                            current[0].ingredient(),
                            current[0].results(),
                            ticks
                    );
                    onChange.accept(current[0]);
                }
            });

            HBox timeRow = new HBox(8,
                    new Label(i18n.tr("Время обработки (сек):", "Processing Time (sec):")),
                    secSpinner,
                    ticksHint
            );
            timeRow.setAlignment(Pos.CENTER_LEFT);
            getChildren().add(timeRow);
        }

        boolean singleResult = initial.category() == RecipeCategory.SANDPAPER_POLISHING;
        int maxResults = switch (initial.category()) {
            case SANDPAPER_POLISHING -> 1;
            case CRUSHING -> 7;
            default -> 4;
        };

        ResultListEditor resultEditor = new ResultListEditor(
                catalogVm,
                i18n,
                i18n.tr("Результаты", "Outputs"),
                maxResults,
                !singleResult
        );
        resultEditor.setResults(initial.results());
        resultEditor.setOnChange(newResults -> {
            current[0] = new ProcessingRecipeData(
                    current[0].category(),
                    current[0].ingredient(),
                    newResults,
                    current[0].processingTime()
            );
            onChange.accept(current[0]);
        });

        getChildren().add(resultEditor);
    }
}
