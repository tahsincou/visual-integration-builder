package com.integration.builder.model;

import java.time.LocalDateTime;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record BookingRequest(

        @NotBlank(message = "Carrier code is required")
        String carrierCode,

        @NotBlank(message = "Reference is required")
        String reference,

        @NotNull(message = "Requested delivery time is required")
        LocalDateTime requestedDeliveryAt,

        String departmentName,

        @NotBlank(message = "Booked-by name is required")
        String bookedBy,

        @NotBlank(message = "Cost centre is required")
        String costCentre,

        @NotNull(message = "Sender information is required")
        @Valid
        BookingParty sender,

        @NotNull(message = "Recipient information is required")
        @Valid
        BookingParty recipient,

        @NotBlank(message = "Booking notes are required")
        String notes,

        @NotNull(message = "Parcel information is required")
        @Valid
        ParcelDetails parcel
) {
}