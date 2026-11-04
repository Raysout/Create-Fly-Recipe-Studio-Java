package com.createfly.studio.model.recipe;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonDeserialize(using = JsonDeserializer.None.class)
public record DeployingRecipeData(
        RecipeCategory category,
        ItemIngredient target,
        ItemIngredient ingredient,
        List<ItemResultData> results,
        @JsonProperty("keep_held_item") boolean keepHeldItem
) implements RecipeData {
    public DeployingRecipeData {
        if (category != RecipeCategory.DEPLOYING && category != RecipeCategory.ITEM_APPLICATION) {
            throw new IllegalArgumentException("DeployingRecipeData does not support: " + category);
        }
        results = results == null ? List.of() : List.copyOf(results);
    }
}
