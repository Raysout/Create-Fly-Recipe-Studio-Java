package com.createfly.studio.model.recipe;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonDeserialize(using = JsonDeserializer.None.class)
public record MechanicalCraftingRecipeData(
        RecipeCategory category,
        List<String> pattern,
        Map<String, ItemIngredient> key,
        ItemResultData result,
        @JsonProperty("accept_mirrored") boolean acceptMirrored
) implements RecipeData {
    public MechanicalCraftingRecipeData {
        if (category != RecipeCategory.MECHANICAL_CRAFTING) {
            throw new IllegalArgumentException("MechanicalCraftingRecipeData requires MECHANICAL_CRAFTING, got: " + category);
        }
        pattern = pattern == null ? List.of() : List.copyOf(pattern);
        key = key == null ? Map.of() : Map.copyOf(key);
    }

    public MechanicalCraftingRecipeData(
            List<String> pattern,
            Map<String, ItemIngredient> key,
            ItemResultData result,
            boolean acceptMirrored
    ) {
        this(RecipeCategory.MECHANICAL_CRAFTING, pattern, key, result, acceptMirrored);
    }
}
