package com.xdp.so.migrate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.BaseResponse;
import com.xdp.lib.exceptions.GlobalExceptionHandler;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.policy.utils.Permission;
import com.xdp.so.migrate.controller.RefUsageMigrationController;
import com.xdp.so.migrate.dto.common.MigrationKeyRequest;
import com.xdp.so.migrate.dto.refusage.RefUsageMigrationRequest;
import com.xdp.so.migrate.dto.refusage.RefUsageMigrationResponse;
import com.xdp.so.migrate.dto.refusage.RefUsageMigrationResult;
import com.xdp.so.migrate.policy.MigrationKeyPolicy;
import com.xdp.so.migrate.service.refusage.RefUsageMigrationService;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.models.media.Schema;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;
import org.springframework.http.ResponseEntity;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RefUsageMigrationApiContractTest {
    @Test
    void swaggerHasTypedEnvelopeAllFieldDescriptionsAndParsableCheckAndSyncExamples() throws Exception {
        Map<String, Schema> schemas = ModelConverters.getInstance().readAll(RefUsageMigrationResponse.class);
        Schema<?> envelope = schemas.get("RefUsageMigrationResponse");
        assertNotNull(envelope);
        Schema<?> data = (Schema<?>) envelope.getProperties().get("data");
        assertTrue(data.get$ref().endsWith("/RefUsageMigrationResult"));
        for (String name : List.of("RefUsageMigrationResult", "RefUsageMigrationIssue", "RefUsageMigrationRow")) {
            Schema<?> model = schemas.get(name);
            assertNotNull(model, name);
            for (Object value : model.getProperties().values()) {
                assertFalse(((Schema<?>) value).getDescription().isBlank(), name);
            }
        }
        Schema<?> request = ModelConverters.getInstance().read(RefUsageMigrationRequest.class)
                .get("RefUsageMigrationRequest");
        assertTrue(request.getRequired().contains("checkOnly"));
        Schema<?> key = (Schema<?>) request.getProperties().get("key");
        assertNotNull(key);
        assertFalse(key.getDescription().isBlank());
        assertTrue(key.getWriteOnly());
        assertTrue(MigrationKeyRequest.class.isAssignableFrom(RefUsageMigrationRequest.class));
        Method operation = RefUsageMigrationController.class.getMethod("sync", Long.class, String.class,
                String.class, String.class, RefUsageMigrationRequest.class);
        assertEquals(List.of(Permission.ADMIN), List.of(operation.getAnnotation(ActionMapping.class).action()));
        assertFalse(operation.getAnnotation(Operation.class).description().isBlank());
        RequestBody body = operation.getParameters()[4].getAnnotation(RequestBody.class);
        assertTrue(body.required());
        ObjectMapper json = new ObjectMapper();
        assertTrue(json.readTree(body.content()[0].examples()[0].value()).get("checkOnly").asBoolean());
        assertFalse(json.readTree(body.content()[0].examples()[1].value()).get("checkOnly").asBoolean());
        RefUsageMigrationRequest decoded = json.readValue(
                "{\"key\":\"test-key\",\"checkOnly\":true,\"maxRows\":100,\"detailLimit\":10}",
                RefUsageMigrationRequest.class);
        assertEquals("test-key", decoded.getKey());
        assertEquals(100, decoded.rowLimit());
        assertTrue(decoded.checkOnly());
        assertFalse(json.valueToTree(decoded).has("key"));
    }

    @Test
    void disabledOrWrongKeyCannotCallTheMigrationService() {
        RefUsageMigrationService service = mock(RefUsageMigrationService.class);
        RefUsageMigrationRequest request = new RefUsageMigrationRequest(true, 100, 10);
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        handler.setPrefix("ERR");
        handler.setSeparate("-");
        // Chỉ giả lập bean lookup của shared library; chạy nguyên ResponseUtils và logic kiểm key.
        try (MockedStatic<StaticContextAccessor> beans = mockStatic(StaticContextAccessor.class)) {
            beans.when(() -> StaticContextAccessor.getBean(GlobalExceptionHandler.class)).thenReturn(handler);
            ResponseEntity<?> disabled = new RefUsageMigrationController(service, new MigrationKeyPolicy(""))
                    .sync(137L, "test", null, "test-key", request);
            ResponseEntity<?> invalid = new RefUsageMigrationController(service, new MigrationKeyPolicy("test-key"))
                    .sync(137L, "test", null, "wrong-key", request);
            assertEquals(400, disabled.getStatusCode().value());
            assertEquals(400, invalid.getStatusCode().value());
            assertEquals("ERR-9514", ((BaseResponse<?>) invalid.getBody()).getCode());
        }
        verifyNoInteractions(service);
    }

    @Test
    void successfulCheckRetainsBlockedStateInTypedJsonData() throws Exception {
        RefUsageMigrationService service = mock(RefUsageMigrationService.class);
        when(service.run(any(), any())).thenReturn(new RefUsageMigrationResult(137L, true, "BLOCKED", 3,
                2, 1, 0, 0, 1, false, List.of(), List.of()));
        ResponseEntity<?> response = new RefUsageMigrationController(service, new MigrationKeyPolicy("test-key"))
                .sync(137L, "test", null, "test-key", new RefUsageMigrationRequest(true, 100, 10));
        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody() instanceof BaseResponse<?>);
        JsonNode json = new ObjectMapper().valueToTree(response.getBody());
        assertTrue(json.get("success").asBoolean());
        assertEquals("BLOCKED", json.get("data").get("state").asText());
        assertEquals(0, json.get("data").get("deletedRows").asInt());
    }

    @ParameterizedTest
    @ValueSource(strings = {"body", "query", "header"})
    void eachSupportedKeyTransportReachesTheSameUseCase(String transport) {
        RefUsageMigrationService service = mock(RefUsageMigrationService.class);
        RefUsageMigrationRequest request = new RefUsageMigrationRequest(true, 100, 10);
        if (transport.equals("body")) {
            request.setKey("test-key");
        }
        RefUsageMigrationController controller = new RefUsageMigrationController(service,
                new MigrationKeyPolicy("test-key"));

        ResponseEntity<?> response = controller.sync(137L, "test",
                transport.equals("query") ? "test-key" : null,
                transport.equals("header") ? "test-key" : null, request);

        assertEquals(200, response.getStatusCode().value());
        verify(service).run(any(), same(request));
    }
}
