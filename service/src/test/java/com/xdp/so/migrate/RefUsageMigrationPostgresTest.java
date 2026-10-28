package com.xdp.so.migrate;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.so.migrate.dto.request.RefUsageMigrationRequest;
import com.xdp.so.migrate.dto.response.RefUsageMigrationResult;
import com.xdp.so.migrate.repository.RefUsageMigrationRepository;
import com.xdp.so.migrate.service.MigrationMessages;
import com.xdp.so.migrate.service.RefUsageMigrationPlanner;
import com.xdp.so.migrate.service.RefUsageMigrationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Query PostgreSQL thật và transaction thật; chỉ DB loopback test, schema UUID, tuyệt đối không H2/dev. */
@EnabledIfEnvironmentVariable(named = "DO_GI_TEST_PG_URL", matches = ".+")
class RefUsageMigrationPostgresTest {
    private final String suffix = UUID.randomUUID().toString().replace("-", "");
    private final String sales = "migrate_so_" + suffix;
    private final String inventory = "migrate_inv_" + suffix;
    private final RequestContext context = RequestContext.of(137L, "migration-test");
    private DriverManagerDataSource dataSource;
    private DataSourceTransactionManager transactionManager;
    private JdbcTemplate jdbc;
    private RefUsageMigrationService service;

    @BeforeEach
    void initializeIsolatedSchemas() {
        String url = System.getenv("DO_GI_TEST_PG_URL");
        if (url == null || !url.matches("jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/scm_do_gi_test")) {
            throw new IllegalArgumentException("Only isolated loopback scm_do_gi_test is permitted");
        }
        dataSource = new DriverManagerDataSource(url, "scm_do_gi_test", "");
        transactionManager = new DataSourceTransactionManager(dataSource);
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("CREATE SCHEMA " + sales);
        jdbc.execute("CREATE SCHEMA " + inventory);
        jdbc.execute("CREATE TABLE " + sales + ".so_header(company_id bigint, id bigint, code text, status int)");
        jdbc.execute("CREATE TABLE " + sales + ".do_header(LIKE " + sales + ".so_header)");
        String line = "(company_id bigint, id bigint, code text, header_id bigint, header_code text, status int, "
                + "item_id bigint, site_id bigint, warehouse_id bigint, location_id bigint, quantity numeric, unit text)";
        jdbc.execute("CREATE TABLE " + sales + ".so_transaction" + line);
        jdbc.execute("CREATE TABLE " + sales + ".do_transaction(LIKE " + sales + ".so_transaction)");
        jdbc.execute("ALTER TABLE " + sales + ".do_transaction ADD ref_id bigint, ADD ref_code text, ADD ref_header_code text");
        jdbc.execute("CREATE TABLE " + sales + ".ref_usage(id bigint PRIMARY KEY, company_id bigint, "
                + "source_type text, source_code text, source_trans_id bigint, target_type text, target_code text, "
                + "target_trans_id bigint, quantity numeric(38,12), unit text, base_quantity numeric(38,12), base_unit text, "
                + "status int, create_by text, update_by text, create_date timestamptz, modified_date timestamptz, version bigint, "
                + "UNIQUE(company_id,source_type,source_code,source_trans_id,target_type,target_code,target_trans_id))");
        jdbc.execute("CREATE TABLE " + inventory + ".inv_header(company_id bigint, id bigint, code text, status int, "
                + "trans_type text, ref_type text, ref_code text, canceled boolean, data text)");
        jdbc.execute("CREATE TABLE " + inventory + ".inv_transaction(company_id bigint, id bigint, code text, inv_header_id bigint, "
                + "status int, item_id bigint, site_id bigint, warehouse_id bigint, location_id bigint, "
                + "quantity numeric, unit text, ref_id bigint, ref_code text, ref_header_code text)");
        jdbc.execute("CREATE TABLE " + inventory + ".item(company_id bigint, id bigint, code text, name text, unit text)");
        jdbc.execute("CREATE TABLE " + inventory + ".site(company_id bigint, id bigint, code text, status int)");
        jdbc.execute("CREATE TABLE " + inventory + ".warehouse(company_id bigint, id bigint, code text)");
        jdbc.execute("CREATE TABLE " + inventory + ".item_exchange(company_id bigint, id bigint, item_id bigint, status int, "
                + "from_unit text, to_unit text, rate numeric, whole_quantity_only boolean)");
        jdbc.execute("CREATE TABLE " + inventory + ".item_warehouse_history(company_id bigint, inv_header_id bigint, "
                + "inv_transaction_id bigint, status int)");
        MigrationMessages messages = new MigrationMessages();
        RefUsageMigrationRepository repository = new RefUsageMigrationRepository(
                new NamedParameterJdbcTemplate(dataSource), sales, inventory);
        RefUsageMigrationService target = new RefUsageMigrationService(repository,
                new RefUsageMigrationPlanner(messages), messages);
        ProxyFactory proxy = new ProxyFactory(target);
        proxy.setProxyTargetClass(true);
        TransactionInterceptor interceptor = new TransactionInterceptor();
        interceptor.setTransactionManager(transactionManager);
        interceptor.setTransactionAttributeSource(new AnnotationTransactionAttributeSource());
        proxy.addAdvice(interceptor);
        service = (RefUsageMigrationService) proxy.getProxy();
        seed();
    }

    @AfterEach
    void dropOnlyTheIsolatedSchemas() {
        if (jdbc != null) {
            jdbc.execute("DROP SCHEMA IF EXISTS " + sales + " CASCADE");
            jdbc.execute("DROP SCHEMA IF EXISTS " + inventory + " CASCADE");
        }
    }

    @Test
    void checkIsReadOnlyAndSyncReplacesOnlyTheTwoTenantEdgesAndRetriesWithoutAccumulation() {
        RefUsageMigrationResult checked = service.run(context, request(true));
        assertEquals("CHECKED", checked.state());
        assertEquals(2, checked.expectedRows());
        assertEquals(0, checked.deletedRows());
        assertQuantity("999", quantity(1000L));

        RefUsageMigrationResult synced = service.run(context, request(false));
        assertEquals("SYNCED", synced.state());
        assertEquals(2, synced.deletedRows());
        assertEquals(2, synced.insertedRows());
        assertEquals(4, jdbc.queryForObject("SELECT count(*) FROM " + sales + ".ref_usage", Integer.class));
        assertQuantity("777", quantity(1002L));
        assertQuantity("888", quantity(1003L));
        assertQuantity("0.5", jdbc.queryForObject("SELECT quantity FROM " + sales
                + ".ref_usage WHERE company_id=137 AND source_type='DO' AND target_type='INV-GI'", BigDecimal.class));
        assertEquals(2, service.run(context, request(false)).insertedRows());
        assertQuantity("25", jdbc.queryForObject("SELECT sum(base_quantity) FROM " + sales
                + ".ref_usage WHERE company_id=137 AND target_type IN ('DO','INV-GI')", BigDecimal.class));
    }

    @Test
    void anErrorInTheInsertBatchRollsBackTheDeleteAndEarlierRows() {
        jdbc.execute("ALTER TABLE " + sales + ".ref_usage ADD CONSTRAINT fail_gi_insert "
                + "CHECK(target_type <> 'INV-GI') NOT VALID");
        assertThrows(DataIntegrityViolationException.class, () -> service.run(context, request(false)));
        assertQuantity("999", quantity(1000L));
        assertEquals(4, jdbc.queryForObject("SELECT count(*) FROM " + sales + ".ref_usage", Integer.class));
    }

    @Test
    void exceedingSourceOrMissingConversionReturnsDetailedBlockedAndDoesNotReplace() {
        jdbc.update("UPDATE " + sales + ".so_transaction SET quantity=1 WHERE company_id=137");
        RefUsageMigrationResult result = service.run(context, request(false));
        assertEquals("BLOCKED", result.state());
        assertTrue(result.errors().stream().anyMatch(error -> "SOURCE_EXCEEDED".equals(error.code())
                && error.message().contains("SO-1") && error.message().contains("HH-001")
                && error.message().contains("Thép tấm")));
        assertQuantity("999", quantity(1000L));
        jdbc.update("DELETE FROM " + inventory + ".item_exchange");
        assertTrue(service.run(context, request(false)).errors().stream()
                .anyMatch(error -> "CONVERSION_INVALID".equals(error.code())));
        assertQuantity("999", quantity(1000L));
    }

    @Test
    void approvedIssueWithoutStockHistoryBlocksInsteadOfInventingConsumption() {
        jdbc.update("DELETE FROM " + inventory + ".item_warehouse_history");
        RefUsageMigrationResult result = service.run(context, request(false));
        assertTrue(result.errors().stream().anyMatch(error -> "ISSUE_NOT_POSTED".equals(error.code())));
        assertEquals("BLOCKED", result.state());
        assertQuantity("999", quantity(1000L));
    }

    @Test
    void cancelledReversedPendingDraftAndReleasedPickingIssuesDoNotConsumeDelivery() {
        jdbc.update("INSERT INTO " + inventory + ".inv_header VALUES "
                + "(137,101,'GI-CANCELLED',1,'GI-SO',NULL,NULL,true,NULL),"
                + "(137,102,'GI-REVERSED',1,'GI-SO',NULL,NULL,false,NULL),"
                + "(137,103,'GI-REVERSAL',1,'GI-SO','DOCUMENT-CANCEL','GI-REVERSED',false,NULL),"
                + "(137,104,'GI-PENDING',2,'GI-SO',NULL,NULL,false,NULL),"
                + "(137,105,'GI-DRAFT',5,'GI-SO',NULL,NULL,false,NULL),"
                + "(137,106,'GI-PICKING',1,'GI-SO',NULL,NULL,false,'{\"wmsGiExecutionState\":\"RELEASED_FOR_PICKING\"}')");
        jdbc.update("INSERT INTO " + inventory + ".inv_transaction "
                + "SELECT 137,id,code || '.1',id,1,1,2,3,NULL,999,'PCS',10,'DO-10.1','DO-10' FROM "
                + inventory + ".inv_header WHERE id>100");
        assertEquals("SYNCED", service.run(context, request(false)).state());
    }

    @Test
    void warehouseWriterAndLegacySalesReaderCauseNowaitFailureWithoutChangingUsage() throws Exception {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            statement.executeQuery("SELECT id FROM " + inventory + ".inv_header FOR UPDATE").close();
            assertThrows(CannotAcquireLockException.class, () -> service.run(context, request(false)));
            connection.rollback();
            statement.executeQuery("SELECT id FROM " + sales + ".so_transaction").close();
            assertThrows(CannotAcquireLockException.class, () -> service.run(context, request(false)));
            connection.rollback();
        }
        assertQuantity("999", quantity(1000L));
    }

    @Test
    void rowLimitFailsBeforeDeleteInsteadOfPartiallySynchronizing() {
        assertThrows(BusinessException.class,
                () -> service.run(context, new RefUsageMigrationRequest(false, 1, 10)));
        assertQuantity("999", quantity(1000L));
    }

    @Test
    void syncRequiresOnlySelectPermissionAcrossInventorySchemaAndAllowsInactiveHistoricalSite() {
        String role = "migrate_role_" + suffix;
        jdbc.execute("CREATE ROLE " + role);
        try {
            jdbc.execute("GRANT USAGE ON SCHEMA " + sales + "," + inventory + " TO " + role);
            jdbc.execute("GRANT ALL ON ALL TABLES IN SCHEMA " + sales + " TO " + role);
            jdbc.execute("GRANT SELECT ON ALL TABLES IN SCHEMA " + inventory + " TO " + role);
            jdbc.update("UPDATE " + inventory + ".site SET status=0");
            TransactionTemplate transaction = new TransactionTemplate(transactionManager);
            transaction.setIsolationLevelName("ISOLATION_REPEATABLE_READ");
            RefUsageMigrationResult result = transaction.execute(status -> {
                jdbc.execute("SET LOCAL ROLE " + role);
                return service.run(context, request(false));
            });
            assertNotNull(result);
            assertEquals("SYNCED", result.state());
        } finally {
            jdbc.execute("DROP OWNED BY " + role);
            jdbc.execute("DROP ROLE " + role);
        }
    }

    private RefUsageMigrationRequest request(boolean checkOnly) {
        return new RefUsageMigrationRequest(checkOnly, 100, 20);
    }

    private BigDecimal quantity(long id) {
        return jdbc.queryForObject("SELECT quantity FROM " + sales + ".ref_usage WHERE id=?", BigDecimal.class, id);
    }

    private static void assertQuantity(String expected, BigDecimal actual) {
        assertNotNull(actual);
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    private void seed() {
        jdbc.update("INSERT INTO " + inventory + ".item VALUES (137,1,'HH-001','Thép tấm','PCS')");
        jdbc.update("INSERT INTO " + inventory + ".site VALUES (137,2,'SITE-A',1)");
        jdbc.update("INSERT INTO " + inventory + ".warehouse VALUES (137,3,'WH-A')");
        jdbc.update("INSERT INTO " + inventory + ".item_exchange VALUES (137,1,1,1,'BOX','PCS',10,false),"
                + "(138,2,1,1,'BOX','PCS',999,false),(137,3,1,0,'BOX','PCS',999,false)");
        jdbc.update("INSERT INTO " + sales + ".so_header VALUES (137,1,'SO-1',1)");
        jdbc.update("INSERT INTO " + sales + ".do_header VALUES (137,10,'DO-10',1)");
        jdbc.update("INSERT INTO " + sales + ".so_transaction VALUES (137,1,'SO-1.1',1,'SO-1',1,1,2,3,NULL,100,'PCS')");
        jdbc.update("INSERT INTO " + sales + ".do_transaction VALUES "
                + "(137,10,'DO-10.1',10,'DO-10',1,1,2,3,NULL,2,'BOX',1,'SO-1.1','SO-1')");
        jdbc.update("INSERT INTO " + inventory + ".inv_header VALUES (137,100,'GI-100',1,'GI-SO',NULL,NULL,false,NULL)");
        jdbc.update("INSERT INTO " + inventory + ".inv_transaction VALUES "
                + "(137,100,'GI-100.1',100,1,1,2,3,NULL,5,'PCS',10,'DO-10.1','DO-10')");
        jdbc.update("INSERT INTO " + inventory + ".item_warehouse_history VALUES (137,100,100,1)");
        jdbc.update("INSERT INTO " + sales + ".ref_usage (id,company_id,source_type,source_code,source_trans_id,"
                + "target_type,target_code,target_trans_id,quantity,unit,base_quantity,base_unit,status) VALUES "
                + "(1000,137,'SO','SO-1',1,'DO','DO-10',10,999,'PCS',999,'PCS',1),"
                + "(1001,137,'DO','STALE',999,'INV-GI','STALE-GI',999,100,'PCS',100,'PCS',0),"
                + "(1002,137,'SO','SO-1',1,'INV-AR','AR-1',1,777,'PCS',777,'PCS',1),"
                + "(1003,138,'SO','SO-1',1,'DO','DO-10',10,888,'PCS',888,'PCS',1)");
    }
}
