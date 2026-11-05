package com.createfly.studio.util;

import com.createfly.studio.model.catalog.CatalogItem;
import com.createfly.studio.model.catalog.CatalogTag;
import com.createfly.studio.model.catalog.ItemCatalog;
import com.createfly.studio.model.recipe.*;

import java.util.*;

public final class RecipeCompatibility {
    private RecipeCompatibility() {}

    public static List<String> extractReferencedResourceIds(RecipeData data) {
        Set<String> ids = new LinkedHashSet<>();
        switch (data) {
            case BasinRecipeData b -> {
                b.ingredients().forEach(i -> addNonEmpty(ids, i.item()));
                b.fluidIngredients().forEach(f -> addNonEmpty(ids, f.fluid()));
                b.results().forEach(r -> addNonEmpty(ids, r.item()));
                b.fluidResults().forEach(f -> addNonEmpty(ids, f.fluid()));
            }
            case ProcessingRecipeData p -> {
                if (p.ingredient() != null) addNonEmpty(ids, p.ingredient().item());
                p.results().forEach(r -> addNonEmpty(ids, r.item()));
            }
            case DeployingRecipeData d -> {
                if (d.target() != null) addNonEmpty(ids, d.target().item());
                if (d.ingredient() != null) addNonEmpty(ids, d.ingredient().item());
                d.results().forEach(r -> addNonEmpty(ids, r.item()));
            }
            case FluidHandlingRecipeData f -> {
                if (f.ingredient() != null) addNonEmpty(ids, f.ingredient().item());
                if (f.fluidIngredient() != null) addNonEmpty(ids, f.fluidIngredient().fluid());
                if (f.result() != null) addNonEmpty(ids, f.result().item());
                if (f.fluidResult() != null) addNonEmpty(ids, f.fluidResult().fluid());
            }
            case MechanicalCraftingRecipeData m -> {
                m.key().values().forEach(k -> addNonEmpty(ids, k.item()));
                if (m.result() != null) addNonEmpty(ids, m.result().item());
            }
            case SequencedAssemblyRecipeData s -> {
                if (s.ingredient() != null) addNonEmpty(ids, s.ingredient().item());
                addNonEmpty(ids, s.transitionalItem());
                if (s.result() != null) addNonEmpty(ids, s.result().item());
                s.junks().forEach(j -> addNonEmpty(ids, j.item()));
                for (SequencedAssemblyStep step : s.sequence()) {
                    if (step instanceof SequencedAssemblyStep.DeployingStep dep && dep.ingredient() != null) {
                        addNonEmpty(ids, dep.ingredient().item());
                    } else if (step instanceof SequencedAssemblyStep.FillingStep fill && fill.fluidIngredient() != null) {
                        addNonEmpty(ids, fill.fluidIngredient().fluid());
                    }
                }
            }
            case BulkProcessingRecipeData bp -> {
                if (bp.ingredient() != null) addNonEmpty(ids, bp.ingredient().item());
                if (bp.result() != null) addNonEmpty(ids, bp.result().item());
            }
        }
        return List.copyOf(ids);
    }

    public static List<String> getRecipeMissingVanillaIds(RecipeData data, ItemCatalog catalog) {
        if (catalog == null) return List.of();
        Set<String> knownIds = new HashSet<>();
        for (CatalogItem item : catalog.items()) knownIds.add(item.id());
        for (CatalogTag fluid : catalog.fluids()) knownIds.add(fluid.id());

        List<String> missing = new ArrayList<>();
        for (String id : extractReferencedResourceIds(data)) {
            if (id.startsWith("minecraft:") && !id.startsWith("#") && !knownIds.contains(id)) {
                missing.add(id);
            }
        }
        return missing;
    }

    private static void addNonEmpty(Set<String> target, String value) {
        if (value != null && !value.isEmpty()) {
            target.add(value);
        }
    }
}
