package com.createfly.studio.viewmodel;

import javafx.beans.property.*;

public class StatusViewModel {
    public enum Severity {
        INFO, SUCCESS, WARNING, ERROR
    }

    private final StringProperty statusMessage = new SimpleStringProperty("");
    private final ObjectProperty<Severity> statusSeverity = new SimpleObjectProperty<>(Severity.INFO);
    private final StringProperty resolvedLoader = new SimpleStringProperty(null);
    private final BooleanProperty resolvingLoader = new SimpleBooleanProperty(false);
    private final StringProperty loaderError = new SimpleStringProperty(null);

    public void setStatus(String message, Severity severity) {
        statusMessage.set(message == null ? "" : message);
        statusSeverity.set(severity == null ? Severity.INFO : severity);
    }

    public void setLoaderStatus(String version, boolean loading, String error) {
        resolvedLoader.set(version);
        resolvingLoader.set(loading);
        loaderError.set(error);
    }

    public StringProperty statusMessageProperty() {
        return statusMessage;
    }

    public ObjectProperty<Severity> statusSeverityProperty() {
        return statusSeverity;
    }

    public StringProperty resolvedLoaderProperty() {
        return resolvedLoader;
    }

    public BooleanProperty resolvingLoaderProperty() {
        return resolvingLoader;
    }

    public StringProperty loaderErrorProperty() {
        return loaderError;
    }
}
