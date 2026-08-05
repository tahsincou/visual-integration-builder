package com.integration.builder.model;

public class IntegrationDefinition {

	private final String id;
	private String name;
	private String carrierCode;
	private String status;
	private AuthenticationConfiguration authentication;

	public IntegrationDefinition(String id, String name, String carrierCode, String status) {
		this.id = id;
		this.name = name;
		this.carrierCode = carrierCode;
		this.status = status;
		this.authentication = new AuthenticationConfiguration();
	}

	public String getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getCarrierCode() {
		return carrierCode;
	}

	public void setCarrierCode(String carrierCode) {
		this.carrierCode = carrierCode;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public AuthenticationConfiguration getAuthentication() {
		return authentication;
	}

	public void setAuthentication(AuthenticationConfiguration authentication) {
		this.authentication = authentication;
	}
}