package com.xdp.so.intergration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.dto.BaseResponse;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.exceptions.GlobalExceptionHandler;
import com.xdp.lib.utils.ResponseUtils;
import com.xdp.lib.utils.StaticContextAccessor;
import com.xdp.scm_inv.sdk.dto.BaseTransactionDTO;
import com.xdp.so.config.RestClientConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.web.client.RestClient;
import org.mockito.MockedStatic;

import java.io.IOException;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mockStatic;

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

    @ParameterizedTest
    @CsvSource({"200,false", "400,false", "422,false", "400,true"})
    void preservesTheDetailedStockErrorFromTheApplicationHttpClient(int status, boolean cancel) throws Exception {
        String soCode = "SO-202610302-100032";
        String detail = "SO SO-202610302-100032, dòng SO-202610302-000032_SOT_699347528608256, "
                + "hàng hóa TB0042 - Dầu máy, nhà máy NM - Nhà máy SMP, kho WH002 - Kho Nguyên vật Liệu: "
                + "không có tồn cấp kho phù hợp để giữ hàng. Yêu cầu 5 CHA; đơn vị tồn gốc CHA. "
                + "Vui lòng kiểm tra đúng hàng/nhà máy/kho và dữ liệu tồn trước khi gửi lại.";
        String response = new ObjectMapper().writeValueAsString(Map.of(
                "code", "8689", "success", false, "message", detail));

        try (Fixture fixture = new Fixture(status, response)) {
            BusinessException failure = assertThrows(BusinessException.class, () -> {
                if (cancel) {
                    fixture.client().release(context, soCode, "AUTO", lines);
                } else {
                    fixture.client().reserve(context, soCode, "AUTO", lines);
                }
            });

            assertEquals("3203", failure.getCode());
            assertEquals(List.of(soCode, detail), List.of(failure.getArgs()));
            assertEquals(1, fixture.calls.get());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Item TB0042 at warehouse WH002 has no matching warehouse stock; requested 5 CHA.",
            "ສິນຄ້າ TB0042 ໃນສາງ WH002 ມີຈຳນວນບໍ່ພຽງພໍ: 5 CHA."
    })
    void preservesEnglishAndLaoWarehouseMessages(String detail) throws Exception {
        String response = new ObjectMapper().writeValueAsString(Map.of("code", "8689", "message", detail));

        try (Fixture fixture = new Fixture(400, response)) {
            BusinessException failure = assertThrows(BusinessException.class,
                    () -> fixture.client().reserve(context, "SO-001", "AUTO", lines));

            assertEquals("3203", failure.getCode());
            assertEquals(detail, failure.getArgs()[1]);
            assertEquals(1, fixture.calls.get());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"vi", "en", "lo"})
    void rendersTheWarehouseRejectionInTheFinalSoApiResponse(String language) throws Exception {
        String detail = "SO SO-202610302-100032 / TB0042 - Dầu máy / NM / WH002: 5 CHA.";
        String response = new ObjectMapper().writeValueAsString(Map.of("code", "8689", "message", detail));
        GlobalExceptionHandler errors = new GlobalExceptionHandler();
        errors.setPrefix("scm-so");
        errors.setSeparate(".");

        // Chỉ thay lookup bean cấu hình mã lỗi; vẫn dùng formatter/ResponseUtils thật của API SO.
        // Không mở Spring context, workflow hay database trong bài kiểm tra lỗi HTTP này.
        try (Fixture fixture = new Fixture(400, response);
             MockedStatic<StaticContextAccessor> beans = mockStatic(StaticContextAccessor.class)) {
            beans.when(() -> StaticContextAccessor.getBean(GlobalExceptionHandler.class)).thenReturn(errors);
            LocaleContextHolder.setLocale(Locale.forLanguageTag(language));
            BusinessException failure = assertThrows(BusinessException.class,
                    () -> fixture.client().reserve(context, "SO-202610302-100032", "AUTO", lines));

            ResponseEntity<?> result = ResponseUtils.handlerException(failure);
            BaseResponse<?> body = (BaseResponse<?>) result.getBody();

            assertEquals(400, result.getStatusCode().value());
            assertEquals("scm-so.3203", body.getCode());
            assertFalse(body.isSuccess());
            assertTrue(body.getMessage().contains(detail));
            assertFalse(body.getMessage().contains("so_header.inventory.rejected"));
            assertFalse(body.getMessage().contains("Function to convert body not set"));
            assertEquals(language, fixture.language.get());
            assertEquals(1, fixture.calls.get());
        } finally {
            LocaleContextHolder.resetLocaleContext();
        }
    }

    private static final class Fixture implements AutoCloseable {
        private final HttpServer server;
        private final AtomicInteger calls = new AtomicInteger();
        private final AtomicReference<String> path = new AtomicReference<>();
        private final AtomicReference<String> company = new AtomicReference<>();
        private final AtomicReference<String> body = new AtomicReference<>();
        private final AtomicReference<String> language = new AtomicReference<>();

        private Fixture(int status, String response) throws IOException {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", request -> {
                try (request) {
                    calls.incrementAndGet();
                    path.set(request.getRequestURI().getPath());
                    company.set(request.getRequestHeaders().getFirst("cid"));
                    language.set(request.getRequestHeaders().getFirst("Accept-Language"));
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
            // Dùng status handler thật của ứng dụng: lỗi 4xx không có bộ giải mã body do Spring gắn sẵn.
            // RestClient mặc định có bộ giải mã body nên test cũ chưa bao phủ lỗi 4xx của cấu hình ứng dụng.
            RestClient applicationClient = new RestClientConfig()
                    .restClientBuilder(new JdkClientHttpRequestFactory()).build();
            SoInventoryReservationClient client = new SoInventoryReservationClient(
                    applicationClient, new ObjectMapper());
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
