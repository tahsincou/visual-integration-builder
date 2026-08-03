package com.integration.builder.model;

import java.util.List;

public record IntegrationErrorResponse(
        boolean successful,
        String code,
        String message,
        List<String> details
) {
}