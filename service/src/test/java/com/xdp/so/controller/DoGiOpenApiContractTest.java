package com.xdp.so.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.scm_so.sdk.dto.RefUsageSoDTO;
import com.xdp.so.dto.response.DoGiUsageValidationResponse;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.models.media.Schema;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DoGiOpenApiContractTest {
    @ParameterizedTest
    @ValueSource(strings = {"validateDoGiUsages", "recordDoGiUsages", "releaseDoGiUsages"})
    void operationsDescribeBatchSchemaAndHaveValidPayloadExamples(String name) throws Exception {
        Method method = RefUsageController.class.getDeclaredMethod(name, Long.class, String.class, List.class);
        assertFalse(method.getAnnotation(Operation.class).description().isBlank());
        assertEquals(2, method.getAnnotation(ApiResponses.class).value().length);
        RequestBody body = method.getParameters()[2].getAnnotation(RequestBody.class);
        assertTrue(body.required());
        assertEquals(RefUsageSoDTO.class, body.content()[0].array().schema().implementation());
        assertEquals(1, body.content()[0].array().minItems());
        assertEquals(10000, body.content()[0].array().maxItems());
        JsonNode example = new ObjectMapper().readTree(body.content()[0].examples()[0].value());
        assertTrue(example.isArray());
        assertEquals("DO", example.get(0).get("sourceType").asText());
        assertEquals("INV-GI", example.get(0).get("targetType").asText());
        assertTrue(example.get(0).get("baseQuantity").asInt() > 0);
    }

    @Test
    void generatedResponseRetainsTheEnvelopeAndTypedUsageArray() {
        Map<String, Schema> schemas = ModelConverters.getInstance().readAll(DoGiUsageValidationResponse.class);
        Schema<?> response = schemas.get("DoGiUsageValidationResponse");
        assertTrue(response.getProperties().keySet().containsAll(
                List.of("code", "success", "title", "message", "data")));
        Schema<?> data = (Schema<?>) response.getProperties().get("data");
        assertEquals("array", data.getType());
        assertTrue(data.getItems().get$ref().endsWith("/RefUsageSoDTO"));
        Schema<?> usage = schemas.get("RefUsageSoDTO");
        for (String field : List.of("sourceType", "sourceCode", "sourceTransId", "targetType", "targetCode",
                "targetTransId", "targetItemCode", "quantity", "unit", "baseQuantity", "baseUnit")) {
            assertFalse(((Schema<?>) usage.getProperties().get(field)).getDescription().isBlank());
        }
    }
}
