package com.createfly.studio.model.project;

import com.fasterxml.jackson.annotation.JsonProperty;

public record LastProjectInfo(
        String path,
        boolean exists,
        @JsonProperty("mod_name") String modName,
        @JsonProperty("recipe_count") int recipeCount
) {}
