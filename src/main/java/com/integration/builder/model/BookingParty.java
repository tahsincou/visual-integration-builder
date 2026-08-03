package com.integration.builder.model;

import jakarta.validation.constraints.NotBlank;

public record BookingParty(

        @NotBlank(message = "Name is required")
        String name,

        @NotBlank(message = "Address is required")
        String address,

        @NotBlank(message = "Postal code is required")
        String postalCode,

        @NotBlank(message = "Contact number is required")
        String contactNumber,

        String eori
) {
}