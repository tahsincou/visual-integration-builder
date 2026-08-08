package com.integration.builder.service;

import com.integration.builder.model.AuthenticationConfiguration;
import com.integration.builder.model.BookingExecutionResult;
import com.integration.builder.model.BookingRequest;
import com.integration.builder.model.BookingResponse;
import com.integration.builder.model.HttpRequestConfiguration;
import com.integration.builder.model.IntegrationDefinition;
import com.integration.builder.processor.ConfiguredRequestMappingProcessor;
import com.integration.builder.route.ConfiguredBookingRoute;
import com.integration.builder.route.TokenAuthenticationRoute;
import lombok.RequiredArgsConstructor;
import org.apache.camel.Exchange;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.http.base.HttpOperationFailedException;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class ConfiguredBookingService {

	private final ObjectMapper objectMapper;
	private final ProducerTemplate producerTemplate;
	private final BookingResponseMappingService bookingResponseMappingService;

	private final IntegrationDefinitionService integrationDefinitionService;

	public BookingExecutionResult execute(String integrationId, String bookingJson) {

		IntegrationDefinition integration = integrationDefinitionService.getById(integrationId);

		validateConfiguration(integration);

		BookingRequest bookingRequest = parseBookingRequest(bookingJson);

		Exchange result = producerTemplate.request("direct:execute-configured-booking",
				exchange -> prepareExchange(exchange, integration, bookingRequest));

		if (result.isFailed()) {
		    throw translateFailure(
		            result.getException()
		    );
		}

		String rawCarrierResponse =
		        result.getMessage()
		                .getBody(String.class);

		BookingResponse bookingResponse =
		        bookingResponseMappingService.map(
		                integration,
		                rawCarrierResponse
		        );

		return new BookingExecutionResult(
		        rawCarrierResponse,
		        bookingResponse
		);
	}
	
	private IllegalStateException translateFailure(Throwable failure) {

		Throwable cause = failure;

		while (cause != null) {

			if (cause instanceof HttpOperationFailedException httpFailure) {

				String responseBody = httpFailure.getResponseBody();

				String message = "Courier returned HTTP " + httpFailure.getStatusCode();

				if (responseBody != null && !responseBody.isBlank()) {

					message += ". Response: " + responseBody;
				}

				/*
				 * Do not attach the HTTP exception as the cause, because the controller
				 * currently displays the deepest cause message.
				 */
				return new IllegalStateException(message);
			}

			cause = cause.getCause();
		}

		return new IllegalStateException("Configured booking failed", failure);
	}

	private BookingRequest parseBookingRequest(String bookingJson) {

		if (bookingJson == null || bookingJson.isBlank()) {
			throw new IllegalArgumentException("Booking JSON is required");
		}

		try {
			return objectMapper.readValue(bookingJson, BookingRequest.class);

		} catch (Exception exception) {
			throw new IllegalArgumentException("Booking JSON is invalid", exception);
		}
	}

	private void prepareExchange(Exchange exchange, IntegrationDefinition integration, BookingRequest bookingRequest) {

		AuthenticationConfiguration authentication = integration.getAuthentication();

		HttpRequestConfiguration httpRequest = integration.getHttpRequest();

		exchange.getMessage().setBody(bookingRequest);

		exchange.setProperty(ConfiguredRequestMappingProcessor.INTEGRATION_PROPERTY, integration);

		exchange.setProperty(TokenAuthenticationRoute.CLIENT_ID_PROPERTY, authentication.getUsername());

		exchange.setProperty(TokenAuthenticationRoute.CLIENT_SECRET_PROPERTY, authentication.getPassword());

		exchange.setProperty(TokenAuthenticationRoute.TOKEN_URL_PROPERTY, authentication.getTokenUrl());

		exchange.setProperty(ConfiguredBookingRoute.BOOKING_URL_PROPERTY, httpRequest.getUrl());

		exchange.setProperty(ConfiguredBookingRoute.HTTP_METHOD_PROPERTY, httpRequest.getMethod());

		exchange.setProperty(ConfiguredBookingRoute.CONTENT_TYPE_PROPERTY, httpRequest.getContentType());
	}

	private void validateConfiguration(IntegrationDefinition integration) {

		if (integration.getAuthentication() == null) {
			throw new IllegalStateException("Authentication is not configured");
		}

		AuthenticationConfiguration authentication = integration.getAuthentication();

		if (isBlank(authentication.getUsername()) || isBlank(authentication.getPassword())
				|| isBlank(authentication.getTokenUrl())) {

			throw new IllegalStateException("Authentication configuration is incomplete");
		}

		if (integration.getHttpRequest() == null || isBlank(integration.getHttpRequest().getUrl())) {

			throw new IllegalStateException("Booking endpoint is not configured");
		}

		if (integration.getRequestMapping() == null || integration.getRequestMapping().getMappings() == null
				|| integration.getRequestMapping().getMappings().isEmpty()) {

			throw new IllegalStateException("Request mapping is not configured");
		}
		
		if (integration.getResponseMapping() == null || integration.getResponseMapping().getMappings() == null
				|| integration.getResponseMapping().getMappings().isEmpty()) {

			throw new IllegalStateException("Response mapping is not configured");
		}
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}