package com.integration.builder.model;

public record BookingExecutionResult(
        String rawCarrierResponse,
        BookingResponse bookingResponse
) {
}