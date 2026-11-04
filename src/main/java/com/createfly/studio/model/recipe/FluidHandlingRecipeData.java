package com.createfly.studio.model.recipe;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonDeserialize(using = JsonDeserializer.None.class)
public record FluidHandlingRecipeData(
        RecipeCategory category,
        ItemIngredient ingredient,
        ItemResultData result,
        @JsonProperty("fluid_ingredient") FluidIngredientData fluidIngredient,
        @JsonProperty("fluid_result") FluidResultData fluidResult
) implements RecipeData {
    public FluidHandlingRecipeData {
        if (category != RecipeCategory.FILLING && category != RecipeCategory.DRAINING) {
            throw new IllegalArgumentException("FluidHandlingRecipeData does not support: " + category);
        }
    }
}
