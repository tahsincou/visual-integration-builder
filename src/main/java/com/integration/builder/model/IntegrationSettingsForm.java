package com.integration.builder.model;

import java.util.ArrayList;
import java.util.List;

import lombok.Data;

@Data
public class IntegrationSettingsForm {

	private String stagingBaseUrl;

	private String productionBaseUrl;

	private List<IntegrationParameter> parameters = new ArrayList<>();
}