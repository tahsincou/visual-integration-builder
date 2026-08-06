package com.integration.builder.service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.integration.builder.model.AuthenticationConfiguration;
import com.integration.builder.model.HttpRequestConfiguration;
import com.integration.builder.model.IntegrationDefinition;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class IntegrationDefinitionService {

	private static final String ECS_INTEGRATION_ID = "ecs";

    private final ObjectMapper objectMapper;

    private final Map<String, IntegrationDefinition> integrations =
            new ConcurrentHashMap<>();

    @PostConstruct
    public void initialize() {
        integrations.putIfAbsent(
                ECS_INTEGRATION_ID,
                createEcsIntegration()
        );
    }

	public IntegrationDefinition getById(String integrationId) {

		IntegrationDefinition integration = integrations.get(integrationId);

		if (integration == null) {
			throw new IllegalArgumentException("Integration not found: " + integrationId);
		}

		return integration;
	}

	
	public void updateWorkflow(String integrationId, String workflowJson) {

		if (workflowJson == null || workflowJson.isBlank()) {
			throw new IllegalArgumentException("Workflow configuration is required");
		}

		try {
			objectMapper.readTree(workflowJson);
		} catch (Exception exception) {
			throw new IllegalArgumentException("Workflow configuration is invalid", exception);
		}

		IntegrationDefinition integration = getById(integrationId);

		integration.setWorkflowJson(workflowJson);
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
		HttpRequestConfiguration httpRequest =
		        new HttpRequestConfiguration();

		httpRequest.setUrl(
		        "https://ldsdapi.vmecst.com/api/Job/A1004"
		);

		httpRequest.setMethod("POST");
		httpRequest.setContentType("application/json");


		IntegrationDefinition integration =
		        IntegrationDefinition.builder()
		                .id(ECS_INTEGRATION_ID)
		                .name("ECS Booking Workflow")
		                .carrierCode("ECS")
		                .status("DRAFT")
		                .workflowJson("")
		                .httpRequest(httpRequest)
		                .build();

		AuthenticationConfiguration authentication = new AuthenticationConfiguration();

		authentication.setType("TOKEN");
		authentication.setTokenUrl("https://ldsdapi.vmecst.com/api/Token/GenerateToken");

		integration.setAuthentication(authentication);

		return integration;
	}
	
	public void updateHttpRequest(
	        String integrationId,
	        HttpRequestConfiguration configuration
	) {

	    validateHttpRequest(configuration);

	    IntegrationDefinition integration =
	            getById(integrationId);

	    integration.setHttpRequest(configuration);
	    integration.setStatus("CONFIGURED");
	}

	private void validateHttpRequest(HttpRequestConfiguration configuration) {

		if (configuration.getUrl() == null || configuration.getUrl().isBlank()) {
			throw new IllegalArgumentException("Booking URL is required");
		}

		if (!configuration.getUrl().startsWith("https://")) {
			throw new IllegalArgumentException("Booking URL must use HTTPS");
		}

		if (configuration.getMethod() == null || configuration.getMethod().isBlank()) {
			throw new IllegalArgumentException("HTTP method is required");
		}

		if (!configuration.getMethod().equals("POST")) {
			throw new IllegalArgumentException("ECS booking currently supports POST only");
		}

		if (configuration.getContentType() == null || configuration.getContentType().isBlank()) {
			throw new IllegalArgumentException("Content type is required");
		}
	}
	
	
	
}