package com.integration.builder.model;

public record BookingResponse(
        boolean successful,
        String carrierCode,
        String carrierBookingReference,
        String trackingNumber,
        String status
) {
}