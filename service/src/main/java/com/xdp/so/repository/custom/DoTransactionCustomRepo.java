package com.xdp.so.repository.custom;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_inv.sdk.utils.DbSanitizer;
import com.xdp.so.dto.DoTransactionDTO;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.ApplicationConstants.EntityType;
import com.xdp.so.utils.StringUtils;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.sql.*;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DoTransactionCustomRepo extends AbstractSqlProvider {

    @Override
    protected String getName() {
        return DoTransactionCustomRepo.class.getSimpleName();
    }

    @Override
    protected String getTableName() {
        return EntityType.do_transaction.getValue();
    }

    @Override
    public StringBuilder getInsertSql() {
        StringBuilder sql = new StringBuilder();
        String textSymbol = "(" + StringUtils.generateSymbolByQuantity(33, "?") + ")";
        sql.append("INSERT INTO {db_schema}.do_transaction( \n");
        sql.append("company_id, create_by, create_date, modified_date, status, update_by, version, \n");
        sql.append("id, code, header_id, header_code, ref_id, ref_code, ref_header_code, \n");
        sql.append("item_id, item_name, site_id, warehouse_id, \n");
        sql.append("lot_id, location_id, unit, quantity, used_qty_at_time, remain_qty_at_time, unit_cost, \n");
        sql.append("tax_code, amount_before_tax, amount_after_tax, discount, \n");
        sql.append("total_amount, total_tax_amount, description, is_keep_stock) \n");
        sql.append("VALUES ").append(textSymbol).append(" \n");

        return new StringBuilder(sql.toString().replace("{db_schema}", getDBSchema()));
    }

    @Override
    public StringBuilder getUpdateSql() {
        String sql = """
                UPDATE {db_schema}.do_transaction SET \s
                update_by = ?, modified_date = ?, version = ?, status = ?, \s
                item_id = ?, item_name = ?, site_id = ?, warehouse_id = ?, lot_id = ?, location_id = ?, \s
                unit = ?, quantity = ?, used_qty_at_time = ?, remain_qty_at_time = ?, unit_cost = ?, \s
                tax_code = ?, amount_before_tax = ?, amount_after_tax = ?, \s
                discount = ?, total_amount = ?, total_tax_amount = ?, description = ?, is_keep_stock = ? \s
                WHERE company_id = ? AND id = ? \s
                """;

        return new StringBuilder(sql.replace("{db_schema}", getDBSchema()));
    }

    @Override
    public StringBuilder getDeleteSql() {
        String sql = "DELETE FROM {db_schema}.do_transaction WHERE company_id = ? AND id = ?";
        return new StringBuilder(sql.replace("{db_schema}", getDBSchema()));
    }

    @Override
    public StringBuilder getDeleteOtherSql() {
        return null;
    }

    public void deleteByIds(Connection connection, RequestContext context, Set<Long> ids) {
        XDPBaseBatchSaver.processDeleteAll(
                connection,
                context,
                ids,
                getName(),
                this,
                this::deletePrepared
        );
    }

    public void processSaveAll(Connection connection, RequestContext context, List<DoTransactionDTO> records) {
        XDPBaseBatchSaver.processSaveAll(
                connection,
                context,
                records,
                getName(),
                this,
                this::insertPrePared,
                this::updatePrePared,
                DoTransactionDTO::isNew, // Kiem tra dieu kien tao moi
                record -> record.setId(Optional.ofNullable(record.getId()).orElse(snowflakeId.nextId()))  // Bo sung them cua Insert neu chua co ID tu tao ID
        );
    }

    private void insertPrePared(PreparedStatement preparedStatement, RequestContext context, DoTransactionDTO dto) throws SQLException {
        Timestamp createdAt = new Timestamp(System.currentTimeMillis());
        Timestamp updatedAt = new Timestamp(createdAt.getTime() + 1);

        preparedStatement.setObject(1, context.getCompanyId());
        preparedStatement.setObject(2, DbSanitizer.clean(context.getRequester()));
        preparedStatement.setObject(3, createdAt, Types.TIMESTAMP);
        preparedStatement.setObject(4, updatedAt, Types.TIMESTAMP);
        preparedStatement.setObject(5, Optional.ofNullable(dto.getStatus()).orElse(ApplicationConstants.STATE_ACTIVE));
        preparedStatement.setObject(6, DbSanitizer.clean(context.getRequester()));
        preparedStatement.setObject(7, 0);
        preparedStatement.setObject(8, dto.getId());
        preparedStatement.setObject(9, DbSanitizer.clean(dto.getCode()));
        preparedStatement.setObject(10, dto.getHeaderId());
        preparedStatement.setObject(11, DbSanitizer.clean(dto.getHeaderCode()));
        preparedStatement.setObject(12, dto.getRefId());
        preparedStatement.setObject(13, DbSanitizer.clean(dto.getRefCode()));
        preparedStatement.setObject(14, DbSanitizer.clean(dto.getRefHeaderCode()));
        preparedStatement.setObject(15, dto.getItemId());
        preparedStatement.setObject(16, DbSanitizer.clean(dto.getItemName()));
        preparedStatement.setObject(17, dto.getSiteId());
        preparedStatement.setObject(18, dto.getWarehouseId());
        preparedStatement.setObject(19, dto.getLotId());
        preparedStatement.setObject(20, dto.getLocationId());
        preparedStatement.setObject(21, DbSanitizer.clean(dto.getUnit()));
        preparedStatement.setObject(22, dto.getQuantity());
        preparedStatement.setObject(23, dto.getUsedQtyAtTime());
        preparedStatement.setObject(24, dto.getRemainQtyAtTime());
        preparedStatement.setObject(25, dto.getUnitCost());
        preparedStatement.setObject(26, DbSanitizer.clean(dto.getTaxCode()));
        preparedStatement.setObject(27, dto.getAmountBeforeTax());
        preparedStatement.setObject(28, dto.getAmountAfterTax());
        preparedStatement.setObject(29, dto.getDiscount());
        preparedStatement.setObject(30, dto.getTotalAmount());
        preparedStatement.setObject(31, dto.getTotalTaxAmount());
        preparedStatement.setObject(32, DbSanitizer.clean(dto.getDescription()));
        preparedStatement.setObject(33, Boolean.TRUE.equals(dto.getIsKeepStock()));
    }

    private void updatePrePared(PreparedStatement preparedStatement, RequestContext context, DoTransactionDTO dto) throws SQLException {
        Timestamp now = new Timestamp(System.currentTimeMillis());

        preparedStatement.setObject(1, DbSanitizer.clean(context.getRequester()));
        preparedStatement.setObject(2, now, Types.TIMESTAMP);
        preparedStatement.setObject(3, Optional.ofNullable(dto.getVersion()).orElse(0L) + 1);
        preparedStatement.setObject(4, dto.getStatus());
        preparedStatement.setObject(5, dto.getItemId());
        preparedStatement.setObject(6, DbSanitizer.clean(dto.getItemName()));
        preparedStatement.setObject(7, dto.getSiteId());
        preparedStatement.setObject(8, dto.getWarehouseId());
        preparedStatement.setObject(9, dto.getLotId());
        preparedStatement.setObject(10, dto.getLocationId());
        preparedStatement.setObject(11, DbSanitizer.clean(dto.getUnit()));
        preparedStatement.setObject(12, dto.getQuantity());
        preparedStatement.setObject(13, dto.getUsedQtyAtTime());
        preparedStatement.setObject(14, dto.getRemainQtyAtTime());
        preparedStatement.setObject(15, dto.getUnitCost());
        preparedStatement.setObject(16, DbSanitizer.clean(dto.getTaxCode()));
        preparedStatement.setObject(17, dto.getAmountBeforeTax());
        preparedStatement.setObject(18, dto.getAmountAfterTax());
        preparedStatement.setObject(19, dto.getDiscount());
        preparedStatement.setObject(20, dto.getTotalAmount());
        preparedStatement.setObject(21, dto.getTotalTaxAmount());
        preparedStatement.setObject(22, DbSanitizer.clean(dto.getDescription()));
        preparedStatement.setObject(23, Boolean.TRUE.equals(dto.getIsKeepStock()));
        preparedStatement.setObject(24, context.getCompanyId());
        preparedStatement.setObject(25, dto.getId());
    }

}
