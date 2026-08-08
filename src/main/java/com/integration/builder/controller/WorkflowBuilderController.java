package com.integration.builder.controller;

import java.util.List;

import com.integration.builder.model.AuthenticationConfiguration;
import com.integration.builder.model.BookingExecutionResult;
import com.integration.builder.model.BuilderComponent;
import com.integration.builder.model.FieldMapping;
import com.integration.builder.model.HttpRequestConfiguration;
import com.integration.builder.model.IntegrationDefinition;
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

	private static final String ECS_INTEGRATION_ID = "ecs";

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
	public String showBuilder(Model model) {

		IntegrationDefinition integration = integrationService.getById(ECS_INTEGRATION_ID);

		model.addAttribute("integration", integration);

		if (!model.containsAttribute("authenticationConfiguration")) {

			AuthenticationConfiguration saved = integration.getAuthentication();

			AuthenticationConfiguration form = new AuthenticationConfiguration();

			form.setType(saved.getType());
			form.setTokenUrl(saved.getTokenUrl());
			form.setUsername(saved.getUsername());

			/*
			 * Never send the saved password back to the browser.
			 */
			form.setPassword("");

			model.addAttribute("authenticationConfiguration", form);
		}

		model.addAttribute("components", List.of(
				new BuilderComponent("authentication", "Authentication", "Configure courier authentication",
						"bi-shield-lock"),
				new BuilderComponent("request-mapping", "Request Mapping", "Map booking fields to courier fields",
						"bi-arrow-left-right"),
				new BuilderComponent("http-request", "HTTP Request", "Configure the courier API endpoint", "bi-globe"),
				new BuilderComponent("response-mapping", "Response Mapping", "Map the courier response",
						"bi-arrow-return-left"),
				new BuilderComponent("output", "Output", "Return the booking result", "bi-box-arrow-right")));

		
		if (!model.containsAttribute("httpRequestConfiguration")) {

			HttpRequestConfiguration saved = integration.getHttpRequest();

			HttpRequestConfiguration form = new HttpRequestConfiguration();

			form.setUrl(saved.getUrl());
			form.setMethod(saved.getMethod());
			form.setContentType(saved.getContentType());

			model.addAttribute("httpRequestConfiguration", form);
		}
		
		if (!model.containsAttribute("requestMappingConfiguration")) {

			RequestMappingConfiguration form = copyRequestMapping(integration.getRequestMapping());

			model.addAttribute("requestMappingConfiguration", form);
		}
		
		if (!model.containsAttribute("responseMappingConfiguration")) {

			ResponseMappingConfiguration form = copyResponseMapping(integration.getResponseMapping());

			model.addAttribute("responseMappingConfiguration", form);
		}

		return "workflow-builder";
	}

	
	
	@PostMapping("/builder/request-mapping")
	public String saveRequestMapping(@ModelAttribute RequestMappingConfiguration requestMappingConfiguration,
			RedirectAttributes redirectAttributes) {

		try {
			integrationService.updateRequestMapping(ECS_INTEGRATION_ID, requestMappingConfiguration);

			redirectAttributes.addFlashAttribute("successMessage", "ECS request mappings saved");
			
			redirectAttributes.addFlashAttribute(
			        "selectedConfigurationPanel",
			        "request-mapping"
			);

		} catch (IllegalArgumentException exception) {

			redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());

			redirectAttributes.addFlashAttribute("requestMappingConfiguration", requestMappingConfiguration);
		}

		
		redirectAttributes.addFlashAttribute(
		        "selectedConfigurationPanel",
		        "request-mapping"
		);
		return "redirect:/builder";
	}
	
	@PostMapping("/builder/authentication")
	public String saveAuthentication(@ModelAttribute AuthenticationConfiguration authenticationConfiguration,
			RedirectAttributes redirectAttributes) {

		integrationService.updateAuthentication(ECS_INTEGRATION_ID, authenticationConfiguration);

		redirectAttributes.addFlashAttribute("successMessage", "ECS authentication configuration saved");

		return "redirect:/builder";
	}
	
	@PostMapping("/builder/authentication/test")
	public String testAuthentication(@ModelAttribute AuthenticationConfiguration authenticationConfiguration,
			RedirectAttributes redirectAttributes) {

		try {
			/*
			 * First store the values entered on the visual screen.
			 */
			integrationService.updateAuthentication(ECS_INTEGRATION_ID, authenticationConfiguration);

			/*
			 * Then test that server-side configuration through Camel.
			 */
			authenticationTestService.test(ECS_INTEGRATION_ID);

			redirectAttributes.addFlashAttribute("successMessage", "ECS staging authentication succeeded");

		} catch (Exception exception) {

			redirectAttributes.addFlashAttribute("errorMessage", readableMessage(exception));
		}

		return "redirect:/builder";
	}
	
	@PostMapping("/builder/workflow")
	public String saveWorkflow(@RequestParam String workflowJson, RedirectAttributes redirectAttributes) {

		try {
			integrationService.updateWorkflow(ECS_INTEGRATION_ID, workflowJson);

			redirectAttributes.addFlashAttribute("successMessage", "Workflow saved successfully");

		} catch (IllegalArgumentException exception) {

			redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
		}

		return "redirect:/builder";
	}
	
	
	@PostMapping("/builder/request-mapping/rows/add")
	public String addRequestMappingRow(@ModelAttribute RequestMappingConfiguration requestMappingConfiguration,
			  @RequestParam(
		                required = false,
		                defaultValue = ""
		        )
		        String bookingJson,
			Model model) {

		integrationService.addMappingRow(requestMappingConfiguration);

		model.addAttribute("requestMappingConfiguration", requestMappingConfiguration);

		model.addAttribute("requestMappingPanelVisible", true);
		
		model.addAttribute("bookingJson", bookingJson);

		return "fragments/request-mapping :: panel";
	}
	
	
	@PostMapping("/builder/request-mapping/rows/remove")
	public String removeRequestMappingRow(@ModelAttribute RequestMappingConfiguration requestMappingConfiguration,
			  @RequestParam(
		                required = false,
		                defaultValue = ""
		        )
		        String bookingJson,
			@RequestParam int mappingIndex,
			Model model) {

		try {
			integrationService.removeMappingRow(requestMappingConfiguration, mappingIndex);

		} catch (IllegalArgumentException exception) {

			model.addAttribute("mappingErrorMessage", exception.getMessage());
		}

		model.addAttribute("requestMappingConfiguration", requestMappingConfiguration);

		model.addAttribute("requestMappingPanelVisible", true);
		
		model.addAttribute("bookingJson", bookingJson);

		return "fragments/request-mapping :: panel";
	}
	
	@PostMapping("/builder/http-request")
	public String saveHttpRequest(@ModelAttribute HttpRequestConfiguration httpRequestConfiguration,
			RedirectAttributes redirectAttributes) {

		try {
			integrationService.updateHttpRequest(ECS_INTEGRATION_ID, httpRequestConfiguration);

			redirectAttributes.addFlashAttribute("successMessage", "ECS booking endpoint saved");

		} catch (IllegalArgumentException exception) {

			redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());

			redirectAttributes.addFlashAttribute("httpRequestConfiguration", httpRequestConfiguration);
		}

		return "redirect:/builder";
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
	public String testConfiguredBooking(@RequestParam String bookingJson, Model model) {

		try {
			BookingExecutionResult result =
			        configuredBookingService.execute(
			                ECS_INTEGRATION_ID,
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

			//model.addAttribute("bookingResponse", courierResponse);

		} catch (Exception exception) {

			model.addAttribute("bookingErrorMessage", readableBookingError(exception));
		}

		return "fragments/booking-execution-result :: result";
	}
	
	
	@PostMapping("/builder/response-mapping")
	public String saveResponseMapping(@ModelAttribute ResponseMappingConfiguration responseMappingConfiguration,
			RedirectAttributes redirectAttributes) {

		try {
			integrationService.updateResponseMapping(ECS_INTEGRATION_ID, responseMappingConfiguration);

			redirectAttributes.addFlashAttribute("successMessage", "ECS response mappings saved");

		} catch (IllegalArgumentException exception) {

			redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());

			redirectAttributes.addFlashAttribute("responseMappingConfiguration", responseMappingConfiguration);
		}

		redirectAttributes.addFlashAttribute("selectedConfigurationPanel", "response-mapping");

		return "redirect:/builder";
	}
	
	
	
	@PostMapping("/builder/response-mapping/rows/add")
	public String addResponseMappingRow(@ModelAttribute ResponseMappingConfiguration responseMappingConfiguration,
			Model model) {

		integrationService.addResponseMappingRow(responseMappingConfiguration);

		model.addAttribute("responseMappingConfiguration", responseMappingConfiguration);

		model.addAttribute("responseMappingPanelVisible", true);

		return "fragments/response-mapping :: panel";
	}

	@PostMapping("/builder/response-mapping/rows/remove")
	public String removeResponseMappingRow(@ModelAttribute ResponseMappingConfiguration responseMappingConfiguration,

			@RequestParam int mappingIndex,

			Model model) {

		try {
			integrationService.removeResponseMappingRow(responseMappingConfiguration, mappingIndex);

		} catch (IllegalArgumentException exception) {

			model.addAttribute("responseMappingErrorMessage", exception.getMessage());
		}

		model.addAttribute("responseMappingConfiguration", responseMappingConfiguration);

		model.addAttribute("responseMappingPanelVisible", true);

		return "fragments/response-mapping :: panel";
	}
	
	
	@PostMapping("/builder/integration/validate")
	public String validateIntegration(Model model) {

		IntegrationValidationResult result = integrationLifecycleService.validate(ECS_INTEGRATION_ID);

		IntegrationDefinition integration = integrationService.getById(ECS_INTEGRATION_ID);

		model.addAttribute("validationResult", result);

		model.addAttribute("integration", integration);

		model.addAttribute("published", false);

		return "fragments/integration-validation-result :: result";
	}
	
	
	@PostMapping("/builder/integration/publish")
	public String publishIntegration(Model model) {

		IntegrationValidationResult result = integrationLifecycleService.publish(ECS_INTEGRATION_ID);

		IntegrationDefinition integration = integrationService.getById(ECS_INTEGRATION_ID);

		model.addAttribute("validationResult", result);

		model.addAttribute("integration", integration);

		model.addAttribute("published", result.valid());

		return "fragments/integration-validation-result :: result";
	}
	
	private String readableBookingError(Exception exception) {

		Throwable cause = exception;

		while (cause.getCause() != null) {
			cause = cause.getCause();
		}

		String message = cause.getMessage();

		if (message == null || message.isBlank()) {
			return "ECS staging booking failed";
		}

		return "ECS staging booking failed: " + message;
	}
	
	
	private String readableMessage(Exception exception) {

		Throwable cause = exception;

		while (cause.getCause() != null) {
			cause = cause.getCause();
		}

		return "ECS authentication failed: " + cause.getMessage();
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