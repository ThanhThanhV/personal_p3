package com.xdp.so.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.scm_inv.sdk.dto.request.SiteRequest;
import com.xdp.scm_so.sdk.dto.RefUsageSoDTO;
import com.xdp.so.dto.response.DoInventoryReferenceResponse;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

    @Test
    void inventorySelectorsHaveValidHeaderTransactionAndMixedExamples() throws Exception {
        Method method = DoTransactionController.class.getMethod("getListByForInv", Long.class, String.class,
                SiteRequest.class);
        assertFalse(method.getAnnotation(Operation.class).description().isBlank());
        assertEquals(2, method.getAnnotation(ApiResponses.class).value().length);
        RequestBody body = method.getParameters()[2].getAnnotation(RequestBody.class);
        assertTrue(body.required());
        assertEquals(3, body.content()[0].examples().length);
        ObjectMapper json = new ObjectMapper();
        JsonNode header = json.readTree(body.content()[0].examples()[0].value());
        JsonNode transaction = json.readTree(body.content()[0].examples()[1].value());
        JsonNode mixed = json.readTree(body.content()[0].examples()[2].value());
        assertEquals("HEADER", header.get("requests").get(0).get("type").asText());
        assertEquals("TRANSACTION", transaction.get("requests").get(0).get("type").asText());
        assertEquals(2, mixed.get("requests").size());
        assertEquals(2, json.treeToValue(mixed, SiteRequest.class).getRequests().size());
    }

    @Test
    void inventorySnapshotResponseDocumentsTheEnvelopeAndSourceUnitBalance() {
        Map<String, Schema> models = ModelConverters.getInstance().readAll(DoInventoryReferenceResponse.class);
        Schema<?> response = models.get("DoInventoryReferenceResponse");
        assertTrue(response.getProperties().keySet().containsAll(
                List.of("code", "success", "title", "message", "data")));
        Schema<?> data = (Schema<?>) response.getProperties().get("data");
        assertEquals("array", data.getType());
        assertTrue(data.getItems().get$ref().endsWith("/DoTransactionDTO"));
        Schema<?> line = models.get("DoTransactionDTO");
        Schema<?> remaining = (Schema<?>) line.getProperties().get("remainingInfo");
        assertNotNull(remaining);
        assertNotNull(remaining.getDescription(), remaining.toString());
        assertTrue(remaining.getDescription().contains("đơn vị DO"));
    }
}
