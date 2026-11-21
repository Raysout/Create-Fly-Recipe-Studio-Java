package com.createfly.studio.ui.recipes;

import com.createfly.studio.model.recipe.*;
import com.createfly.studio.ui.recipes.forms.*;
import com.createfly.studio.viewmodel.CatalogViewModel;
import com.createfly.studio.viewmodel.I18n;
import javafx.scene.Node;

import java.util.function.Consumer;

public final class RecipeFormRouter {
    private RecipeFormRouter() {}

    public static Node createForm(
            CatalogViewModel catalogVm,
            I18n i18n,
            RecipeData data,
            Consumer<RecipeData> onChange
    ) {
        return switch (data) {
            case BasinRecipeData b -> new BasinRecipeForm(catalogVm, i18n, b, onChange);
            case ProcessingRecipeData p -> new ProcessingRecipeForm(catalogVm, i18n, p, onChange);
            case DeployingRecipeData d -> new DeployingForm(catalogVm, i18n, d, onChange);
            case FluidHandlingRecipeData f -> new FluidHandlingForm(catalogVm, i18n, f, onChange);
            case MechanicalCraftingRecipeData m -> new MechanicalCraftingForm(catalogVm, i18n, m, onChange);
            case SequencedAssemblyRecipeData s -> new SequencedAssemblyForm(catalogVm, i18n, s, onChange);
            case BulkProcessingRecipeData bp -> new BulkProcessingForm(catalogVm, i18n, bp, onChange);
        };
    }
}
