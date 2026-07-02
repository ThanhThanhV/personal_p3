package com.xdp.so.repository.custom;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_inv.sdk.utils.DbSanitizer;
import com.xdp.so.dto.SoTransactionDTO;
import com.xdp.so.utils.ApplicationConstants;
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
public class SoTransactionCustomRepo extends AbstractSqlProvider {

    @Override
    protected String getName() {
        return SoTransactionCustomRepo.class.getSimpleName();
    }

    @Override
    protected String getTableName() {
        return ApplicationConstants.EntityType.so_transaction.getValue();
    }

    @Override
    public StringBuilder getInsertSql() {
        StringBuilder sql = new StringBuilder();
        String textSymbol = "(" + StringUtils.generateSymbolByQuantity(30, "?") + ")";
        sql.append("INSERT INTO {db_schema}.so_transaction( \n");
        sql.append("company_id, create_by, create_date, modified_date, status, update_by, version, \n");
        sql.append("id, code, header_id, header_code, item_code, item_name, site_code, warehouse_code, \n");
        sql.append("unit, tax_code, tax_rate, quantity, unit_cost, price_rule_id, selling_price, discount_rule_id, \n");
        sql.append("discount_value, discount_amount, discount_price, total_amount_before_tax, total_amount_after_tax, \n");
        sql.append("description, data) \n");
        sql.append("VALUES ").append(textSymbol).append(" \n");

        return new StringBuilder(sql.toString().replace("{db_schema}", getDBSchema()));
    }

    @Override
    public StringBuilder getUpdateSql() {
        String sql = """
                UPDATE {db_schema}.so_transaction SET \s
                update_by = ?, modified_date = ?, version = ?, status = ?, \s
                item_code = ?, item_name = ?, site_code = ?, warehouse_code = ?, unit = ?, quantity = ?, \s
                tax_code = ?, tax_rate = ?, unit_cost = ?, price_rule_id = ?, selling_price = ?, discount_rule_id = ?, \s
                discount_value = ?, discount_amount = ?, discount_price = ?, total_amount_before_tax = ?, total_amount_after_tax = ?, \s
                description = ?, data = ? \s
                WHERE company_id = ? AND id = ? \s
                """;

        return new StringBuilder(sql.replace("{db_schema}", getDBSchema()));
    }

    @Override
    public StringBuilder getDeleteSql() {
        String sql = "DELETE FROM {db_schema}.so_transaction WHERE company_id = ? AND id = ?";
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

    public void processSaveAll(Connection connection, RequestContext context, List<SoTransactionDTO> records) {
        XDPBaseBatchSaver.processSaveAll(
                connection,
                context,
                records,
                getName(),
                this,
                this::insertPrePared,
                this::updatePrePared,
                SoTransactionDTO::isNew, // Kiem tra dieu kien tao moi
                record -> record.setId(Optional.ofNullable(record.getId()).orElse(snowflakeId.nextId()))  // Bo sung them cua Insert neu chua co ID tu tao ID
        );
    }


    private void insertPrePared(PreparedStatement preparedStatement, RequestContext context, SoTransactionDTO dto) throws SQLException {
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
        preparedStatement.setObject(12, DbSanitizer.clean(dto.getItemCode()));
        preparedStatement.setObject(13, DbSanitizer.clean(dto.getItemName()));
        preparedStatement.setObject(14, DbSanitizer.clean(dto.getSiteCode()));
        preparedStatement.setObject(15, DbSanitizer.clean(dto.getWarehouseCode()));
        preparedStatement.setObject(16, DbSanitizer.clean(dto.getUnit()));
        preparedStatement.setObject(17, DbSanitizer.clean(dto.getTaxCode()));
        preparedStatement.setObject(18, dto.getTaxRate());
        preparedStatement.setObject(19, dto.getQuantity());
        preparedStatement.setObject(20, dto.getUnitCost());
        preparedStatement.setObject(21, dto.getPriceRuleId());
        preparedStatement.setObject(22, dto.getSellingPrice());
        preparedStatement.setObject(23, dto.getDiscountRuleId());
        preparedStatement.setObject(24, dto.getDiscountValue());
        preparedStatement.setObject(25, dto.getDiscountAmount());
        preparedStatement.setObject(26, dto.getDiscountPrice());
        preparedStatement.setObject(27, dto.getTotalAmountBeforeTax());
        preparedStatement.setObject(28, dto.getTotalAmountAfterTax());
        preparedStatement.setObject(29, DbSanitizer.clean(dto.getDescription()));
        setJson(preparedStatement, 30, dto.getData());
    }

    private void updatePrePared(PreparedStatement preparedStatement, RequestContext context, SoTransactionDTO dto) throws SQLException {
        Timestamp now = new Timestamp(System.currentTimeMillis());

        preparedStatement.setObject(1, DbSanitizer.clean(context.getRequester()));
        preparedStatement.setObject(2, now, Types.TIMESTAMP);
        preparedStatement.setObject(3, Optional.ofNullable(dto.getVersion()).orElse(0L) + 1);
        preparedStatement.setObject(4, dto.getStatus());
        preparedStatement.setObject(5, DbSanitizer.clean(dto.getItemCode()));
        preparedStatement.setObject(6, DbSanitizer.clean(dto.getItemName()));
        preparedStatement.setObject(7, DbSanitizer.clean(dto.getSiteCode()));
        preparedStatement.setObject(8, DbSanitizer.clean(dto.getWarehouseCode()));
        preparedStatement.setObject(9, DbSanitizer.clean(dto.getUnit()));
        preparedStatement.setObject(10, DbSanitizer.clean(dto.getTaxCode()));
        preparedStatement.setObject(11, dto.getTaxRate());
        preparedStatement.setObject(12, dto.getQuantity());
        preparedStatement.setObject(13, dto.getUnitCost());
        preparedStatement.setObject(14, dto.getPriceRuleId());
        preparedStatement.setObject(15, dto.getSellingPrice());
        preparedStatement.setObject(16, dto.getDiscountRuleId());
        preparedStatement.setObject(17, dto.getDiscountValue());
        preparedStatement.setObject(18, dto.getDiscountAmount());
        preparedStatement.setObject(19, dto.getDiscountPrice());
        preparedStatement.setObject(20, dto.getTotalAmountBeforeTax());
        preparedStatement.setObject(21, dto.getTotalAmountAfterTax());
        preparedStatement.setObject(22, DbSanitizer.clean(dto.getDescription()));
        setJson(preparedStatement, 23, dto.getData());
        preparedStatement.setObject(24, context.getCompanyId());
        preparedStatement.setObject(25, dto.getId());
    }

}
