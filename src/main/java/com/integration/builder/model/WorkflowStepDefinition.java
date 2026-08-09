package com.integration.builder.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowStepDefinition {

	private String id;

	private String name;

	private WorkflowStepType type;

	/*
	 * Used when type is API_CALL.
	 */
	private String apiCallId;

	/*
	 * Used when type is ACTION.
	 */
	private ActionDefinition action;

	/*
	 * Linear execution order for the POC.
	 */
	private int order;
}