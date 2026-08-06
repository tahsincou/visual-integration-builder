package com.integration.builder.controller;

import java.util.List;

import com.integration.builder.model.AuthenticationConfiguration;
import com.integration.builder.model.BuilderComponent;
import com.integration.builder.model.FieldMapping;
import com.integration.builder.model.HttpRequestConfiguration;
import com.integration.builder.model.IntegrationDefinition;
import com.integration.builder.model.RequestMappingConfiguration;
import com.integration.builder.service.AuthenticationTestService;
import com.integration.builder.service.IntegrationDefinitionService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class WorkflowBuilderController {

	private static final String ECS_INTEGRATION_ID = "ecs";

	private final IntegrationDefinitionService integrationService;
	private final AuthenticationTestService authenticationTestService;

	public WorkflowBuilderController(IntegrationDefinitionService integrationService,
			AuthenticationTestService authenticationTestService) {
		this.integrationService = integrationService;
		this.authenticationTestService = authenticationTestService;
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
			RedirectAttributes redirectAttributes) {

		integrationService.addMappingRow(requestMappingConfiguration);

		redirectAttributes.addFlashAttribute("requestMappingConfiguration", requestMappingConfiguration);

		redirectAttributes.addFlashAttribute("selectedConfigurationPanel", "request-mapping");

		return "redirect:/builder";
	}
	
	
	@PostMapping("/builder/request-mapping/rows/remove")
	public String removeRequestMappingRow(@ModelAttribute RequestMappingConfiguration requestMappingConfiguration,

			@RequestParam int mappingIndex,

			RedirectAttributes redirectAttributes) {

		try {
			integrationService.removeMappingRow(requestMappingConfiguration, mappingIndex);

			redirectAttributes.addFlashAttribute("requestMappingConfiguration", requestMappingConfiguration);

		} catch (IllegalArgumentException exception) {

			redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());

			redirectAttributes.addFlashAttribute("requestMappingConfiguration", requestMappingConfiguration);
		}

		redirectAttributes.addFlashAttribute("selectedConfigurationPanel", "request-mapping");

		return "redirect:/builder";
	}
	
	@PostMapping("/builder/http-request")
	public String saveHttpRequest(
	        @ModelAttribute
	        HttpRequestConfiguration httpRequestConfiguration,
	        RedirectAttributes redirectAttributes
	) {

	    try {
	        integrationService.updateHttpRequest(
	                ECS_INTEGRATION_ID,
	                httpRequestConfiguration
	        );

	        redirectAttributes.addFlashAttribute(
	                "successMessage",
	                "ECS booking endpoint saved"
	        );

	    } catch (IllegalArgumentException exception) {

	        redirectAttributes.addFlashAttribute(
	                "errorMessage",
	                exception.getMessage()
	        );

	        redirectAttributes.addFlashAttribute(
	                "httpRequestConfiguration",
	                httpRequestConfiguration
	        );
	    }

	    return "redirect:/builder";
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
				.map(mapping -> new FieldMapping(mapping.getSourceField(), mapping.getTargetField(),
						mapping.isRequired(), mapping.getDefaultValue()))
				.toList();

		form.setMappings(mappings);

		return form;
	}
}