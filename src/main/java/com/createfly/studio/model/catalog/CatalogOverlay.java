package com.createfly.studio.model.catalog;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CatalogOverlay(
        @JsonProperty("mod_id") String modId,
        @JsonProperty("mod_name") String modName,
        List<CatalogItem> items,
        List<CatalogTag> fluids,
        @JsonProperty("item_tags") List<CatalogTag> itemTags,
        @JsonProperty("fluid_tags") List<CatalogTag> fluidTags
) {
    public CatalogOverlay {
        modId = modId == null ? "" : modId;
        modName = modName == null ? "" : modName;
        items = items == null ? List.of() : List.copyOf(items);
        fluids = fluids == null ? List.of() : List.copyOf(fluids);
        itemTags = itemTags == null ? List.of() : List.copyOf(itemTags);
        fluidTags = fluidTags == null ? List.of() : List.copyOf(fluidTags);
    }
}
