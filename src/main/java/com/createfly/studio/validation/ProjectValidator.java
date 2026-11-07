package com.createfly.studio.validation;

import com.createfly.studio.model.project.*;
import com.createfly.studio.model.recipe.*;

import java.util.*;

public final class ProjectValidator {
    private ProjectValidator() {}

    public static List<ValidationIssue> validateRecipeEntry(RecipeEntry recipe, String tabId) {
        List<ValidationIssue> issues = new ArrayList<>();
        String recipeId = recipe.id();

        if (!IdentifierValidator.isValidRecipeId(recipeId)) {
            issues.add(new ValidationIssue(
                    tabId, recipeId, "id",
                    "Invalid recipe ID '" + recipeId + "'. Must match ^[a-z0-9_./-]+$"
            ));
        }

        RecipeData data = recipe.data();
        if (data == null) {
            issues.add(new ValidationIssue(tabId, recipeId, "data", "Recipe data cannot be null"));
            return issues;
        }

        switch (data) {
            case BasinRecipeData b ->
                    validateBasinRecipe(b, tabId, recipeId, b.category() == RecipeCategory.MIXING, issues);

            case ProcessingRecipeData p -> {
                switch (p.category()) {
                    case CRUSHING -> {
                        validateItemIngredient(p.ingredient(), "ingredient", tabId, recipeId, issues);
                        if (p.results().isEmpty()) {
                            issues.add(new ValidationIssue(tabId, recipeId, "results", "Crushing recipe must have at least 1 result"));
                        } else if (p.results().size() > 7) {
                            issues.add(new ValidationIssue(tabId, recipeId, "results", "Crushing recipe can have at most 7 results"));
                        }
                        p.results().forEach(r -> validateItemResult(r, "results", tabId, recipeId, issues));
                        if (p.processingTime() != null && p.processingTime() <= 0) {
                            issues.add(new ValidationIssue(tabId, recipeId, "processing_time", "Processing time must be greater than 0"));
                        }
                    }
                    case PRESSING -> {
                        validateItemIngredient(p.ingredient(), "ingredient", tabId, recipeId, issues);
                        if (p.results().isEmpty()) {
                            issues.add(new ValidationIssue(tabId, recipeId, "results", "Pressing recipe must have at least 1 result"));
                        }
                        p.results().forEach(r -> validateItemResult(r, "results", tabId, recipeId, issues));
                    }
                    case SAWING -> {
                        validateItemIngredient(p.ingredient(), "ingredient", tabId, recipeId, issues);
                        if (p.results().isEmpty()) {
                            issues.add(new ValidationIssue(tabId, recipeId, "results", "Sawing recipe must have at least 1 result"));
                        }
                        p.results().forEach(r -> validateItemResult(r, "results", tabId, recipeId, issues));
                        if (p.processingTime() != null && p.processingTime() <= 0) {
                            issues.add(new ValidationIssue(tabId, recipeId, "processing_time", "Processing time must be greater than 0"));
                        }
                    }
                    case SANDPAPER_POLISHING -> {
                        validateItemIngredient(p.ingredient(), "ingredient", tabId, recipeId, issues);
                        if (p.results().isEmpty()) {
                            issues.add(new ValidationIssue(tabId, recipeId, "results", "Sandpaper polishing recipe must have 1 result"));
                        } else {
                            validateItemResult(p.results().getFirst(), "result", tabId, recipeId, issues);
                        }
                    }
                    case SPLASHING, HAUNTING -> {
                        validateItemIngredient(p.ingredient(), "ingredient", tabId, recipeId, issues);
                        if (p.results().isEmpty()) {
                            issues.add(new ValidationIssue(tabId, recipeId, "results", "Recipe must have at least 1 result"));
                        }
                        p.results().forEach(r -> validateItemResult(r, "results", tabId, recipeId, issues));
                    }
                    default -> {}
                }
            }

            case DeployingRecipeData d -> {
                validateItemIngredient(d.target(), "target", tabId, recipeId, issues);
                validateItemIngredient(d.ingredient(), "ingredient", tabId, recipeId, issues);
                if (d.results().isEmpty()) {
                    issues.add(new ValidationIssue(tabId, recipeId, "results", "Deploying recipe must have at least 1 result"));
                }
                d.results().forEach(r -> validateItemResult(r, "results", tabId, recipeId, issues));
            }

            case FluidHandlingRecipeData f -> {
                validateItemIngredient(f.ingredient(), "ingredient", tabId, recipeId, issues);
                validateItemResult(f.result(), "result", tabId, recipeId, issues);
                if (f.category() == RecipeCategory.FILLING) {
                    if (f.fluidIngredient() != null) {
                        validateFluidIngredient(f.fluidIngredient(), "fluid_ingredient", tabId, recipeId, issues);
                    } else {
                        issues.add(new ValidationIssue(tabId, recipeId, "fluid_ingredient", "Filling recipe requires a fluid ingredient"));
                    }
                } else {
                    if (f.fluidResult() != null) {
                        validateFluidResult(f.fluidResult(), "fluid_result", tabId, recipeId, issues);
                    } else {
                        issues.add(new ValidationIssue(tabId, recipeId, "fluid_result", "Draining recipe requires a fluid result"));
                    }
                }
            }

            case MechanicalCraftingRecipeData m -> {
                if (m.pattern().isEmpty()) {
                    issues.add(new ValidationIssue(tabId, recipeId, "pattern", "Pattern cannot be empty"));
                } else {
                    int width = m.pattern().getFirst().length();
                    if (width == 0 || width > 9 || m.pattern().size() > 9) {
                        issues.add(new ValidationIssue(tabId, recipeId, "pattern", "Pattern dimensions must be between 1x1 and 9x9"));
                    }
                    for (String row : m.pattern()) {
                        if (row.length() != width) {
                            issues.add(new ValidationIssue(tabId, recipeId, "pattern", "All pattern rows must have the same length"));
                            break;
                        }
                        for (int i = 0; i < row.length(); i++) {
                            char ch = row.charAt(i);
                            if (ch != ' ' && !m.key().containsKey(String.valueOf(ch))) {
                                issues.add(new ValidationIssue(tabId, recipeId, "key", "Missing key definition for '" + ch + "'"));
                            }
                        }
                    }
                }
                m.key().forEach((k, ing) -> {
                    if (k.length() != 1) {
                        issues.add(new ValidationIssue(tabId, recipeId, "key", "Key '" + k + "' must be a single character"));
                    }
                    validateItemIngredient(ing, "key[" + k + "]", tabId, recipeId, issues);
                });
                validateItemResult(m.result(), "result", tabId, recipeId, issues);
            }

            case SequencedAssemblyRecipeData s -> {
                validateItemIngredient(s.ingredient(), "ingredient", tabId, recipeId, issues);
                if (!IdentifierValidator.isValidOutputId(s.transitionalItem())) {
                    issues.add(new ValidationIssue(tabId, recipeId, "transitional_item",
                            "Invalid transitional item ID '" + s.transitionalItem() + "'"));
                }
                if (s.loops() <= 0) {
                    issues.add(new ValidationIssue(tabId, recipeId, "loops", "Loops must be greater than 0"));
                }
                validateItemResult(s.result(), "result", tabId, recipeId, issues);
                if (s.sequence().isEmpty()) {
                    issues.add(new ValidationIssue(tabId, recipeId, "sequence", "Sequenced assembly must have at least 1 sub-step"));
                }
                for (int idx = 0; idx < s.sequence().size(); idx++) {
                    SequencedAssemblyStep step = s.sequence().get(idx);
                    switch (step) {
                        case SequencedAssemblyStep.DeployingStep dep ->
                                validateItemIngredient(dep.ingredient(), "sequence[" + idx + "].ingredient", tabId, recipeId, issues);
                        case SequencedAssemblyStep.PressingStep ignored -> {}
                        case SequencedAssemblyStep.CuttingStep cut -> {
                            if (cut.processingTime() != null && cut.processingTime() <= 0) {
                                issues.add(new ValidationIssue(tabId, recipeId, "sequence[" + idx + "].processing_time",
                                        "Step processing time must be greater than 0"));
                            }
                        }
                        case SequencedAssemblyStep.FillingStep fill ->
                                validateFluidIngredient(fill.fluidIngredient(), "sequence[" + idx + "].fluid_ingredient", tabId, recipeId, issues);
                    }
                }
                for (int idx = 0; idx < s.junks().size(); idx++) {
                    validateItemResult(s.junks().get(idx), "junks[" + idx + "]", tabId, recipeId, issues);
                }
            }

            case BulkProcessingRecipeData bp -> {
                if (!List.of("bulk_blasting", "bulk_smoking", "bulk_smelting").contains(bp.mode())) {
                    issues.add(new ValidationIssue(tabId, recipeId, "mode", "Unknown bulk processing mode '" + bp.mode() + "'"));
                }
                validateItemIngredient(bp.ingredient(), "ingredient", tabId, recipeId, issues);
                validateItemResult(bp.result(), "result", tabId, recipeId, issues);
                if (bp.cookingTime() != null && bp.cookingTime() <= 0) {
                    issues.add(new ValidationIssue(tabId, recipeId, "cooking_time", "Cooking time must be greater than 0"));
                }
            }
        }

        return issues;
    }

    public static ValidationReport validateProject(ProjectFile project) {
        List<ValidationIssue> issues = new ArrayList<>();
        ModMetadata meta = project.modMetadata();

        if (meta == null || !IdentifierValidator.isValidModId(meta.modId())) {
            String modId = meta == null ? "" : meta.modId();
            issues.add(new ValidationIssue(null, null, "mod_metadata.mod_id",
                    "Invalid mod_id '" + modId + "'. Must match ^[a-z][a-z0-9_-]{1,63}$"));
        }
        if (meta == null || meta.name().trim().isEmpty()) {
            issues.add(new ValidationIssue(null, null, "mod_metadata.name", "Mod name cannot be empty"));
        }
        if (meta == null || meta.version().trim().isEmpty()) {
            issues.add(new ValidationIssue(null, null, "mod_metadata.version", "Mod version cannot be empty"));
        }
        if (project.minecraftVersion().trim().isEmpty()) {
            issues.add(new ValidationIssue(null, null, "minecraft_version", "Target Minecraft version must be specified"));
        }

        Set<CategoryRecipeKey> seenCategoryRecipeIds = new HashSet<>();
        Map<String, String> seenInputSignatures = new HashMap<>();
        Set<String> validatedRecipeIds = new HashSet<>();

        for (TabEntry tab : project.tabs()) {
            for (RecipeEntry recipe : tab.recipes()) {
                validatedRecipeIds.add(recipe.id());
                checkRecipeDuplicatesAndCollisions(recipe, tab.id(), seenCategoryRecipeIds, seenInputSignatures, issues);
                issues.addAll(validateRecipeEntry(recipe, tab.id()));
            }
        }

        for (RecipeEntry recipe : project.savedRecipes()) {
            if (!validatedRecipeIds.contains(recipe.id())) {
                checkRecipeDuplicatesAndCollisions(recipe, null, seenCategoryRecipeIds, seenInputSignatures, issues);
                issues.addAll(validateRecipeEntry(recipe, null));
            }
        }

        return new ValidationReport(issues.isEmpty(), issues);
    }

    private static void checkRecipeDuplicatesAndCollisions(
            RecipeEntry recipe,
            String tabId,
            Set<CategoryRecipeKey> seenCategoryRecipeIds,
            Map<String, String> seenInputSignatures,
            List<ValidationIssue> issues
    ) {
        if (recipe.data() == null) return;
        String cat = recipe.data().category().id();
        CategoryRecipeKey key = new CategoryRecipeKey(cat, recipe.id());

        if (!recipe.id().isEmpty() && !seenCategoryRecipeIds.add(key)) {
            issues.add(new ValidationIssue(
                    tabId, recipe.id(), "id",
                    "Duplicate recipe ID '" + recipe.id() + "' in category folder '" + cat + "'"
            ));
        }

        String sig = extractInputSignature(recipe.data());
        if (sig != null) {
            String existingId = seenInputSignatures.putIfAbsent(sig, recipe.id());
            if (existingId != null && !existingId.equals(recipe.id())) {
                issues.add(new ValidationIssue(
                        tabId, recipe.id(), "conflict",
                        "Recipe conflict: recipe '" + recipe.id() + "' has identical inputs to recipe '" + existingId + "' in category '" + cat + "'"
                ));
            }
        }
    }

    private static void validateBasinRecipe(
            BasinRecipeData data,
            String tabId,
            String recipeId,
            boolean isMixing,
            List<ValidationIssue> issues
    ) {
        if (data.ingredients().isEmpty() && data.fluidIngredients().isEmpty()) {
            issues.add(new ValidationIssue(tabId, recipeId, "ingredients", "Recipe must have at least one item or fluid ingredient"));
        }
        if (data.ingredients().size() > 9) {
            issues.add(new ValidationIssue(tabId, recipeId, "ingredients", "Recipe cannot have more than 9 item ingredients"));
        }
        data.ingredients().forEach(ing -> validateItemIngredient(ing, "ingredients", tabId, recipeId, issues));
        data.fluidIngredients().forEach(fl -> validateFluidIngredient(fl, "fluid_ingredients", tabId, recipeId, issues));

        if (isMixing) {
            if (data.results().isEmpty() && data.fluidResults().isEmpty()) {
                issues.add(new ValidationIssue(tabId, recipeId, "results", "Mixing recipe must have at least one item or fluid result"));
            }
        } else if (data.results().isEmpty()) {
            issues.add(new ValidationIssue(tabId, recipeId, "results", "Compacting recipe must have at least one item result"));
        }

        data.results().forEach(res -> validateItemResult(res, "results", tabId, recipeId, issues));
        data.fluidResults().forEach(fl -> validateFluidResult(fl, "fluid_results", tabId, recipeId, issues));

        if (!List.of("none", "heated", "superheated", "").contains(data.heatRequirement())) {
            issues.add(new ValidationIssue(tabId, recipeId, "heat_requirement", "Invalid heat requirement '" + data.heatRequirement() + "'"));
        }
    }

    private static void validateItemIngredient(
            ItemIngredient ing,
            String fieldName,
            String tabId,
            String recipeId,
            List<ValidationIssue> issues
    ) {
        if (ing == null || !IdentifierValidator.isValidIngredientId(ing.item())) {
            String item = ing == null ? "" : ing.item();
            issues.add(new ValidationIssue(tabId, recipeId, fieldName, "Invalid ingredient resource ID '" + item + "'"));
        }
        if (ing != null && ing.count() <= 0) {
            issues.add(new ValidationIssue(tabId, recipeId, fieldName, "Ingredient count for '" + ing.item() + "' must be at least 1"));
        }
    }

    private static void validateFluidIngredient(
            FluidIngredientData fluid,
            String fieldName,
            String tabId,
            String recipeId,
            List<ValidationIssue> issues
    ) {
        if (fluid == null || !IdentifierValidator.isValidIngredientId(fluid.fluid())) {
            String id = fluid == null ? "" : fluid.fluid();
            issues.add(new ValidationIssue(tabId, recipeId, fieldName, "Invalid fluid ingredient resource ID '" + id + "'"));
        }
        if (fluid != null && fluid.amount() <= 0) {
            issues.add(new ValidationIssue(tabId, recipeId, fieldName, "Fluid amount for '" + fluid.fluid() + "' must be greater than 0"));
        }
    }

    private static void validateItemResult(
            ItemResultData res,
            String fieldName,
            String tabId,
            String recipeId,
            List<ValidationIssue> issues
    ) {
        if (res == null || !IdentifierValidator.isValidOutputId(res.item())) {
            String item = res == null ? "" : res.item();
            issues.add(new ValidationIssue(tabId, recipeId, fieldName,
                    "Invalid output resource ID '" + item + "'. Tags (#) are not allowed in outputs."));
            return;
        }
        if (res.count() <= 0) {
            issues.add(new ValidationIssue(tabId, recipeId, fieldName, "Result count for '" + res.item() + "' must be at least 1"));
        }
        if (res.chance() != null && (res.chance() < 0.0 || res.chance() > 1.0)) {
            issues.add(new ValidationIssue(tabId, recipeId, fieldName,
                    "Output chance for '" + res.item() + "' must be between 0.0 and 1.0 (got " + res.chance() + ")"));
        }
    }

    private static void validateFluidResult(
            FluidResultData fluid,
            String fieldName,
            String tabId,
            String recipeId,
            List<ValidationIssue> issues
    ) {
        if (fluid == null || !IdentifierValidator.isValidOutputId(fluid.fluid())) {
            String id = fluid == null ? "" : fluid.fluid();
            issues.add(new ValidationIssue(tabId, recipeId, fieldName,
                    "Invalid output fluid ID '" + id + "'. Tags (#) are not allowed in outputs."));
            return;
        }
        if (fluid.amount() <= 0) {
            issues.add(new ValidationIssue(tabId, recipeId, fieldName, "Output fluid amount for '" + fluid.fluid() + "' must be greater than 0"));
        }
    }

    private static String extractInputSignature(RecipeData recipe) {
        String cat = recipe.category().id();
        return switch (recipe) {
            case ProcessingRecipeData p -> switch (p.category()) {
                case CRUSHING, PRESSING, SAWING, SPLASHING, HAUNTING ->
                        (p.ingredient() == null || p.ingredient().item().isEmpty())
                                ? null : cat + ":" + p.ingredient().item();
                default -> null;
            };
            case DeployingRecipeData d ->
                    (d.target() == null || d.target().item().isEmpty() || d.ingredient() == null || d.ingredient().item().isEmpty())
                            ? null : cat + ":" + d.target().item() + ":" + d.ingredient().item();
            case FluidHandlingRecipeData f -> {
                if (f.category() == RecipeCategory.FILLING) {
                    String fluid = f.fluidIngredient() == null ? "" : f.fluidIngredient().fluid();
                    yield (f.ingredient() == null || f.ingredient().item().isEmpty() || fluid.isEmpty())
                            ? null : cat + ":" + f.ingredient().item() + ":" + fluid;
                } else {
                    yield (f.ingredient() == null || f.ingredient().item().isEmpty())
                            ? null : cat + ":" + f.ingredient().item();
                }
            }
            case BulkProcessingRecipeData bp ->
                    (bp.ingredient() == null || bp.ingredient().item().isEmpty())
                            ? null : cat + ":" + bp.mode() + ":" + bp.ingredient().item();
            case BasinRecipeData b -> {
                if (b.ingredients().isEmpty() && b.fluidIngredients().isEmpty()) yield null;
                List<String> items = b.ingredients().stream().map(ItemIngredient::item).sorted().toList();
                List<String> fluids = b.fluidIngredients().stream().map(FluidIngredientData::fluid).sorted().toList();
                yield cat + ":items=" + items + ":fluids=" + fluids;
            }
            case MechanicalCraftingRecipeData ignored -> null;
            case SequencedAssemblyRecipeData ignored -> null;
        };
    }

    private record CategoryRecipeKey(String category, String recipeId) {}
}
