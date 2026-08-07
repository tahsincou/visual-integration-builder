package com.integration.builder.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum MappingTransformation {

    NONE("None"),
    DATE_FORMAT("Date format"),
    TO_STRING("Convert to string"),
    UPPERCASE("Uppercase"),
    LOWERCASE("Lowercase");

    private final String label;
}