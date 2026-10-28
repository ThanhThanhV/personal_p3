package com.xdp.so.intergration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** HTTP thật localhost: không gọi giữ/nhả trên môi trường dev trong regression test. */
class SoInventoryReservationClientTest {
    private final RequestContext context = RequestContext.of(137L, "tester");
    private final List<BaseTransactionDTO> lines = List.of(BaseTransactionDTO.builder()
            .id(200L).headerId(100L).headerCode("SO-001").itemCode("TPS-000377")
            .siteCode("06QTGINZA").warehouseCode("MLBEP0101").build());

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void acceptsSuccessWithoutDataAndSendsTheWholeBatchOnce(boolean cancel) throws Exception {
        try (Fixture fixture = new Fixture(200, "{\"code\":\"0\"}")) {
            SoInventoryReservationClient client = fixture.client();
            if (cancel) {
                client.release(context, "SO-001", "AUTO", lines);
            } else {
                client.reserve(context, "SO-001", "AUTO", lines);
            }

            assertEquals(1, fixture.calls.get());
            assertEquals("/item-warehouse-allocation/" + (cancel ? "process-cancel" : "process") + "/so/AUTO",
                    fixture.path.get());
            assertEquals("137", fixture.company.get());
            JsonNode body = new ObjectMapper().readTree(fixture.body.get());
            assertEquals("TPS-000377", body.get(0).get("itemCode").asText());
            assertEquals("06QTGINZA", body.get(0).get("siteCode").asText());
            assertEquals("MLBEP0101", body.get(0).get("warehouseCode").asText());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {200, 400})
    void propagatesBusinessRejectionFromBothHttpAndEnvelope(int status) throws Exception {
        try (Fixture fixture = new Fixture(status,
                "{\"code\":\"8501\",\"message\":\"TPS-000377: insufficient stock at MLBEP0101\"}")) {
            BusinessException failure = assertThrows(BusinessException.class,
                    () -> fixture.client().reserve(context, "SO-001", "AUTO", lines));

            assertEquals("3203", failure.getCode());
            assertEquals("SO-001", failure.getArgs()[0]);
            assertEquals("TPS-000377: insufficient stock at MLBEP0101", failure.getArgs()[1]);
            assertEquals(1, fixture.calls.get());
        }
    }

    @ParameterizedTest
    @CsvSource({"200,'{}'", "200,'broken response'", "400,'<html>proxy error</html>'",
            "500,'<html>internal error</html>'"})
    void missingMalformedOrServerErrorResponsesCannotBeTreatedAsSuccess(int status, String response) throws Exception {
        try (Fixture fixture = new Fixture(status, response)) {
            BusinessException failure = assertThrows(BusinessException.class,
                    () -> fixture.client().reserve(context, "SO-001", "AUTO", lines));

            assertEquals("3204", failure.getCode());
            assertEquals(List.of("SO-001"), List.of(failure.getArgs()));
            assertFalse(failure.getMessage().contains("<html>"));
            assertEquals(1, fixture.calls.get());
        }
    }

    @Test
    void cancelledRequestCannotSilentlyIgnoreAWarehouseRejection() throws Exception {
        try (Fixture fixture = new Fixture(400, "{\"code\":\"8501\",\"message\":\"GI already claimed SO\"}")) {
            BusinessException failure = assertThrows(BusinessException.class,
                    () -> fixture.client().release(context, "SO-001", "AUTO", lines));
            assertEquals("3203", failure.getCode());
        }
    }

    private static final class Fixture implements AutoCloseable {
        private final HttpServer server;
        private final AtomicInteger calls = new AtomicInteger();
        private final AtomicReference<String> path = new AtomicReference<>();
        private final AtomicReference<String> company = new AtomicReference<>();
        private final AtomicReference<String> body = new AtomicReference<>();

        private Fixture(int status, String response) throws IOException {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", request -> {
                try (request) {
                    calls.incrementAndGet();
                    path.set(request.getRequestURI().getPath());
                    company.set(request.getRequestHeaders().getFirst("cid"));
                    body.set(new String(request.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                    byte[] payload = response.getBytes(StandardCharsets.UTF_8);
                    request.getResponseHeaders().set("Content-Type", "application/json");
                    request.sendResponseHeaders(status, payload.length);
                    request.getResponseBody().write(payload);
                }
            });
            server.start();
        }

        private SoInventoryReservationClient client() throws Exception {
            SoInventoryReservationClient client = new SoInventoryReservationClient(RestClient.create());
            Field url = SoInventoryReservationClient.class.getDeclaredField("baseUrl");
            url.setAccessible(true);
            url.set(client, "http://127.0.0.1:" + server.getAddress().getPort());
            Field key = SoInventoryReservationClient.class.getDeclaredField("serviceKey");
            key.setAccessible(true);
            key.set(client, "fixture-key");
            return client;
        }

        @Override
        public void close() {
            server.stop(0);
        }
    }
}
