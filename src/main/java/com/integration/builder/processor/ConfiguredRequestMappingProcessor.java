package com.integration.builder.processor;

import java.util.Map;

import com.integration.builder.model.BookingRequest;
import com.integration.builder.model.IntegrationDefinition;
import com.integration.builder.service.RequestMappingEngine;
import lombok.RequiredArgsConstructor;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ConfiguredRequestMappingProcessor implements Processor {

	public static final String INTEGRATION_PROPERTY = "integrationDefinition";

	private final RequestMappingEngine mappingEngine;

	@Override
	public void process(Exchange exchange) {

		BookingRequest bookingRequest = exchange.getMessage().getBody(BookingRequest.class);

		IntegrationDefinition integration = exchange.getProperty(INTEGRATION_PROPERTY, IntegrationDefinition.class);

		if (integration == null) {
			throw new IllegalStateException("Integration definition is required");
		}

		Map<String, Object> courierRequest = mappingEngine.map(bookingRequest, integration.getRequestMapping());

		exchange.getMessage().setBody(courierRequest);
	}
}