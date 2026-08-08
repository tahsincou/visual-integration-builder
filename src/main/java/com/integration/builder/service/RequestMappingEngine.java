package com.integration.builder.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.integration.builder.exception.MappingExecutionException;
import com.integration.builder.model.FieldMapping;
import com.integration.builder.model.MappingTransformation;
import com.integration.builder.model.RequestMappingConfiguration;
import com.integration.builder.model.ResponseMappingConfiguration;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class RequestMappingEngine {

	private final ObjectMapper objectMapper;

	/**
	 * Purpose: Map our canonical request into a courier request.
	 */
	public Map<String, Object> map(Object source, RequestMappingConfiguration configuration) {

		if (configuration == null || configuration.getMappings() == null) {

			throw new MappingExecutionException("Request mapping configuration is required");
		}

		return map(source, configuration.getMappings());
	}

	/**
	 * Purpose: Map a courier response into canonical response fields.
	 */
	public Map<String, Object> map(Object source, ResponseMappingConfiguration configuration) {

		if (configuration == null || configuration.getMappings() == null) {

			throw new MappingExecutionException("Response mapping configuration is required");
		}

		return map(source, configuration.getMappings());
	}

	/**
	 * Purpose: Execute the common mapping algorithm for both request and response
	 * configurations.
	 */
	private Map<String, Object> map(Object source, List<FieldMapping> mappings) {

		if (source == null) {
			throw new MappingExecutionException("Mapping source is required");
		}

		JsonNode sourceTree = objectMapper.valueToTree(source);

		Map<String, Object> target = new LinkedHashMap<>();

		for (FieldMapping mapping : mappings) {

			if (mapping.getTargetField() == null || mapping.getTargetField().isBlank()) {

				throw new MappingExecutionException("Mapping target field is required");
			}

			Object value = resolveValue(sourceTree, mapping);

			value = applyTransformation(value, mapping);

			validateRequiredValue(value, mapping);

			/*
			 * Missing optional values are not added.
			 */
			if (!isEmpty(value)) {
				target.put(mapping.getTargetField(), value);
			}
		}

		return target;
	}

	private Object resolveValue(JsonNode sourceTree, FieldMapping mapping) {

		Object sourceValue = readSourceValue(sourceTree, mapping.getSourceField());

		if (isEmpty(sourceValue)) {
			return mapping.getDefaultValue();
		}

		return sourceValue;
	}

	/**
	 * Purpose: Read dot-separated object and array paths.
	 *
	 * Examples: sender.address Message.0.desc
	 */
	private Object readSourceValue(JsonNode sourceTree, String sourceField) {

		if (sourceField == null || sourceField.isBlank()) {
			return null;
		}

		JsonNode current = sourceTree;

		for (String pathPart : sourceField.split("\\.")) {

			if (pathPart.isBlank()) {
				throw new MappingExecutionException("Invalid source field: " + sourceField);
			}

			if (current.isArray()) {

				int arrayIndex;

				try {
					arrayIndex = Integer.parseInt(pathPart);

				} catch (NumberFormatException exception) {

					throw new MappingExecutionException("Expected an array index in path: " + sourceField, exception);
				}

				if (arrayIndex < 0 || arrayIndex >= current.size()) {
					return null;
				}

				current = current.get(arrayIndex);

			} else {
				current = current.get(pathPart);
			}

			if (current == null || current.isNull()) {
				return null;
			}
		}

		return convertJsonValue(current);
	}

	/**
	 * Purpose: Preserve primitive Java types when generating the target map.
	 */
	private Object convertJsonValue(JsonNode value) {

		if (value.isTextual()) {
			return value.asText();
		}

		if (value.isInt()) {
			return value.asInt();
		}

		if (value.isLong()) {
			return value.asLong();
		}

		if (value.isFloatingPointNumber()) {
			return value.decimalValue();
		}

		if (value.isBoolean()) {
			return value.asBoolean();
		}

		return value.toString();
	}

	private Object applyTransformation(Object value, FieldMapping mapping) {

		if (isEmpty(value)) {
			return value;
		}

		MappingTransformation transformation = mapping.getTransformation();

		if (transformation == null || transformation == MappingTransformation.NONE) {

			return value;
		}

		return switch (transformation) {

		case DATE_FORMAT -> formatDate(value, mapping.getFormatPattern());

		case TO_STRING -> String.valueOf(value);

		case UPPERCASE -> String.valueOf(value).toUpperCase(Locale.ROOT);

		case LOWERCASE -> String.valueOf(value).toLowerCase(Locale.ROOT);

		case NONE -> value;
		};
	}

	private String formatDate(Object value, String formatPattern) {

		if (formatPattern == null || formatPattern.isBlank()) {

			throw new MappingExecutionException("Date format pattern is required");
		}

		try {
			LocalDateTime date = LocalDateTime.parse(String.valueOf(value), DateTimeFormatter.ISO_LOCAL_DATE_TIME);

			DateTimeFormatter targetFormatter = DateTimeFormatter.ofPattern(formatPattern);

			return date.format(targetFormatter);

		} catch (Exception exception) {

			throw new MappingExecutionException("Could not format date value: " + value, exception);
		}
	}

	private void validateRequiredValue(Object value, FieldMapping mapping) {

		if (mapping.isRequired() && isEmpty(value)) {

			throw new MappingExecutionException("Required mapping produced no value: " + mapping.getSourceField()
					+ " -> " + mapping.getTargetField());
		}
	}

	private boolean isEmpty(Object value) {

		return value == null || value instanceof String text && text.isBlank();
	}
}