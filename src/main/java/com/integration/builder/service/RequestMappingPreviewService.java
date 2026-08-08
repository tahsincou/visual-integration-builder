package com.integration.builder.service;

import java.util.Map;

import com.integration.builder.exception.MappingExecutionException;
import com.integration.builder.model.BookingRequest;
import com.integration.builder.model.RequestMappingConfiguration;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class RequestMappingPreviewService {

	private final ObjectMapper objectMapper;
	private final RequestMappingEngine mappingEngine;

	public String preview(String bookingJson, RequestMappingConfiguration configuration) {

		if (bookingJson == null || bookingJson.isBlank()) {
			throw new IllegalArgumentException("Sample booking JSON is required");
		}

		try {
			BookingRequest bookingRequest = objectMapper.readValue(bookingJson, BookingRequest.class);

			Map<String, Object> courierRequest = mappingEngine.map(bookingRequest, configuration);

			return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(courierRequest);

		} catch (MappingExecutionException exception) {
			throw exception;

		} catch (Exception exception) {
			throw new IllegalArgumentException("Sample booking JSON is invalid: " + exception.getMessage(), exception);
		}
	}
}