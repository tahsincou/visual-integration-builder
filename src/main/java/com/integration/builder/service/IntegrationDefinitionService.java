package com.integration.builder.service;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.integration.builder.model.AuthenticationConfiguration;
import com.integration.builder.model.CreateIntegrationRequest;
import com.integration.builder.model.FieldMapping;
import com.integration.builder.model.HttpRequestConfiguration;
import com.integration.builder.model.IntegrationDefinition;
import com.integration.builder.model.IntegrationEnvironment;
import com.integration.builder.model.IntegrationParameter;
import com.integration.builder.model.IntegrationSettingsForm;
import com.integration.builder.model.MappingTransformation;
import com.integration.builder.model.RequestMappingConfiguration;
import com.integration.builder.model.ResponseMappingConfiguration;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.ModelAttribute;

@Service
@RequiredArgsConstructor
public class IntegrationDefinitionService {

	private static final String ECS_INTEGRATION_ID = "ecs";

    private final ObjectMapper objectMapper;

    private final Map<String, IntegrationDefinition> integrations =
            new LinkedHashMap<>();
   
	@PostConstruct
	public void initialize() {

		IntegrationDefinition ecsIntegration = createEcsIntegration();

		integrations.put(ecsIntegration.getId(), ecsIntegration);
	}
    
    
    public List<IntegrationDefinition> findAll() {
        return new ArrayList<>(integrations.values());
    }

    public IntegrationDefinition findById(String integrationId) {

        IntegrationDefinition integration = integrations.get(integrationId);

        if (integration == null) {
            throw new IllegalArgumentException(
                    "Integration not found: " + integrationId
            );
        }

        return integration;
    }

	public IntegrationDefinition create(CreateIntegrationRequest request) {

		if (request.getName() == null || request.getName().isBlank()) {
			throw new IllegalArgumentException("Integration name is required");
		}

		if (request.getCarrierCode() == null || request.getCarrierCode().isBlank()) {

			throw new IllegalArgumentException("Carrier code is required");
		}

		String carrierCode = request.getCarrierCode().trim().toUpperCase(Locale.ROOT);

		boolean alreadyExists = integrations.values().stream()
				.anyMatch(integration -> carrierCode.equalsIgnoreCase(integration.getCarrierCode()));

		if (alreadyExists) {
			throw new IllegalArgumentException("An integration already exists for carrier " + carrierCode);
		}

		IntegrationDefinition integration = new IntegrationDefinition();

		integration.setId(UUID.randomUUID().toString());
		integration.setName(request.getName().trim());
		integration.setCarrierCode(carrierCode);
		integration.setStatus("DRAFT");

		integration.setAuthentication(new AuthenticationConfiguration());

		integration.setHttpRequest(new HttpRequestConfiguration());

		integration.setRequestMapping(new RequestMappingConfiguration());

		integration.setResponseMapping(new ResponseMappingConfiguration());
		
		integration.setBaseUrls(new LinkedHashMap<>());
		integration.setParameters(new ArrayList<>());
		integration.setApiCalls(new ArrayList<>());
		integration.setWorkflows(new ArrayList<>());

		integrations.put(integration.getId(), integration);

		return integration;
	}
	
	
	public IntegrationSettingsForm getSettingsForm(String integrationId) {

		IntegrationDefinition integration = getById(integrationId);

		IntegrationSettingsForm form = new IntegrationSettingsForm();

		form.setStagingBaseUrl(integration.getBaseUrls().get(IntegrationEnvironment.STAGING));

		form.setProductionBaseUrl(integration.getBaseUrls().get(IntegrationEnvironment.PRODUCTION));

		List<IntegrationParameter> parameters = integration.getParameters().stream()
				.map(parameter -> new IntegrationParameter(parameter.getName(),
						/*
						 * Never send a stored secret back to the browser.
						 */
						parameter.isSecret() ? "" : parameter.getValue(), parameter.isSecret()))
				.toList();

		form.setParameters(new ArrayList<>(parameters));

		return form;
	}
	
	
	public void addParameterRow(IntegrationSettingsForm form) {

		if (form.getParameters() == null) {
			form.setParameters(new ArrayList<>());
		}

		form.getParameters().add(new IntegrationParameter("", "", false));
	}
	
	
	public void removeParameterRow(IntegrationSettingsForm form, int parameterIndex) {

		if (form.getParameters() == null || parameterIndex < 0 || parameterIndex >= form.getParameters().size()) {

			throw new IllegalArgumentException("Invalid parameter row");
		}

		form.getParameters().remove(parameterIndex);
	}

	
	private void validateSettings(IntegrationSettingsForm form) {

		if (form.getStagingBaseUrl() == null || form.getStagingBaseUrl().isBlank()) {

			throw new IllegalArgumentException("Staging base URL is required");
		}

		validateBaseUrl(form.getStagingBaseUrl(), "Staging base URL");

		if (form.getProductionBaseUrl() != null && !form.getProductionBaseUrl().isBlank()) {

			validateBaseUrl(form.getProductionBaseUrl(), "Production base URL");
		}

		if (form.getParameters() == null) {
			form.setParameters(new ArrayList<>());
		}

		for (int index = 0; index < form.getParameters().size(); index++) {

			IntegrationParameter parameter = form.getParameters().get(index);

			if (parameter.getName() == null || parameter.getName().isBlank()) {

				throw new IllegalArgumentException("Parameter name is required at row " + (index + 1));
			}

			String parameterName = parameter.getName().trim();

			if (!parameterName.matches("[A-Za-z][A-Za-z0-9._-]*")) {
				throw new IllegalArgumentException("Invalid parameter name at row " + (index + 1));
			}

			parameter.setName(parameterName);
		}

		long uniqueNames = form.getParameters().stream().map(IntegrationParameter::getName).map(String::toLowerCase)
				.distinct().count();

		if (uniqueNames != form.getParameters().size()) {
			throw new IllegalArgumentException("Parameter names must be unique");
		}
	}
	
	
	
	private void validateBaseUrl(String value, String fieldName) {

		try {
			URI uri = URI.create(value.trim());

			if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {

				throw new IllegalArgumentException(fieldName + " must be a valid HTTPS URL");
			}

		} catch (Exception exception) {
			throw new IllegalArgumentException(fieldName + " must be a valid HTTPS URL");
		}
	}
	
	
	
	public void updateSettings(String integrationId, IntegrationSettingsForm form) {

		validateSettings(form);

		IntegrationDefinition integration = getById(integrationId);

		Map<String, IntegrationParameter> existingByName = integration.getParameters().stream()
				.collect(Collectors.toMap(parameter -> parameter.getName().toLowerCase(Locale.ROOT),
						parameter -> parameter, (first, second) -> first));

		List<IntegrationParameter> updatedParameters = form.getParameters().stream().map(submitted -> {

			String value = submitted.getValue();

			if (submitted.isSecret() && (value == null || value.isBlank())) {

				IntegrationParameter existing = existingByName.get(submitted.getName().toLowerCase(Locale.ROOT));

				if (existing != null && existing.isSecret()) {
					value = existing.getValue();
				}
			}

			return new IntegrationParameter(submitted.getName(), value, submitted.isSecret());
		}).collect(Collectors.toCollection(ArrayList::new));

		integration.getBaseUrls().put(IntegrationEnvironment.STAGING, form.getStagingBaseUrl().trim());

		if (form.getProductionBaseUrl() == null || form.getProductionBaseUrl().isBlank()) {

			integration.getBaseUrls().remove(IntegrationEnvironment.PRODUCTION);

		} else {
			integration.getBaseUrls().put(IntegrationEnvironment.PRODUCTION, form.getProductionBaseUrl().trim());
		}

		integration.setParameters(updatedParameters);

		markAsDraft(integration);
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
		
		markAsDraft(integration);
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
		markAsDraft(integration);
	}

	
	private void markAsDraft(IntegrationDefinition integration) {
		integration.setStatus("DRAFT");
	}
	
	private IntegrationDefinition createEcsIntegration() {

		AuthenticationConfiguration authentication = new AuthenticationConfiguration();

		authentication.setType("TOKEN");
		authentication.setTokenUrl("https://ldsdapi.vmecst.com/api/Token/GenerateToken");

		HttpRequestConfiguration httpRequest = new HttpRequestConfiguration();

		httpRequest.setUrl("https://ldsdapi.vmecst.com/api/Job/A1004");

		httpRequest.setMethod("POST");
		httpRequest.setContentType("application/json");

		RequestMappingConfiguration requestMapping = createEcsRequestMapping();
		ResponseMappingConfiguration responseMapping = createEcsResponseMapping();

		return IntegrationDefinition.builder()
		        .id(ECS_INTEGRATION_ID)
		        .name("ECS Booking Workflow")
		        .carrierCode("ECS")
		        .status("DRAFT")
		        .authentication(authentication)
		        .httpRequest(httpRequest)
		        .requestMapping(requestMapping)
		        .responseMapping(responseMapping)
		        .workflowJson("")
		        .build();
	}
	
	public void updateHttpRequest(
	        String integrationId,
	        HttpRequestConfiguration configuration
	) {

	    validateHttpRequest(configuration);

	    IntegrationDefinition integration =
	            getById(integrationId);

	    integration.setHttpRequest(configuration);
	    markAsDraft(integration);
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

		List<String> supportedMethods = List.of("POST", "PUT", "PATCH");

		if (!supportedMethods.contains(configuration.getMethod().toUpperCase())) {
			throw new IllegalArgumentException("Unsupported HTTP method: " + configuration.getMethod());
		}

		if (configuration.getContentType() == null || configuration.getContentType().isBlank()) {
			throw new IllegalArgumentException("Content type is required");
		}
	}
	
	
	
	private RequestMappingConfiguration createEcsRequestMapping() {

		RequestMappingConfiguration configuration = new RequestMappingConfiguration();

		configuration.setMappings(List.of(mapping("reference", "ref_no", true),
				dateMapping("requestedDeliveryAt", "target_delivery_on", true, "yyyy-MM-dd HH:mm:ss.SSS"),
				mapping("parcel.contentType", "contest_type", false),
				mapping("parcel.declaredValue", "consign_val", false), mapping("departmentName", "dept_name", false),
				mapping("bookedBy", "booked_by", true), mapping("costCentre", "cost_ctr", true),
				mapping("sender.address", "collection_addr", true),
				mapping("sender.postalCode", "collection_postal", true), mapping("sender.name", "send_by", true),
				mapping("sender.eori", "sendor_eori", false), mapping("recipient.address", "delivery_addr", true),
				mapping("recipient.postalCode", "delivery_postal", true), mapping("recipient.name", "send_to", true),
				mapping("notes", "notes", true), mapping("recipient.eori", "receiver_eori", false),
				mapping("parcel.weight", "estimated_weight", true), mapping("parcel.quantity", "total_num_items", true),
				mapping("sender.contactNumber", "send_by_contact_no", true),
				mapping("recipient.contactNumber", "send_to_contact_no", true)));
	
		return configuration;
	}
	
	
	public void updateRequestMapping(
	        String integrationId,
	        RequestMappingConfiguration configuration
	) {

	    validateRequestMapping(configuration);

	    IntegrationDefinition integration =
	            getById(integrationId);

	    integration.setRequestMapping(configuration);
	    
	    markAsDraft(integration);
	}

	
	public void addMappingRow(RequestMappingConfiguration configuration) {

		if (configuration.getMappings() == null) {
			configuration.setMappings(new ArrayList<>());
		}

		configuration.getMappings().add(new FieldMapping("", "", false, "", MappingTransformation.NONE, ""));
	}

	public void removeMappingRow(RequestMappingConfiguration configuration, int mappingIndex) {

		if (configuration.getMappings() == null || configuration.getMappings().isEmpty()) {

			throw new IllegalArgumentException("No mapping row is available");
		}

		if (mappingIndex < 0 || mappingIndex >= configuration.getMappings().size()) {

			throw new IllegalArgumentException("Invalid mapping row");
		}

		if (configuration.getMappings().size() == 1) {
			throw new IllegalArgumentException("At least one mapping row is required");
		}

		configuration.getMappings().remove(mappingIndex);
	}
	private void validateRequestMapping(RequestMappingConfiguration configuration) {

		if (configuration == null || configuration.getMappings() == null || configuration.getMappings().isEmpty()) {

			throw new IllegalArgumentException("At least one request mapping is required");
		}

		for (int index = 0; index < configuration.getMappings().size(); index++) {

			FieldMapping mapping = configuration.getMappings().get(index);

			int rowNumber = index + 1;

			boolean sourceMissing = mapping.getSourceField() == null || mapping.getSourceField().isBlank();

			boolean defaultMissing = mapping.getDefaultValue() == null || mapping.getDefaultValue().isBlank();

			if (sourceMissing && defaultMissing) {
				throw new IllegalArgumentException("Source field or default value is required at row " + rowNumber);
			}

			if (mapping.getTargetField() == null || mapping.getTargetField().isBlank()) {

				throw new IllegalArgumentException("Target field is required at row " + rowNumber);
			}
			
			if (mapping.getTransformation() == null) {
				mapping.setTransformation(MappingTransformation.NONE);
			}

			if (mapping.getTransformation() == MappingTransformation.DATE_FORMAT) {

				if (mapping.getFormatPattern() == null || mapping.getFormatPattern().isBlank()) {

					throw new IllegalArgumentException("Date format pattern is required at row " + rowNumber);
				}
			}
		}
		
		

		long uniqueTargetFields = configuration.getMappings().stream().map(FieldMapping::getTargetField)
				.map(String::trim).map(String::toLowerCase).distinct().count();

		if (uniqueTargetFields != configuration.getMappings().size()) {

			throw new IllegalArgumentException("Target fields must be unique");
		}
	}
	
	
	private ResponseMappingConfiguration createEcsResponseMapping() {

		ResponseMappingConfiguration configuration = new ResponseMappingConfiguration();

		configuration.setMappings(List.of(responseMapping("ref_no", "reference", true),
				responseMapping("job_no", "carrierBookingReference", true),
				responseMapping("job_no", "trackingNumber", false),
				responseMapping("DocImageVal", "labelBase64", false),
				responseMapping("Message.0.desc", "message", false)));

		return configuration;
	}

	
	private FieldMapping responseMapping(String courierField, String canonicalField, boolean required) {

		return new FieldMapping(courierField, canonicalField, required, "", MappingTransformation.NONE, "");
	}
	
	
	public void updateResponseMapping(String integrationId, ResponseMappingConfiguration configuration) {

		validateResponseMapping(configuration);

		IntegrationDefinition integration = getById(integrationId);

		integration.setResponseMapping(configuration);
		
		markAsDraft(integration);
	}

	public void addResponseMappingRow(ResponseMappingConfiguration configuration) {

		if (configuration.getMappings() == null) {
			configuration.setMappings(new ArrayList<>());
		}

		configuration.getMappings().add(new FieldMapping("", "", false, "", MappingTransformation.NONE, ""));
	}

	public void removeResponseMappingRow(ResponseMappingConfiguration configuration, int mappingIndex) {

		if (configuration.getMappings() == null || configuration.getMappings().isEmpty()) {

			throw new IllegalArgumentException("No response mapping is available");
		}

		if (mappingIndex < 0 || mappingIndex >= configuration.getMappings().size()) {

			throw new IllegalArgumentException("Invalid response mapping row");
		}

		if (configuration.getMappings().size() == 1) {
			throw new IllegalArgumentException("At least one response mapping is required");
		}

		configuration.getMappings().remove(mappingIndex);
	}
	
	
	private FieldMapping mapping(
	        String sourceField,
	        String targetField,
	        boolean required
	) {
	    return new FieldMapping(
	            sourceField,
	            targetField,
	            required,
	            "",
	            MappingTransformation.NONE,
	            ""
	    );
	}
	
	
	private FieldMapping dateMapping(String sourceField, String targetField, boolean required, String formatPattern) {
		return new FieldMapping(sourceField, targetField, required, "", MappingTransformation.DATE_FORMAT,
				formatPattern);
	}

	private void validateResponseMapping(ResponseMappingConfiguration configuration) {

		if (configuration == null || configuration.getMappings() == null || configuration.getMappings().isEmpty()) {

			throw new IllegalArgumentException("At least one response mapping is required");
		}

		for (int index = 0; index < configuration.getMappings().size(); index++) {

			FieldMapping mapping = configuration.getMappings().get(index);

			int rowNumber = index + 1;

			boolean sourceMissing = mapping.getSourceField() == null || mapping.getSourceField().isBlank();

			boolean defaultMissing = mapping.getDefaultValue() == null || mapping.getDefaultValue().isBlank();

			if (sourceMissing && defaultMissing) {
				throw new IllegalArgumentException("Courier field or default value is required at row " + rowNumber);
			}

			if (mapping.getTargetField() == null || mapping.getTargetField().isBlank()) {

				throw new IllegalArgumentException("Canonical field is required at row " + rowNumber);
			}

			if (mapping.getTransformation() == null) {
				mapping.setTransformation(MappingTransformation.NONE);
			}

			if (mapping.getTransformation() == MappingTransformation.DATE_FORMAT
					&& (mapping.getFormatPattern() == null || mapping.getFormatPattern().isBlank())) {

				throw new IllegalArgumentException("Date format pattern is required at row " + rowNumber);
			}
		}

		long uniqueTargets = configuration.getMappings().stream().map(FieldMapping::getTargetField).map(String::trim)
				.map(String::toLowerCase).distinct().count();

		if (uniqueTargets != configuration.getMappings().size()) {

			throw new IllegalArgumentException("Canonical response fields must be unique");
		}
	}
	
}