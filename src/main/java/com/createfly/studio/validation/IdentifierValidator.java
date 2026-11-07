package com.createfly.studio.validation;

import java.util.regex.Pattern;

public final class IdentifierValidator {
    private static final Pattern RESOURCE_ID_PATTERN = Pattern.compile("^#?[a-z0-9_.-]+:[a-z0-9_./-]+$");
    private static final Pattern OUTPUT_RESOURCE_ID_PATTERN = Pattern.compile("^[a-z0-9_.-]+:[a-z0-9_./-]+$");
    private static final Pattern MOD_ID_PATTERN = Pattern.compile("^[a-z][a-z0-9_-]{1,63}$");
    private static final Pattern RECIPE_ID_PATTERN = Pattern.compile("^[a-z0-9_./-]+$");

    private IdentifierValidator() {}

    /** Validates an ingredient/input resource ID (item/fluid ID or #namespace:path tag). */
    public static boolean isValidIngredientId(String id) {
        return id != null && RESOURCE_ID_PATTERN.matcher(id).matches();
    }

    /** Validates an output resource ID (must NOT be a tag starting with #). */
    public static boolean isValidOutputId(String id) {
        return id != null && OUTPUT_RESOURCE_ID_PATTERN.matcher(id).matches();
    }

    /** Validates Fabric mod_id: ^[a-z][a-z0-9_-]{1,63}$ */
    public static boolean isValidModId(String id) {
        return id != null && MOD_ID_PATTERN.matcher(id).matches();
    }

    /** Validates recipe_id: ^[a-z0-9_./-]+$ */
    public static boolean isValidRecipeId(String id) {
        return id != null && RECIPE_ID_PATTERN.matcher(id).matches();
    }
}
