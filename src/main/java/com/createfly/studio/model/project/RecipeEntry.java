package com.createfly.studio.model.project;

import com.createfly.studio.model.recipe.RecipeData;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RecipeEntry(
        String id,
        RecipeData data
) {
    public RecipeEntry {
        id = id == null ? "" : id;
    }
}
