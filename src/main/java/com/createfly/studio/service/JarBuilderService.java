package com.createfly.studio.service;

import com.createfly.studio.compiler.RecipeCompiler;
import com.createfly.studio.model.StudioException;
import com.createfly.studio.model.project.*;
import com.createfly.studio.validation.ProjectValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.file.*;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class JarBuilderService {
    private static final ObjectMapper MAPPER = JsonMapper.get();

    public ExportResult buildModJar(ProjectFile project, Path outputPath, String loaderVersion) {
        if (loaderVersion == null || loaderVersion.trim().isEmpty()) {
            throw new StudioException(StudioException.Kind.JAR_BUILD,
                    "Fabric Loader version is missing or empty. Please resolve a stable loader version first.");
        }

        ValidationReport validation = ProjectValidator.validateProject(project);
        if (!validation.valid()) {
            throw new StudioException(validation.issues());
        }

        Path parent = outputPath.toAbsolutePath().getParent();
        Path tmpPath = outputPath.resolveSibling(outputPath.getFileName() + ".tmp");
        int recipeCount = 0;

        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }

            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(
                    tmpPath, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING))) {

                // A. fabric.mod.json
                ObjectNode fabricModJson = buildFabricModJson(project, loaderVersion);
                zip.putNextEntry(new ZipEntry("fabric.mod.json"));
                zip.write(MAPPER.writerWithDefaultPrettyPrinter().writeValueAsBytes(fabricModJson));
                zip.closeEntry();

                // B. Compile and write each recipe once (active tabs first, then saved_recipes)
                Set<String> writtenRecipeIds = new HashSet<>();
                String modId = project.modMetadata().modId();

                for (TabEntry tab : project.tabs()) {
                    for (RecipeEntry recipe : tab.recipes()) {
                        if (writtenRecipeIds.add(recipe.id())) {
                            writeRecipeEntry(zip, modId, recipe);
                            recipeCount++;
                        }
                    }
                }

                for (RecipeEntry recipe : project.savedRecipes()) {
                    if (writtenRecipeIds.add(recipe.id())) {
                        writeRecipeEntry(zip, modId, recipe);
                        recipeCount++;
                    }
                }
            }

            ProjectIoService.moveReplacingAtomically(tmpPath, outputPath);
            return new ExportResult(outputPath.toString(), recipeCount);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(tmpPath);
            } catch (IOException ignored) {}
            throw new StudioException(StudioException.Kind.JAR_BUILD, "Failed to build mod JAR: " + e.getMessage(), e);
        }
    }

    private static ObjectNode buildFabricModJson(ProjectFile project, String loaderVersion) {
        ModMetadata meta = project.modMetadata();
        ObjectNode root = MAPPER.createObjectNode();
        root.put("schemaVersion", 1);
        root.put("id", meta.modId());
        root.put("version", meta.version());
        root.put("name", meta.name());
        root.put("description", meta.description());
        ArrayNode authors = root.putArray("authors");
        meta.authors().forEach(authors::add);
        root.put("environment", "*");

        ObjectNode depends = root.putObject("depends");
        depends.put("fabricloader", ">=" + loaderVersion);
        depends.put("create", "*");
        depends.put("minecraft", ">=" + project.minecraftVersion());

        ObjectNode suggests = root.putObject("suggests");
        suggests.put("jei", "*");
        suggests.put("create-fly", "*");
        return root;
    }

    private static void writeRecipeEntry(ZipOutputStream zip, String modId, RecipeEntry recipe) throws IOException {
        String category = recipe.data().category().id();
        String entryPath = "data/" + modId + "/recipe/" + category + "/" + recipe.id() + ".json";
        ObjectNode compiled = RecipeCompiler.compileRecipeJson(recipe.data());
        zip.putNextEntry(new ZipEntry(entryPath));
        zip.write(MAPPER.writerWithDefaultPrettyPrinter().writeValueAsBytes(compiled));
        zip.closeEntry();
    }
}
