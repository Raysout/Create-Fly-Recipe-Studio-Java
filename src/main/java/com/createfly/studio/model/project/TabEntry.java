package com.createfly.studio.model.project;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TabEntry(
        String id,
        String title,
        String category,
        List<RecipeEntry> recipes
) {
    public TabEntry {
        id = id == null ? "" : id;
        title = title == null ? "" : title;
        category = category == null ? "" : category;
        recipes = recipes == null ? List.of() : List.copyOf(recipes);
    }
}
