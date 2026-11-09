package com.createfly.studio.service;

import com.createfly.studio.model.catalog.ItemCatalog;

import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class StudioState {
    private final HttpClient httpClient;
    private final Map<String, String> loaderCache = new ConcurrentHashMap<>();
    private final Map<String, ItemCatalog> catalogCache = new ConcurrentHashMap<>();
    private final List<Path> registeredModJars = new CopyOnWriteArrayList<>();
    private final Set<String> missingIcons = ConcurrentHashMap.newKeySet();
    private final Path cacheDir;

    public StudioState() {
        this(Path.of(System.getProperty("user.home"), ".create-fly-recipe-studio", "cache"));
    }

    public StudioState(Path cacheDir) {
        this.cacheDir = cacheDir;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public HttpClient getHttpClient() {
        return httpClient;
    }

    public Map<String, String> getLoaderCache() {
        return loaderCache;
    }

    public Map<String, ItemCatalog> getCatalogCache() {
        return catalogCache;
    }

    public List<Path> getRegisteredModJars() {
        return registeredModJars;
    }

    public Set<String> getMissingIcons() {
        return missingIcons;
    }

    public Path getCacheDir() {
        return cacheDir;
    }
}
