package com.createfly.studio.persistence;

import com.createfly.studio.model.project.*;
import com.createfly.studio.model.recipe.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DatabasePersistenceTest {

    @Test
    void testRecentProjectRepositoryCrud(@TempDir Path tempDir) throws Exception {
        Path dbPath = tempDir.resolve("test_studio.db");
        DatabaseManager db = new DatabaseManager(dbPath);
        RecentProjectRepository repo = new RecentProjectRepository(db);

        Path projFile = tempDir.resolve("demo.cfproj.json");
        Files.writeString(projFile, "{}");

        ProjectFile project = new ProjectFile(
                1,
                new ModMetadata("demo_mod", "Demo Mod", "1.0.0", "Desc", List.of("Student")),
                "26.3",
                List.of(new TabEntry("t1", "Pressing", "pressing", List.of(
                        new RecipeEntry("r1", new ProcessingRecipeData(
                                RecipeCategory.PRESSING,
                                new ItemIngredient("minecraft:iron_ingot", 1),
                                List.of(new ItemResultData("create:iron_sheet", 1, null)),
                                null
                        ))
                ))),
                List.of()
        );

        repo.upsert(project, projFile);
        List<RecentProjectRepository.RecentProjectRecord> recent = repo.findRecent(5);
        assertEquals(1, recent.size());
        assertEquals("Demo Mod", recent.getFirst().modName());
        assertEquals("26.3", recent.getFirst().minecraftVersion());
        assertEquals(1, recent.getFirst().recipeCount());
        assertTrue(recent.getFirst().existsOnDisk());

        repo.deleteByPath(projFile.toAbsolutePath().toString());
        assertTrue(repo.findRecent(5).isEmpty());
    }

    @Test
    void testRecipePresetRepositorySeedingAndCustomPreset(@TempDir Path tempDir) {
        Path dbPath = tempDir.resolve("presets_studio.db");
        DatabaseManager db = new DatabaseManager(dbPath);
        RecipePresetRepository repo = new RecipePresetRepository(db);

        // Seeded defaults should exist
        List<RecipePresetRepository.RecipePreset> mixingPresets = repo.findByCategory(RecipeCategory.MIXING);
        assertFalse(mixingPresets.isEmpty());
        assertEquals("Andesite Alloy (Mixing)", mixingPresets.getFirst().name());

        // Save and read custom preset
        long newId = repo.savePreset("Custom Crushing", new ProcessingRecipeData(
                RecipeCategory.CRUSHING,
                new ItemIngredient("minecraft:cobblestone", 1),
                List.of(new ItemResultData("minecraft:gravel", 1, null)),
                150
        ));
        assertTrue(newId > 0);

        List<RecipePresetRepository.RecipePreset> crushingPresets = repo.findByCategory(RecipeCategory.CRUSHING);
        assertEquals(1, crushingPresets.size());
        assertEquals("Custom Crushing", crushingPresets.getFirst().name());

        repo.deletePreset(newId);
        assertTrue(repo.findByCategory(RecipeCategory.CRUSHING).isEmpty());
    }
}
