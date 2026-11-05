package com.createfly.studio.util;

import com.createfly.studio.model.recipe.*;

import java.util.Locale;

public final class RecipeIdGenerator {
    private RecipeIdGenerator() {}

    public static String cleanResourceName(String id) {
        if (id == null || id.isBlank()) return "";
        String clean = id.trim().replaceFirst("^#", "");
        int colon = clean.indexOf(':');
        String path = colon >= 0 ? clean.substring(colon + 1) : clean;
        return path.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
    }

    public static String generateRecipeId(RecipeData data) {
        if (data == null) return "recipe";
        return switch (data) {
            case ProcessingRecipeData p -> switch (p.category()) {
                case PRESSING -> {
                    String in = cleanResourceName(p.ingredient().item());
                    String out = p.results().isEmpty() ? "" : cleanResourceName(p.results().getFirst().item());
                    if (!out.isEmpty() && !in.isEmpty()) yield out + "_from_" + in;
                    if (!out.isEmpty()) yield out + "_sheet";
                    if (!in.isEmpty()) yield "pressing_" + in;
                    yield "pressing_sheet";
                }
                case SANDPAPER_POLISHING -> {
                    String in = cleanResourceName(p.ingredient().item());
                    String out = p.results().isEmpty() ? "" : cleanResourceName(p.results().getFirst().item());
                    if (!out.isEmpty()) yield "polished_" + out;
                    if (!in.isEmpty()) yield "polish_" + in;
                    yield "sandpaper_polishing";
                }
                case CRUSHING -> formatProcessId("crush", "crushing", p);
                case SAWING -> formatProcessId("saw", "sawing", p);
                case SPLASHING -> formatProcessId("wash", "splashing", p);
                case HAUNTING -> formatProcessId("haunt", "haunting", p);
                default -> p.category().id() + "_recipe";
            };
            case BasinRecipeData b -> switch (b.category()) {
                case MIXING -> {
                    String outItem = b.results().isEmpty() ? "" : cleanResourceName(b.results().getFirst().item());
                    String outFluid = b.fluidResults().isEmpty() ? "" : cleanResourceName(b.fluidResults().getFirst().fluid());
                    String inItem = b.ingredients().isEmpty() ? "" : cleanResourceName(b.ingredients().getFirst().item());
                    if (!outItem.isEmpty()) yield "mix_" + outItem;
                    if (!outFluid.isEmpty()) yield "mix_" + outFluid;
                    if (!inItem.isEmpty()) yield "mixing_" + inItem;
                    yield "mixing_recipe";
                }
                case COMPACTING -> {
                    String outItem = b.results().isEmpty() ? "" : cleanResourceName(b.results().getFirst().item());
                    String inItem = b.ingredients().isEmpty() ? "" : cleanResourceName(b.ingredients().getFirst().item());
                    if (!outItem.isEmpty()) yield "compact_" + outItem;
                    if (!inItem.isEmpty()) yield "compacting_" + inItem;
                    yield "compacting_recipe";
                }
                default -> b.category().id() + "_recipe";
            };
            case DeployingRecipeData d -> {
                String tool = cleanResourceName(d.ingredient().item());
                String target = cleanResourceName(d.target().item());
                String out = d.results().isEmpty() ? "" : cleanResourceName(d.results().getFirst().item());
                if (d.category() == RecipeCategory.DEPLOYING) {
                    if (!out.isEmpty()) yield out + "_via_deploying";
                    if (!tool.isEmpty() && !target.isEmpty()) yield "deploy_" + tool + "_on_" + target;
                    if (!target.isEmpty()) yield "deploying_on_" + target;
                    yield "deploying_recipe";
                } else {
                    if (!out.isEmpty()) yield out + "_via_application";
                    if (!tool.isEmpty() && !target.isEmpty()) yield "apply_" + tool + "_to_" + target;
                    if (!target.isEmpty()) yield "apply_to_" + target;
                    yield "item_application_recipe";
                }
            }
            case FluidHandlingRecipeData f -> {
                String target = cleanResourceName(f.ingredient().item());
                String out = f.result() == null ? "" : cleanResourceName(f.result().item());
                if (f.category() == RecipeCategory.FILLING) {
                    String fluid = f.fluidIngredient() == null ? "" : cleanResourceName(f.fluidIngredient().fluid());
                    if (!out.isEmpty()) yield out;
                    if (!target.isEmpty() && !fluid.isEmpty()) yield "fill_" + target + "_with_" + fluid;
                    if (!target.isEmpty()) yield "fill_" + target;
                    yield "filling_recipe";
                } else {
                    String fluid = f.fluidResult() == null ? "" : cleanResourceName(f.fluidResult().fluid());
                    if (!target.isEmpty() && !fluid.isEmpty()) yield "drain_" + fluid + "_from_" + target;
                    if (!out.isEmpty()) yield "drained_" + out;
                    if (!fluid.isEmpty()) yield "drain_" + fluid;
                    yield "draining_recipe";
                }
            }
            case MechanicalCraftingRecipeData m -> {
                String out = m.result() == null ? "" : cleanResourceName(m.result().item());
                yield out.isEmpty() ? "mechanical_crafting_recipe" : "craft_" + out;
            }
            case SequencedAssemblyRecipeData s -> {
                String out = s.result() == null ? "" : cleanResourceName(s.result().item());
                String in = s.ingredient() == null ? "" : cleanResourceName(s.ingredient().item());
                if (!out.isEmpty()) yield "assembly_" + out;
                if (!in.isEmpty()) yield "assemble_from_" + in;
                yield "sequenced_assembly_recipe";
            }
            case BulkProcessingRecipeData bp -> {
                String out = bp.result() == null ? "" : cleanResourceName(bp.result().item());
                String in = bp.ingredient() == null ? "" : cleanResourceName(bp.ingredient().item());
                String mode = (bp.mode() == null || bp.mode().isEmpty()) ? "bulk_blasting" : bp.mode();
                if (!out.isEmpty()) yield mode + "_" + out;
                if (!in.isEmpty()) yield mode + "_from_" + in;
                yield mode + "_recipe";
            }
        };
    }

    private static String formatProcessId(String verb, String fallbackVerb, ProcessingRecipeData p) {
        String in = cleanResourceName(p.ingredient().item());
        String out = p.results().isEmpty() ? "" : cleanResourceName(p.results().getFirst().item());
        if (!out.isEmpty() && !in.isEmpty()) return verb + "_" + in + "_to_" + out;
        if (!in.isEmpty()) return fallbackVerb + "_" + in;
        return fallbackVerb + "_recipe";
    }
}
