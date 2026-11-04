package com.createfly.studio.model.recipe;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;

import java.io.IOException;

@JsonDeserialize(using = RecipeData.RecipeDataDeserializer.class)
public sealed interface RecipeData
        permits BasinRecipeData,
                ProcessingRecipeData,
                DeployingRecipeData,
                FluidHandlingRecipeData,
                MechanicalCraftingRecipeData,
                SequencedAssemblyRecipeData,
                BulkProcessingRecipeData {

    RecipeCategory category();

    final class RecipeDataDeserializer extends JsonDeserializer<RecipeData> {
        @Override
        public RecipeData deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            JsonNode node = p.getCodec().readTree(p);
            JsonNode categoryNode = node.get("category");
            if (categoryNode == null || !categoryNode.isTextual()) {
                throw new IOException("Missing or non-textual 'category' field on RecipeData");
            }
            RecipeCategory cat = RecipeCategory.fromId(categoryNode.asText());
            Class<? extends RecipeData> targetClass = switch (cat) {
                case MIXING, COMPACTING -> BasinRecipeData.class;
                case CRUSHING, PRESSING, SAWING, SANDPAPER_POLISHING, SPLASHING, HAUNTING -> ProcessingRecipeData.class;
                case DEPLOYING, ITEM_APPLICATION -> DeployingRecipeData.class;
                case FILLING, DRAINING -> FluidHandlingRecipeData.class;
                case MECHANICAL_CRAFTING -> MechanicalCraftingRecipeData.class;
                case SEQUENCED_ASSEMBLY -> SequencedAssemblyRecipeData.class;
                case BULK_PROCESSING -> BulkProcessingRecipeData.class;
            };
            return p.getCodec().treeToValue(node, targetClass);
        }
    }
}
