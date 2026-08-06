package com.integration.builder.model;

import lombok.Data;

@Data
public class HttpRequestConfiguration {

    private String url;
    private String method;
    private String contentType;

}