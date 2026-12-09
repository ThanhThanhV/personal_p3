package com.xdp.so.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.scm_inv.sdk.api.SharedInvTransactionAPI;
import com.xdp.scm_inv.sdk.api.SharedItemWarehouseAPI;
import com.xdp.md.sdk.dto.ItemDTO;
import com.xdp.md.sdk.dto.ItemExchangeDTO;
import com.xdp.so.intergration.MdItemCatalog;
import com.xdp.scm_inv.sdk.client.SiteClient;
import com.xdp.scm_inv.sdk.client.WarehouseClient;
import com.xdp.scm_inv.sdk.dto.SiteDTO;
import com.xdp.scm_inv.sdk.dto.WarehouseDTO;
import com.xdp.scm_inv.sdk.dto.request.SiteRequest;
import com.xdp.scm_so.sdk.dto.RefUsageSoDTO;
import com.xdp.so.handler.transaction.TransactionProcessor;
import com.xdp.so.model.DoHeader;
import com.xdp.so.model.DoTransaction;
import com.xdp.so.service.support.EntityReferenceResolver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.domain.PageRequest;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * HTTP fixture riêng cho kiểm xuyên service: chạy service/query SO thật trên PostgreSQL riêng,
 * chỉ giả lập master-data Item/Site/kho. Không khởi động application runtime hoặc kết nối hệ thống dùng chung.
 */
@EnabledIfEnvironmentVariable(named = "DO_GI_HTTP_FIXTURE", matches = "true")
class DoGiPostgresHttpFixtureTest {
    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();
    private final RequestContext context = RequestContext.of(137L, "tester");

    @Test
    void servesTheProductionDoServicesForTheInventoryHttpFlowTest() throws Exception {
        try (DoGiPostgresTestSupport db = new DoGiPostgresTestSupport();
             ExecutorService workers = Executors.newFixedThreadPool(4)) {
            seed(db);
            MdItemCatalog items = mock(MdItemCatalog.class);
            when(items.activeItemsWithDetailsByIds(any(RequestContext.class), anySet())).thenReturn(Map.of(11111L,
                    ItemDTO.builder().id(11111L).companyId(137L).code("HH-001").name("Thép tấm").unit("PCS")
                            .exchanges(List.of(ItemExchangeDTO.builder().fromUnit("BOX").toUnit("PCS")
                                    .rate(BigDecimal.TEN).status(1).build())).build()));
            SiteClient sites = mock(SiteClient.class);
            when(sites.getMapByIds(any(RequestContext.class), anySet())).thenReturn(Map.of(
                    999L, SiteDTO.builder().id(999L).code("SITE-A").build()));
            WarehouseClient warehouses = mock(WarehouseClient.class);
            when(warehouses.getMapByIds(any(RequestContext.class), anySet())).thenReturn(Map.of(
                    888L, WarehouseDTO.builder().id(888L).code("WH-A").name("Kho A").build()));
            SharedItemWarehouseAPI exchange = mock(SharedItemWarehouseAPI.class);
            when(exchange.getInfoExchanges(any(RequestContext.class), anyList())).thenReturn(List.of());
            DoTransactionService lines = new DoTransactionService(db.lines, mock(SoHeaderService.class),
                    mock(DoHeaderService.class), mock(TransactionProcessor.class), items, sites, warehouses,
                    exchange, mock(SharedInvTransactionAPI.class), new EntityReferenceResolver(null, null, null), db.usages);
            DoGiRefUsageService usage = db.usageService(items);
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(workers);
            server.createContext("/", request -> handle(request, db, lines, usage));
            Path root = Path.of(System.getProperty("java.io.tmpdir"), "scm-do-gi-postgres-18.6");
            Path stop = root.resolve("http-fixture.stop");
            Files.deleteIfExists(stop);
            server.start();
            Files.writeString(root.resolve("http-fixture.url"), "http://127.0.0.1:" + server.getAddress().getPort());
            try {
                long deadline = System.nanoTime() + 300_000_000_000L;
                while (!Files.exists(stop) && System.nanoTime() < deadline) {
                    Thread.sleep(100);
                }
            } finally {
                server.stop(0);
            }
        }
    }

    private void handle(HttpExchange request, DoGiPostgresTestSupport db, DoTransactionService lines,
                        DoGiRefUsageService usage) throws IOException {
        try (request) {
            if (!"137".equals(request.getRequestHeaders().getFirst("cid"))
                    || !"simulation-key".equals(request.getRequestHeaders().getFirst("key"))) {
                respond(request, 401, "401", null, "Fixture credentials required");
                return;
            }
            byte[] body = request.getRequestBody().readAllBytes();
            Object data;
            try {
                String path = request.getRequestURI().getPath();
                switch (path) {
                    case "/do-transaction/get-by-ids" -> {
                        Set<Long> ids = json.readValue(body, new TypeReference<Set<Long>>() {});
                        data = db.inTransaction(em -> lines.getByIds(context, ids));
                    }
                    case "/do-transaction/get-by-codes" -> {
                        Set<String> codes = json.readValue(body, new TypeReference<Set<String>>() {});
                        data = db.inTransaction(em -> lines.getByCodes(context, codes));
                    }
                    case "/do-transaction/list-by/for-inv" -> {
                        SiteRequest selection = json.readValue(body, SiteRequest.class);
                        data = db.inTransaction(em -> lines.getListByForInv(context, selection));
                    }
                    case "/ref-usage/inventory/validate" -> data = usage.validateDoGiUsages(context, usages(body));
                    case "/ref-usage/inventory/record" -> {
                        usage.recordDoGiUsages(context, usages(body));
                        data = null;
                    }
                    case "/ref-usage/inventory/release" -> {
                        usage.releaseDoGiUsages(context, usages(body));
                        data = null;
                    }
                    case "/do-header/search-for-ref" -> data = db.inTransaction(em ->
                            db.headers.searchForRef(137L, "#", true, PageRequest.of(0, 20)).getContent());
                    case "/so-header/get-by-codes", "/so-header/get-by-ids", "/do-header/get-by-ids" -> data = List.of();
                    default -> {
                        respond(request, 501, "501", null, "Endpoint outside the test flow");
                        return;
                    }
                }
                respond(request, 200, "0", data, null);
            } catch (BusinessException failure) {
                String details = failure.getCode() + " " + Arrays.stream(failure.getArgs())
                        .map(String::valueOf).collect(Collectors.joining(" / "));
                respond(request, 400, failure.getCode(), null, details);
            } catch (RuntimeException failure) {
                respond(request, 500, "500", null, failure.getClass().getSimpleName());
            }
        }
    }

    private List<RefUsageSoDTO> usages(byte[] body) throws IOException {
        return json.readValue(body, new TypeReference<List<RefUsageSoDTO>>() {});
    }

    private void respond(HttpExchange response, int status, String code, Object data, String message) throws IOException {
        byte[] bytes = json.writeValueAsBytes(new Envelope(code, data, message));
        response.getResponseHeaders().set("Content-Type", "application/json");
        response.sendResponseHeaders(status, bytes.length);
        response.getResponseBody().write(bytes);
    }

    private record Envelope(String code, Object data, String message) {
    }

    private void seed(DoGiPostgresTestSupport db) {
        db.inTransaction(em -> {
            em.persist(DoHeader.builder().id(201L).companyId(137L).code("DO-001").name("DO HTTP test")
                    .transDate(Instant.parse("2026-10-28T00:00:00Z")).period("2026-10")
                    .currency("VND").exchangeRate(BigDecimal.ONE).status(1).build());
            em.persist(DoTransaction.builder().id(200L).companyId(137L).headerId(201L).headerCode("DO-001")
                    .code("DO-001-1").itemId(11111L).siteId(999L).warehouseId(888L).unit("BOX")
                    .quantity(BigDecimal.TEN).status(1).build());
            return null;
        });
    }
}
