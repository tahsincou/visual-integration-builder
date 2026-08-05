package com.integration.builder.service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.integration.builder.model.AuthenticationConfiguration;
import com.integration.builder.model.IntegrationDefinition;
import org.springframework.stereotype.Service;

@Service
public class IntegrationDefinitionService {

	private static final String ECS_INTEGRATION_ID = "ecs";

	private final Map<String, IntegrationDefinition> integrations = new ConcurrentHashMap<>();

	public IntegrationDefinitionService() {
		integrations.put(ECS_INTEGRATION_ID, createEcsIntegration());
	}

	public IntegrationDefinition getById(String integrationId) {

		IntegrationDefinition integration = integrations.get(integrationId);

		if (integration == null) {
			throw new IllegalArgumentException("Integration not found: " + integrationId);
		}

		return integration;
	}

	public void updateAuthentication(String integrationId, AuthenticationConfiguration submittedConfiguration) {

		IntegrationDefinition integration = getById(integrationId);

		AuthenticationConfiguration existingConfiguration = integration.getAuthentication();

		/*
		 * Do not remove the existing password when the user leaves the password field
		 * empty.
		 */
		if (submittedConfiguration.getPassword() == null || submittedConfiguration.getPassword().isBlank()) {

			submittedConfiguration.setPassword(existingConfiguration.getPassword());
		}

		integration.setAuthentication(submittedConfiguration);
		integration.setStatus("CONFIGURED");
	}

	private IntegrationDefinition createEcsIntegration() {

		IntegrationDefinition integration = new IntegrationDefinition(ECS_INTEGRATION_ID, "ECS Booking Workflow", "ECS",
				"DRAFT");

		AuthenticationConfiguration authentication = new AuthenticationConfiguration();

		authentication.setType("TOKEN");
		authentication.setTokenUrl("https://ldsdapi.vmecst.com/api/Token/GenerateToken");

		integration.setAuthentication(authentication);

		return integration;
	}
}