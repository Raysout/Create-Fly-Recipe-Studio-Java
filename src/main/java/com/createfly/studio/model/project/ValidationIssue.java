package com.createfly.studio.model.project;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ValidationIssue(
        @JsonProperty("tab_id") String tabId,
        @JsonProperty("recipe_id") String recipeId,
        String field,
        String message
) {}
