package com.integration.builder.processor;

import com.integration.builder.config.CarrierConfiguration;
import com.integration.builder.config.CarrierConfigurationRegistry;
import com.integration.builder.exception.UnsupportedCarrierException;
import com.integration.builder.model.BookingRequest;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.stereotype.Component;

@Component
public class CarrierConfigurationProcessor implements Processor {

    public static final String CONFIGURATION_PROPERTY =
            "carrierConfiguration";

    private final CarrierConfigurationRegistry registry;

    public CarrierConfigurationProcessor(
            CarrierConfigurationRegistry registry
    ) {
        this.registry = registry;
    }

    @Override
    public void process(Exchange exchange) {

        BookingRequest request = exchange.getMessage()
                .getBody(BookingRequest.class);

        CarrierConfiguration configuration = registry
                .findByCarrierCode(request.carrierCode())
                .orElseThrow(() ->
                        new UnsupportedCarrierException(
                                request.carrierCode()
                        )
                );

        exchange.setProperty(
                CONFIGURATION_PROPERTY,
                configuration
        );
    }
}