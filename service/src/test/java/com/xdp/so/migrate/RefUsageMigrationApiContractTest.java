package com.xdp.so.migrate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.lib.annotation.ActionMapping;
import com.xdp.lib.dto.BaseResponse;
import com.xdp.lib.exceptions.GlobalExceptionHandler;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.policy.utils.Permission;
import com.xdp.so.migrate.controller.RefUsageMigrationController;
import com.xdp.so.migrate.dto.request.RefUsageMigrationRequest;
import com.xdp.so.migrate.dto.response.RefUsageMigrationResponse;
import com.xdp.so.migrate.dto.response.RefUsageMigrationResult;
import com.xdp.so.migrate.service.MigrationMessages;
import com.xdp.so.migrate.service.RefUsageMigrationService;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.models.media.Schema;
import org.junit.jupiter.api.Test;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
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
        Method operation = RefUsageMigrationController.class.getMethod("sync", Long.class, String.class,
                String.class, RefUsageMigrationRequest.class);
        assertEquals(List.of(Permission.ADMIN), List.of(operation.getAnnotation(ActionMapping.class).action()));
        assertFalse(operation.getAnnotation(Operation.class).description().isBlank());
        RequestBody body = operation.getParameters()[3].getAnnotation(RequestBody.class);
        assertTrue(body.required());
        ObjectMapper json = new ObjectMapper();
        assertTrue(json.readTree(body.content()[0].examples()[0].value()).get("checkOnly").asBoolean());
        assertFalse(json.readTree(body.content()[0].examples()[1].value()).get("checkOnly").asBoolean());
    }

    @Test
    void disabledOrWrongKeyCannotCallTheMigrationService() {
        RefUsageMigrationService service = mock(RefUsageMigrationService.class);
        MigrationMessages messages = new MigrationMessages();
        RefUsageMigrationRequest request = new RefUsageMigrationRequest(true, 100, 10);
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        handler.setPrefix("ERR");
        handler.setSeparate("-");
        // Chỉ giả lập bean lookup của shared library; chạy nguyên ResponseUtils và logic kiểm key.
        try (MockedStatic<StaticContextAccessor> beans = mockStatic(StaticContextAccessor.class)) {
            beans.when(() -> StaticContextAccessor.getBean(GlobalExceptionHandler.class)).thenReturn(handler);
            ResponseEntity<?> disabled = new RefUsageMigrationController(service, messages, "")
                    .sync(137L, "test", "test-key", request);
            ResponseEntity<?> invalid = new RefUsageMigrationController(service, messages, "test-key")
                    .sync(137L, "test", "wrong-key", request);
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
        ResponseEntity<?> response = new RefUsageMigrationController(service, new MigrationMessages(), "test-key")
                .sync(137L, "test", "test-key", new RefUsageMigrationRequest(true, 100, 10));
        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody() instanceof BaseResponse<?>);
        JsonNode json = new ObjectMapper().valueToTree(response.getBody());
        assertTrue(json.get("success").asBoolean());
        assertEquals("BLOCKED", json.get("data").get("state").asText());
        assertEquals(0, json.get("data").get("deletedRows").asInt());
    }
}
