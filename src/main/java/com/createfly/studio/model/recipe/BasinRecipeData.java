package com.createfly.studio.model.recipe;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonDeserialize(using = JsonDeserializer.None.class)
public record BasinRecipeData(
        RecipeCategory category,
        List<ItemIngredient> ingredients,
        @JsonProperty("fluid_ingredients") List<FluidIngredientData> fluidIngredients,
        List<ItemResultData> results,
        @JsonProperty("fluid_results") List<FluidResultData> fluidResults,
        @JsonProperty("heat_requirement") String heatRequirement,
        @JsonProperty("processing_time") Integer processingTime
) implements RecipeData {
    public BasinRecipeData {
        if (category != RecipeCategory.MIXING && category != RecipeCategory.COMPACTING) {
            throw new IllegalArgumentException("BasinRecipeData only supports mixing or compacting, got: " + category);
        }
        ingredients = ingredients == null ? List.of() : List.copyOf(ingredients);
        fluidIngredients = fluidIngredients == null ? List.of() : List.copyOf(fluidIngredients);
        results = results == null ? List.of() : List.copyOf(results);
        fluidResults = fluidResults == null ? List.of() : List.copyOf(fluidResults);
        heatRequirement = heatRequirement == null ? "none" : heatRequirement;
    }
}
