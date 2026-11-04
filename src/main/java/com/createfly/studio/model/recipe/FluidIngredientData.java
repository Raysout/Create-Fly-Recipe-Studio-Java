package com.createfly.studio.model.recipe;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FluidIngredientData(String fluid, int amount) {
    public FluidIngredientData {
        fluid = fluid == null ? "" : fluid;
    }
}
