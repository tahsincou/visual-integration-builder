package com.integration.builder.route;

import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class BookingRoute extends RouteBuilder {

	@Override
	public void configure() {

		from("platform-http:/api/bookings?httpMethodRestrict=POST").routeId("booking-api-route")

				.log("Received booking request: ${body}")

				.setHeader(Exchange.CONTENT_TYPE, constant("application/json"))

				.setHeader(Exchange.HTTP_RESPONSE_CODE, constant(200))

				.setBody(constant("""
						{
						  "successful": true,
						  "carrierCode": "MOCK",
						  "carrierBookingReference": "MOCK-BOOKING-001",
						  "trackingNumber": "MOCK-TRACKING-001",
						  "status": "BOOKED"
						}
						"""));
	}
}