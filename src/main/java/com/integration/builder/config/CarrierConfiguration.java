package com.integration.builder.config;

public record CarrierConfiguration(
        String carrierCode,
        String bookingUrl,
        String httpMethod,
        AuthenticationType authenticationType
) {
}