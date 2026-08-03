package com.integration.builder.route;

import java.util.List;

import com.integration.builder.exception.UnsupportedCarrierException;
import com.integration.builder.model.BookingRequest;
import com.integration.builder.model.BookingResponse;
import com.integration.builder.model.IntegrationErrorResponse;
import com.integration.builder.processor.CarrierConfigurationProcessor;
import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.component.bean.validator.BeanValidationException;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;

@Component
public class BookingRoute extends RouteBuilder {

    private final CarrierConfigurationProcessor configurationProcessor;

    public BookingRoute(
            CarrierConfigurationProcessor configurationProcessor
    ) {
        this.configurationProcessor = configurationProcessor;
    }

    @Override
    public void configure() {

        configureValidationErrorHandler();
        configureUnsupportedCarrierErrorHandler();

        configureBookingApiRoute();
        configureBookingExecutionRoute();
    }

    private void configureValidationErrorHandler() {

        onException(BeanValidationException.class)
                .handled(true)

                .process(exchange -> {
                    BeanValidationException exception =
                            exchange.getProperty(
                                    Exchange.EXCEPTION_CAUGHT,
                                    BeanValidationException.class
                            );

                    List<String> details = exception
                            .getConstraintViolations()
                            .stream()
                            .map(violation ->
                                    violation.getPropertyPath()
                                            + ": "
                                            + violation.getMessage()
                            )
                            .sorted()
                            .toList();

                    IntegrationErrorResponse response =
                            new IntegrationErrorResponse(
                                    false,
                                    "INVALID_BOOKING_REQUEST",
                                    "The booking request is invalid",
                                    details
                            );

                    exchange.getMessage().setBody(response);
                })

                .setHeader(
                        Exchange.HTTP_RESPONSE_CODE,
                        constant(400)
                )

                .marshal()
                .json(JsonLibrary.Jackson)

                .setHeader(
                        Exchange.CONTENT_TYPE,
                        constant("application/json")
                );
    }

    private void configureUnsupportedCarrierErrorHandler() {

        onException(UnsupportedCarrierException.class)
                .handled(true)

                .process(exchange -> {
                    UnsupportedCarrierException exception =
                            exchange.getProperty(
                                    Exchange.EXCEPTION_CAUGHT,
                                    UnsupportedCarrierException.class
                            );

                    IntegrationErrorResponse response =
                            new IntegrationErrorResponse(
                                    false,
                                    "UNSUPPORTED_CARRIER",
                                    exception.getMessage(),
                                    List.of()
                            );

                    exchange.getMessage().setBody(response);
                })

                .setHeader(
                        Exchange.HTTP_RESPONSE_CODE,
                        constant(400)
                )

                .marshal()
                .json(JsonLibrary.Jackson)

                .setHeader(
                        Exchange.CONTENT_TYPE,
                        constant("application/json")
                );
    }

    private void configureBookingApiRoute() {

        from("platform-http:/api/bookings?httpMethodRestrict=POST")
                .routeId("booking-api-route")

                .log("Received booking API request")

                .unmarshal()
                .json(JsonLibrary.Jackson, BookingRequest.class)

                .to("direct:execute-booking");
    }

    private void configureBookingExecutionRoute() {

        from("direct:execute-booking")
                .routeId("booking-execution-route")

                // Validate the standard booking request
                .to("bean-validator:bookingRequest")

                // Select CAB9 or ECS configuration
                .process(configurationProcessor)

                .log(
                        "Selected carrier configuration: "
                        + "${exchangeProperty.carrierConfiguration}"
                )

                .log(
                        "Executing booking for carrier: "
                        + "${body.carrierCode}, "
                        + "reference: ${body.reference}"
                )

                .process(exchange -> {
                    BookingRequest request = exchange.getMessage()
                            .getBody(BookingRequest.class);

                    BookingResponse response = new BookingResponse(
                            true,
                            request.carrierCode(),
                            request.reference(),
                            "MOCK-" + request.reference(),
                            "TRACK-" + request.reference(),
                            null,
                            "BOOKED",
                            "Temporary booking response"
                    );

                    exchange.getMessage().setBody(response);
                })

                .setHeader(
                        Exchange.HTTP_RESPONSE_CODE,
                        constant(200)
                )

                .marshal()
                .json(JsonLibrary.Jackson)

                .setHeader(
                        Exchange.CONTENT_TYPE,
                        constant("application/json")
                );
    }
}