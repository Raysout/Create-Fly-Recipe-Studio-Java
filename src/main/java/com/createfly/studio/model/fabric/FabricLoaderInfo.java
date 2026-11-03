package com.createfly.studio.model.fabric;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

public record FabricLoaderInfo(
        @JsonProperty("minecraft_version") String minecraftVersion,
        @JsonProperty("loader_version") String loaderVersion,
        boolean stable
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PerVersionLoaderItem(LoaderInner loader) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LoaderInner(String version, boolean stable) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GlobalLoaderItem(String version, boolean stable) {}
}
