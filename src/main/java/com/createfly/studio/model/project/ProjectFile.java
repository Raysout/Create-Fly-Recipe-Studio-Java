package com.createfly.studio.model.project;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ProjectFile(
        @JsonProperty("schema_version") int schemaVersion,
        @JsonProperty("mod_metadata") ModMetadata modMetadata,
        @JsonProperty("minecraft_version") String minecraftVersion,
        List<TabEntry> tabs,
        @JsonProperty("saved_recipes") List<RecipeEntry> savedRecipes
) {
    public ProjectFile {
        minecraftVersion = minecraftVersion == null ? "" : minecraftVersion;
        tabs = tabs == null ? List.of() : List.copyOf(tabs);
        savedRecipes = savedRecipes == null ? List.of() : List.copyOf(savedRecipes);
    }

    public static ProjectFile createEmpty() {
        return new ProjectFile(
                1,
                new ModMetadata("", "", "1.0.0", "", List.of()),
                "26.3",
                List.of(),
                List.of()
        );
    }
}
