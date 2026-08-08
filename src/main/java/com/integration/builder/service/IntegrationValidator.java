package com.integration.builder.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.integration.builder.model.AuthenticationConfiguration;
import com.integration.builder.model.HttpRequestConfiguration;
import com.integration.builder.model.IntegrationDefinition;
import com.integration.builder.model.IntegrationValidationResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class IntegrationValidator {

	private static final List<String> REQUIRED_NODE_ORDER = List.of("authentication", "request-mapping", "http-request",
			"response-mapping", "output");

	private final ObjectMapper objectMapper;

	public IntegrationValidationResult validate(IntegrationDefinition integration) {

		List<String> errors = new ArrayList<>();

		if (integration == null) {
			return new IntegrationValidationResult(false, List.of("Integration definition is required"));
		}

		validateAuthentication(integration, errors);

		validateHttpRequest(integration, errors);

		validateMappings(integration, errors);

		validateWorkflow(integration, errors);

		return new IntegrationValidationResult(errors.isEmpty(), List.copyOf(errors));
	}

	private void validateAuthentication(IntegrationDefinition integration, List<String> errors) {

		AuthenticationConfiguration authentication = integration.getAuthentication();

		if (authentication == null) {
			errors.add("Authentication is not configured");
			return;
		}

		if (isBlank(authentication.getType())) {
			errors.add("Authentication type is required");
			return;
		}

		switch (authentication.getType()) {

		case "TOKEN" -> {

			if (isBlank(authentication.getTokenUrl())) {
				errors.add("Authentication token URL is required");
			}

			if (isBlank(authentication.getUsername())) {
				errors.add("Authentication client ID is required");
			}

			if (isBlank(authentication.getPassword())) {
				errors.add("Authentication client secret is required");
			}
		}

		case "BASIC" -> {

			if (isBlank(authentication.getUsername())) {
				errors.add("Basic-auth username is required");
			}

			if (isBlank(authentication.getPassword())) {
				errors.add("Basic-auth password is required");
			}
		}

		case "API_KEY" -> {

			if (isBlank(authentication.getPassword())) {
				errors.add("API key is required");
			}
		}

		default -> errors.add("Unsupported authentication type: " + authentication.getType());
		}
	}

	private void validateHttpRequest(IntegrationDefinition integration, List<String> errors) {

		HttpRequestConfiguration httpRequest = integration.getHttpRequest();

		if (httpRequest == null) {
			errors.add("HTTP request is not configured");
			return;
		}

		if (isBlank(httpRequest.getUrl())) {
			errors.add("Booking URL is required");
		}

		if (isBlank(httpRequest.getMethod())) {
			errors.add("HTTP method is required");
		}

		if (isBlank(httpRequest.getContentType())) {
			errors.add("Content type is required");
		}
	}

	private void validateMappings(IntegrationDefinition integration, List<String> errors) {

		if (integration.getRequestMapping() == null || integration.getRequestMapping().getMappings() == null
				|| integration.getRequestMapping().getMappings().isEmpty()) {

			errors.add("Request mapping is not configured");
		}

		if (integration.getResponseMapping() == null || integration.getResponseMapping().getMappings() == null
				|| integration.getResponseMapping().getMappings().isEmpty()) {

			errors.add("Response mapping is not configured");
		}
	}

	private void validateWorkflow(IntegrationDefinition integration, List<String> errors) {

		if (isBlank(integration.getWorkflowJson())) {
			errors.add("Visual workflow has not been saved");
			return;
		}

		try {
			JsonNode root = objectMapper.readTree(integration.getWorkflowJson());

			JsonNode nodes = getWorkflowNodes(root);

			if (nodes == null || nodes.size() == 0) {
				errors.add("Visual workflow does not contain any nodes");
				return;
			}

			Map<String, JsonNode> nodesByName = indexNodes(nodes, errors);

			validateRequiredNodes(nodesByName, errors);

			validateRequiredConnections(nodesByName, errors);

		} catch (Exception exception) {
			errors.add("Visual workflow JSON is invalid");
		}
	}

	private JsonNode getWorkflowNodes(JsonNode root) {

		JsonNode drawflow = root.get("drawflow");

		if (drawflow == null) {
			return null;
		}

		JsonNode home = drawflow.get("Home");

		if (home == null) {
			return null;
		}

		return home.get("data");
	}

	private Map<String, JsonNode> indexNodes(JsonNode nodes, List<String> errors) {

		Map<String, JsonNode> nodesByName = new HashMap<>();

		for (JsonNode node : nodes) {

			JsonNode nameNode = node.get("name");

			if (nameNode == null) {
				continue;
			}

			String name = nameNode.asText();

			if (nodesByName.put(name, node) != null) {
				errors.add("Workflow contains duplicate node: " + name);
			}
		}

		return nodesByName;
	}

	private void validateRequiredNodes(Map<String, JsonNode> nodesByName, List<String> errors) {

		for (String requiredNode : REQUIRED_NODE_ORDER) {

			if (!nodesByName.containsKey(requiredNode)) {
				errors.add("Required workflow node is missing: " + requiredNode);
			}
		}
	}

	private void validateRequiredConnections(Map<String, JsonNode> nodesByName, List<String> errors) {

		for (int index = 0; index < REQUIRED_NODE_ORDER.size() - 1; index++) {

			String sourceName = REQUIRED_NODE_ORDER.get(index);

			String targetName = REQUIRED_NODE_ORDER.get(index + 1);

			JsonNode sourceNode = nodesByName.get(sourceName);

			JsonNode targetNode = nodesByName.get(targetName);

			/*
			 * Missing nodes were already reported.
			 */
			if (sourceNode == null || targetNode == null) {
				continue;
			}

			if (!hasConnection(sourceNode, targetNode)) {

				errors.add("Workflow connection is missing: " + sourceName + " -> " + targetName);
			}
		}
	}

	private boolean hasConnection(JsonNode sourceNode, JsonNode targetNode) {

		JsonNode targetIdNode = targetNode.get("id");

		JsonNode outputs = sourceNode.get("outputs");

		if (targetIdNode == null || outputs == null) {
			return false;
		}

		String targetId = targetIdNode.asText();

		for (JsonNode output : outputs) {

			JsonNode connections = output.get("connections");

			if (connections == null) {
				continue;
			}

			for (JsonNode connection : connections) {

				JsonNode connectedNode = connection.get("node");

				if (connectedNode != null && targetId.equals(connectedNode.asText())) {

					return true;
				}
			}
		}

		return false;
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}