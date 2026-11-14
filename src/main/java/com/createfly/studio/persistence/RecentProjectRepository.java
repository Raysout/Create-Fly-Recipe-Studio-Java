package com.createfly.studio.persistence;

import com.createfly.studio.model.project.ProjectFile;
import com.createfly.studio.model.project.RecipeEntry;
import com.createfly.studio.model.project.TabEntry;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.Instant;
import java.util.*;

public class RecentProjectRepository {
    public record RecentProjectRecord(
            String path,
            String modName,
            String minecraftVersion,
            int recipeCount,
            String lastOpenedAt,
            boolean existsOnDisk
    ) {}

    private final DatabaseManager db;

    public RecentProjectRepository(DatabaseManager db) {
        this.db = db;
    }

    public void upsert(ProjectFile project, Path path) {
        if (project == null || path == null) return;
        Set<String> uniqueIds = new HashSet<>();
        for (TabEntry tab : project.tabs()) {
            for (RecipeEntry r : tab.recipes()) uniqueIds.add(r.id());
        }
        for (RecipeEntry r : project.savedRecipes()) uniqueIds.add(r.id());

        String sql = """
                INSERT INTO recent_projects (path, mod_name, minecraft_version, recipe_count, last_opened_at)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(path) DO UPDATE SET
                    mod_name = excluded.mod_name,
                    minecraft_version = excluded.minecraft_version,
                    recipe_count = excluded.recipe_count,
                    last_opened_at = excluded.last_opened_at
                """;
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, path.toAbsolutePath().toString());
            ps.setString(2, project.modMetadata().name());
            ps.setString(3, project.minecraftVersion());
            ps.setInt(4, uniqueIds.size());
            ps.setString(5, Instant.now().toString());
            ps.executeUpdate();
        } catch (SQLException ignored) {}
    }

    public List<RecentProjectRecord> findRecent(int limit) {
        List<RecentProjectRecord> result = new ArrayList<>();
        String sql = """
                SELECT path, mod_name, minecraft_version, recipe_count, last_opened_at
                FROM recent_projects
                ORDER BY last_opened_at DESC
                LIMIT ?
                """;
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String pathStr = rs.getString("path");
                    result.add(new RecentProjectRecord(
                            pathStr,
                            rs.getString("mod_name"),
                            rs.getString("minecraft_version"),
                            rs.getInt("recipe_count"),
                            rs.getString("last_opened_at"),
                            Files.isRegularFile(Path.of(pathStr))
                    ));
                }
            }
        } catch (SQLException ignored) {}
        return result;
    }

    public void deleteByPath(String path) {
        String sql = "DELETE FROM recent_projects WHERE path = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, path);
            ps.executeUpdate();
        } catch (SQLException ignored) {}
    }
}
