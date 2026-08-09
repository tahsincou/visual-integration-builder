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
public class HttpRequestDefinition {

    private String method;

    /*
     * Relative path such as:
     * /Token/GenerateToken
     * /Login.aspx
     * /NewOrder.aspx
     */
    private String path;

    private String contentType;

    /*
     * Supports placeholders:
     * ${parameter.apiKey}
     * ${variable.accessToken}
     */
    private String bodyTemplate;

    @Builder.Default
    private List<KeyValueDefinition> headers =
            new ArrayList<>();

    @Builder.Default
    private List<KeyValueDefinition> queryParameters =
            new ArrayList<>();
}