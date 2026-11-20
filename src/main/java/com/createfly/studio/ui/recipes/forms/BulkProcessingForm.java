package com.createfly.studio.ui.recipes.forms;

import com.createfly.studio.model.recipe.BulkProcessingRecipeData;
import com.createfly.studio.model.recipe.ItemIngredient;
import com.createfly.studio.model.recipe.ItemResultData;
import com.createfly.studio.model.recipe.RecipeData;
import com.createfly.studio.ui.inputs.ResourceIdField;
import com.createfly.studio.util.Measurements;
import com.createfly.studio.viewmodel.CatalogViewModel;
import com.createfly.studio.viewmodel.I18n;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class BulkProcessingForm extends VBox {
    public BulkProcessingForm(
            CatalogViewModel catalogVm,
            I18n i18n,
            BulkProcessingRecipeData initial,
            Consumer<RecipeData> onChange
    ) {
        setSpacing(14);
        final BulkProcessingRecipeData[] current = { initial };

        ComboBox<String> modeBox = new ComboBox<>();
        modeBox.getItems().setAll("bulk_blasting", "bulk_smoking", "bulk_smelting");
        modeBox.setValue(initial.mode().isEmpty() ? "bulk_blasting" : initial.mode());
        modeBox.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : modeLabel(i18n, item));
            }
        });
        modeBox.setButtonCell(new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : modeLabel(i18n, item));
            }
        });
        modeBox.valueProperty().addListener((o, a, newMode) -> {
            if (newMode != null) {
                current[0] = new BulkProcessingRecipeData(
                        newMode, current[0].ingredient(), current[0].result(),
                        current[0].cookingTime(), current[0].experience()
                );
                onChange.accept(current[0]);
            }
        });

        HBox modeRow = new HBox(10, new Label(i18n.tr("Режим веера:", "Bulk Mode:")), modeBox);
        modeRow.setAlignment(Pos.CENTER_LEFT);

        Label inLbl = new Label(i18n.tr("Исходный предмет", "Raw Ingredient Item"));
        inLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        ResourceIdField inField = new ResourceIdField(
                catalogVm, i18n, ResourceIdField.Mode.ITEM_INGREDIENT, "create:crushed_raw_copper"
        );
        inField.setValue(initial.ingredient() != null ? initial.ingredient().item() : "");
        inField.setOnValueChanged(newId -> {
            current[0] = new BulkProcessingRecipeData(
                    current[0].mode(), new ItemIngredient(newId, 1),
                    current[0].result(), current[0].cookingTime(), current[0].experience()
            );
            onChange.accept(current[0]);
        });

        Label outLbl = new Label(i18n.tr("Итоговый предмет", "Processed Result Item"));
        outLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        ResourceIdField outField = new ResourceIdField(
                catalogVm, i18n, ResourceIdField.Mode.ITEM_OUTPUT, "minecraft:copper_ingot"
        );
        outField.setValue(initial.result() != null ? initial.result().item() : "");
        outField.setOnValueChanged(newId -> {
            current[0] = new BulkProcessingRecipeData(
                    current[0].mode(), current[0].ingredient(),
                    new ItemResultData(newId, 1, null),
                    current[0].cookingTime(), current[0].experience()
            );
            onChange.accept(current[0]);
        });

        int initTicks = initial.cookingTime() != null ? initial.cookingTime() : 100;
        Spinner<Double> secSpinner = new Spinner<>(0.5, 600.0, Math.max(0.5, Measurements.ticksToSeconds(initTicks)), 0.5);
        secSpinner.setEditable(true);
        secSpinner.setPrefWidth(100);
        secSpinner.valueProperty().addListener((o, a, newSec) -> {
            if (newSec != null) {
                current[0] = new BulkProcessingRecipeData(
                        current[0].mode(), current[0].ingredient(), current[0].result(),
                        Measurements.secondsToTicks(newSec), current[0].experience()
                );
                onChange.accept(current[0]);
            }
        });

        double initXp = initial.experience() != null ? initial.experience() : 0.1;
        Spinner<Double> xpSpinner = new Spinner<>(0.0, 100.0, initXp, 0.1);
        xpSpinner.setEditable(true);
        xpSpinner.setPrefWidth(90);
        xpSpinner.valueProperty().addListener((o, a, newXp) -> {
            if (newXp != null) {
                current[0] = new BulkProcessingRecipeData(
                        current[0].mode(), current[0].ingredient(), current[0].result(),
                        current[0].cookingTime(), newXp
                );
                onChange.accept(current[0]);
            }
        });

        HBox paramsRow = new HBox(12,
                new Label(i18n.tr("Время (сек):", "Time (sec):")), secSpinner,
                new Label(i18n.tr("Опыт (XP):", "XP:")), xpSpinner
        );
        paramsRow.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(modeRow, inLbl, inField, outLbl, outField, paramsRow);
    }

    private static String modeLabel(I18n i18n, String mode) {
        return switch (mode) {
            case "bulk_smoking" -> i18n.tr("Массовое копчение (Огонь/Костёр)", "Bulk Smoking (Fire/Campfire)");
            case "bulk_smelting" -> i18n.tr("Массовая плавка (Печь)", "Bulk Smelting");
            default -> i18n.tr("Массовый обжиг (Лава)", "Bulk Blasting (Lava)");
        };
    }
}
