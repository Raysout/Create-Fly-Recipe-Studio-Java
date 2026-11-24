package com.createfly.studio.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IdentifierValidatorTest {

    @Test
    void testValidIngredientIds() {
        assertTrue(IdentifierValidator.isValidIngredientId("minecraft:iron_ingot"));
        assertTrue(IdentifierValidator.isValidIngredientId("create:andesite_alloy"));
        assertTrue(IdentifierValidator.isValidIngredientId("#c:nuggets/iron"));
        assertTrue(IdentifierValidator.isValidIngredientId("#minecraft:planks"));
        assertTrue(IdentifierValidator.isValidIngredientId("my_mod:item.sub/path"));

        assertFalse(IdentifierValidator.isValidIngredientId(""));
        assertFalse(IdentifierValidator.isValidIngredientId("iron_ingot"));
        assertFalse(IdentifierValidator.isValidIngredientId("Minecraft:Iron"));
        assertFalse(IdentifierValidator.isValidIngredientId("##c:tag"));
    }

    @Test
    void testValidOutputIds() {
        assertTrue(IdentifierValidator.isValidOutputId("minecraft:iron_ingot"));
        assertTrue(IdentifierValidator.isValidOutputId("create:precision_mechanism"));
        assertFalse(IdentifierValidator.isValidOutputId("#c:nuggets/iron"));
        assertFalse(IdentifierValidator.isValidOutputId(""));
    }

    @Test
    void testValidModIds() {
        assertTrue(IdentifierValidator.isValidModId("my_mod"));
        assertTrue(IdentifierValidator.isValidModId("create-recipes"));
        assertTrue(IdentifierValidator.isValidModId("custommod123"));
        assertTrue(IdentifierValidator.isValidModId("create_fly_custom"));

        assertFalse(IdentifierValidator.isValidModId(""));
        assertFalse(IdentifierValidator.isValidModId("1mod"));
        assertFalse(IdentifierValidator.isValidModId("123bad"));
        assertFalse(IdentifierValidator.isValidModId("MyMod"));
        assertFalse(IdentifierValidator.isValidModId("a"));
    }

    @Test
    void testValidRecipeIds() {
        assertTrue(IdentifierValidator.isValidRecipeId("iron_from_ore"));
        assertTrue(IdentifierValidator.isValidRecipeId("gear/brass_gear"));
        assertTrue(IdentifierValidator.isValidRecipeId("sub.recipe_1-a"));
        assertTrue(IdentifierValidator.isValidRecipeId("recipe_1/sub"));

        assertFalse(IdentifierValidator.isValidRecipeId(""));
        assertFalse(IdentifierValidator.isValidRecipeId("Iron Recipe"));
        assertFalse(IdentifierValidator.isValidRecipeId("Recipe 1"));
        assertFalse(IdentifierValidator.isValidRecipeId("my_recipe!"));
    }
}
