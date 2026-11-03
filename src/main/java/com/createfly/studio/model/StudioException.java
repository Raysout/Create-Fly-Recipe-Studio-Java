package com.createfly.studio.model;

import com.createfly.studio.model.project.ValidationIssue;

import java.util.List;

public class StudioException extends RuntimeException {
    public enum Kind {
        IO,
        INVALID_PROJECT_SCHEMA,
        NETWORK,
        VALIDATION_FAILED,
        JAR_BUILD
    }

    private final Kind kind;
    private final Integer statusCode;
    private final List<ValidationIssue> validationIssues;

    public StudioException(Kind kind, String message) {
        super(message);
        this.kind = kind;
        this.statusCode = null;
        this.validationIssues = List.of();
    }

    public StudioException(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
        this.statusCode = null;
        this.validationIssues = List.of();
    }

    public StudioException(String message, Integer statusCode) {
        super(message);
        this.kind = Kind.NETWORK;
        this.statusCode = statusCode;
        this.validationIssues = List.of();
    }

    public StudioException(List<ValidationIssue> issues) {
        super("Validation failed with " + issues.size() + " issue(s)");
        this.kind = Kind.VALIDATION_FAILED;
        this.statusCode = null;
        this.validationIssues = List.copyOf(issues);
    }

    public Kind getKind() {
        return kind;
    }

    public Integer getStatusCode() {
        return statusCode;
    }

    public List<ValidationIssue> getValidationIssues() {
        return validationIssues;
    }
}
