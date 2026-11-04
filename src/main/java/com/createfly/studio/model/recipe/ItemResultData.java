package com.createfly.studio.model.recipe;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ItemResultData(String item, int count, Double chance) {
    public ItemResultData {
        item = item == null ? "" : item;
    }

    @JsonCreator
    public static ItemResultData fromJson(
            @JsonProperty("item") String item,
            @JsonProperty("count") Integer count,
            @JsonProperty("chance") Double chance
    ) {
        return new ItemResultData(item, count == null ? 1 : count, chance);
    }
}
