package com.createfly.studio.service;

import com.createfly.studio.model.StudioException;
import com.createfly.studio.model.fabric.FabricLoaderInfo;
import com.createfly.studio.model.fabric.FabricLoaderInfo.GlobalLoaderItem;
import com.createfly.studio.model.fabric.FabricLoaderInfo.PerVersionLoaderItem;
import com.fasterxml.jackson.core.type.TypeReference;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

public class FabricMetaService {
    private static final String USER_AGENT = "Create-Fly-Recipe-Studio/1.0.0";

    private final StudioState state;

    public FabricMetaService(StudioState state) {
        this.state = state;
    }

    public FabricLoaderInfo resolveFabricLoader(String mcVersion, boolean forceRefresh) {
        if (!forceRefresh) {
            String cached = state.getLoaderCache().get(mcVersion);
            if (cached != null) {
                return new FabricLoaderInfo(mcVersion, cached, true);
            }
        }

        String resolvedVersion = null;

        // 1. Primary endpoint: https://meta.fabricmc.net/v2/versions/loader/{minecraft_version}
        try {
            HttpRequest req = HttpRequest.newBuilder(
                            URI.create("https://meta.fabricmc.net/v2/versions/loader/" + mcVersion))
                    .timeout(Duration.ofSeconds(8))
                    .header("User-Agent", USER_AGENT)
                    .GET()
                    .build();
            HttpResponse<String> res = state.getHttpClient().send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 200 && res.statusCode() < 300) {
                resolvedVersion = selectFirstStablePerVersion(res.body()).orElse(null);
            }
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
        }

        // 2. Fallback endpoint: https://meta.fabricmc.net/v2/versions/loader
        if (resolvedVersion == null) {
            try {
                HttpRequest req = HttpRequest.newBuilder(
                                URI.create("https://meta.fabricmc.net/v2/versions/loader"))
                        .timeout(Duration.ofSeconds(8))
                        .header("User-Agent", USER_AGENT)
                        .GET()
                        .build();
                HttpResponse<String> res = state.getHttpClient().send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() < 200 || res.statusCode() >= 300) {
                    throw new StudioException(
                            "Fabric Meta API returned HTTP status " + res.statusCode(),
                            res.statusCode()
                    );
                }
                resolvedVersion = selectFirstStableGlobal(res.body()).orElse(null);
            } catch (StudioException e) {
                throw e;
            } catch (IOException | InterruptedException e) {
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                throw new StudioException("Failed to fetch Fabric Loader version: " + e.getMessage(), null);
            }
        }

        if (resolvedVersion == null) {
            throw new StudioException(
                    "No stable Fabric Loader version found for Minecraft version " + mcVersion,
                    null
            );
        }

        state.getLoaderCache().put(mcVersion, resolvedVersion);
        return new FabricLoaderInfo(mcVersion, resolvedVersion, true);
    }

    public static Optional<String> selectFirstStablePerVersion(String json) throws IOException {
        List<PerVersionLoaderItem> items = JsonMapper.get().readValue(json, new TypeReference<>() {});
        return items.stream()
                .filter(i -> i.loader() != null && i.loader().stable())
                .map(i -> i.loader().version())
                .findFirst();
    }

    public static Optional<String> selectFirstStableGlobal(String json) throws IOException {
        List<GlobalLoaderItem> items = JsonMapper.get().readValue(json, new TypeReference<>() {});
        return items.stream()
                .filter(GlobalLoaderItem::stable)
                .map(GlobalLoaderItem::version)
                .findFirst();
    }
}
