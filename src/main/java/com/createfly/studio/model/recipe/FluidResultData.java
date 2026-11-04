package com.createfly.studio.model.recipe;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FluidResultData(String fluid, int amount) {
    public FluidResultData {
        fluid = fluid == null ? "" : fluid;
    }
}
