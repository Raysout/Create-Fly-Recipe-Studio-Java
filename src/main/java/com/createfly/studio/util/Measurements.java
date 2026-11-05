package com.createfly.studio.util;

/**
 * Utilities to convert between human units (seconds, mB, buckets)
 * and internal Minecraft/Fabric game units (ticks, droplets).
 * 1 Second = 20 Ticks; 1 mB = 81 Droplets; 1 Bucket = 1,000 mB = 81,000 Droplets.
 */
public final class Measurements {
    public static final int TICKS_PER_SECOND = 20;
    public static final int DROPLETS_PER_MB = 81;
    public static final int DROPLETS_PER_BUCKET = 81_000;

    private Measurements() {}

    public static double ticksToSeconds(int ticks) {
        if (ticks <= 0) return 0;
        return Math.round((ticks / 20.0) * 100.0) / 100.0;
    }

    public static int secondsToTicks(double seconds) {
        if (Double.isNaN(seconds) || seconds <= 0) return 0;
        return Math.max(1, (int) Math.round(seconds * TICKS_PER_SECOND));
    }

    public static int dropletsToMb(int droplets) {
        if (droplets <= 0) return 0;
        return (int) Math.round(droplets / (double) DROPLETS_PER_MB);
    }

    public static int mbToDroplets(double mb) {
        if (Double.isNaN(mb) || mb <= 0) return 0;
        return Math.max(1, (int) Math.round(mb * DROPLETS_PER_MB));
    }

    public static double dropletsToBuckets(int droplets) {
        if (droplets <= 0) return 0;
        return Math.round((droplets / (double) DROPLETS_PER_BUCKET) * 1000.0) / 1000.0;
    }
}
