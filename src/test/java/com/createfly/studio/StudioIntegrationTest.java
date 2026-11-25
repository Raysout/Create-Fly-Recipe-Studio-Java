package com.createfly.studio;

import com.createfly.studio.compiler.RecipeCompiler;
import com.createfly.studio.model.catalog.ItemCatalog;
import com.createfly.studio.model.project.*;
import com.createfly.studio.model.recipe.*;
import com.createfly.studio.service.*;
import com.createfly.studio.util.Measurements;
import com.createfly.studio.util.RecipeIdGenerator;
import com.createfly.studio.validation.ProjectValidator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

class StudioIntegrationTest {

    @Test
    void testAll15RecipeCompilers() {
        // 1. mixing
        BasinRecipeData mixing = new BasinRecipeData(
                RecipeCategory.MIXING,
                List.of(
                        new ItemIngredient("minecraft:andesite", 1),
                        new ItemIngredient("#c:nuggets/iron", 2)
                ),
                List.of(new FluidIngredientData("minecraft:lava", 8100)),
                List.of(new ItemResultData("create:andesite_alloy", 1, null)),
                List.of(),
                "heated",
                100
        );
        ObjectNode jsonMix = RecipeCompiler.compileRecipeJson(mixing);
        assertEquals("create:mixing", jsonMix.get("type").asText());
        assertEquals("heated", jsonMix.get("heat_requirement").asText());
        assertEquals(100, jsonMix.get("processing_time").asInt());
        assertEquals(3, jsonMix.get("ingredients").size());

        // 2. compacting
        BasinRecipeData compacting = new BasinRecipeData(
                RecipeCategory.COMPACTING,
                List.of(
                        new ItemIngredient("minecraft:flint", 2),
                        new ItemIngredient("minecraft:gravel", 1)
                ),
                List.of(new FluidIngredientData("minecraft:lava", 8100)),
                List.of(new ItemResultData("minecraft:andesite", 1, null)),
                List.of(),
                "none",
                null
        );
        ObjectNode jsonCompact = RecipeCompiler.compileRecipeJson(compacting);
        assertEquals("create:compacting", jsonCompact.get("type").asText());
        assertNull(jsonCompact.get("heat_requirement"));

        // 3. crushing
        ProcessingRecipeData crushing = new ProcessingRecipeData(
                RecipeCategory.CRUSHING,
                new ItemIngredient("minecraft:amethyst_block", 1),
                List.of(
                        new ItemResultData("minecraft:amethyst_shard", 3, null),
                        new ItemResultData("minecraft:amethyst_shard", 1, 0.5)
                ),
                150
        );
        ObjectNode jsonCrush = RecipeCompiler.compileRecipeJson(crushing);
        assertEquals("create:crushing", jsonCrush.get("type").asText());
        assertEquals(150, jsonCrush.get("processing_time").asInt());
        assertEquals(2, jsonCrush.get("results").size());

        // 4. pressing
        ProcessingRecipeData pressing = new ProcessingRecipeData(
                RecipeCategory.PRESSING,
                new ItemIngredient("#c:ingots/brass", 1),
                List.of(new ItemResultData("create:brass_sheet", 1, null)),
                null
        );
        assertEquals("create:pressing", RecipeCompiler.compileRecipeJson(pressing).get("type").asText());

        // 5. sawing (cutting)
        ProcessingRecipeData sawing = new ProcessingRecipeData(
                RecipeCategory.SAWING,
                new ItemIngredient("create:andesite_alloy", 1),
                List.of(new ItemResultData("create:shaft", 6, null)),
                200
        );
        ObjectNode jsonSaw = RecipeCompiler.compileRecipeJson(sawing);
        assertEquals("create:cutting", jsonSaw.get("type").asText());
        assertEquals(200, jsonSaw.get("processing_time").asInt());

        // 6. deploying
        DeployingRecipeData deploying = new DeployingRecipeData(
                RecipeCategory.DEPLOYING,
                new ItemIngredient("minecraft:exposed_chiseled_copper", 1),
                new ItemIngredient("#minecraft:axes", 1),
                List.of(new ItemResultData("minecraft:chiseled_copper", 1, null)),
                true
        );
        ObjectNode jsonDeploy = RecipeCompiler.compileRecipeJson(deploying);
        assertEquals("create:deploying", jsonDeploy.get("type").asText());
        assertTrue(jsonDeploy.get("keep_held_item").asBoolean());

        // 7. filling
        FluidHandlingRecipeData filling = new FluidHandlingRecipeData(
                RecipeCategory.FILLING,
                new ItemIngredient("create:blaze_cake_base", 1),
                new ItemResultData("create:blaze_cake", 1, null),
                new FluidIngredientData("minecraft:lava", 20250),
                null
        );
        ObjectNode jsonFill = RecipeCompiler.compileRecipeJson(filling);
        assertEquals("create:filling", jsonFill.get("type").asText());
        assertEquals("fluid_stack", jsonFill.get("fluid_ingredient").get("type").asText());
        assertEquals(20250, jsonFill.get("fluid_ingredient").get("amount").asInt());

        // 8. draining (emptying)
        FluidHandlingRecipeData draining = new FluidHandlingRecipeData(
                RecipeCategory.DRAINING,
                new ItemIngredient("create:builders_tea", 1),
                new ItemResultData("minecraft:glass_bottle", 1, null),
                null,
                new FluidResultData("create:tea", 27000)
        );
        ObjectNode jsonDrain = RecipeCompiler.compileRecipeJson(draining);
        assertEquals("create:emptying", jsonDrain.get("type").asText());
        assertEquals("create:tea", jsonDrain.get("fluid_result").get("id").asText());
        assertEquals(27000, jsonDrain.get("fluid_result").get("amount").asInt());

        // 9. sandpaper_polishing
        ProcessingRecipeData polishing = new ProcessingRecipeData(
                RecipeCategory.SANDPAPER_POLISHING,
                new ItemIngredient("create:rose_quartz", 1),
                List.of(new ItemResultData("create:polished_rose_quartz", 1, null)),
                null
        );
        ObjectNode jsonPolish = RecipeCompiler.compileRecipeJson(polishing);
        assertEquals("create:sandpaper_polishing", jsonPolish.get("type").asText());
        assertEquals("create:polished_rose_quartz", jsonPolish.get("result").get("id").asText());

        // 10. mechanical_crafting
        MechanicalCraftingRecipeData mech = new MechanicalCraftingRecipeData(
                List.of(" A ", "APA", " A "),
                Map.of(
                        "A", new ItemIngredient("create:andesite_alloy", 1),
                        "P", new ItemIngredient("#minecraft:planks", 1)
                ),
                new ItemResultData("create:crushing_wheel", 2, null),
                true
        );
        ObjectNode jsonMech = RecipeCompiler.compileRecipeJson(mech);
        assertEquals("create:mechanical_crafting", jsonMech.get("type").asText());
        assertTrue(jsonMech.get("accept_mirrored").asBoolean());
        assertEquals(2, jsonMech.get("result").get("count").asInt());

        // 11. sequenced_assembly
        SequencedAssemblyRecipeData seq = new SequencedAssemblyRecipeData(
                new ItemIngredient("#c:plates/gold", 1),
                "create:incomplete_precision_mechanism",
                5,
                new ItemResultData("create:precision_mechanism", 1, 0.8),
                List.of(new ItemResultData("create:golden_sheet", 1, 8.0)),
                List.of(
                        new SequencedAssemblyStep.DeployingStep(new ItemIngredient("create:cogwheel", 1)),
                        new SequencedAssemblyStep.PressingStep(),
                        new SequencedAssemblyStep.CuttingStep(100),
                        new SequencedAssemblyStep.FillingStep(new FluidIngredientData("minecraft:lava", 1000))
                )
        );
        ObjectNode jsonSeq = RecipeCompiler.compileRecipeJson(seq);
        assertEquals("create:sequenced_assembly", jsonSeq.get("type").asText());
        assertEquals(5, jsonSeq.get("loops").asInt());
        assertEquals(4, jsonSeq.get("sequence").size());
        assertEquals("create:deploying", jsonSeq.get("sequence").get(0).get("type").asText());
        assertEquals("create:pressing", jsonSeq.get("sequence").get(1).get("type").asText());
        assertEquals("create:cutting", jsonSeq.get("sequence").get(2).get("type").asText());
        assertEquals("create:filling", jsonSeq.get("sequence").get(3).get("type").asText());

        // 12. item_application
        DeployingRecipeData itemApp = new DeployingRecipeData(
                RecipeCategory.ITEM_APPLICATION,
                new ItemIngredient("#c:stripped_logs", 1),
                new ItemIngredient("create:andesite_alloy", 1),
                List.of(new ItemResultData("create:andesite_casing", 1, null)),
                false
        );
        assertEquals("create:item_application", RecipeCompiler.compileRecipeJson(itemApp).get("type").asText());

        // 13. splashing
        ProcessingRecipeData splash = new ProcessingRecipeData(
                RecipeCategory.SPLASHING,
                new ItemIngredient("create:crushed_raw_copper", 1),
                List.of(
                        new ItemResultData("minecraft:copper_nugget", 9, null),
                        new ItemResultData("minecraft:clay_ball", 1, 0.5)
                ),
                null
        );
        ObjectNode jsonSplash = RecipeCompiler.compileRecipeJson(splash);
        assertEquals("create:splashing", jsonSplash.get("type").asText());
        assertEquals(2, jsonSplash.get("results").size());

        // 14. haunting
        ProcessingRecipeData haunt = new ProcessingRecipeData(
                RecipeCategory.HAUNTING,
                new ItemIngredient("#c:cobblestones", 1),
                List.of(new ItemResultData("minecraft:blackstone", 1, null)),
                null
        );
        assertEquals("create:haunting", RecipeCompiler.compileRecipeJson(haunt).get("type").asText());

        // 15. bulk_processing
        BulkProcessingRecipeData bulkBlast = new BulkProcessingRecipeData(
                "bulk_blasting",
                new ItemIngredient("create:crushed_raw_copper", 1),
                new ItemResultData("minecraft:copper_ingot", 1, null),
                100,
                0.1
        );
        ObjectNode jsonBlast = RecipeCompiler.compileRecipeJson(bulkBlast);
        assertEquals("minecraft:blasting", jsonBlast.get("type").asText());
        assertEquals("misc", jsonBlast.get("category").asText());
        assertEquals(100, jsonBlast.get("cookingtime").asInt());

        BulkProcessingRecipeData bulkSmoke = new BulkProcessingRecipeData(
                "bulk_smoking",
                new ItemIngredient("create:dough", 1),
                new ItemResultData("minecraft:bread", 1, null),
                null,
                null
        );
        ObjectNode jsonSmoke = RecipeCompiler.compileRecipeJson(bulkSmoke);
        assertEquals("minecraft:smoking", jsonSmoke.get("type").asText());
        assertEquals("food", jsonSmoke.get("category").asText());
    }

    @Test
    void testFabricMetaStableSelection() throws Exception {
        String perVersionJson = """
                [
                    { "loader": { "version": "0.17.0-beta.1", "stable": false } },
                    { "loader": { "version": "0.16.10", "stable": true } },
                    { "loader": { "version": "0.16.9", "stable": true } }
                ]
                """;
        assertEquals("0.16.10", FabricMetaService.selectFirstStablePerVersion(perVersionJson).orElse(null));

        String globalJson = """
                [
                    { "version": "0.17.0-beta.1", "stable": false },
                    { "version": "0.16.10", "stable": true }
                ]
                """;
        assertEquals("0.16.10", FabricMetaService.selectFirstStableGlobal(globalJson).orElse(null));
    }

    @Test
    void testJarAssemblyAndZipInspection(@TempDir Path tempDir) throws Exception {
        Path jarPath = tempDir.resolve("test_mod-1.0.0.jar");
        ProjectFile project = new ProjectFile(
                1,
                new ModMetadata("testmod", "Test Mod", "1.0.0", "Test description", List.of("AuthorOne")),
                "26.3",
                List.of(new TabEntry(
                        "tab-1",
                        "Mixing Tab",
                        "mixing",
                        List.of(new RecipeEntry(
                                "super_alloy",
                                new BasinRecipeData(
                                        RecipeCategory.MIXING,
                                        List.of(
                                                new ItemIngredient("minecraft:iron_ingot", 1),
                                                new ItemIngredient("#c:nuggets/gold", 2)
                                        ),
                                        List.of(),
                                        List.of(new ItemResultData("create:andesite_alloy", 1, null)),
                                        List.of(),
                                        "heated",
                                        100
                                )
                        ))
                )),
                List.of()
        );

        ExportResult result = new JarBuilderService().buildModJar(project, jarPath, "0.16.10");
        assertEquals(1, result.recipeCount());

        try (ZipFile archive = new ZipFile(jarPath.toFile())) {
            ZipEntry fabricEntry = archive.getEntry("fabric.mod.json");
            assertNotNull(fabricEntry);
            try (InputStream is = archive.getInputStream(fabricEntry)) {
                JsonNode fabricJson = JsonMapper.get().readTree(is);
                assertEquals("testmod", fabricJson.get("id").asText());
                assertEquals("1.0.0", fabricJson.get("version").asText());
                assertEquals(">=0.16.10", fabricJson.get("depends").get("fabricloader").asText());
                assertEquals("*", fabricJson.get("depends").get("create").asText());
                assertEquals(">=26.3", fabricJson.get("depends").get("minecraft").asText());
                assertEquals("*", fabricJson.get("suggests").get("jei").asText());
            }

            ZipEntry recipeEntry = archive.getEntry("data/testmod/recipe/mixing/super_alloy.json");
            assertNotNull(recipeEntry);
            try (InputStream is = archive.getInputStream(recipeEntry)) {
                JsonNode recipeJson = JsonMapper.get().readTree(is);
                assertEquals("create:mixing", recipeJson.get("type").asText());
            }
        }
    }

    @Test
    void testProjectAtomicIoAndPolymorphicRoundTrip(@TempDir Path tempDir) {
        Path projPath = tempDir.resolve("test_save_project.cfproj.json");
        ProjectFile project = new ProjectFile(
                1,
                new ModMetadata("testproject", "Test Project", "2.0.0", "Persistence test", List.of("Alice", "Bob")),
                "1.21.8",
                List.of(new TabEntry(
                        "tab-1",
                        "Assembly",
                        "sequenced_assembly",
                        List.of(new RecipeEntry(
                                "assembly_mechanism",
                                new SequencedAssemblyRecipeData(
                                        new ItemIngredient("#c:plates/gold", 1),
                                        "create:incomplete_precision_mechanism",
                                        5,
                                        new ItemResultData("create:precision_mechanism", 1, 0.8),
                                        List.of(),
                                        List.of(
                                                new SequencedAssemblyStep.DeployingStep(new ItemIngredient("create:cogwheel", 1)),
                                                new SequencedAssemblyStep.PressingStep()
                                        )
                                )
                        ))
                )),
                List.of()
        );

        ProjectIoService io = new ProjectIoService();
        SaveResult saveRes = io.writeProjectFileAtomic(projPath, project);
        assertTrue(saveRes.success());

        ProjectFile loaded = io.readProjectFile(projPath);
        assertEquals(1, loaded.schemaVersion());
        assertEquals("Test Project", loaded.modMetadata().name());
        assertEquals("1.21.8", loaded.minecraftVersion());
        assertEquals(1, loaded.tabs().size());
        assertInstanceOf(SequencedAssemblyRecipeData.class, loaded.tabs().getFirst().recipes().getFirst().data());
    }

    @Test
    void testProjectValidationCatchesDuplicateAndTagOutputs() {
        TabEntry tab1 = new TabEntry(
                "tab-1", "Pressing 1", "pressing",
                List.of(new RecipeEntry("duplicate_id", new ProcessingRecipeData(
                        RecipeCategory.PRESSING,
                        new ItemIngredient("minecraft:iron_ingot", 1),
                        List.of(new ItemResultData("#c:tags_not_allowed", 1, null)),
                        null
                )))
        );
        TabEntry tab2 = new TabEntry(
                "tab-2", "Pressing 2", "pressing",
                List.of(new RecipeEntry("duplicate_id", new ProcessingRecipeData(
                        RecipeCategory.PRESSING,
                        new ItemIngredient("minecraft:gold_ingot", 1),
                        List.of(new ItemResultData("minecraft:gold_nugget", 1, null)),
                        null
                )))
        );

        ProjectFile invalidProject = new ProjectFile(
                1,
                new ModMetadata("valid_mod", "Valid Mod", "1.0.0", "", List.of()),
                "26.3",
                List.of(tab1, tab2),
                List.of()
        );

        ValidationReport report = ProjectValidator.validateProject(invalidProject);
        assertFalse(report.valid());
        assertTrue(report.issues().stream().anyMatch(i -> i.message().contains("Duplicate recipe ID")));
        assertTrue(report.issues().stream().anyMatch(i -> i.message().contains("Tags (#) are not allowed in outputs")));

        ProjectFile fixedProject = new ProjectFile(
                1,
                invalidProject.modMetadata(),
                invalidProject.minecraftVersion(),
                List.of(
                        new TabEntry("tab-1", "Pressing 1", "pressing", List.of(new RecipeEntry(
                                "duplicate_id",
                                new ProcessingRecipeData(
                                        RecipeCategory.PRESSING,
                                        new ItemIngredient("minecraft:iron_ingot", 1),
                                        List.of(new ItemResultData("create:iron_sheet", 1, null)),
                                        null
                                )
                        ))),
                        new TabEntry("tab-2", "Pressing 2", "pressing", List.of(new RecipeEntry(
                                "different_id",
                                tab2.recipes().getFirst().data()
                        )))
                ),
                List.of()
        );

        assertTrue(ProjectValidator.validateProject(fixedProject).valid());
    }

    @Test
    void testCatalogResolutionAndBaseline(@TempDir Path cacheDir) {
        CatalogResolverService resolver = new CatalogResolverService(new StudioState(cacheDir));
        ItemCatalog catalog = resolver.buildBaselineCatalog("26.3");

        assertEquals("26.3", catalog.minecraftVersion());
        assertTrue(catalog.items().size() > 1000);
        assertTrue(catalog.items().stream().anyMatch(i -> "minecraft:diamond".equals(i.id())));
        assertTrue(catalog.items().stream().anyMatch(i -> "minecraft:stone".equals(i.id())));
        assertTrue(catalog.items().stream().anyMatch(i -> "create:andesite_alloy".equals(i.id())));
        assertTrue(catalog.fluids().stream().anyMatch(f -> "minecraft:water".equals(f.id())));
        assertTrue(catalog.fluids().stream().anyMatch(f -> "create:chocolate".equals(f.id())));
        assertTrue(catalog.itemTags().stream().anyMatch(t -> "#c:ingots/iron".equals(t.id())));
        assertTrue(catalog.fluidTags().stream().anyMatch(t -> "#c:water".equals(t.id())));
        assertFalse(catalog.fluids().stream().anyMatch(f -> f.id().contains("flowing")));

        assertEquals("Железный слиток", catalog.items().stream()
                .filter(i -> "minecraft:iron_ingot".equals(i.id()))
                .findFirst().orElseThrow().labelRu());
        assertEquals("Алмаз", catalog.items().stream()
                .filter(i -> "minecraft:diamond".equals(i.id()))
                .findFirst().orElseThrow().labelRu());
        assertEquals("Вода", catalog.fluids().stream()
                .filter(f -> "minecraft:water".equals(f.id()))
                .findFirst().orElseThrow().labelRu());
        assertEquals("Лава", catalog.fluids().stream()
                .filter(f -> "minecraft:lava".equals(f.id()))
                .findFirst().orElseThrow().labelRu());
    }

    @Test
    void testSavedRecipesPreservedAndExportedWithoutTabs(@TempDir Path tempDir) throws Exception {
        Path jarPath = tempDir.resolve("test_saved_recipes-1.0.0.jar");
        ProjectFile project = new ProjectFile(
                1,
                new ModMetadata("preserved", "Preserved Mod", "1.0.0", "Test", List.of()),
                "26.3",
                List.of(),
                List.of(new RecipeEntry(
                        "preserved_crush",
                        new ProcessingRecipeData(
                                RecipeCategory.CRUSHING,
                                new ItemIngredient("minecraft:raw_iron", 1),
                                List.of(new ItemResultData("minecraft:iron_nugget", 9, null)),
                                100
                        )
                ))
        );

        assertTrue(ProjectValidator.validateProject(project).valid());
        ExportResult res = new JarBuilderService().buildModJar(project, jarPath, "0.16.10");
        assertEquals(1, res.recipeCount());

        try (ZipFile archive = new ZipFile(jarPath.toFile())) {
            assertNotNull(archive.getEntry("data/preserved/recipe/crushing/preserved_crush.json"));
        }
    }

    @Test
    void testMeasurementsAndRecipeIdGenerator() {
        assertEquals(5.0, Measurements.ticksToSeconds(100));
        assertEquals(150, Measurements.secondsToTicks(7.5));
        assertEquals(1000, Measurements.dropletsToMb(81_000));
        assertEquals(81_000, Measurements.mbToDroplets(1000));
        assertEquals(1.0, Measurements.dropletsToBuckets(81_000));

        ProcessingRecipeData pressing = new ProcessingRecipeData(
                RecipeCategory.PRESSING,
                new ItemIngredient("minecraft:iron_ingot", 1),
                List.of(new ItemResultData("create:iron_sheet", 1, null)),
                null
        );
        assertEquals("iron_sheet_from_iron_ingot", RecipeIdGenerator.generateRecipeId(pressing));
    }
}
