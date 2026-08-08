package com.integration.builder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.Map;

import com.integration.builder.model.FieldMapping;
import com.integration.builder.model.MappingTransformation;
import com.integration.builder.model.RequestMappingConfiguration;
import com.integration.builder.service.RequestMappingEngine;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class RequestMappingEngineTest {

    private RequestMappingEngine mappingEngine;

    @BeforeEach
    void setUp() {
        mappingEngine =
                new RequestMappingEngine(
                        new ObjectMapper()
                );
    }

    @Test
    void shouldCreateCourierRequestFromMappings() {

        Map<String, Object> source =
                Map.of(
                        "reference", "REF-1001",
                        "sender", Map.of(
                                "address", "Dhaka"
                        ),
                        "quantity", 2,
                        "deliveryDate",
                        "2026-08-10T15:30:00"
                );

        RequestMappingConfiguration configuration =
                new RequestMappingConfiguration();

        configuration.setMappings(
                List.of(
                        mapping(
                                "reference",
                                "ref_no",
                                true
                        ),
                        mapping(
                                "sender.address",
                                "collection_addr",
                                true
                        ),
                        mapping(
                                "quantity",
                                "total_num_items",
                                true
                        ),
                        dateMapping()
                )
        );

        Map<String, Object> result =
                mappingEngine.map(
                        source,
                        configuration
                );

        assertEquals(
                "REF-1001",
                result.get("ref_no")
        );

        assertEquals(
                "Dhaka",
                result.get("collection_addr")
        );

        assertEquals(
                2,
                result.get("total_num_items")
        );

        assertEquals(
                "2026-08-10 15:30:00.000",
                result.get("target_delivery_on")
        );
    }

    @Test
    void shouldUseDefaultValueWhenSourceIsEmpty() {

        RequestMappingConfiguration configuration =
                new RequestMappingConfiguration();

        configuration.setMappings(
                List.of(
                        new FieldMapping(
                                "",
                                "service_type",
                                true,
                                "STANDARD",
                                MappingTransformation.UPPERCASE,
                                ""
                        )
                )
        );

        Map<String, Object> result =
                mappingEngine.map(
                        Map.of(),
                        configuration
                );

        assertEquals(
                "STANDARD",
                result.get("service_type")
        );
    }

    @Test
    void shouldExcludeMissingOptionalValue() {

        RequestMappingConfiguration configuration =
                new RequestMappingConfiguration();

        configuration.setMappings(
                List.of(
                        mapping(
                                "optionalValue",
                                "optional_value",
                                false
                        )
                )
        );

        Map<String, Object> result =
                mappingEngine.map(
                        Map.of(),
                        configuration
                );

        assertFalse(
                result.containsKey("optional_value")
        );
    }

    private FieldMapping mapping(
            String source,
            String target,
            boolean required
    ) {
        return new FieldMapping(
                source,
                target,
                required,
                "",
                MappingTransformation.NONE,
                ""
        );
    }

    private FieldMapping dateMapping() {
        return new FieldMapping(
                "deliveryDate",
                "target_delivery_on",
                true,
                "",
                MappingTransformation.DATE_FORMAT,
                "yyyy-MM-dd HH:mm:ss.SSS"
        );
    }
}