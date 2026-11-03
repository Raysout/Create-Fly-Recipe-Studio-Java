package com.createfly.studio.model.project;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ModMetadata(
        @JsonProperty("mod_id") String modId,
        String name,
        String version,
        String description,
        List<String> authors
) {
    public ModMetadata {
        modId = modId == null ? "" : modId;
        name = name == null ? "" : name;
        version = version == null ? "" : version;
        description = description == null ? "" : description;
        authors = authors == null ? List.of() : List.copyOf(authors);
    }
}
