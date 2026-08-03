package com.integration.builder.route;

import java.util.Map;

import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class TokenAuthenticationRoute extends RouteBuilder {

    public static final String ACCESS_TOKEN_PROPERTY =
            "carrierAccessToken";

    private static final String ORIGINAL_BODY_PROPERTY =
            "originalBodyBeforeAuthentication";

    private final String clientId;
    private final String clientSecret;

    public TokenAuthenticationRoute(
            @Value("${integrations.ecs.client-id}")
            String clientId,

            @Value("${integrations.ecs.client-secret}")
            String clientSecret
    ) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    @Override
    public void configure() {

        configureTokenGenerationRoute();
        configureAuthenticationTestApi();
    }

    private void configureTokenGenerationRoute() {

        from("direct:generate-client-credentials-token")
                .routeId("client-credentials-token-route")

                /*
                 * Preserve the BookingRequest or any other body
                 * that existed before authentication.
                 */
                .process(exchange -> exchange.setProperty(
                        ORIGINAL_BODY_PROPERTY,
                        exchange.getMessage().getBody()
                ))

                /*
                 * Replace the body temporarily with the
                 * ECS token request.
                 */
                .process(exchange -> exchange
                        .getMessage()
                        .setBody(
                                Map.of(
                                        "client_id", clientId,
                                        "client_secret", clientSecret
                                )
                        )
                )

                .marshal()
                .json(JsonLibrary.Jackson)

                .removeHeaders("CamelHttp*")

                .setHeader(
                        Exchange.HTTP_METHOD,
                        constant("POST")
                )

                .setHeader(
                        Exchange.CONTENT_TYPE,
                        constant("application/json")
                )

                .toD(
                        "{{integrations.ecs.token-url}}"
                        + "?throwExceptionOnFailure=true"
                )

                .unmarshal()
                .json(JsonLibrary.Jackson)

                .process(exchange -> {
                    Map<?, ?> response = exchange
                            .getMessage()
                            .getBody(Map.class);

                    Object tokenValue = response.get("token");

                    if (tokenValue == null
                            || tokenValue.toString().isBlank()) {
                        throw new IllegalStateException(
                                "ECS response did not contain a token"
                        );
                    }

                    /*
                     * Keep the token inside the current Exchange.
                     */
                    exchange.setProperty(
                            ACCESS_TOKEN_PROPERTY,
                            tokenValue.toString()
                    );

                    /*
                     * Restore the original message body.
                     */
                    Object originalBody = exchange.getProperty(
                            ORIGINAL_BODY_PROPERTY
                    );

                    exchange.getMessage().setBody(originalBody);

                    exchange.removeProperty(
                            ORIGINAL_BODY_PROPERTY
                    );
                })

                /*
                 * Remove HTTP response headers returned by
                 * the token endpoint.
                 */
                .removeHeaders("CamelHttp*")

                .log(
                        "Client-credentials authentication succeeded"
                );
    }

    private void configureAuthenticationTestApi() {

        from(
                "platform-http:/api/integrations/ecs/auth-test"
                + "?httpMethodRestrict=POST"
        )
                .routeId("ecs-authentication-test-api-route")

                .to("direct:generate-client-credentials-token")

                /*
                 * The internal token route does not expose the token.
                 */
                .setBody(
                        constant(
                                Map.of(
                                        "authenticated", true,
                                        "carrierCode", "ECS",
                                        "message",
                                        "ECS staging authentication succeeded"
                                )
                        )
                )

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