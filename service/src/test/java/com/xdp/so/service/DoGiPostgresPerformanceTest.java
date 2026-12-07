package com.xdp.so.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xdp.so.repository.DoHeaderRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** EXPLAIN trên dữ liệu giả lập và index từ entity thật; không suy ra SLA production từ thời gian máy local. */
@EnabledIfEnvironmentVariable(named = "DO_GI_TEST_PG_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/scm_do_gi_test")
class DoGiPostgresPerformanceTest {
    private static final Logger LOG = LoggerFactory.getLogger(DoGiPostgresPerformanceTest.class);

    @Test
    void headerAndCountUseSourceIndexesWithThousandsOfDoHeaders() throws Exception {
        try (DoGiPostgresTestSupport db = new DoGiPostgresTestSupport()) {
            seedBulk(db);
            NamedParameterJdbcTemplate jdbc = new NamedParameterJdbcTemplate(
                    new DriverManagerDataSource(db.url, "scm_do_gi_test", ""));
            Query query = DoHeaderRepo.class.getMethod("searchForRef", Long.class, String.class,
                    boolean.class, Pageable.class).getAnnotation(Query.class);
            MapSqlParameterSource parameters = new MapSqlParameterSource().addValue("cid", 137L)
                    .addValue("keyword", "#").addValue("remainingStock", true);
            String search = query.value().replace("{h-schema}", db.schema + ".") + " LIMIT 20";
            String count = query.countQuery().replace("{h-schema}", db.schema + ".");
            List<Long> ids = jdbc.query(search, parameters, (row, index) -> row.getLong("id"));
            assertEquals(20, ids.size());
            assertEquals(Long.valueOf(3000), jdbc.queryForObject(count, parameters, Long.class));

            String searchPlan = jdbc.queryForObject("EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON) " + search,
                    parameters, String.class);
            String countPlan = jdbc.queryForObject("EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON) " + count,
                    parameters, String.class);
            assertIndexedSourceLookup(searchPlan);
            assertIndexedSourceLookup(countPlan);
            Path evidence = Path.of(System.getProperty("java.io.tmpdir"), "scm-do-gi-postgres-18.6", "evidence");
            Files.createDirectories(evidence);
            Files.writeString(evidence.resolve("search-for-ref-plan.json"), searchPlan);
            Files.writeString(evidence.resolve("search-for-ref-count-plan.json"), countPlan);
            JsonNode searchJson = new ObjectMapper().readTree(searchPlan).get(0);
            JsonNode countJson = new ObjectMapper().readTree(countPlan).get(0);
            LOG.info("DO reference EXPLAIN: 3000 headers, 12000 lines, 18000 usages; searchMs={}, countMs={}",
                    searchJson.get("Execution Time"), countJson.get("Execution Time"));
        }
    }

    private void assertIndexedSourceLookup(String plan) throws Exception {
        assertNotNull(plan);
        JsonNode json = new ObjectMapper().readTree(plan);
        List<String> indexes = json.findValuesAsText("Index Name");
        assertTrue(indexes.stream().anyMatch(name -> name.startsWith("ref_usage_")), indexes.toString());
        // Count có thể scan/hash tập dòng DO một lượt; không ép planner dùng index khi scan ít tốn hơn.
        // Bắt buộc lookup usage theo nguồn bằng index, không scan toàn ref_usage cho mỗi dòng DO.
        assertFalse(plan.contains("\"Index Cond\": \"(concat("));
    }

    private void seedBulk(DoGiPostgresTestSupport db) throws Exception {
        try (Connection connection = db.connection(); Statement sql = connection.createStatement()) {
            sql.execute("""
                    INSERT INTO %s.do_header(id, company_id, code, name, status, trans_date, period, currency,
                        exchange_rate, create_date, version)
                    SELECT 100000 + g, 137, 'DO-PERF-' || LPAD(g::text, 5, '0'), 'Performance DO', 1,
                        TIMESTAMPTZ '2026-10-28 00:00:00+00', '2026-10', 'VND', 1,
                        TIMESTAMPTZ '2026-10-28 00:00:00+00', 0
                    FROM generate_series(1, 3000) g
                    """.formatted(db.schema));
            sql.execute("""
                    INSERT INTO %s.do_transaction(id, company_id, code, header_id, header_code, item_id, site_id,
                        warehouse_id, unit, quantity, status, version)
                    SELECT 200000 + g*4+n, 137, 'DOT-PERF-' || g || '-' || n, 100000+g,
                        'DO-PERF-' || LPAD(g::text, 5, '0'), 10, 20, 30, 'PCS', 100, 1, 0
                    FROM generate_series(1, 3000) g CROSS JOIN generate_series(0, 3) n
                    """.formatted(db.schema));
            sql.execute("""
                    INSERT INTO %s.ref_usage(id, company_id, source_type, source_code, source_trans_id, target_type,
                        target_code, target_trans_id, quantity, unit, base_quantity, base_unit, status, version)
                    SELECT 1000000+g*8+n*2+u, 137, 'DO', 'DO-PERF-' || LPAD(g::text, 5, '0'),
                        200000+g*4+n, 'INV-GI', 'GI-PERF-' || u, 200000+g*4+n, 50, 'PCS', 50, 'PCS', 1, 0
                    FROM generate_series(1, 3000) g CROSS JOIN generate_series(0, 2) n
                        CROSS JOIN generate_series(0, 1) u
                    """.formatted(db.schema));
            sql.execute("ANALYZE " + db.schema + ".do_header");
            sql.execute("ANALYZE " + db.schema + ".do_transaction");
            sql.execute("ANALYZE " + db.schema + ".ref_usage");
        }
    }
}
