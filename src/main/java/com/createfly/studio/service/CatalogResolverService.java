package com.createfly.studio.service;

import com.createfly.studio.model.catalog.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class CatalogResolverService {
    private static final String USER_AGENT = "Create-Fly-Recipe-Studio/1.0.0";
    private static final String MCMETA_BASE = "https://raw.githubusercontent.com/misode/mcmeta";

    private final StudioState state;

    public CatalogResolverService(StudioState state) {
        this.state = state;
    }

    public static String formatDisplayName(String id) {
        if (id == null || id.isEmpty()) return "";
        String clean = id.replaceFirst("^#+", "");
        int colon = clean.indexOf(':');
        String path = colon >= 0 ? clean.substring(colon + 1) : clean;
        String[] parts = path.split("[_/.]");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.toString();
    }

    public ItemCatalog buildBaselineCatalog(String mcVersion) {
        List<CatalogItem> items = new ArrayList<>(3000);
        Set<String> seenIds = new HashSet<>();

        Map<String, String> ruLang = loadBundledRuLang();

        // 1. Bundled vanilla items
        for (String name : loadBundledStringList("/data/Items.txt")) {
            String id = name.contains(":") ? name : "minecraft:" + name;
            if (seenIds.add(id)) {
                String label = formatDisplayName(id);
                String labelRu = ruLang.getOrDefault("item.minecraft." + name,
                        ruLang.get("block.minecraft." + name));
                items.add(new CatalogItem(id, label, labelRu, "minecraft", false, 64));
            }
        }

        // 2. Bundled vanilla blocks
        for (String name : loadBundledStringList("/data/Blocks.txt")) {
            String id = name.contains(":") ? name : "minecraft:" + name;
            if (seenIds.add(id)) {
                String label = formatDisplayName(id);
                String labelRu = ruLang.get("block.minecraft." + name);
                items.add(new CatalogItem(id, label, labelRu, "minecraft", true, 64));
            }
        }

        List<CatalogTag> fluids = new ArrayList<>(List.of(
                new CatalogTag("minecraft:water", "Water", "Вода", "minecraft"),
                new CatalogTag("minecraft:lava", "Lava", "Лава", "minecraft"),
                new CatalogTag("minecraft:milk", "Milk", "Молоко", "minecraft")
        ));

        List<CatalogTag> itemTags = new ArrayList<>(List.of(
                new CatalogTag("#minecraft:axes", "Axes (Tag)", "Топоры (Тег)", "minecraft"),
                new CatalogTag("#minecraft:hoes", "Hoes (Tag)", "Мотыги (Тег)", "minecraft"),
                new CatalogTag("#minecraft:logs", "Logs (Tag)", "Брёвна (Тег)", "minecraft"),
                new CatalogTag("#minecraft:pickaxes", "Pickaxes (Tag)", "Кирки (Тег)", "minecraft"),
                new CatalogTag("#minecraft:planks", "Planks (Tag)", "Доски (Тег)", "minecraft"),
                new CatalogTag("#minecraft:shovels", "Shovels (Tag)", "Лопаты (Тег)", "minecraft"),
                new CatalogTag("#minecraft:swords", "Swords (Tag)", "Мечи (Тег)", "minecraft")
        ));

        List<CatalogTag> fluidTags = new ArrayList<>(List.of(
                new CatalogTag("#minecraft:water", "Water (Fluid Tag)", "Вода (Тег жидкости)", "minecraft"),
                new CatalogTag("#minecraft:lava", "Lava (Fluid Tag)", "Лава (Тег жидкости)", "minecraft")
        ));

        OverlayData cf = loadCreateFlyOverlay();
        mergeOverlayLists(seenIds, items, fluids, itemTags, fluidTags, cf);

        return new ItemCatalog(
                3,
                mcVersion,
                Instant.now().toString(),
                true,
                List.of(
                        new CatalogSource("minecraft", "bundled_baseline", mcVersion),
                        new CatalogSource("create-fly", "bundled_overlay", "base")
                ),
                items,
                fluids,
                itemTags,
                fluidTags
        );
    }

    public ItemCatalog resolveCatalog(String mcVersion, boolean forceRefresh) {
        // 1. In-memory cache
        if (!forceRefresh) {
            ItemCatalog cached = state.getCatalogCache().get(mcVersion);
            if (cached != null) return cached;
        }

        // 2. Disk cache (<cacheDir>/catalogs/<mcVersion>.json)
        Path cacheDir = state.getCacheDir();
        if (cacheDir != null && !forceRefresh) {
            Path catalogFile = cacheDir.resolve("catalogs").resolve(mcVersion + ".json");
            if (Files.isRegularFile(catalogFile)) {
                try {
                    ItemCatalog deserialized = JsonMapper.get().readValue(catalogFile.toFile(), ItemCatalog.class);
                    if (deserialized.schemaVersion() >= 3) {
                        state.getCatalogCache().put(mcVersion, deserialized);
                        return deserialized;
                    }
                } catch (IOException ignored) {}
            }
        }

        // 3. Live Fetch from misode/mcmeta
        boolean isVersioned = checkUrlExists(MCMETA_BASE + "/" + mcVersion + "-registries/item/data.json");
        String registriesBranch = isVersioned ? mcVersion + "-registries" : "registries";
        String assetsBranch = isVersioned ? mcVersion + "-assets-tiny" : "assets-tiny";
        boolean fallbackUsed = !isVersioned;

        CompletableFuture<List<String>> fItems = fetchStringListAsync(MCMETA_BASE + "/" + registriesBranch + "/item/data.json");
        CompletableFuture<List<String>> fBlocks = fetchStringListAsync(MCMETA_BASE + "/" + registriesBranch + "/block/data.json");
        CompletableFuture<List<String>> fFluids = fetchStringListAsync(MCMETA_BASE + "/" + registriesBranch + "/fluid/data.json");
        CompletableFuture<List<String>> fTagItems = fetchStringListAsync(MCMETA_BASE + "/" + registriesBranch + "/tag/item/data.json");
        CompletableFuture<List<String>> fTagFluids = fetchStringListAsync(MCMETA_BASE + "/" + registriesBranch + "/tag/fluid/data.json");
        CompletableFuture<Map<String, String>> fLang = fetchStringMapAsync(MCMETA_BASE + "/" + assetsBranch + "/assets/minecraft/lang/en_us.json");

        CompletableFuture.allOf(fItems, fBlocks, fFluids, fTagItems, fTagFluids, fLang).join();

        List<String> itemsRaw = fItems.join();
        if (itemsRaw.isEmpty()) {
            ItemCatalog baseline = buildBaselineCatalog(mcVersion);
            state.getCatalogCache().put(mcVersion, baseline);
            return baseline;
        }

        List<String> blocksRaw = fBlocks.join();
        List<String> fluidsRaw = fFluids.join();
        List<String> tagItemsRaw = fTagItems.join();
        List<String> tagFluidsRaw = fTagFluids.join();
        Map<String, String> langRaw = fLang.join();
        Map<String, String> ruLang = loadBundledRuLang();

        List<CatalogItem> items = new ArrayList<>(itemsRaw.size() + blocksRaw.size() + 80);
        Set<String> seenIds = new HashSet<>();

        for (String name : itemsRaw) {
            String id = name.contains(":") ? name : "minecraft:" + name;
            seenIds.add(id);
            String itemKey = "item.minecraft." + name;
            String blockKey = "block.minecraft." + name;
            String label = langRaw.getOrDefault(itemKey, langRaw.getOrDefault(blockKey, formatDisplayName(id)));
            String labelRu = ruLang.getOrDefault(itemKey, ruLang.get(blockKey));
            items.add(new CatalogItem(id, label, labelRu, "minecraft", false, 64));
        }

        for (String blockName : blocksRaw) {
            String id = blockName.contains(":") ? blockName : "minecraft:" + blockName;
            if (seenIds.add(id)) {
                String blockKey = "block.minecraft." + blockName;
                String label = langRaw.getOrDefault(blockKey, formatDisplayName(id));
                String labelRu = ruLang.get(blockKey);
                items.add(new CatalogItem(id, label, labelRu, "minecraft", true, 64));
            }
        }

        List<CatalogTag> fluids = new ArrayList<>();
        for (String fluidName : fluidsRaw) {
            if ("empty".equals(fluidName) || fluidName.contains("flowing")) continue;
            String id = fluidName.contains(":") ? fluidName : "minecraft:" + fluidName;
            String blockKey = "block.minecraft." + fluidName;
            String label = langRaw.getOrDefault(blockKey, formatDisplayName(id));
            String labelRu = ruLang.get(blockKey);
            fluids.add(new CatalogTag(id, label, labelRu, "minecraft"));
        }
        if (fluids.stream().noneMatch(f -> "minecraft:milk".equals(f.id()))) {
            fluids.add(new CatalogTag("minecraft:milk", "Milk", "Молоко", "minecraft"));
        }

        List<CatalogTag> itemTags = new ArrayList<>(tagItemsRaw.size() + 30);
        for (String tag : tagItemsRaw) {
            itemTags.add(parseTagEntry(tag, "Tag"));
        }

        List<CatalogTag> fluidTags = new ArrayList<>(tagFluidsRaw.size() + 10);
        for (String tag : tagFluidsRaw) {
            if (tag.contains("flowing")) continue;
            fluidTags.add(parseTagEntry(tag, "Fluid Tag"));
        }

        // 4. Merge Create-Fly overlay
        OverlayData cf = loadCreateFlyOverlay();
        mergeOverlayLists(seenIds, items, fluids, itemTags, fluidTags, cf);

        ItemCatalog catalog = new ItemCatalog(
                3,
                mcVersion,
                Instant.now().toString(),
                fallbackUsed,
                List.of(
                        new CatalogSource("minecraft", "mcmeta", mcVersion),
                        new CatalogSource("create-fly", "bundled_overlay", "base")
                ),
                items,
                fluids,
                itemTags,
                fluidTags
        );

        // 5. Save atomically to disk cache
        if (cacheDir != null) {
            try {
                Path catalogsDir = cacheDir.resolve("catalogs");
                Files.createDirectories(catalogsDir);
                Path target = catalogsDir.resolve(mcVersion + ".json");
                Path tmp = catalogsDir.resolve(mcVersion + ".json.tmp");
                byte[] jsonBytes = JsonMapper.get().writerWithDefaultPrettyPrinter().writeValueAsBytes(catalog);
                Files.write(tmp, jsonBytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
                ProjectIoService.moveReplacingAtomically(tmp, target);
            } catch (IOException ignored) {}
        }

        state.getCatalogCache().put(mcVersion, catalog);
        return catalog;
    }

    public CatalogOverlay scanModJars(List<Path> jarPaths) {
        List<CatalogItem> combinedItems = new ArrayList<>();
        List<CatalogTag> combinedFluids = new ArrayList<>();
        List<CatalogTag> combinedItemTags = new ArrayList<>();
        List<CatalogTag> combinedFluidTags = new ArrayList<>();
        String detectedModId = "";
        String detectedModName = "";

        for (Path path : jarPaths) {
            if (path == null || !Files.isRegularFile(path)) continue;
            if (!state.getRegisteredModJars().contains(path)) {
                state.getRegisteredModJars().add(path);
            }

            try (ZipFile archive = new ZipFile(path.toFile())) {
                String modId = "";
                String modName = "";

                ZipEntry modJsonEntry = archive.getEntry("fabric.mod.json");
                if (modJsonEntry != null) {
                    try (InputStream is = archive.getInputStream(modJsonEntry)) {
                        JsonNode val = JsonMapper.get().readTree(is);
                        if (val.hasNonNull("id")) modId = val.get("id").asText();
                        if (val.hasNonNull("name")) modName = val.get("name").asText();
                    } catch (IOException ignored) {}
                }

                if (modId.isEmpty()) {
                    String fileName = path.getFileName().toString();
                    String stem = fileName.replaceFirst("\\.[^.]+$", "");
                    modId = stem.split("-")[0].toLowerCase(Locale.ROOT);
                    modName = formatDisplayName(modId);
                }

                if (detectedModId.isEmpty()) {
                    detectedModId = modId;
                    detectedModName = modName.isEmpty() ? modId : modName;
                }

                Map<String, String> langMap = Map.of();
                ZipEntry langEntry = archive.getEntry("assets/" + modId + "/lang/en_us.json");
                if (langEntry != null) {
                    try (InputStream is = archive.getInputStream(langEntry)) {
                        langMap = JsonMapper.get().readValue(is, new TypeReference<>() {});
                    } catch (IOException ignored) {}
                }

                String itemModelPrefix = "assets/" + modId + "/models/item/";
                String itemTexPrefix = "assets/" + modId + "/textures/item/";
                String blockModelPrefix = "assets/" + modId + "/models/block/";
                String itemTagPrefix = "data/" + modId + "/tags/item/";
                String itemTagPrefixAlt = "data/" + modId + "/tags/items/";
                String fluidTagPrefix = "data/" + modId + "/tags/fluid/";
                String fluidTagPrefixAlt = "data/" + modId + "/tags/fluids/";

                Set<String> seenModItems = new HashSet<>();
                Enumeration<? extends ZipEntry> entries = archive.entries();
                while (entries.hasMoreElements()) {
                    String name = entries.nextElement().getName();
                    if (name.startsWith(itemModelPrefix) && name.endsWith(".json")) {
                        String stem = stripPrefixSuffix(name, itemModelPrefix, ".json");
                        String id = modId + ":" + stem;
                        if (seenModItems.add(id)) {
                            String label = langMap.getOrDefault("item." + modId + "." + stem, formatDisplayName(id));
                            combinedItems.add(new CatalogItem(id, label, null, modId, false, 64));
                        }
                    } else if (name.startsWith(itemTexPrefix) && name.endsWith(".png")) {
                        String stem = stripPrefixSuffix(name, itemTexPrefix, ".png");
                        String id = modId + ":" + stem;
                        if (seenModItems.add(id)) {
                            String label = langMap.getOrDefault("item." + modId + "." + stem, formatDisplayName(id));
                            combinedItems.add(new CatalogItem(id, label, null, modId, false, 64));
                        }
                    } else if (name.startsWith(blockModelPrefix) && name.endsWith(".json")) {
                        String stem = stripPrefixSuffix(name, blockModelPrefix, ".json");
                        String id = modId + ":" + stem;
                        if (seenModItems.add(id)) {
                            String label = langMap.getOrDefault("block." + modId + "." + stem, formatDisplayName(id));
                            combinedItems.add(new CatalogItem(id, label, null, modId, true, 64));
                        }
                    } else if ((name.startsWith(itemTagPrefix) || name.startsWith(itemTagPrefixAlt)) && name.endsWith(".json")) {
                        String prefix = name.startsWith(itemTagPrefix) ? itemTagPrefix : itemTagPrefixAlt;
                        String tagName = stripPrefixSuffix(name, prefix, ".json");
                        String tagId = "#" + modId + ":" + tagName;
                        if (combinedItemTags.stream().noneMatch(t -> t.id().equals(tagId))) {
                            combinedItemTags.add(new CatalogTag(tagId, formatDisplayName(tagId) + " (Tag)", null, modId));
                        }
                    } else if ((name.startsWith(fluidTagPrefix) || name.startsWith(fluidTagPrefixAlt)) && name.endsWith(".json")) {
                        String prefix = name.startsWith(fluidTagPrefix) ? fluidTagPrefix : fluidTagPrefixAlt;
                        String tagName = stripPrefixSuffix(name, prefix, ".json");
                        String tagId = "#" + modId + ":" + tagName;
                        if (combinedFluidTags.stream().noneMatch(t -> t.id().equals(tagId))) {
                            combinedFluidTags.add(new CatalogTag(tagId, formatDisplayName(tagId) + " (Fluid Tag)", null, modId));
                        }
                    }
                }
            } catch (IOException ignored) {}
        }

        return new CatalogOverlay(detectedModId, detectedModName, combinedItems, combinedFluids, combinedItemTags, combinedFluidTags);
    }

    private static String stripPrefixSuffix(String value, String prefix, String suffix) {
        return value.substring(prefix.length(), value.length() - suffix.length());
    }

    private static CatalogTag parseTagEntry(String tag, String kindLabel) {
        String id;
        String modId;
        if (tag.startsWith("#")) {
            id = tag;
            String withoutHash = tag.substring(1);
            int colon = withoutHash.indexOf(':');
            modId = colon >= 0 ? withoutHash.substring(0, colon) : "minecraft";
        } else if (tag.contains(":")) {
            id = "#" + tag;
            modId = tag.substring(0, tag.indexOf(':'));
        } else {
            id = "#minecraft:" + tag;
            modId = "minecraft";
        }
        return new CatalogTag(id, formatDisplayName(id) + " (" + kindLabel + ")", null, modId);
    }

    private boolean checkUrlExists(String url) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(8))
                    .header("User-Agent", USER_AGENT)
                    .method("HEAD", HttpRequest.BodyPublishers.noBody())
                    .build();
            HttpResponse<Void> res = state.getHttpClient().send(req, HttpResponse.BodyHandlers.discarding());
            return res.statusCode() >= 200 && res.statusCode() < 300;
        } catch (Exception e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return false;
        }
    }

    private CompletableFuture<List<String>> fetchStringListAsync(String url) {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();
        return state.getHttpClient().sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenApply(res -> {
                    if (res.statusCode() >= 200 && res.statusCode() < 300) {
                        try {
                            return JsonMapper.get().readValue(res.body(), new TypeReference<List<String>>() {});
                        } catch (IOException ignored) {}
                    }
                    return List.<String>of();
                })
                .exceptionally(ex -> List.of());
    }

    private CompletableFuture<Map<String, String>> fetchStringMapAsync(String url) {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();
        return state.getHttpClient().sendAsync(req, HttpResponse.BodyHandlers.ofString())
                .thenApply(res -> {
                    if (res.statusCode() >= 200 && res.statusCode() < 300) {
                        try {
                            return JsonMapper.get().readValue(res.body(), new TypeReference<Map<String, String>>() {});
                        } catch (IOException ignored) {}
                    }
                    return Map.<String, String>of();
                })
                .exceptionally(ex -> Map.of());
    }

    private static List<String> loadBundledStringList(String resourcePath) {
        try (InputStream is = CatalogResolverService.class.getResourceAsStream(resourcePath)) {
            if (is == null) return List.of();
            return JsonMapper.get().readValue(is, new TypeReference<>() {});
        } catch (IOException e) {
            return List.of();
        }
    }

    private static Map<String, String> loadBundledRuLang() {
        try (InputStream is = CatalogResolverService.class.getResourceAsStream("/data/ru_ru.json")) {
            if (is == null) return Map.of();
            String json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return JsonMapper.get().readValue(json, new TypeReference<>() {});
        } catch (IOException e) {
            return Map.of();
        }
    }

    private static OverlayData loadCreateFlyOverlay() {
        try (InputStream is = CatalogResolverService.class.getResourceAsStream("/data/create_fly_base_catalog.json")) {
            if (is == null) return OverlayData.EMPTY;
            JsonNode root = JsonMapper.get().readTree(is);
            List<CatalogItem> items = root.has("items")
                    ? JsonMapper.get().convertValue(root.get("items"), new TypeReference<>() {}) : List.of();
            List<CatalogTag> fluids = root.has("fluids")
                    ? JsonMapper.get().convertValue(root.get("fluids"), new TypeReference<>() {}) : List.of();
            List<CatalogTag> itemTags = root.has("item_tags")
                    ? JsonMapper.get().convertValue(root.get("item_tags"), new TypeReference<>() {}) : List.of();
            List<CatalogTag> fluidTags = root.has("fluid_tags")
                    ? JsonMapper.get().convertValue(root.get("fluid_tags"), new TypeReference<>() {}) : List.of();
            return new OverlayData(items, fluids, itemTags, fluidTags);
        } catch (IOException e) {
            return OverlayData.EMPTY;
        }
    }

    private static void mergeOverlayLists(
            Set<String> seenIds,
            List<CatalogItem> items,
            List<CatalogTag> fluids,
            List<CatalogTag> itemTags,
            List<CatalogTag> fluidTags,
            OverlayData overlay
    ) {
        for (CatalogItem it : overlay.items()) {
            if (seenIds.add(it.id())) items.add(it);
        }
        for (CatalogTag fl : overlay.fluids()) {
            if (fluids.stream().noneMatch(f -> f.id().equals(fl.id()))) fluids.add(fl);
        }
        for (CatalogTag tag : overlay.itemTags()) {
            if (itemTags.stream().noneMatch(t -> t.id().equals(tag.id()))) itemTags.add(tag);
        }
        for (CatalogTag tag : overlay.fluidTags()) {
            if (fluidTags.stream().noneMatch(t -> t.id().equals(tag.id()))) fluidTags.add(tag);
        }
    }

    private record OverlayData(
            List<CatalogItem> items,
            List<CatalogTag> fluids,
            List<CatalogTag> itemTags,
            List<CatalogTag> fluidTags
    ) {
        static final OverlayData EMPTY = new OverlayData(List.of(), List.of(), List.of(), List.of());
    }
}
