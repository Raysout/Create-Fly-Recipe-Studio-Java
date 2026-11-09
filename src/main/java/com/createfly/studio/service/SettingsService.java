package com.createfly.studio.service;

import java.util.prefs.Preferences;

public class SettingsService {
    private static final String KEY_LAST_PROJECT_PATH = "last_project_path";
    private static final String KEY_LANGUAGE = "language";
    private static final String KEY_THEME = "theme";

    private final Preferences prefs;

    public SettingsService() {
        this.prefs = Preferences.userNodeForPackage(SettingsService.class);
    }

    public String getLastProjectPath() {
        return prefs.get(KEY_LAST_PROJECT_PATH, null);
    }

    public void setLastProjectPath(String path) {
        if (path == null || path.isBlank()) {
            prefs.remove(KEY_LAST_PROJECT_PATH);
        } else {
            prefs.put(KEY_LAST_PROJECT_PATH, path);
        }
    }

    public String getLanguage() {
        return prefs.get(KEY_LANGUAGE, "ru");
    }

    public void setLanguage(String language) {
        prefs.put(KEY_LANGUAGE, "en".equals(language) ? "en" : "ru");
    }

    public String getTheme() {
        return prefs.get(KEY_THEME, "dark");
    }

    public void setTheme(String theme) {
        prefs.put(KEY_THEME, "light".equals(theme) ? "light" : "dark");
    }
}
