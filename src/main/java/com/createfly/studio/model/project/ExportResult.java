package com.createfly.studio.model.project;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ExportResult(
        @JsonProperty("jar_path") String jarPath,
        @JsonProperty("recipe_count") int recipeCount
) {}
