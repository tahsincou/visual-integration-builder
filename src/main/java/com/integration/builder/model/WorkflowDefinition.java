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
public class WorkflowDefinition {

	private String id;

	private String name;

	private String description;

	/*
	 * Optional JSON shown when testing the workflow.
	 */
	private String sampleInput;

	@Builder.Default
	private List<WorkflowStepDefinition> steps = new ArrayList<>();

	/*
	 * Drawflow layout only. It is not the execution definition.
	 */
	private String visualDefinitionJson;
}