package com.integration.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.integration.builder.model.AuthenticationConfiguration;
import com.integration.builder.model.IntegrationDefinition;
import com.integration.builder.service.IntegrationDefinitionService;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;


class IntegrationDefinitionServiceTest {

    private  IntegrationDefinitionService service;

    @BeforeEach
    void setUp() {

        service = new IntegrationDefinitionService(
                new ObjectMapper()
        );

        service.initialize();
    }

    @Test
    void shouldLoadEcsIntegration() {

        IntegrationDefinition integration =
                service.getById("ecs");

        assertNotNull(integration);
        assertEquals("ecs", integration.getId());
        assertEquals("ECS", integration.getCarrierCode());
        assertEquals("ECS Booking Workflow", integration.getName());
        assertEquals("DRAFT", integration.getStatus());
    }

    @Test
    void shouldContainDefaultEcsTokenUrl() {

        IntegrationDefinition integration =
                service.getById("ecs");

        AuthenticationConfiguration authentication =
                integration.getAuthentication();

        assertNotNull(authentication);

        assertEquals(
                "TOKEN",
                authentication.getType()
        );

        assertEquals(
                "https://ldsdapi.vmecst.com/api/Token/GenerateToken",
                authentication.getTokenUrl()
        );
    }

    @Test
    void shouldUpdateAuthenticationConfiguration() {

        AuthenticationConfiguration submitted =
                new AuthenticationConfiguration();

        submitted.setType("TOKEN");
        submitted.setTokenUrl("https://example.com/token");
        submitted.setUsername("client-id");
        submitted.setPassword("client-secret");

        service.updateAuthentication("ecs", submitted);

        IntegrationDefinition integration =
                service.getById("ecs");

        AuthenticationConfiguration saved =
                integration.getAuthentication();

        assertEquals("CONFIGURED", integration.getStatus());
        assertEquals("TOKEN", saved.getType());
        assertEquals(
                "https://example.com/token",
                saved.getTokenUrl()
        );
        assertEquals("client-id", saved.getUsername());
        assertEquals("client-secret", saved.getPassword());
    }

    @Test
    void shouldRetainExistingSecretWhenSubmittedSecretIsBlank() {

        AuthenticationConfiguration initial =
                new AuthenticationConfiguration();

        initial.setType("TOKEN");
        initial.setTokenUrl("https://example.com/token");
        initial.setUsername("client-id");
        initial.setPassword("existing-secret");

        service.updateAuthentication("ecs", initial);

        AuthenticationConfiguration update =
                new AuthenticationConfiguration();

        update.setType("TOKEN");
        update.setTokenUrl("https://example.com/new-token");
        update.setUsername("updated-client-id");
        update.setPassword("");

        service.updateAuthentication("ecs", update);

        AuthenticationConfiguration saved =
                service.getById("ecs").getAuthentication();

        assertEquals(
                "https://example.com/new-token",
                saved.getTokenUrl()
        );

        assertEquals(
                "updated-client-id",
                saved.getUsername()
        );

        assertEquals(
                "existing-secret",
                saved.getPassword()
        );
    }

    @Test
    void shouldRejectUnknownIntegration() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.getById("unknown")
                );

        assertEquals(
                "Integration not found: unknown",
                exception.getMessage()
        );
    }
}