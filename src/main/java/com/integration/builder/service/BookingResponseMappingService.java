package com.integration.builder.service;

import java.util.Map;

import com.integration.builder.model.BookingResponse;
import com.integration.builder.model.IntegrationDefinition;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class BookingResponseMappingService {

	private final ObjectMapper objectMapper;
	private final RequestMappingEngine mappingEngine;

	public BookingResponse map(IntegrationDefinition integration, String rawCarrierResponse) {

		if (rawCarrierResponse == null || rawCarrierResponse.isBlank()) {

			throw new IllegalArgumentException("Courier response is empty");
		}

		try {
			Object courierResponse = objectMapper.readValue(rawCarrierResponse, Object.class);

			Map<String, Object> mappedResponse = mappingEngine.map(courierResponse, integration.getResponseMapping());

			return new BookingResponse(true, integration.getCarrierCode(), stringValue(mappedResponse, "reference"),
					stringValue(mappedResponse, "carrierBookingReference"),
					stringValue(mappedResponse, "trackingNumber"), stringValue(mappedResponse, "labelBase64"), "BOOKED",
					stringValue(mappedResponse, "message"));

		} catch (RuntimeException exception) {
			throw exception;

		} catch (Exception exception) {
			throw new IllegalArgumentException("Courier response JSON is invalid", exception);
		}
	}

	private String stringValue(Map<String, Object> values, String key) {

		Object value = values.get(key);

		return value == null ? null : String.valueOf(value);
	}
}