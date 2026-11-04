package com.createfly.studio.model.recipe;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ItemIngredient(String item, int count) {
    public ItemIngredient {
        item = item == null ? "" : item;
    }

    @JsonCreator
    public static ItemIngredient fromJson(
            @JsonProperty("item") String item,
            @JsonProperty("count") Integer count
    ) {
        return new ItemIngredient(item, count == null ? 1 : count);
    }
}
