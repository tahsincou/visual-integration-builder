package com.integration.builder.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class CarrierConfigurationRegistry {

    private static final String CONFIGURATION_FILE =
            "carrier-configurations.json";

    private final Map<String, CarrierConfiguration> configurations;

    public CarrierConfigurationRegistry(
            ObjectMapper objectMapper
    ) throws IOException {

        ClassPathResource resource =
                new ClassPathResource(CONFIGURATION_FILE);

        try (InputStream inputStream = resource.getInputStream()) {

            CarrierConfiguration[] loadedConfigurations =
                    objectMapper.readValue(
                            inputStream,
                            CarrierConfiguration[].class
                    );

            this.configurations = Arrays
                    .stream(loadedConfigurations)
                    .collect(
                            Collectors.toUnmodifiableMap(
                                    configuration ->
                                            normalize(
                                                configuration.carrierCode()
                                            ),
                                    Function.identity()
                            )
                    );
        }
    }

    public Optional<CarrierConfiguration> findByCarrierCode(
            String carrierCode
    ) {
        if (carrierCode == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(
                configurations.get(normalize(carrierCode))
        );
    }

    private String normalize(String carrierCode) {
        return carrierCode.trim().toUpperCase();
    }
}