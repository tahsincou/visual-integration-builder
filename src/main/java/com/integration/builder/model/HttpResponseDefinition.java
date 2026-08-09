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
public class HttpResponseDefinition {

	@Builder.Default
	private List<Integer> successfulStatusCodes = new ArrayList<>(List.of(200));

	/*
	 * Optional example response imported by the user.
	 */
	private String sampleResponse;

	/*
	 * Values extracted into runtime variables.
	 */
	@Builder.Default
	private List<ResponseExtraction> extractions = new ArrayList<>();

	/*
	 * Optional mapping to our canonical response.
	 */
	private ResponseMappingConfiguration responseMapping;
}