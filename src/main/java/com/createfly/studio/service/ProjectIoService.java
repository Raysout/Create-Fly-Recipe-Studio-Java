package com.createfly.studio.service;

import com.createfly.studio.model.StudioException;
import com.createfly.studio.model.project.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.HashSet;
import java.util.Set;

public class ProjectIoService {

    public ProjectFile readProjectFile(Path path) {
        if (!Files.exists(path)) {
            throw new StudioException(StudioException.Kind.IO, "Project file '" + path + "' does not exist");
        }
        try {
            String content = Files.readString(path, StandardCharsets.UTF_8);
            ProjectFile project = JsonMapper.get().readValue(content, ProjectFile.class);
            if (project.schemaVersion() != 1) {
                throw new StudioException(StudioException.Kind.INVALID_PROJECT_SCHEMA,
                        "Unsupported schema version " + project.schemaVersion() + ". Expected 1.");
            }
            return project;
        } catch (StudioException e) {
            throw e;
        } catch (IOException e) {
            throw new StudioException(StudioException.Kind.INVALID_PROJECT_SCHEMA,
                    "Failed to parse project JSON: " + e.getMessage(), e);
        }
    }

    public SaveResult writeProjectFileAtomic(Path targetPath, ProjectFile project) {
        Path parent = targetPath.toAbsolutePath().getParent();
        Path tmpPath = targetPath.resolveSibling(targetPath.getFileName() + ".tmp");
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            byte[] jsonBytes = JsonMapper.get().writerWithDefaultPrettyPrinter().writeValueAsBytes(project);
            Files.write(tmpPath, jsonBytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            moveReplacingAtomically(tmpPath, targetPath);
            return new SaveResult(targetPath.toString(), true);
        } catch (IOException e) {
            throw new StudioException(StudioException.Kind.IO, "Failed to write project file: " + e.getMessage(), e);
        }
    }

    public LastProjectInfo getProjectSummary(Path path) {
        if (!Files.exists(path)) {
            return new LastProjectInfo(path.toString(), false, "", 0);
        }
        try {
            ProjectFile project = readProjectFile(path);
            Set<String> uniqueIds = new HashSet<>();
            for (TabEntry tab : project.tabs()) {
                for (RecipeEntry r : tab.recipes()) {
                    uniqueIds.add(r.id());
                }
            }
            for (RecipeEntry r : project.savedRecipes()) {
                uniqueIds.add(r.id());
            }
            return new LastProjectInfo(path.toString(), true, project.modMetadata().name(), uniqueIds.size());
        } catch (Exception e) {
            return new LastProjectInfo(path.toString(), true, "", 0);
        }
    }

    static void moveReplacingAtomically(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
