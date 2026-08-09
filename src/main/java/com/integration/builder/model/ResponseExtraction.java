package com.integration.builder.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResponseExtraction {

	private String sourcePath;

	private String variableName;

	private boolean required;
}