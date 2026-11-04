package com.createfly.studio.model.recipe;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonDeserialize(using = JsonDeserializer.None.class)
public record BulkProcessingRecipeData(
        RecipeCategory category,
        String mode,
        ItemIngredient ingredient,
        ItemResultData result,
        @JsonProperty("cooking_time") Integer cookingTime,
        Double experience
) implements RecipeData {
    public BulkProcessingRecipeData {
        if (category != RecipeCategory.BULK_PROCESSING) {
            throw new IllegalArgumentException("BulkProcessingRecipeData requires BULK_PROCESSING, got: " + category);
        }
        mode = mode == null ? "" : mode;
    }

    public BulkProcessingRecipeData(
            String mode,
            ItemIngredient ingredient,
            ItemResultData result,
            Integer cookingTime,
            Double experience
    ) {
        this(RecipeCategory.BULK_PROCESSING, mode, ingredient, result, cookingTime, experience);
    }
}
