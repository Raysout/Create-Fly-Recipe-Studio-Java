package com.createfly.studio.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

public final class JsonMapper {
    private static final ObjectMapper INSTANCE = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    private JsonMapper() {}

    public static ObjectMapper get() {
        return INSTANCE;
    }
}
