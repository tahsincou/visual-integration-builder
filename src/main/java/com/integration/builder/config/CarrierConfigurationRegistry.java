package com.integration.builder.config;

import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Component;

@Component
public class CarrierConfigurationRegistry {

    private final Map<String, CarrierConfiguration> configurations;

    public CarrierConfigurationRegistry() {
        configurations = Map.of(
                "CAB9",
                new CarrierConfiguration(
                        "CAB9",
                        "http://localhost:8080/mock/cab9/bookings",
                        "POST",
                        AuthenticationType.API_KEY
                ),

                "ECS",
                new CarrierConfiguration(
                        "ECS",
                        "http://localhost:8080/mock/ecs/bookings",
                        "POST",
                        AuthenticationType.BASIC
                )
        );
    }

    public Optional<CarrierConfiguration> findByCarrierCode(
            String carrierCode
    ) {
        if (carrierCode == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(
                configurations.get(carrierCode.toUpperCase())
        );
    }
}