package com.integration.builder.service;

import com.integration.builder.model.IntegrationDefinition;
import com.integration.builder.model.IntegrationValidationResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class IntegrationLifecycleService {

	private final IntegrationDefinitionService integrationDefinitionService;

	private final IntegrationValidator integrationValidator;

	public IntegrationValidationResult validate(String integrationId) {

		IntegrationDefinition integration = integrationDefinitionService.getById(integrationId);

		IntegrationValidationResult result = integrationValidator.validate(integration);

		integration.setStatus(result.valid() ? "VALIDATED" : "DRAFT");

		return result;
	}

	public IntegrationValidationResult publish(String integrationId) {

		IntegrationDefinition integration = integrationDefinitionService.getById(integrationId);

		IntegrationValidationResult result = integrationValidator.validate(integration);

		if (result.valid()) {
			integration.setStatus("PUBLISHED");
		} else {
			integration.setStatus("DRAFT");
		}

		return result;
	}
}