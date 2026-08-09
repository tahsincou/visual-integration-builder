package com.integration.builder.model;

import java.util.ArrayList;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiCallDefinition {

	private String id;
	private String name;
	private String description;

	private HttpRequestDefinition request;
	private HttpResponseDefinition response;

	@Builder.Default
	private List<ActionDefinition> beforeActions = new ArrayList<>();

	@Builder.Default
	private List<ActionDefinition> afterActions = new ArrayList<>();

	@Builder.Default
	private ExecutionMode executionMode = ExecutionMode.SYNCHRONOUS;

	@Builder.Default
	private int timeoutSeconds = 30;
}