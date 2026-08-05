package com.integration.builder.model;

public record BuilderComponent(
        String code,
        String name,
        String description,
        String bootstrapIcon
) {
}