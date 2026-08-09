package com.integration.builder.model;

import lombok.Data;

@Data
public class CreateIntegrationRequest {

	private String name;
	private String carrierCode;
}