package com.createfly.studio;

/**
 * Non-Application launcher entry point so the app can be started directly
 * from IntelliJ IDEA or a fat JAR without explicit --module-path flags.
 */
public final class Launcher {
    private Launcher() {}

    public static void main(String[] args) {
        CreateFlyStudioApp.main(args);
    }
}
