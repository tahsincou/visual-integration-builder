package com.integration.builder.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
    
    /*
     * Temporary legacy properties above remain until the generic
     * executor replaces the existing ECS implementation.
     */

    @Builder.Default
    private Map<IntegrationEnvironment, String> baseUrls =
            new LinkedHashMap<>();

    @Builder.Default
    private List<IntegrationParameter> parameters =
            new ArrayList<>();

    @Builder.Default
    private List<ApiCallDefinition> apiCalls =
            new ArrayList<>();
    
    @Builder.Default
    private List<WorkflowDefinition> workflows =
            new ArrayList<>();
}