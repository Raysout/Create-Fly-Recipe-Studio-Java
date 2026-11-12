package com.createfly.studio.service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class IconResolverService {
    private static final String USER_AGENT = "Create-Fly-Recipe-Studio/1.0.0";
    private static final String CREATE_FLY_TEXTURES_BASE =
            "https://raw.githubusercontent.com/ZurrTum/Create-Fly/master/src/main/resources/assets/create/textures";

    private final StudioState state;

    public IconResolverService(StudioState state) {
        this.state = state;
    }

    public Optional<byte[]> resolveIcon(String mcVersion, String kind, String resourceId) {
        if (resourceId == null || resourceId.isBlank() || resourceId.startsWith("#")) {
            return Optional.empty();
        }
        String[] parts = resourceId.split(":", 2);
        String namespace = parts.length == 2 ? parts[0] : "minecraft";
        String path = (parts.length == 2 ? parts[1] : parts[0]).replaceAll("\\.png$", "");
        String cacheKey = mcVersion + "/" + kind + "/" + namespace + "/" + path;

        if (state.getMissingIcons().contains(cacheKey)) {
            return Optional.empty();
        }

        Path diskFile = state.getCacheDir() != null
                ? state.getCacheDir().resolve("icons").resolve(mcVersion).resolve(kind).resolve(namespace).resolve(path + ".png")
                : null;

        if (diskFile != null && Files.isRegularFile(diskFile)) {
            try {
                return Optional.of(Files.readAllBytes(diskFile));
            } catch (IOException ignored) {}
        }

        byte[] rawPng = null;
        if (!"minecraft".equals(namespace)) {
            rawPng = findInRegisteredJars(namespace, path);
            if (rawPng == null && "create".equals(namespace)) {
                rawPng = fetchFirstAvailable(List.of(
                        CREATE_FLY_TEXTURES_BASE + "/item/" + path + ".png",
                        CREATE_FLY_TEXTURES_BASE + "/block/" + path + ".png",
                        CREATE_FLY_TEXTURES_BASE + "/block/" + path + "_front.png",
                        CREATE_FLY_TEXTURES_BASE + "/block/" + path + "_side.png",
                        CREATE_FLY_TEXTURES_BASE + "/block/" + path + "_top.png",
                        CREATE_FLY_TEXTURES_BASE + "/fluid/" + path + "_still.png"
                ));
            }
        } else {
            for (String branch : List.of(mcVersion + "-assets-tiny", "assets-tiny")) {
                String baseUrl = "https://raw.githubusercontent.com/misode/mcmeta/" + branch + "/assets/minecraft/textures";
                List<String> candidates = "fluid".equals(kind)
                        ? List.of(baseUrl + "/block/" + path + "_still.png", baseUrl + "/block/" + path + ".png")
                        : List.of(
                        baseUrl + "/item/" + path + ".png",
                        baseUrl + "/block/" + path + ".png",
                        baseUrl + "/block/" + path + "_front.png",
                        baseUrl + "/block/" + path + "_side.png",
                        baseUrl + "/block/" + path + "_top.png"
                );
                rawPng = fetchFirstAvailable(candidates);
                if (rawPng != null) break;
            }
        }

        if (rawPng != null && rawPng.length > 0) {
            byte[] finalBytes = cropAnimatedSpriteIfNeeded(rawPng);
            if (diskFile != null) {
                try {
                    Files.createDirectories(diskFile.getParent());
                    Path tmp = diskFile.resolveSibling(diskFile.getFileName() + ".tmp");
                    Files.write(tmp, finalBytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
                    ProjectIoService.moveReplacingAtomically(tmp, diskFile);
                } catch (IOException ignored) {}
            }
            return Optional.of(finalBytes);
        }

        state.getMissingIcons().add(cacheKey);
        return Optional.empty();
    }

    private byte[] findInRegisteredJars(String namespace, String path) {
        List<Path> jars = state.getRegisteredModJars();
        List<String> candidates = List.of(
                "assets/" + namespace + "/textures/item/" + path + ".png",
                "assets/" + namespace + "/textures/block/" + path + ".png",
                "assets/" + namespace + "/textures/block/" + path + "_front.png",
                "assets/" + namespace + "/textures/block/" + path + "_side.png",
                "assets/" + namespace + "/textures/block/" + path + "_top.png",
                "assets/" + namespace + "/textures/fluid/" + path + "_still.png"
        );
        for (int i = jars.size() - 1; i >= 0; i--) {
            Path jarPath = jars.get(i);
            if (!Files.isRegularFile(jarPath)) continue;
            try (ZipFile archive = new ZipFile(jarPath.toFile())) {
                for (String candidate : candidates) {
                    ZipEntry entry = archive.getEntry(candidate);
                    if (entry != null) {
                        try (InputStream is = archive.getInputStream(entry)) {
                            byte[] bytes = is.readAllBytes();
                            if (bytes.length > 0) return bytes;
                        }
                    }
                }
            } catch (IOException ignored) {}
        }
        return null;
    }

    private byte[] fetchFirstAvailable(List<String> urls) {
        for (String url : urls) {
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(8))
                        .header("User-Agent", USER_AGENT)
                        .GET()
                        .build();
                HttpResponse<byte[]> res = state.getHttpClient().send(req, HttpResponse.BodyHandlers.ofByteArray());
                if (res.statusCode() >= 200 && res.statusCode() < 300 && res.body().length > 0) {
                    return res.body();
                }
            } catch (Exception e) {
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            }
        }
        return null;
    }

    static byte[] cropAnimatedSpriteIfNeeded(byte[] rawBytes) {
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(rawBytes));
            if (img != null && img.getHeight() > img.getWidth() && img.getWidth() > 0) {
                BufferedImage cropped = img.getSubimage(0, 0, img.getWidth(), img.getWidth());
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                if (ImageIO.write(cropped, "png", out)) {
                    return out.toByteArray();
                }
            }
        } catch (IOException ignored) {}
        return rawBytes;
    }
}
