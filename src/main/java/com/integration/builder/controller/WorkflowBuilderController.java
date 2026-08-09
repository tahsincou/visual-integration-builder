package com.integration.builder.controller;

import java.util.List;

import com.integration.builder.model.AuthenticationConfiguration;
import com.integration.builder.model.BookingExecutionResult;
import com.integration.builder.model.BuilderComponent;
import com.integration.builder.model.CreateIntegrationRequest;
import com.integration.builder.model.FieldMapping;
import com.integration.builder.model.HttpRequestConfiguration;
import com.integration.builder.model.IntegrationDefinition;
import com.integration.builder.model.IntegrationSettingsForm;
import com.integration.builder.model.IntegrationValidationResult;
import com.integration.builder.model.MappingTransformation;
import com.integration.builder.model.RequestMappingConfiguration;
import com.integration.builder.model.ResponseMappingConfiguration;
import com.integration.builder.service.AuthenticationTestService;
import com.integration.builder.service.ConfiguredBookingService;
import com.integration.builder.service.IntegrationDefinitionService;
import com.integration.builder.service.IntegrationLifecycleService;
import com.integration.builder.service.RequestMappingPreviewService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class WorkflowBuilderController {

	private final IntegrationDefinitionService integrationService;
	private final AuthenticationTestService authenticationTestService;
	private final RequestMappingPreviewService requestMappingPreviewService;
	private final ConfiguredBookingService configuredBookingService;
	private final IntegrationLifecycleService integrationLifecycleService;
	
	@ModelAttribute("mappingTransformations")
	public MappingTransformation[] populateMappingTransformations() {
		return MappingTransformation.values();
	}
	
	@ModelAttribute("sampleBookingJson")
	public String sampleBookingJson() {

		return """
				{
				  "carrierCode": "ECS",
				  "reference": "POC10002",
				  "requestedDeliveryAt": "2026-08-10T15:30:00",
				  "departmentName": "Development",
				  "bookedBy": "Akash",
				  "costCentre": "POC",
				  "sender": {
				    "name": "Demo Sender",
				    "address": "Singapore city",
				    "postalCode": "018955",
				    "contactNumber": "83647500",
				    "eori": "0123456789"
				  },
				  "recipient": {
				    "name": "Roger",
				    "address": "Singapore",
				    "postalCode": "018958",
				    "contactNumber": "69874255",
				    "eori": "9876543210"
				  },
				  "notes": "Visual integration builder test",
				  "parcel": {
				    "weight": 1.2,
				    "quantity": 1,
				    "contentType": "Non Documents"
				  }
				}
				""";
	}

	@GetMapping("/builder")
	public String showBuilder(@RequestParam(required = false) String integrationId, Model model) {

		List<IntegrationDefinition> integrations = integrationService.findAll();

		IntegrationDefinition selectedIntegration = null;

		if (!integrations.isEmpty()) {
			selectedIntegration = integrationId == null ? integrations.getFirst()
					: integrationService.findById(integrationId);
		}

		model.addAttribute("integrations", integrations);
		model.addAttribute("createIntegrationRequest", new CreateIntegrationRequest());

		if (selectedIntegration != null) {

			model.addAttribute("selectedIntegration", selectedIntegration);

			// Keep this temporarily because the existing template
			// still uses ${integration}.
			model.addAttribute("integration", selectedIntegration);

			model.addAttribute("authenticationConfiguration", selectedIntegration.getAuthentication());

			model.addAttribute("httpRequestConfiguration", selectedIntegration.getHttpRequest());

			model.addAttribute("requestMappingConfiguration",
					copyRequestMapping(selectedIntegration.getRequestMapping()));

			model.addAttribute("responseMappingConfiguration",
					copyResponseMapping(selectedIntegration.getResponseMapping()));
			
			model.addAttribute("integrationSettings", integrationService.getSettingsForm(selectedIntegration.getId()));
		}

		model.addAttribute("components", List.of(
				new BuilderComponent("authentication", "Authentication", "Configure courier authentication",
						"bi-shield-lock"),
				new BuilderComponent("request-mapping", "Request Mapping", "Map canonical fields to courier fields",
						"bi-arrow-left-right"),
				new BuilderComponent("http-request", "HTTP Request", "Configure the courier API endpoint", "bi-globe"),
				new BuilderComponent("response-mapping", "Response Mapping", "Map courier response fields",
						"bi-braces"),
				new BuilderComponent("output", "Output", "Return the canonical booking response",
						"bi-box-arrow-right")));

		return "workflow-builder";
	}

	
	@PostMapping("/builder/settings")
	public String saveIntegrationSettings(@RequestParam String integrationId,
			@ModelAttribute IntegrationSettingsForm integrationSettings, RedirectAttributes redirectAttributes) {

		try {
			integrationService.updateSettings(integrationId, integrationSettings);

			redirectAttributes.addFlashAttribute("successMessage", "Integration settings saved");

		} catch (IllegalArgumentException exception) {
			redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
		}

		return "redirect:/builder?integrationId=" + integrationId;
	}
	
	@PostMapping("/builder/settings/parameters/add")
	public String addIntegrationParameter(@RequestParam String integrationId,
			@ModelAttribute IntegrationSettingsForm integrationSettings,
			Model model) {

		integrationService.addParameterRow(integrationSettings);

		model.addAttribute("integrationSettings", integrationSettings);

		model.addAttribute("selectedIntegration", integrationService.getById(integrationId));

		return "fragments/integration-settings :: panel";
	}

	@PostMapping("/builder/settings/parameters/remove")
	public String removeIntegrationParameter(@RequestParam String integrationId, @RequestParam int parameterIndex,
			@ModelAttribute IntegrationSettingsForm integrationSettings, Model model) {

		try {
			integrationService.removeParameterRow(integrationSettings, parameterIndex);

		} catch (IllegalArgumentException exception) {
			model.addAttribute("settingsErrorMessage", exception.getMessage());
		}

		model.addAttribute("integrationSettings", integrationSettings);

		model.addAttribute("selectedIntegration", integrationService.getById(integrationId));

		return "fragments/integration-settings :: panel";
	}
	
	
	
	
	@PostMapping("/builder/integrations")
	public String createIntegration(@ModelAttribute CreateIntegrationRequest request,
			RedirectAttributes redirectAttributes) {

		try {
			IntegrationDefinition integration = integrationService.create(request);

			redirectAttributes.addFlashAttribute("successMessage", "Integration created successfully");

			return "redirect:/builder?integrationId=" + integration.getId();

		} catch (IllegalArgumentException exception) {

			redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());

			return "redirect:/builder";
		}
	}
	
	@PostMapping("/builder/request-mapping")
	public String saveRequestMapping(
	        @RequestParam String integrationId,
	        @ModelAttribute RequestMappingConfiguration configuration,
	        RedirectAttributes redirectAttributes
	) {

	    try {
	        integrationService.updateRequestMapping(
	                integrationId,
	                configuration
	        );

	        redirectAttributes.addFlashAttribute(
	                "successMessage",
	                "Request mappings saved"
	        );

	    } catch (IllegalArgumentException exception) {
	        redirectAttributes.addFlashAttribute(
	                "errorMessage",
	                exception.getMessage()
	        );
	    }

	    return "redirect:/builder?integrationId=" + integrationId;
	}
	
	@PostMapping("/builder/authentication")
	public String saveAuthentication(@RequestParam String integrationId,
			@ModelAttribute AuthenticationConfiguration configuration, RedirectAttributes redirectAttributes) {

		integrationService.updateAuthentication(integrationId, configuration);

		redirectAttributes.addFlashAttribute("successMessage", "Authentication configuration saved");

		return "redirect:/builder?integrationId=" + integrationId;
	}
	
	@PostMapping("/builder/authentication/test")
	public String testAuthentication(@RequestParam String integrationId,
			@ModelAttribute AuthenticationConfiguration authenticationConfiguration,
			RedirectAttributes redirectAttributes) {

		try {
			/*
			 * First store the values entered on the visual screen.
			 */
			integrationService.updateAuthentication(integrationId, authenticationConfiguration);

			/*
			 * Then test that server-side configuration through Camel.
			 */
			authenticationTestService.test(integrationId);

			redirectAttributes.addFlashAttribute("successMessage", "Authentication succeeded");

		} catch (Exception exception) {

			redirectAttributes.addFlashAttribute("errorMessage", readableMessage(exception));
		}

		return "redirect:/builder?integrationId=" + integrationId;
	}
	
	@PostMapping("/builder/workflow")
	public String saveWorkflow(@RequestParam String integrationId, @RequestParam String workflowJson, RedirectAttributes redirectAttributes) {

		try {
			integrationService.updateWorkflow(integrationId, workflowJson);

			redirectAttributes.addFlashAttribute("successMessage", "Workflow saved successfully");

		} catch (IllegalArgumentException exception) {

			redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
		}

		return "redirect:/builder?integrationId=" + integrationId;
	}
	
	
	@PostMapping("/builder/request-mapping/rows/add")
	public String addRequestMappingRow(@RequestParam String integrationId,
			@ModelAttribute RequestMappingConfiguration configuration,
			@RequestParam(required = false, defaultValue = "") String bookingJson, Model model) {

		integrationService.addMappingRow(configuration);

		model.addAttribute("requestMappingConfiguration", configuration);

		model.addAttribute("selectedIntegration", integrationService.getById(integrationId));

		model.addAttribute("requestMappingPanelVisible", true);

		model.addAttribute("bookingJson", bookingJson);

		return "fragments/request-mapping :: panel";
	}
	
	
	@PostMapping("/builder/request-mapping/rows/remove")
	public String removeRequestMappingRow(@RequestParam String integrationId,
			@ModelAttribute RequestMappingConfiguration configuration,
			@RequestParam(required = false, defaultValue = "") String bookingJson, @RequestParam int mappingIndex,
			Model model) {

		try {
			integrationService.removeMappingRow(configuration, mappingIndex);

		} catch (IllegalArgumentException exception) {
			model.addAttribute("mappingErrorMessage", exception.getMessage());
		}

		model.addAttribute("requestMappingConfiguration", configuration);

		model.addAttribute("selectedIntegration", integrationService.getById(integrationId));

		model.addAttribute("requestMappingPanelVisible", true);

		model.addAttribute("bookingJson", bookingJson);

		return "fragments/request-mapping :: panel";
	}
	
	@PostMapping("/builder/http-request")
	public String saveHttpRequest(@RequestParam String integrationId, @ModelAttribute HttpRequestConfiguration httpRequestConfiguration,
			RedirectAttributes redirectAttributes) {

		try {
			integrationService.updateHttpRequest(integrationId, httpRequestConfiguration);

			redirectAttributes.addFlashAttribute("successMessage", "Booking endpoint saved");

		} catch (IllegalArgumentException exception) {

			redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());

			redirectAttributes.addFlashAttribute("httpRequestConfiguration", httpRequestConfiguration);
		}

		return "redirect:/builder?integrationId=" + integrationId;
	}
	
	@PostMapping("/builder/request-mapping/preview")
	public String previewRequestMapping(@ModelAttribute RequestMappingConfiguration requestMappingConfiguration,

			@RequestParam String bookingJson,

			Model model) {

		try {
			String previewJson = requestMappingPreviewService.preview(bookingJson, requestMappingConfiguration);

			model.addAttribute("previewJson", previewJson);

		} catch (Exception exception) {

			model.addAttribute("previewErrorMessage", exception.getMessage());
		}

		return "fragments/request-preview :: result";
	}
	
	@PostMapping("/builder/booking/test")
	public String testConfiguredBooking(@RequestParam String integrationId,@RequestParam String bookingJson, Model model) {

		try {
			BookingExecutionResult result =
			        configuredBookingService.execute(
			        		integrationId,
			                bookingJson
			        );

			model.addAttribute(
			        "rawCarrierResponse",
			        result.rawCarrierResponse()
			);

			model.addAttribute(
			        "canonicalBookingResponse",
			        result.bookingResponse()
			);

		} catch (Exception exception) {

			model.addAttribute("bookingErrorMessage", readableBookingError(exception));
		}

		return "fragments/booking-execution-result :: result";
	}
	
	
	@PostMapping("/builder/response-mapping")
	public String saveResponseMapping(@RequestParam String integrationId,@ModelAttribute ResponseMappingConfiguration responseMappingConfiguration,
			RedirectAttributes redirectAttributes) {

		try {
			integrationService.updateResponseMapping(integrationId, responseMappingConfiguration);

			redirectAttributes.addFlashAttribute("successMessage", "Response mappings saved");

		} catch (IllegalArgumentException exception) {

			redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());

			redirectAttributes.addFlashAttribute("responseMappingConfiguration", responseMappingConfiguration);
		}

		redirectAttributes.addFlashAttribute("selectedConfigurationPanel", "response-mapping");

		
		return "redirect:/builder?integrationId=" + integrationId;
	}
	
	
	
	@PostMapping("/builder/response-mapping/rows/add")
	public String addResponseMappingRow(@RequestParam String integrationId,
			@ModelAttribute ResponseMappingConfiguration configuration, Model model) {

		integrationService.addResponseMappingRow(configuration);

		model.addAttribute("responseMappingConfiguration", configuration);

		model.addAttribute("selectedIntegration", integrationService.getById(integrationId));

		model.addAttribute("responseMappingPanelVisible", true);

		return "fragments/response-mapping :: panel";
	}

	@PostMapping("/builder/response-mapping/rows/remove")
	public String removeResponseMappingRow(@RequestParam String integrationId,
			@ModelAttribute ResponseMappingConfiguration configuration, @RequestParam int mappingIndex, Model model) {

		try {
			integrationService.removeResponseMappingRow(configuration, mappingIndex);

		} catch (IllegalArgumentException exception) {
			model.addAttribute("responseMappingErrorMessage", exception.getMessage());
		}

		model.addAttribute("responseMappingConfiguration", configuration);

		model.addAttribute("selectedIntegration", integrationService.getById(integrationId));

		model.addAttribute("responseMappingPanelVisible", true);

		return "fragments/response-mapping :: panel";
	}
	
	
	@PostMapping("/builder/integration/validate")
	public String validateIntegration(Model model, @RequestParam String integrationId) {

		IntegrationValidationResult result = integrationLifecycleService.validate(integrationId);

		IntegrationDefinition integration = integrationService.getById(integrationId);

		model.addAttribute("validationResult", result);

		model.addAttribute("integration", integration);

		model.addAttribute("published", false);

		return "fragments/integration-validation-result :: result";
	}
	
	
	@PostMapping("/builder/integration/publish")
	public String publishIntegration(Model model, @RequestParam String integrationId) {

		IntegrationValidationResult result = integrationLifecycleService.publish(integrationId);

		IntegrationDefinition integration = integrationService.getById(integrationId);

		model.addAttribute("validationResult", result);

		model.addAttribute("integration", integration);

		model.addAttribute("published", result.valid());

		return "fragments/integration-validation-result :: result";
	}
	
	private String readableBookingError(Exception exception) {

	    Throwable cause = rootCause(exception);

	    String message = cause.getMessage();

	    return message == null || message.isBlank()
	            ? "Staging booking failed"
	            : "Staging booking failed: " + message;
	}

	private String readableMessage(Exception exception) {

		Throwable cause = rootCause(exception);

		return "Authentication failed: " + cause.getMessage();
	}

	private Throwable rootCause(Throwable throwable) {

		Throwable cause = throwable;

		while (cause.getCause() != null) {
			cause = cause.getCause();
		}

		return cause;
	}

	
	private RequestMappingConfiguration copyRequestMapping(RequestMappingConfiguration saved) {

		RequestMappingConfiguration form = new RequestMappingConfiguration();

		List<FieldMapping> mappings = saved.getMappings().stream()
				.map(mapping -> new FieldMapping(
				        mapping.getSourceField(),
				        mapping.getTargetField(),
				        mapping.isRequired(),
				        mapping.getDefaultValue(),
				        mapping.getTransformation(),
				        mapping.getFormatPattern()
				))
				.toList();

		form.setMappings(mappings);

		return form;
	}
	
	private ResponseMappingConfiguration copyResponseMapping(ResponseMappingConfiguration saved) {

		ResponseMappingConfiguration form = new ResponseMappingConfiguration();

		List<FieldMapping> mappings = saved.getMappings().stream()
				.map(mapping -> new FieldMapping(mapping.getSourceField(), mapping.getTargetField(),
						mapping.isRequired(), mapping.getDefaultValue(), mapping.getTransformation(),
						mapping.getFormatPattern()))
				.toList();

		form.setMappings(mappings);

		return form;
	}
}