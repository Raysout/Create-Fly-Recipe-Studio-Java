package com.createfly.studio.ui.recipes.forms;

import com.createfly.studio.model.recipe.BasinRecipeData;
import com.createfly.studio.model.recipe.RecipeCategory;
import com.createfly.studio.model.recipe.RecipeData;
import com.createfly.studio.ui.inputs.FluidListEditor;
import com.createfly.studio.ui.inputs.IngredientListEditor;
import com.createfly.studio.ui.inputs.ResultListEditor;
import com.createfly.studio.viewmodel.CatalogViewModel;
import com.createfly.studio.viewmodel.I18n;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Consumer;

public class BasinRecipeForm extends VBox {
    public BasinRecipeForm(
            CatalogViewModel catalogVm,
            I18n i18n,
            BasinRecipeData initial,
            Consumer<RecipeData> onChange
    ) {
        setSpacing(14);
        final BasinRecipeData[] current = { initial };
        boolean isMixing = initial.category() == RecipeCategory.MIXING;

        // Heat Requirement
        ComboBox<String> heatBox = new ComboBox<>();
        heatBox.getItems().setAll("none", "heated", "superheated");
        heatBox.setValue(initial.heatRequirement().isEmpty() ? "none" : initial.heatRequirement());
        heatBox.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : heatLabel(i18n, item));
            }
        });
        heatBox.setButtonCell(new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : heatLabel(i18n, item));
            }
        });
        heatBox.valueProperty().addListener((obs, oldV, newHeat) -> {
            if (newHeat != null) {
                current[0] = new BasinRecipeData(
                        current[0].category(), current[0].ingredients(), current[0].fluidIngredients(),
                        current[0].results(), current[0].fluidResults(), newHeat, current[0].processingTime()
                );
                onChange.accept(current[0]);
            }
        });

        HBox heatRow = new HBox(10,
                new Label(i18n.tr("Требуемый нагрев:", "Heat Requirement:")),
                heatBox
        );
        heatRow.setAlignment(Pos.CENTER_LEFT);

        // Item Ingredients
        IngredientListEditor ingEditor = new IngredientListEditor(catalogVm, i18n, 9);
        ingEditor.setItems(initial.ingredients());
        ingEditor.setOnChange(newIngs -> {
            current[0] = new BasinRecipeData(
                    current[0].category(), newIngs, current[0].fluidIngredients(),
                    current[0].results(), current[0].fluidResults(), current[0].heatRequirement(), current[0].processingTime()
            );
            onChange.accept(current[0]);
        });

        // Fluid Ingredients
        FluidListEditor fluidIngEditor = new FluidListEditor(
                catalogVm, i18n, i18n.tr("Жидкие ингредиенты", "Fluid Ingredients"), false, 2
        );
        fluidIngEditor.setFluidIngredients(initial.fluidIngredients());
        fluidIngEditor.setOnIngredientChange(newFluids -> {
            current[0] = new BasinRecipeData(
                    current[0].category(), current[0].ingredients(), newFluids,
                    current[0].results(), current[0].fluidResults(), current[0].heatRequirement(), current[0].processingTime()
            );
            onChange.accept(current[0]);
        });

        // Item Results
        ResultListEditor resEditor = new ResultListEditor(
                catalogVm, i18n, i18n.tr("Предметные результаты", "Item Results"), 4, true
        );
        resEditor.setResults(initial.results());
        resEditor.setOnChange(newRes -> {
            current[0] = new BasinRecipeData(
                    current[0].category(), current[0].ingredients(), current[0].fluidIngredients(),
                    newRes, current[0].fluidResults(), current[0].heatRequirement(), current[0].processingTime()
            );
            onChange.accept(current[0]);
        });

        getChildren().addAll(heatRow, new Separator(), ingEditor, fluidIngEditor, new Separator(), resEditor);

        if (isMixing) {
            FluidListEditor fluidResEditor = new FluidListEditor(
                    catalogVm, i18n, i18n.tr("Жидкие результаты", "Fluid Results"), true, 2
            );
            fluidResEditor.setFluidResults(initial.fluidResults());
            fluidResEditor.setOnResultChange(newFluidRes -> {
                current[0] = new BasinRecipeData(
                        current[0].category(), current[0].ingredients(), current[0].fluidIngredients(),
                        current[0].results(), newFluidRes, current[0].heatRequirement(), current[0].processingTime()
                );
                onChange.accept(current[0]);
            });
            getChildren().add(fluidResEditor);
        }
    }

    private static String heatLabel(I18n i18n, String key) {
        return switch (key) {
            case "heated" -> i18n.tr("Нагрев (Blaze Burner)", "Heated (Kindled Blaze Burner)");
            case "superheated" -> i18n.tr("Супернагрев (Blaze Cake)", "Superheated (Seething Blaze Burner)");
            default -> i18n.tr("Без нагрева (Пассивный)", "None (Passive)");
        };
    }
}
