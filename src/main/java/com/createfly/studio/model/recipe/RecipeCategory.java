package com.createfly.studio.model.recipe;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum RecipeCategory {
    MIXING("mixing"),
    COMPACTING("compacting"),
    CRUSHING("crushing"),
    PRESSING("pressing"),
    SAWING("sawing"),
    DEPLOYING("deploying"),
    FILLING("filling"),
    DRAINING("draining"),
    SANDPAPER_POLISHING("sandpaper_polishing"),
    MECHANICAL_CRAFTING("mechanical_crafting"),
    SEQUENCED_ASSEMBLY("sequenced_assembly"),
    ITEM_APPLICATION("item_application"),
    SPLASHING("splashing"),
    HAUNTING("haunting"),
    BULK_PROCESSING("bulk_processing");

    private final String id;

    RecipeCategory(String id) {
        this.id = id;
    }

    @JsonValue
    public String id() {
        return id;
    }

    @JsonCreator
    public static RecipeCategory fromId(String id) {
        for (RecipeCategory cat : values()) {
            if (cat.id.equals(id)) {
                return cat;
            }
        }
        throw new IllegalArgumentException("Unknown recipe category: " + id);
    }
}
