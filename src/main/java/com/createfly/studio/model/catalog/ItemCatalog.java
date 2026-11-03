package com.createfly.studio.model.catalog;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ItemCatalog(
        @JsonProperty("schema_version") int schemaVersion,
        @JsonProperty("minecraft_version") String minecraftVersion,
        @JsonProperty("generated_at") String generatedAt,
        @JsonProperty("fallback_used") boolean fallbackUsed,
        List<CatalogSource> sources,
        List<CatalogItem> items,
        List<CatalogTag> fluids,
        @JsonProperty("item_tags") List<CatalogTag> itemTags,
        @JsonProperty("fluid_tags") List<CatalogTag> fluidTags
) {
    public ItemCatalog {
        minecraftVersion = minecraftVersion == null ? "" : minecraftVersion;
        generatedAt = generatedAt == null ? "" : generatedAt;
        sources = sources == null ? List.of() : List.copyOf(sources);
        items = items == null ? List.of() : List.copyOf(items);
        fluids = fluids == null ? List.of() : List.copyOf(fluids);
        itemTags = itemTags == null ? List.of() : List.copyOf(itemTags);
        fluidTags = fluidTags == null ? List.of() : List.copyOf(fluidTags);
    }

    @JsonCreator
    public static ItemCatalog fromJson(
            @JsonProperty("schema_version") Integer schemaVersion,
            @JsonProperty("minecraft_version") String minecraftVersion,
            @JsonProperty("generated_at") String generatedAt,
            @JsonProperty("fallback_used") boolean fallbackUsed,
            @JsonProperty("sources") List<CatalogSource> sources,
            @JsonProperty("items") List<CatalogItem> items,
            @JsonProperty("fluids") List<CatalogTag> fluids,
            @JsonProperty("item_tags") List<CatalogTag> itemTags,
            @JsonProperty("fluid_tags") List<CatalogTag> fluidTags
    ) {
        return new ItemCatalog(
                schemaVersion == null ? 3 : schemaVersion,
                minecraftVersion,
                generatedAt,
                fallbackUsed,
                sources,
                items,
                fluids,
                itemTags,
                fluidTags
        );
    }
}
