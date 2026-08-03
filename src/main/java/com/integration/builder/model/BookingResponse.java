package com.integration.builder.model;

public record BookingResponse(
        boolean successful,
        String carrierCode,
        String reference,
        String carrierBookingReference,
        String trackingNumber,
        String labelBase64,
        String status,
        String message
) {
}