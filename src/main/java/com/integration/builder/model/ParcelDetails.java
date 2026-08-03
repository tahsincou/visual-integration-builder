package com.integration.builder.model;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ParcelDetails(

        @NotNull(message = "Parcel weight is required")
        @DecimalMin(
                value = "0.01",
                message = "Parcel weight must be greater than zero"
        )
        BigDecimal weight,

        @NotNull(message = "Parcel quantity is required")
        @Positive(message = "Parcel quantity must be greater than zero")
        Integer quantity,

        @DecimalMin(
                value = "0.00",
                message = "Declared value cannot be negative"
        )
        BigDecimal declaredValue,

        String contentType
) {
}