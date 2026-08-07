package com.integration.builder.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FieldMapping {

    private String sourceField;
    private String targetField;
    private boolean required;
    private String defaultValue;

    private MappingTransformation transformation;
    private String formatPattern;
}