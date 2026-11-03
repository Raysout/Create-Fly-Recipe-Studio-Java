package com.createfly.studio.model.catalog;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CatalogTag(
        String id,
        String label,
        @JsonProperty("label_ru") String labelRu,
        @JsonProperty("mod_id") String modId
) {
    public CatalogTag {
        id = id == null ? "" : id;
        label = label == null ? "" : label;
        modId = (modId == null || modId.isEmpty()) ? "minecraft" : modId;
    }

    @JsonCreator
    public static CatalogTag fromJson(
            @JsonProperty("id") String id,
            @JsonProperty("label") @JsonAlias("name") String label,
            @JsonProperty("label_ru") String labelRu,
            @JsonProperty("mod_id") @JsonAlias("mod") String modId
    ) {
        return new CatalogTag(id, label, labelRu, modId == null ? "minecraft" : modId);
    }
}
