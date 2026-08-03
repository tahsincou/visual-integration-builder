package com.integration.builder.model;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record BookingRequest(

        @NotBlank(message = "Carrier code is required")
        String carrierCode,

        @NotBlank(message = "Reference is required")
        String reference,

        @NotBlank(message = "Recipient name is required")
        String recipientName,

        @NotBlank(message = "Recipient postcode is required")
        String recipientPostcode,

        @NotNull(message = "Weight is required")
        @DecimalMin(
                value = "0.01",
                message = "Weight must be greater than zero"
        )
        BigDecimal weight
) {
}