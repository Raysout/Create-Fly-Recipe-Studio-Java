package com.createfly.studio.viewmodel;

import com.createfly.studio.model.catalog.*;
import com.createfly.studio.service.CatalogResolverService;
import com.createfly.studio.service.IconResolverService;
import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.scene.image.Image;

import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class CatalogViewModel {
    private final CatalogResolverService catalogResolver;
    private final IconResolverService iconResolver;
    private final I18n i18n;

    private final ObjectProperty<ItemCatalog> catalog = new SimpleObjectProperty<>();
    private final BooleanProperty loading = new SimpleBooleanProperty(false);
    private final StringProperty errorMessage = new SimpleStringProperty(null);
    private final StringProperty currentMcVersion = new SimpleStringProperty("26.3");

    private final Map<String, Image> imageCache = new ConcurrentHashMap<>();
    private final Set<String> failedIcons = ConcurrentHashMap.newKeySet();

    public CatalogViewModel(CatalogResolverService catalogResolver, IconResolverService iconResolver, I18n i18n) {
        this.catalogResolver = catalogResolver;
        this.iconResolver = iconResolver;
        this.i18n = i18n;
    }

    public void loadCatalogAsync(String mcVersion, boolean forceRefresh) {
        loading.set(true);
        errorMessage.set(null);
        currentMcVersion.set(mcVersion);

        CompletableFuture.supplyAsync(() -> catalogResolver.resolveCatalog(mcVersion, forceRefresh))
                .whenComplete((result, err) -> Platform.runLater(() -> {
                    loading.set(false);
                    if (err != null) {
                        errorMessage.set(err.getMessage());
                        ItemCatalog fallback = catalogResolver.buildBaselineCatalog(mcVersion);
                        catalog.set(fallback);
                    } else {
                        catalog.set(result);
                    }
                }));
    }

    public CompletableFuture<CatalogOverlay> scanAndMergeModJarsAsync(List<Path> jarPaths) {
        return CompletableFuture.supplyAsync(() -> catalogResolver.scanModJars(jarPaths))
                .thenApply(overlay -> {
                    Platform.runLater(() -> mergeOverlay(overlay));
                    return overlay;
                });
    }

    public void mergeOverlay(CatalogOverlay overlay) {
        ItemCatalog current = catalog.get();
        if (current == null || overlay == null) return;

        List<CatalogItem> newItems = new ArrayList<>(current.items());
        Set<String> itemIds = new HashSet<>();
        newItems.forEach(i -> itemIds.add(i.id()));
        for (CatalogItem item : overlay.items()) {
            if (!item.id().isEmpty() && itemIds.add(item.id())) {
                newItems.add(item);
            }
        }

        List<CatalogTag> newFluids = new ArrayList<>(current.fluids());
        Set<String> fluidIds = new HashSet<>();
        newFluids.forEach(f -> fluidIds.add(f.id()));
        for (CatalogTag fl : overlay.fluids()) {
            if (!fl.id().isEmpty() && fluidIds.add(fl.id())) {
                newFluids.add(fl);
            }
        }

        List<CatalogTag> newItemTags = new ArrayList<>(current.itemTags());
        Set<String> itemTagIds = new HashSet<>();
        newItemTags.forEach(t -> itemTagIds.add(t.id()));
        for (CatalogTag t : overlay.itemTags()) {
            if (!t.id().isEmpty() && itemTagIds.add(t.id())) {
                newItemTags.add(t);
            }
        }

        List<CatalogTag> newFluidTags = new ArrayList<>(current.fluidTags());
        Set<String> fluidTagIds = new HashSet<>();
        newFluidTags.forEach(t -> fluidTagIds.add(t.id()));
        for (CatalogTag t : overlay.fluidTags()) {
            if (!t.id().isEmpty() && fluidTagIds.add(t.id())) {
                newFluidTags.add(t);
            }
        }

        catalog.set(new ItemCatalog(
                current.schemaVersion(),
                current.minecraftVersion(),
                current.generatedAt(),
                current.fallbackUsed(),
                current.sources(),
                newItems,
                newFluids,
                newItemTags,
                newFluidTags
        ));
    }

    public String getDisplayName(String id) {
        if (id == null || id.isBlank()) return "";
        ItemCatalog cat = catalog.get();
        boolean ru = i18n.isRu();

        if (cat != null) {
            for (CatalogItem item : cat.items()) {
                if (item.id().equals(id)) {
                    if (ru && item.labelRu() != null && !item.labelRu().isEmpty()) return item.labelRu();
                    return item.label().isEmpty() ? item.id() : item.label();
                }
            }
            for (CatalogTag fluid : cat.fluids()) {
                if (fluid.id().equals(id)) {
                    if (ru && fluid.labelRu() != null && !fluid.labelRu().isEmpty()) return fluid.labelRu();
                    return fluid.label().isEmpty() ? fluid.id() : fluid.label();
                }
            }
            for (CatalogTag tag : cat.itemTags()) {
                if (tag.id().equals(id)) {
                    if (ru && tag.labelRu() != null && !tag.labelRu().isEmpty()) return tag.labelRu() + " (Тег)";
                    return tag.label().isEmpty() ? tag.id() : tag.label();
                }
            }
            for (CatalogTag tag : cat.fluidTags()) {
                if (tag.id().equals(id)) {
                    if (ru && tag.labelRu() != null && !tag.labelRu().isEmpty()) return tag.labelRu() + " (Тег)";
                    return tag.label().isEmpty() ? tag.id() : tag.label();
                }
            }
        }

        return CatalogResolverService.formatDisplayName(id);
    }

    public boolean isItemKnown(String id) {
        ItemCatalog cat = catalog.get();
        if (cat == null || id == null || id.isBlank()) return true;
        if (id.startsWith("#")) {
            return cat.itemTags().stream().anyMatch(t -> t.id().equals(id))
                    || cat.fluidTags().stream().anyMatch(t -> t.id().equals(id));
        }
        return cat.items().stream().anyMatch(i -> i.id().equals(id))
                || cat.fluids().stream().anyMatch(f -> f.id().equals(id));
    }

    public void loadIconAsync(String kind, String resourceId, Consumer<Image> callback) {
        if (resourceId == null || resourceId.isBlank() || resourceId.startsWith("#")) {
            callback.accept(null);
            return;
        }
        String mc = currentMcVersion.get() == null || currentMcVersion.get().isBlank() ? "26.3" : currentMcVersion.get();
        String key = mc + "/" + kind + "/" + resourceId;

        Image cached = imageCache.get(key);
        if (cached != null) {
            callback.accept(cached);
            return;
        }
        if (failedIcons.contains(key)) {
            callback.accept(null);
            return;
        }

        CompletableFuture.supplyAsync(() -> iconResolver.resolveIcon(mc, kind, resourceId))
                .whenComplete((bytesOpt, err) -> {
                    if (err == null && bytesOpt != null && bytesOpt.isPresent()) {
                        Image img = new Image(new ByteArrayInputStream(bytesOpt.get()), 24, 24, true, false);
                        imageCache.put(key, img);
                        Platform.runLater(() -> callback.accept(img));
                    } else {
                        failedIcons.add(key);
                        Platform.runLater(() -> callback.accept(null));
                    }
                });
    }

    public ObjectProperty<ItemCatalog> catalogProperty() {
        return catalog;
    }

    public BooleanProperty loadingProperty() {
        return loading;
    }

    public StringProperty errorMessageProperty() {
        return errorMessage;
    }
}
