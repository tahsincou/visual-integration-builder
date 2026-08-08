package com.integration.builder.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IntegrationDefinition {

    private String id;
    private String name;
    private String carrierCode;
    private String status;
    private AuthenticationConfiguration authentication;
    private String workflowJson;
    private HttpRequestConfiguration httpRequest;
    private RequestMappingConfiguration requestMapping;
    private ResponseMappingConfiguration responseMapping;
}