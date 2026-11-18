package com.createfly.studio.ui.recipes.forms;

import com.createfly.studio.model.recipe.DeployingRecipeData;
import com.createfly.studio.model.recipe.ItemIngredient;
import com.createfly.studio.model.recipe.RecipeCategory;
import com.createfly.studio.model.recipe.RecipeData;
import com.createfly.studio.ui.inputs.ResourceIdField;
import com.createfly.studio.ui.inputs.ResultListEditor;
import com.createfly.studio.viewmodel.CatalogViewModel;
import com.createfly.studio.viewmodel.I18n;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public class DeployingForm extends VBox {
    public DeployingForm(
            CatalogViewModel catalogVm,
            I18n i18n,
            DeployingRecipeData initial,
            Consumer<RecipeData> onChange
    ) {
        setSpacing(14);
        final DeployingRecipeData[] current = { initial };
        boolean isDeploying = initial.category() == RecipeCategory.DEPLOYING;

        Label targetLbl = new Label(i18n.tr("Цель (Базовый блок / предмет)", "Target (Base Block / Item)"));
        targetLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        ResourceIdField targetField = new ResourceIdField(
                catalogVm, i18n, ResourceIdField.Mode.ITEM_INGREDIENT, "minecraft:stripped_oak_log"
        );
        targetField.setValue(initial.target() != null ? initial.target().item() : "");
        targetField.setOnValueChanged(newId -> {
            current[0] = new DeployingRecipeData(
                    current[0].category(),
                    new ItemIngredient(newId, 1),
                    current[0].ingredient(),
                    current[0].results(),
                    current[0].keepHeldItem()
            );
            onChange.accept(current[0]);
        });

        Label heldLbl = new Label(isDeploying
                ? i18n.tr("Предмет в руке деплойера", "Deployer Held Item")
                : i18n.tr("Применяемый предмет", "Applied Item"));
        heldLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        ResourceIdField ingField = new ResourceIdField(
                catalogVm, i18n, ResourceIdField.Mode.ITEM_INGREDIENT, "create:andesite_alloy"
        );
        ingField.setValue(initial.ingredient() != null ? initial.ingredient().item() : "");
        ingField.setOnValueChanged(newId -> {
            current[0] = new DeployingRecipeData(
                    current[0].category(),
                    current[0].target(),
                    new ItemIngredient(newId, 1),
                    current[0].results(),
                    current[0].keepHeldItem()
            );
            onChange.accept(current[0]);
        });

        CheckBox keepHeld = new CheckBox(i18n.tr(
                "Сохранять предмет в руке (не расходовать инструмент)",
                "Keep Held Item (do not consume tool/item)"
        ));
        keepHeld.setSelected(initial.keepHeldItem());
        keepHeld.selectedProperty().addListener((obs, oldV, newVal) -> {
            current[0] = new DeployingRecipeData(
                    current[0].category(),
                    current[0].target(),
                    current[0].ingredient(),
                    current[0].results(),
                    newVal
            );
            onChange.accept(current[0]);
        });

        ResultListEditor resultEditor = new ResultListEditor(
                catalogVm, i18n, i18n.tr("Результаты", "Outputs"), 4, true
        );
        resultEditor.setResults(initial.results());
        resultEditor.setOnChange(newRes -> {
            current[0] = new DeployingRecipeData(
                    current[0].category(),
                    current[0].target(),
                    current[0].ingredient(),
                    newRes,
                    current[0].keepHeldItem()
            );
            onChange.accept(current[0]);
        });

        getChildren().addAll(targetLbl, targetField, heldLbl, ingField, keepHeld, resultEditor);
    }
}
