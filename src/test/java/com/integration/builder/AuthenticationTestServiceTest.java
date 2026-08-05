package com.integration.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.integration.builder.model.AuthenticationConfiguration;
import com.integration.builder.route.TokenAuthenticationRoute;
import com.integration.builder.service.AuthenticationTestService;
import com.integration.builder.service.IntegrationDefinitionService;

import org.apache.camel.Exchange;
import org.apache.camel.Message;
import org.apache.camel.Processor;
import org.apache.camel.ProducerTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthenticationTestServiceTest {

    private ProducerTemplate producerTemplate;
    private IntegrationDefinitionService integrationService;
    private AuthenticationTestService authenticationTestService;

    private Exchange exchange;
    private Message message;

    @BeforeEach
    void setUp() {

        producerTemplate = mock(ProducerTemplate.class);
        integrationService = new IntegrationDefinitionService();

        authenticationTestService =
                new AuthenticationTestService(
                        producerTemplate,
                        integrationService
                );

        exchange = mock(Exchange.class);
        message = mock(Message.class);

        when(exchange.getMessage()).thenReturn(message);
        when(exchange.isFailed()).thenReturn(false);
    }

    @Test
    void shouldPassAuthenticationConfigurationToCamel()
            throws Exception {

        saveValidAuthenticationConfiguration();

        when(producerTemplate.request(
                eq("direct:generate-client-credentials-token"),
                any(Processor.class)
        )).thenAnswer(invocation -> {

            Processor processor = invocation.getArgument(1);
            processor.process(exchange);

            return exchange;
        });

        authenticationTestService.test("ecs");

        verify(message).setBody(null);

        verify(exchange).setProperty(
                TokenAuthenticationRoute.CLIENT_ID_PROPERTY,
                "test-client-id"
        );

        verify(exchange).setProperty(
                TokenAuthenticationRoute.CLIENT_SECRET_PROPERTY,
                "test-client-secret"
        );

        verify(exchange).setProperty(
                TokenAuthenticationRoute.TOKEN_URL_PROPERTY,
                "https://example.com/token"
        );
    }

    @Test
    void shouldRejectMissingTokenUrl() {

        AuthenticationConfiguration configuration =
                validConfiguration();

        configuration.setTokenUrl("");

        integrationService.updateAuthentication(
                "ecs",
                configuration
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> authenticationTestService.test("ecs")
                );

        assertEquals(
                "Token URL is required",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectMissingClientId() {

        AuthenticationConfiguration configuration =
                validConfiguration();

        configuration.setUsername("");

        integrationService.updateAuthentication(
                "ecs",
                configuration
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> authenticationTestService.test("ecs")
                );

        assertEquals(
                "Client ID is required",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectMissingClientSecret() {

        AuthenticationConfiguration configuration =
                validConfiguration();

        configuration.setPassword("");

        integrationService.updateAuthentication(
                "ecs",
                configuration
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> authenticationTestService.test("ecs")
                );

        assertEquals(
                "Client secret is required",
                exception.getMessage()
        );
    }

    @Test
    void shouldReportCamelAuthenticationFailure() {

        saveValidAuthenticationConfiguration();

        RuntimeException camelFailure =
                new RuntimeException("ECS returned HTTP 401");

        when(exchange.isFailed()).thenReturn(true);
        when(exchange.getException()).thenReturn(camelFailure);

        when(producerTemplate.request(
                eq("direct:generate-client-credentials-token"),
                any(Processor.class)
        )).thenAnswer(invocation -> {

            Processor processor = invocation.getArgument(1);
            processor.process(exchange);

            return exchange;
        });

        IllegalStateException exception =
                assertThrows(
                        IllegalStateException.class,
                        () -> authenticationTestService.test("ecs")
                );

        assertEquals(
                "Authentication failed",
                exception.getMessage()
        );

        assertEquals(
                camelFailure,
                exception.getCause()
        );
    }

    private void saveValidAuthenticationConfiguration() {

        integrationService.updateAuthentication(
                "ecs",
                validConfiguration()
        );
    }

    private AuthenticationConfiguration validConfiguration() {

        AuthenticationConfiguration configuration =
                new AuthenticationConfiguration();

        configuration.setType("TOKEN");
        configuration.setTokenUrl(
                "https://example.com/token"
        );
        configuration.setUsername("test-client-id");
        configuration.setPassword("test-client-secret");

        return configuration;
    }
}