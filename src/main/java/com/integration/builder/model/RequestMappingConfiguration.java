package com.integration.builder.model;

import java.util.ArrayList;
import java.util.List;

import lombok.Data;

@Data
public class RequestMappingConfiguration {

    private List<FieldMapping> mappings =
            new ArrayList<>();
}