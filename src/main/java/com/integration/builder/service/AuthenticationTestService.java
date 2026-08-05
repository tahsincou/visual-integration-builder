package com.integration.builder.service;

import com.integration.builder.model.AuthenticationConfiguration;
import com.integration.builder.model.IntegrationDefinition;
import com.integration.builder.route.TokenAuthenticationRoute;

import org.apache.camel.Exchange;
import org.apache.camel.ProducerTemplate;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationTestService {

    private final ProducerTemplate producerTemplate;
    private final IntegrationDefinitionService integrationService;

    public AuthenticationTestService(
            ProducerTemplate producerTemplate,
            IntegrationDefinitionService integrationService
    ) {
        this.producerTemplate = producerTemplate;
        this.integrationService = integrationService;
    }

    public void test(String integrationId) {

        IntegrationDefinition integration =
                integrationService.getById(integrationId);

        AuthenticationConfiguration authentication =
                integration.getAuthentication();

        validate(authentication);

        Exchange result = producerTemplate.request(
                "direct:generate-client-credentials-token",
                exchange -> {
                    exchange.getMessage().setBody(null);

                    exchange.setProperty(
                            TokenAuthenticationRoute.CLIENT_ID_PROPERTY,
                            authentication.getUsername()
                    );

                    exchange.setProperty(
                            TokenAuthenticationRoute.CLIENT_SECRET_PROPERTY,
                            authentication.getPassword()
                    );

                    exchange.setProperty(
                            TokenAuthenticationRoute.TOKEN_URL_PROPERTY,
                            authentication.getTokenUrl()
                    );
                }
        );

        if (result.isFailed()) {
            throw new IllegalStateException(
                    "Authentication failed",
                    result.getException()
            );
        }
    }

    private void validate(
            AuthenticationConfiguration authentication
    ) {

        if (authentication.getTokenUrl() == null
                || authentication.getTokenUrl().isBlank()) {
            throw new IllegalArgumentException(
                    "Token URL is required"
            );
        }

        if (authentication.getUsername() == null
                || authentication.getUsername().isBlank()) {
            throw new IllegalArgumentException(
                    "Client ID is required"
            );
        }

        if (authentication.getPassword() == null
                || authentication.getPassword().isBlank()) {
            throw new IllegalArgumentException(
                    "Client secret is required"
            );
        }
    }
}