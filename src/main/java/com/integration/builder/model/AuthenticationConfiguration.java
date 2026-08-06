package com.integration.builder.model;

import lombok.Data;

@Data
public class AuthenticationConfiguration {

	private String type;
	private String tokenUrl;
	private String username;
	private String password;
	
}