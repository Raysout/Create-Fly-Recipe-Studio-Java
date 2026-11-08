package com.createfly.studio.compiler;

import com.createfly.studio.model.recipe.*;
import com.createfly.studio.service.JsonMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Map;

public final class RecipeCompiler {
    private static final ObjectMapper MAPPER = JsonMapper.get();

    private RecipeCompiler() {}

    public static ObjectNode compileRecipeJson(RecipeData recipe) {
        return switch (recipe) {
            case BasinRecipeData data -> {
                if (data.category() == RecipeCategory.MIXING) {
                    ObjectNode obj = MAPPER.createObjectNode();
                    obj.put("type", "create:mixing");
                    obj.set("ingredients", compileItemIngredientsArray(data.ingredients()));
                    obj.set("results", compileItemResultsArray(data.results()));
                    if (!data.fluidIngredients().isEmpty()) {
                        obj.set("fluid_ingredients", compileFluidIngredientsArray(data.fluidIngredients()));
                    }
                    if (!data.fluidResults().isEmpty()) {
                        obj.set("fluid_results", compileFluidResultsArray(data.fluidResults()));
                    }
                    if (!data.heatRequirement().isEmpty() && !"none".equals(data.heatRequirement())) {
                        obj.put("heat_requirement", data.heatRequirement());
                    }
                    if (data.processingTime() != null) {
                        obj.put("processing_time", data.processingTime());
                    }
                    yield obj;
                } else {
                    ObjectNode obj = MAPPER.createObjectNode();
                    obj.put("type", "create:compacting");
                    obj.set("ingredients", compileItemIngredientsArray(data.ingredients()));
                    obj.set("results", compileItemResultsArray(data.results()));
                    if (!data.fluidIngredients().isEmpty()) {
                        obj.set("fluid_ingredients", compileFluidIngredientsArray(data.fluidIngredients()));
                    }
                    if (!data.heatRequirement().isEmpty() && !"none".equals(data.heatRequirement())) {
                        obj.put("heat_requirement", data.heatRequirement());
                    }
                    yield obj;
                }
            }

            case ProcessingRecipeData data -> switch (data.category()) {
                case CRUSHING -> {
                    ObjectNode obj = MAPPER.createObjectNode();
                    obj.put("type", "create:crushing");
                    obj.put("ingredient", data.ingredient().item());
                    obj.put("processing_time", data.processingTime() != null ? data.processingTime() : 150);
                    obj.set("results", compileItemResultsArray(data.results()));
                    yield obj;
                }
                case PRESSING -> {
                    ObjectNode obj = MAPPER.createObjectNode();
                    obj.put("type", "create:pressing");
                    obj.put("ingredient", data.ingredient().item());
                    obj.set("results", compileItemResultsArray(data.results()));
                    yield obj;
                }
                case SAWING -> {
                    ObjectNode obj = MAPPER.createObjectNode();
                    obj.put("type", "create:cutting");
                    obj.put("ingredient", data.ingredient().item());
                    obj.put("processing_time", data.processingTime() != null ? data.processingTime() : 200);
                    obj.set("results", compileItemResultsArray(data.results()));
                    yield obj;
                }
                case SANDPAPER_POLISHING -> {
                    ObjectNode resultObj = data.results().isEmpty()
                            ? MAPPER.createObjectNode().put("id", "minecraft:air")
                            : compileSingleItemResult(data.results().getFirst());
                    ObjectNode obj = MAPPER.createObjectNode();
                    obj.put("type", "create:sandpaper_polishing");
                    obj.put("ingredient", data.ingredient().item());
                    obj.set("result", resultObj);
                    yield obj;
                }
                case SPLASHING -> {
                    ObjectNode obj = MAPPER.createObjectNode();
                    obj.put("type", "create:splashing");
                    obj.put("ingredient", data.ingredient().item());
                    obj.set("results", compileItemResultsArray(data.results()));
                    yield obj;
                }
                case HAUNTING -> {
                    ObjectNode obj = MAPPER.createObjectNode();
                    obj.put("type", "create:haunting");
                    obj.put("ingredient", data.ingredient().item());
                    obj.set("results", compileItemResultsArray(data.results()));
                    yield obj;
                }
                default -> throw new IllegalStateException("Unexpected category for ProcessingRecipeData: " + data.category());
            };

            case DeployingRecipeData data -> {
                String type = data.category() == RecipeCategory.DEPLOYING
                        ? "create:deploying"
                        : "create:item_application";
                ObjectNode obj = MAPPER.createObjectNode();
                obj.put("type", type);
                obj.put("target", data.target().item());
                obj.put("ingredient", data.ingredient().item());
                obj.set("results", compileItemResultsArray(data.results()));
                if (data.keepHeldItem()) {
                    obj.put("keep_held_item", true);
                }
                yield obj;
            }

            case FluidHandlingRecipeData data -> {
                if (data.category() == RecipeCategory.FILLING) {
                    ObjectNode fluidIng = data.fluidIngredient() != null
                            ? compileFluidIngredientObject(data.fluidIngredient())
                            : compileFluidIngredientObject(new FluidIngredientData("minecraft:water", 81000));
                    ObjectNode obj = MAPPER.createObjectNode();
                    obj.put("type", "create:filling");
                    obj.put("ingredient", data.ingredient().item());
                    obj.set("fluid_ingredient", fluidIng);
                    obj.set("result", compileSingleItemResult(data.result()));
                    yield obj;
                } else {
                    ObjectNode fluidRes = data.fluidResult() != null
                            ? compileSingleFluidResult(data.fluidResult())
                            : compileSingleFluidResult(new FluidResultData("minecraft:water", 81000));
                    ObjectNode obj = MAPPER.createObjectNode();
                    obj.put("type", "create:emptying");
                    obj.put("ingredient", data.ingredient().item());
                    obj.set("result", compileSingleItemResult(data.result()));
                    obj.set("fluid_result", fluidRes);
                    yield obj;
                }
            }

            case MechanicalCraftingRecipeData data -> {
                ObjectNode obj = MAPPER.createObjectNode();
                obj.put("type", "create:mechanical_crafting");
                ArrayNode patternArr = obj.putArray("pattern");
                data.pattern().forEach(patternArr::add);
                ObjectNode keyObj = obj.putObject("key");
                for (Map.Entry<String, ItemIngredient> entry : data.key().entrySet()) {
                    keyObj.put(entry.getKey(), entry.getValue().item());
                }
                obj.set("result", compileSingleItemResult(data.result()));
                if (data.acceptMirrored()) {
                    obj.put("accept_mirrored", true);
                }
                yield obj;
            }

            case SequencedAssemblyRecipeData data -> {
                ArrayNode seqArr = MAPPER.createArrayNode();
                for (SequencedAssemblyStep step : data.sequence()) {
                    switch (step) {
                        case SequencedAssemblyStep.DeployingStep dep -> {
                            ObjectNode stepObj = MAPPER.createObjectNode();
                            stepObj.put("type", "create:deploying");
                            stepObj.put("target", "$ingredient");
                            stepObj.put("ingredient", dep.ingredient().item());
                            stepObj.putArray("results").add("$result");
                            seqArr.add(stepObj);
                        }
                        case SequencedAssemblyStep.PressingStep ignored -> {
                            ObjectNode stepObj = MAPPER.createObjectNode();
                            stepObj.put("type", "create:pressing");
                            stepObj.put("ingredient", "$ingredient");
                            stepObj.putArray("results").add("$result");
                            seqArr.add(stepObj);
                        }
                        case SequencedAssemblyStep.CuttingStep cut -> {
                            ObjectNode stepObj = MAPPER.createObjectNode();
                            stepObj.put("type", "create:cutting");
                            stepObj.put("ingredient", "$ingredient");
                            stepObj.putArray("results").add("$result");
                            if (cut.processingTime() != null) {
                                stepObj.put("processing_time", cut.processingTime());
                            }
                            seqArr.add(stepObj);
                        }
                        case SequencedAssemblyStep.FillingStep fill -> {
                            ObjectNode stepObj = MAPPER.createObjectNode();
                            stepObj.put("type", "create:filling");
                            stepObj.put("ingredient", "$ingredient");
                            stepObj.set("fluid_ingredient", compileFluidIngredientObject(fill.fluidIngredient()));
                            stepObj.put("result", "$result");
                            seqArr.add(stepObj);
                        }
                    }
                }

                ObjectNode obj = MAPPER.createObjectNode();
                obj.put("type", "create:sequenced_assembly");
                obj.put("ingredient", data.ingredient().item());
                obj.putObject("transitional_item").put("id", data.transitionalItem());
                obj.set("result", compileSingleItemResult(data.result()));
                obj.put("loops", data.loops());
                obj.set("sequence", seqArr);
                if (!data.junks().isEmpty()) {
                    obj.set("junks", compileItemResultsArray(data.junks()));
                }
                yield obj;
            }

            case BulkProcessingRecipeData data -> {
                String recipeType;
                String defaultCategory;
                int defaultTime;
                double defaultExp;
                switch (data.mode()) {
                    case "bulk_smoking" -> {
                        recipeType = "minecraft:smoking";
                        defaultCategory = "food";
                        defaultTime = 100;
                        defaultExp = 0.0;
                    }
                    case "bulk_smelting" -> {
                        recipeType = "minecraft:smelting";
                        defaultCategory = "food";
                        defaultTime = 200;
                        defaultExp = 0.0;
                    }
                    default -> {
                        recipeType = "minecraft:blasting";
                        defaultCategory = "misc";
                        defaultTime = 100;
                        defaultExp = 0.1;
                    }
                }

                int cookingTime = data.cookingTime() != null ? data.cookingTime() : defaultTime;
                double experience = data.experience() != null ? data.experience() : defaultExp;

                ObjectNode obj = MAPPER.createObjectNode();
                obj.put("type", recipeType);
                obj.put("category", defaultCategory);
                obj.put("cookingtime", cookingTime);
                obj.put("experience", experience);
                obj.put("ingredient", data.ingredient().item());
                obj.set("result", compileSingleItemResult(data.result()));
                yield obj;
            }
        };
    }

    private static ArrayNode compileItemIngredientsArray(java.util.List<ItemIngredient> ingredients) {
        ArrayNode arr = MAPPER.createArrayNode();
        for (ItemIngredient ing : ingredients) {
            int count = Math.max(1, ing.count());
            for (int i = 0; i < count; i++) {
                arr.add(ing.item());
            }
        }
        return arr;
    }

    private static ArrayNode compileFluidIngredientsArray(java.util.List<FluidIngredientData> fluids) {
        ArrayNode arr = MAPPER.createArrayNode();
        for (FluidIngredientData fluid : fluids) {
            arr.add(compileFluidIngredientObject(fluid));
        }
        return arr;
    }

    private static ObjectNode compileFluidIngredientObject(FluidIngredientData fluid) {
        ObjectNode obj = MAPPER.createObjectNode();
        if (fluid.fluid().startsWith("#")) {
            obj.put("type", "fluid_tag");
            obj.put("fluid_tag", fluid.fluid().replaceFirst("^#+", ""));
            obj.put("amount", fluid.amount());
        } else {
            obj.put("type", "fluid_stack");
            obj.put("fluid", fluid.fluid());
            obj.put("amount", fluid.amount());
        }
        return obj;
    }

    private static ArrayNode compileItemResultsArray(java.util.List<ItemResultData> results) {
        ArrayNode arr = MAPPER.createArrayNode();
        for (ItemResultData res : results) {
            arr.add(compileSingleItemResult(res));
        }
        return arr;
    }

    private static ObjectNode compileSingleItemResult(ItemResultData res) {
        ObjectNode obj = MAPPER.createObjectNode();
        obj.put("id", res.item());
        if (res.count() > 1) {
            obj.put("count", res.count());
        }
        if (res.chance() != null && Math.abs(res.chance() - 1.0) > 1e-6) {
            obj.put("chance", res.chance());
        }
        return obj;
    }

    private static ArrayNode compileFluidResultsArray(java.util.List<FluidResultData> fluids) {
        ArrayNode arr = MAPPER.createArrayNode();
        for (FluidResultData fluid : fluids) {
            arr.add(compileSingleFluidResult(fluid));
        }
        return arr;
    }

    private static ObjectNode compileSingleFluidResult(FluidResultData res) {
        ObjectNode obj = MAPPER.createObjectNode();
        obj.put("id", res.fluid());
        obj.put("amount", res.amount());
        return obj;
    }
}
