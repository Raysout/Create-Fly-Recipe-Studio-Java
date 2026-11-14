package com.createfly.studio.persistence;

import com.createfly.studio.model.recipe.*;
import com.createfly.studio.service.JsonMapper;

import java.io.IOException;
import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class RecipePresetRepository {
    public record RecipePreset(
            long id,
            String name,
            RecipeCategory category,
            RecipeData data,
            String createdAt
    ) {
        @Override
        public String toString() {
            return name;
        }
    }

    private final DatabaseManager db;

    public RecipePresetRepository(DatabaseManager db) {
        this.db = db;
        seedDefaultsIfEmpty();
    }

    public long savePreset(String name, RecipeData data) {
        if (name == null || name.isBlank() || data == null) {
            throw new IllegalArgumentException("Preset name and recipe data are required");
        }
        String sql = "INSERT INTO recipe_presets (name, category, recipe_json, created_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name.trim());
            ps.setString(2, data.category().id());
            ps.setString(3, JsonMapper.get().writeValueAsString(data));
            ps.setString(4, Instant.now().toString());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getLong(1) : -1;
            }
        } catch (SQLException | IOException e) {
            throw new IllegalStateException("Failed to save recipe preset: " + e.getMessage(), e);
        }
    }

    public List<RecipePreset> findByCategory(RecipeCategory category) {
        List<RecipePreset> list = new ArrayList<>();
        String sql = "SELECT id, name, category, recipe_json, created_at FROM recipe_presets WHERE category = ? ORDER BY id ASC";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category.id());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    try {
                        RecipeData data = JsonMapper.get().readValue(rs.getString("recipe_json"), RecipeData.class);
                        list.add(new RecipePreset(
                                rs.getLong("id"),
                                rs.getString("name"),
                                RecipeCategory.fromId(rs.getString("category")),
                                data,
                                rs.getString("created_at")
                        ));
                    } catch (IOException ignored) {}
                }
            }
        } catch (SQLException ignored) {}
        return list;
    }

    public void deletePreset(long id) {
        String sql = "DELETE FROM recipe_presets WHERE id = ?";
        try (Connection conn = db.getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException ignored) {}
    }

    private void seedDefaultsIfEmpty() {
        String countSql = "SELECT COUNT(*) FROM recipe_presets";
        try (Connection conn = db.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(countSql)) {
            if (rs.next() && rs.getInt(1) > 0) return;
        } catch (SQLException e) {
            return;
        }

        savePreset("Andesite Alloy (Mixing)", new BasinRecipeData(
                RecipeCategory.MIXING,
                List.of(
                        new ItemIngredient("minecraft:andesite", 1),
                        new ItemIngredient("#c:nuggets/iron", 1)
                ),
                List.of(),
                List.of(new ItemResultData("create:andesite_alloy", 1, null)),
                List.of(),
                "none",
                null
        ));

        savePreset("Brass Sheet (Pressing)", new ProcessingRecipeData(
                RecipeCategory.PRESSING,
                new ItemIngredient("#c:ingots/brass", 1),
                List.of(new ItemResultData("create:brass_sheet", 1, null)),
                null
        ));

        savePreset("Crushed Copper Washing", new ProcessingRecipeData(
                RecipeCategory.SPLASHING,
                new ItemIngredient("create:crushed_raw_copper", 1),
                List.of(
                        new ItemResultData("minecraft:copper_nugget", 9, null),
                        new ItemResultData("minecraft:clay_ball", 1, 0.5)
                ),
                null
        ));

        savePreset("Blaze Cake (Filling)", new FluidHandlingRecipeData(
                RecipeCategory.FILLING,
                new ItemIngredient("create:blaze_cake_base", 1),
                new ItemResultData("create:blaze_cake", 1, null),
                new FluidIngredientData("minecraft:lava", 20250),
                null
        ));
    }
}
