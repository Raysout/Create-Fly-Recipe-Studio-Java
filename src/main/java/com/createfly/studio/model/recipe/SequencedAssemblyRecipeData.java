package com.createfly.studio.model.recipe;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonDeserialize(using = JsonDeserializer.None.class)
public record SequencedAssemblyRecipeData(
        RecipeCategory category,
        ItemIngredient ingredient,
        @JsonProperty("transitional_item") String transitionalItem,
        int loops,
        ItemResultData result,
        List<ItemResultData> junks,
        List<SequencedAssemblyStep> sequence
) implements RecipeData {
    public SequencedAssemblyRecipeData {
        if (category != RecipeCategory.SEQUENCED_ASSEMBLY) {
            throw new IllegalArgumentException("SequencedAssemblyRecipeData requires SEQUENCED_ASSEMBLY, got: " + category);
        }
        transitionalItem = transitionalItem == null ? "" : transitionalItem;
        junks = junks == null ? List.of() : List.copyOf(junks);
        sequence = sequence == null ? List.of() : List.copyOf(sequence);
    }

    public SequencedAssemblyRecipeData(
            ItemIngredient ingredient,
            String transitionalItem,
            int loops,
            ItemResultData result,
            List<ItemResultData> junks,
            List<SequencedAssemblyStep> sequence
    ) {
        this(RecipeCategory.SEQUENCED_ASSEMBLY, ingredient, transitionalItem, loops, result, junks, sequence);
    }

    @JsonCreator
    public static SequencedAssemblyRecipeData fromJson(
            @JsonProperty("category") RecipeCategory category,
            @JsonProperty("ingredient") ItemIngredient ingredient,
            @JsonProperty("transitional_item") String transitionalItem,
            @JsonProperty("loops") Integer loops,
            @JsonProperty("result") ItemResultData result,
            @JsonProperty("junks") List<ItemResultData> junks,
            @JsonProperty("sequence") List<SequencedAssemblyStep> sequence
    ) {
        return new SequencedAssemblyRecipeData(
                category == null ? RecipeCategory.SEQUENCED_ASSEMBLY : category,
                ingredient,
                transitionalItem,
                loops == null ? 1 : loops,
                result,
                junks,
                sequence
        );
    }
}
