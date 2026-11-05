package com.createfly.studio.util;

import com.createfly.studio.model.recipe.*;

import java.util.List;
import java.util.Map;

public final class RecipeDefaults {
    private RecipeDefaults() {}

    public static RecipeData createEmptyRecipeData(RecipeCategory category) {
        return switch (category) {
            case MIXING, COMPACTING -> new BasinRecipeData(
                    category, List.of(), List.of(), List.of(), List.of(), "none", null
            );
            case CRUSHING, PRESSING, SAWING, SANDPAPER_POLISHING, SPLASHING, HAUNTING -> {
                Integer defaultTime = switch (category) {
                    case CRUSHING -> 150;
                    case SAWING -> 200;
                    default -> null;
                };
                yield new ProcessingRecipeData(
                        category, new ItemIngredient("", 1), List.of(), defaultTime
                );
            }
            case DEPLOYING, ITEM_APPLICATION -> new DeployingRecipeData(
                    category, new ItemIngredient("", 1), new ItemIngredient("", 1), List.of(), false
            );
            case FILLING -> new FluidHandlingRecipeData(
                    category, new ItemIngredient("", 1), new ItemResultData("", 1, null),
                    new FluidIngredientData("", 81000), null
            );
            case DRAINING -> new FluidHandlingRecipeData(
                    category, new ItemIngredient("", 1), new ItemResultData("", 1, null),
                    null, new FluidResultData("", 81000)
            );
            case MECHANICAL_CRAFTING -> new MechanicalCraftingRecipeData(
                    List.of("   ", "   ", "   "), Map.of(), new ItemResultData("", 1, null), false
            );
            case SEQUENCED_ASSEMBLY -> new SequencedAssemblyRecipeData(
                    new ItemIngredient("", 1), "", 1,
                    new ItemResultData("", 1, 1.0), List.of(), List.of()
            );
            case BULK_PROCESSING -> new BulkProcessingRecipeData(
                    "bulk_blasting", new ItemIngredient("", 1), new ItemResultData("", 1, null), 100, 0.1
            );
        };
    }
}
