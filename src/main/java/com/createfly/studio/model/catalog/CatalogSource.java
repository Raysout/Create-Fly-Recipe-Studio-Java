package com.createfly.studio.model.catalog;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CatalogSource(
        String id,
        String kind,
        String version
) {}
