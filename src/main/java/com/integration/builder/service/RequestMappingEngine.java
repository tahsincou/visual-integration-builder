package com.integration.builder.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import com.integration.builder.exception.MappingExecutionException;
import com.integration.builder.model.FieldMapping;
import com.integration.builder.model.MappingTransformation;
import com.integration.builder.model.RequestMappingConfiguration;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class RequestMappingEngine {

    private final ObjectMapper objectMapper;

    public Map<String, Object> map(
            Object source,
            RequestMappingConfiguration configuration
    ) {

        if (source == null) {
            throw new MappingExecutionException(
                    "Mapping source is required"
            );
        }

        if (configuration == null
                || configuration.getMappings() == null) {

            throw new MappingExecutionException(
                    "Request mapping configuration is required"
            );
        }

        JsonNode sourceTree =
                objectMapper.valueToTree(source);

        Map<String, Object> target =
                new LinkedHashMap<>();

        for (FieldMapping mapping :
                configuration.getMappings()) {

            Object value = resolveValue(
                    sourceTree,
                    mapping
            );

            value = applyTransformation(
                    value,
                    mapping
            );

            validateRequiredValue(
                    value,
                    mapping
            );

            /*
             * Optional missing values are not added to the
             * courier request.
             */
            if (!isEmpty(value)) {
                target.put(
                        mapping.getTargetField(),
                        value
                );
            }
        }

        return target;
    }

    private Object resolveValue(
            JsonNode sourceTree,
            FieldMapping mapping
    ) {

        Object sourceValue = readSourceValue(
                sourceTree,
                mapping.getSourceField()
        );

        if (isEmpty(sourceValue)) {
            return mapping.getDefaultValue();
        }

        return sourceValue;
    }

    private Object readSourceValue(
            JsonNode sourceTree,
            String sourceField
    ) {

        if (sourceField == null
                || sourceField.isBlank()) {
            return null;
        }

        JsonNode current = sourceTree;

        for (String field :
                sourceField.split("\\.")) {

            if (field.isBlank()) {
                throw new MappingExecutionException(
                        "Invalid source field: "
                                + sourceField
                );
            }

            current = current.get(field);

            if (current == null || current.isNull()) {
                return null;
            }
        }

        if (current.isTextual()) {
            return current.asText();
        }

        if (current.isInt()) {
            return current.asInt();
        }

        if (current.isLong()) {
            return current.asLong();
        }

        if (current.isFloatingPointNumber()) {
            return current.decimalValue();
        }

        if (current.isBoolean()) {
            return current.asBoolean();
        }

        return current.toString();
    }

    private Object applyTransformation(
            Object value,
            FieldMapping mapping
    ) {

        if (isEmpty(value)) {
            return value;
        }

        MappingTransformation transformation =
                mapping.getTransformation();

        if (transformation == null
                || transformation
                    == MappingTransformation.NONE) {

            return value;
        }

        return switch (transformation) {

            case DATE_FORMAT ->
                    formatDate(
                            value,
                            mapping.getFormatPattern()
                    );

            case TO_STRING ->
                    String.valueOf(value);

            case UPPERCASE ->
                    String.valueOf(value)
                            .toUpperCase(Locale.ROOT);

            case LOWERCASE ->
                    String.valueOf(value)
                            .toLowerCase(Locale.ROOT);

            case NONE -> value;
        };
    }

    private String formatDate(
            Object value,
            String formatPattern
    ) {

        try {
            LocalDateTime date =
                    LocalDateTime.parse(
                            String.valueOf(value),
                            DateTimeFormatter.ISO_LOCAL_DATE_TIME
                    );

            DateTimeFormatter targetFormatter =
                    DateTimeFormatter.ofPattern(
                            formatPattern
                    );

            return date.format(targetFormatter);

        } catch (Exception exception) {
            throw new MappingExecutionException(
                    "Could not format date value: " + value,
                    exception
            );
        }
    }

    private void validateRequiredValue(
            Object value,
            FieldMapping mapping
    ) {

        if (mapping.isRequired() && isEmpty(value)) {
            throw new MappingExecutionException(
                    "Required mapping produced no value: "
                            + mapping.getSourceField()
                            + " -> "
                            + mapping.getTargetField()
            );
        }
    }

    private boolean isEmpty(Object value) {

        return value == null
                || value instanceof String text
                && text.isBlank();
    }
}