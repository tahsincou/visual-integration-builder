package com.integration.builder.model;

import java.util.LinkedHashMap;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActionDefinition {

	private String id;

	private String name;

	private ActionType type;

	/*
	 * Action-specific settings.
	 *
	 * Example: variableName = accessToken valueTemplate = ${response.access_token}
	 */
	@Builder.Default
	private Map<String, String> configuration = new LinkedHashMap<>();
}