package com.createfly.studio.model.catalog;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CatalogItem(
        String id,
        String label,
        @JsonProperty("label_ru") String labelRu,
        @JsonProperty("mod_id") String modId,
        @JsonProperty("is_block") boolean isBlock,
        @JsonProperty("max_stack_size") int maxStackSize
) {
    public CatalogItem {
        id = id == null ? "" : id;
        label = label == null ? "" : label;
        modId = (modId == null || modId.isEmpty()) ? "minecraft" : modId;
    }

    @JsonCreator
    public static CatalogItem fromJson(
            @JsonProperty("id") String id,
            @JsonProperty("label") @JsonAlias("name") String label,
            @JsonProperty("label_ru") String labelRu,
            @JsonProperty("mod_id") @JsonAlias("mod") String modId,
            @JsonProperty("is_block") Boolean isBlock,
            @JsonProperty("max_stack_size") Integer maxStackSize
    ) {
        return new CatalogItem(
                id,
                label,
                labelRu,
                modId == null ? "minecraft" : modId,
                Boolean.TRUE.equals(isBlock),
                maxStackSize == null ? 64 : maxStackSize
        );
    }
}
