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
public record ProcessingRecipeData(
        RecipeCategory category,
        ItemIngredient ingredient,
        List<ItemResultData> results,
        @JsonProperty("processing_time") Integer processingTime
) implements RecipeData {
    public ProcessingRecipeData {
        switch (category) {
            case CRUSHING, PRESSING, SAWING, SANDPAPER_POLISHING, SPLASHING, HAUNTING -> {}
            default -> throw new IllegalArgumentException("ProcessingRecipeData does not support: " + category);
        }
        results = results == null ? List.of() : List.copyOf(results);
    }
}
