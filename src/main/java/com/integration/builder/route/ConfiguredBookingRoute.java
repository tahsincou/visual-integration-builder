package com.integration.builder.route;

import com.integration.builder.processor.ConfiguredRequestMappingProcessor;
import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;

@Component
public class ConfiguredBookingRoute extends RouteBuilder {

	public static final String BOOKING_URL_PROPERTY = "configuredBookingUrl";

	public static final String HTTP_METHOD_PROPERTY = "configuredHttpMethod";

	public static final String CONTENT_TYPE_PROPERTY = "configuredContentType";

	private final ConfiguredRequestMappingProcessor mappingProcessor;

	public ConfiguredBookingRoute(ConfiguredRequestMappingProcessor mappingProcessor) {
		this.mappingProcessor = mappingProcessor;
	}

	@Override
	public void configure() {

		from("direct:execute-configured-booking").routeId("configured-booking-route")

				/*
				 * Validate our canonical booking model.
				 */
				.to("bean-validator:configuredBookingRequest")

				/*
				 * Generate a token. The token route restores the original BookingRequest
				 * afterward.
				 */
				.to("direct:generate-client-credentials-token")

				/*
				 * Convert BookingRequest into courier fields.
				 */
				.process(mappingProcessor)

				.marshal().json(JsonLibrary.Jackson)

				.removeHeaders("CamelHttp*")

				.setHeader(Exchange.HTTP_METHOD, exchangeProperty(HTTP_METHOD_PROPERTY))

				.setHeader(Exchange.CONTENT_TYPE, exchangeProperty(CONTENT_TYPE_PROPERTY))

				.setHeader("Authorization",
						simple("Bearer ${exchangeProperty." + TokenAuthenticationRoute.ACCESS_TOKEN_PROPERTY + "}"))

				/*
				 * Call the URL configured through the builder.
				 */
				.toD("${exchangeProperty." + BOOKING_URL_PROPERTY + "}?throwExceptionOnFailure=true")

				.convertBodyTo(String.class)

				.removeHeaders("CamelHttp*")

				.log("Configured booking request completed " + "for integration "
						+ "${exchangeProperty.integrationDefinition.id}");
	}
}