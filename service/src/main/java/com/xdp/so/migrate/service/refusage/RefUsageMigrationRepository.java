package com.xdp.so.migrate.service.refusage;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.so.migrate.constant.MigrationConstants.RefUsage;
import com.xdp.so.migrate.dto.refusage.RefUsageMigrationRow;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Chỉ package migrate được đọc chéo schema. Tên schema lấy từ cấu hình và kiểm identifier, dữ liệu dùng bind.
 * Mọi query là batch/cursor có giới hạn; vòng lập kế hoạch không truy cập repository.
 * Chỉ ref_usage của company yêu cầu được ghi, không ghi vào schema Kho.
 */
@Repository
public class RefUsageMigrationRepository {

    private static final String USAGE_SCOPE = """
            company_id = :cid AND ((source_type = 'SO' AND target_type = 'DO')
                OR (source_type = 'DO' AND target_type = 'INV-GI'))
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final String salesSchema;
    private final String inventorySchema;

    public RefUsageMigrationRepository(NamedParameterJdbcTemplate jdbc,
                                      @Value("${DB_SCHEMA:scm_so_service}") String salesSchema,
                                      @Value("${migration.ref-usage.inventory-schema:scm_inv_service}")
                                      String inventorySchema) {
        this.jdbc = jdbc;
        this.salesSchema = identifier(salesSchema);
        this.inventorySchema = identifier(inventorySchema);
    }

    /**
     * Khóa bảo trì ngắn, NOWAIT: nếu workflow/ghi sổ đang chạy thì dừng trước khi đọc/xóa.
     * ACCESS EXCLUSIVE trên SO chặn cả reader legacy tính lượng trước khi ghi; không để reader lấy ảnh cũ
     * rồi chờ qua commit mới ghi delta. NOWAIT gặp transaction đang chạy sẽ dừng ngay, tránh deadlock HTTP.
     * Kho chỉ cần quyền SELECT: không LOCK/UPDATE schema Kho. Sau khi khóa SO, kiểm pg_locks để phát hiện
     * GI đang ghi sổ dở (usage SO có thể đã commit nhưng transaction Kho chưa commit). GI bắt đầu sau đó
     * phải chờ tại API record của SO và sẽ kiểm lại usage mới sau commit. Vận hành phải tạm dừng writer cũ
     * chưa có API record; không dùng endpoint này thay công cụ bảo trì tồn hoặc sửa chứng từ.
     */
    public void lockForSync() {
        try {
            jdbc.getJdbcTemplate().execute("LOCK TABLE " + salesSchema + ".so_header, "
                    + salesSchema + ".so_transaction, " + salesSchema + ".do_header, "
                    + salesSchema + ".do_transaction, " + salesSchema + ".ref_usage IN ACCESS EXCLUSIVE MODE NOWAIT");
        } catch (DataAccessException exception) {
            // Spring JDBC các phiên bản có thể phân loại LOCK NOWAIT khác nhau; giữ cùng lỗi bận nghiệp vụ.
            if (exception.getMostSpecificCause() instanceof SQLException sql && "55P03".equals(sql.getSQLState())) {
                throw new CannotAcquireLockException("Sales document reader or writer is in progress", exception);
            }
            throw exception;
        }
        Boolean inventoryBusy = jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM pg_catalog.pg_locks l
                    JOIN pg_catalog.pg_class c ON c.oid = l.relation
                    JOIN pg_catalog.pg_namespace n ON n.oid = c.relnamespace
                    WHERE n.nspname = :schema
                        AND c.relname IN ('inv_header', 'inv_transaction', 'item_warehouse_history')
                        AND l.database = (SELECT oid FROM pg_catalog.pg_database WHERE datname = current_database())
                        AND l.granted AND l.pid <> pg_backend_pid() AND l.mode <> 'AccessShareLock')
                """, Map.of("schema", inventorySchema), Boolean.class);
        if (Boolean.TRUE.equals(inventoryBusy)) {
            throw new CannotAcquireLockException("Inventory writer is in progress");
        }
    }

    /** Đọc cả trạng thái không dùng làm nguồn để phát hiện GI/DO đang trỏ vào nguồn đã hủy/xóa. */
    public List<MigrationDocument> readSalesDocuments(Long companyId, boolean orders, int limit) {
        String table = orders ? "so" : "do";
        String references = orders ? "NULL::bigint AS ref_id, NULL::text AS ref_code, NULL::text AS ref_header_code"
                : "t.ref_id, t.ref_code, t.ref_header_code";
        String sql = """
                SELECT :type AS document_type, t.id, t.code, t.header_id, h.code AS header_code,
                    t.header_code AS stored_header_code, h.status AS header_status, t.status AS line_status,
                    %s, i.code AS item_code, i.name AS item_name, s.code AS site_code,
                    w.code AS warehouse_code, t.location_id, TRUE AS posted, t.unit, t.quantity
                FROM %s.%s_transaction t
                LEFT JOIN %s.%s_header h ON h.company_id = t.company_id AND h.id = t.header_id
                LEFT JOIN %s.item i ON i.company_id = t.company_id AND i.id = t.item_id
                LEFT JOIN %s.site s ON s.company_id = t.company_id AND s.id = t.site_id
                LEFT JOIN %s.warehouse w ON w.company_id = t.company_id AND w.id = t.warehouse_id
                WHERE t.company_id = :cid ORDER BY t.id LIMIT :limit
                """.formatted(references, salesSchema, table, salesSchema, table,
                inventorySchema, inventorySchema, inventorySchema);
        return readDocuments(sql, Map.of("cid", companyId, "type", orders ? "SO" : "DO", "limit", limit + 1), limit);
    }

    /**
     * Usage DO–GI chỉ theo GI đã ghi sổ, loại phiếu đảo và bản gốc đã đảo.
     * GI chỉ release cho Picking chưa phải thực xuất. Không đưa GI nháp/chờ vào ref_usage đã dùng.
     */
    public List<MigrationDocument> readIssues(Long companyId, int limit) {
        String sql = """
                SELECT 'INV-GI' AS document_type, t.id, t.code, t.inv_header_id AS header_id,
                    h.code AS header_code, h.code AS stored_header_code,
                    h.status AS header_status, t.status AS line_status, t.ref_id, t.ref_code, t.ref_header_code,
                    i.code AS item_code, i.name AS item_name, s.code AS site_code, w.code AS warehouse_code,
                    t.location_id, t.unit, t.quantity,
                    EXISTS (SELECT 1 FROM %1$s.item_warehouse_history history
                        WHERE history.company_id = t.company_id AND history.inv_header_id = h.id
                            AND history.inv_transaction_id = t.id AND history.status = 1) AS posted
                FROM %1$s.inv_transaction t
                JOIN %1$s.inv_header h ON h.company_id = t.company_id AND h.id = t.inv_header_id
                LEFT JOIN %1$s.item i ON i.company_id = t.company_id AND i.id = t.item_id
                LEFT JOIN %1$s.site s ON s.company_id = t.company_id AND s.id = t.site_id
                LEFT JOIN %1$s.warehouse w ON w.company_id = t.company_id AND w.id = t.warehouse_id
                WHERE t.company_id = :cid AND h.trans_type = 'GI-SO' AND h.status = 1 AND t.status = 1
                    AND COALESCE(h.canceled, FALSE) = FALSE
                    AND (h.ref_type IS NULL OR h.ref_type <> 'DOCUMENT-CANCEL')
                    AND COALESCE(NULLIF(h.data, '')::jsonb ->> 'wmsGiExecutionState', '') <> 'RELEASED_FOR_PICKING'
                    AND NOT EXISTS (SELECT 1 FROM %1$s.inv_header reversal
                        WHERE reversal.company_id = h.company_id AND reversal.ref_code = h.code
                            AND reversal.ref_type = 'DOCUMENT-CANCEL' AND reversal.status = 1)
                ORDER BY t.id LIMIT :limit
                """.formatted(inventorySchema);
        return readDocuments(sql, Map.of("cid", companyId, "limit", limit + 1), limit);
    }

    private List<MigrationDocument> readDocuments(String sql, Map<String, ?> parameters, int limit) {
        // LIMIT được đưa xuống PostgreSQL; không tải toàn bảng rồi mới cắt danh sách Java.
        try (Stream<MigrationDocument> rows = jdbc.queryForStream(sql, parameters,
                RefUsageMigrationRepository::document)) {
            return rows.limit((long) limit + 1).toList();
        }
    }

    private static MigrationDocument document(ResultSet row, int index) throws SQLException {
        return new MigrationDocument(row.getString("document_type"), row.getObject("id", Long.class),
                row.getString("code"), row.getObject("header_id", Long.class), row.getString("header_code"),
                row.getString("stored_header_code"), row.getObject("header_status", Integer.class),
                row.getObject("line_status", Integer.class), row.getObject("ref_id", Long.class),
                row.getString("ref_code"), row.getString("ref_header_code"), row.getString("item_code"),
                row.getString("item_name"), row.getString("site_code"), row.getString("warehouse_code"),
                row.getObject("location_id", Long.class), row.getBoolean("posted"),
                row.getString("unit"), row.getBigDecimal("quantity"));
    }

    /** Item và tất cả cạnh active được đọc một cursor; Item inactive vẫn dùng để đối soát lịch sử. */
    public Map<String, MigrationItem> readItems(Long companyId, Set<String> codes) {
        if (codes.isEmpty()) {
            return Map.of();
        }
        String sql = """
                SELECT i.id, i.code, i.name, i.unit, x.id AS exchange_id, x.from_unit, x.to_unit, x.rate,
                    x.whole_quantity_only
                FROM %1$s.item i LEFT JOIN %1$s.item_exchange x
                    ON x.company_id = i.company_id AND x.item_id = i.id AND x.status = 1
                WHERE i.company_id = :cid AND i.code IN (:codes) ORDER BY i.id, x.id
                """.formatted(inventorySchema);
        Map<String, MigrationItem> result = new HashMap<>();
        jdbc.query(sql, Map.of("cid", companyId, "codes", codes), row -> {
            String code = row.getString("code");
            MigrationItem item = result.get(code);
            if (item == null) {
                item = new MigrationItem(row.getLong("id"), code, row.getString("name"), row.getString("unit"),
                        new ArrayList<>());
                result.put(code, item);
            }
            if (row.getObject("exchange_id") != null) {
                item.exchanges().add(new MigrationItem.Exchange(row.getString("from_unit"), row.getString("to_unit"),
                        row.getBigDecimal("rate"), row.getBoolean("whole_quantity_only")));
            }
        });
        return result;
    }

    public long countExisting(Long companyId) {
        Long result = jdbc.queryForObject("SELECT count(*) FROM " + salesSchema + ".ref_usage WHERE " + USAGE_SCOPE,
                Map.of("cid", companyId), Long.class);
        return result == null ? 0 : result;
    }

    public record QuantityStorage(String column, Integer precision, Integer scale) {
        public boolean accepts(BigDecimal value) {
            BigDecimal normalized = value.stripTrailingZeros();
            return precision == null || scale != null && Math.max(normalized.scale(), 0) <= scale
                    && normalized.precision() - normalized.scale() <= precision - scale;
        }
    }

    /** Không để JDBC/PostgreSQL làm tròn ngầm theo scale của ref_usage đang triển khai. */
    public List<QuantityStorage> readQuantityStorage() {
        return jdbc.query("""
                SELECT column_name, numeric_precision, numeric_scale FROM information_schema.columns
                WHERE table_schema = :schema AND table_name = 'ref_usage'
                    AND column_name IN ('quantity', 'base_quantity') ORDER BY column_name
                """, Map.of("schema", salesSchema), (row, index) -> new QuantityStorage(row.getString(1),
                row.getObject(2, Integer.class), row.getObject(3, Integer.class)));
    }

    /**
     * Điểm ghi duy nhất: delete đúng hai cặp trong tenant rồi insert batch trong transaction của service.
     * Không dùng dữ liệu ref_usage cũ để tính lại, nên chạy lặp không cộng dồn và xóa được orphan/duplicate cũ.
     * Lỗi bất kỳ batch nào rollback cả delete và insert; không commit Connection thủ công.
     */
    public int replace(RequestContext context, List<RefUsageMigrationRow> rows) {
        int deleted = jdbc.update("DELETE FROM " + salesSchema + ".ref_usage WHERE " + USAGE_SCOPE,
                Map.of("cid", context.getCompanyId()));
        String insert = "INSERT INTO " + salesSchema + ".ref_usage " + """
                (id, company_id, source_type, source_code, source_trans_id, target_type, target_code, target_trans_id,
                    quantity, unit, base_quantity, base_unit, status,
                    create_by, update_by, create_date, modified_date, version)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?, ?, ?, 0)
                """;
        jdbc.getJdbcTemplate().batchUpdate(insert, rows, RefUsage.INSERT_BATCH_SIZE, (statement, row) -> {
            statement.setLong(1, SnowflakeId.getInstance().nextId());
            statement.setLong(2, context.getCompanyId());
            statement.setString(3, row.sourceType());
            statement.setString(4, row.sourceCode());
            statement.setLong(5, row.sourceTransId());
            statement.setString(6, row.targetType());
            statement.setString(7, row.targetCode());
            statement.setLong(8, row.targetTransId());
            statement.setBigDecimal(9, row.quantity());
            statement.setString(10, row.unit());
            statement.setBigDecimal(11, row.baseQuantity());
            statement.setString(12, row.baseUnit());
            statement.setString(13, context.getRequester());
            statement.setString(14, context.getRequester());
            statement.setTimestamp(15, Timestamp.from(context.getRequestTime()));
            statement.setTimestamp(16, Timestamp.from(context.getRequestTime()));
        });
        return deleted;
    }

    private static String identifier(String value) {
        if (value == null || !value.matches("[a-z_][a-z0-9_]*")) {
            throw new IllegalArgumentException("Invalid migration schema configuration");
        }
        return value;
    }
}
