package com.integration.builder.model;

import java.util.List;

public record IntegrationValidationResult(
        boolean valid,
        List<String> errors
) {
}