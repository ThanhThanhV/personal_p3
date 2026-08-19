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
        String textSymbol = "(" + StringUtils.generateSymbolByQuantity(39, "?") + ")";
        sql.append("INSERT INTO {db_schema}.so_transaction( \n");
        sql.append("company_id, create_by, create_date, modified_date, status, update_by, version, \n");
        sql.append("id, code, header_id, header_code, item_id, item_name, site_id, warehouse_id, \n");
        sql.append("lot_id, location_id, unit, tax_code, tax_rate, quantity, unit_cost, price_rule_id, selling_price, discount_rule_id, \n");
        sql.append("discount_value, discount_amount, discount_price, total_amount_before_tax, total_amount_after_tax, \n");
        sql.append("description, data, po_item, first_delivery_date, last_delivery_date, latest_shipping_date, pol, pod, original_price) \n");
        sql.append("VALUES ").append(textSymbol).append(" \n");

        return new StringBuilder(sql.toString().replace("{db_schema}", getDBSchema()));
    }

    @Override
    public StringBuilder getUpdateSql() {
        String sql = """
                UPDATE {db_schema}.so_transaction SET \s
                update_by = ?, modified_date = ?, version = ?, status = ?, \s
                item_id = ?, item_name = ?, site_id = ?, warehouse_id = ?, lot_id = ?, location_id = ?, unit = ?, quantity = ?, \s
                tax_code = ?, tax_rate = ?, unit_cost = ?, price_rule_id = ?, selling_price = ?, discount_rule_id = ?, \s
                discount_value = ?, discount_amount = ?, discount_price = ?, total_amount_before_tax = ?, total_amount_after_tax = ?, \s
                description = ?, data = ?, po_item = ?, first_delivery_date = ?, last_delivery_date = ?, latest_shipping_date = ?, pol = ?, pod = ?, \s
                original_price = ? \s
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
        preparedStatement.setObject(12, dto.getItemId());
        preparedStatement.setObject(13, DbSanitizer.clean(dto.getItemName()));
        preparedStatement.setObject(14, dto.getSiteId());
        preparedStatement.setObject(15, dto.getWarehouseId());
        preparedStatement.setObject(16, dto.getLotId());
        preparedStatement.setObject(17, dto.getLocationId());
        preparedStatement.setObject(18, DbSanitizer.clean(dto.getUnit()));
        preparedStatement.setObject(19, DbSanitizer.clean(dto.getTaxCode()));
        preparedStatement.setObject(20, dto.getTaxRate());
        preparedStatement.setObject(21, dto.getQuantity());
        preparedStatement.setObject(22, dto.getUnitCost());
        preparedStatement.setObject(23, dto.getPriceRuleId());
        preparedStatement.setObject(24, dto.getSellingPrice());
        preparedStatement.setObject(25, dto.getDiscountRuleId());
        preparedStatement.setObject(26, dto.getDiscountValue());
        preparedStatement.setObject(27, dto.getDiscountAmount());
        preparedStatement.setObject(28, dto.getDiscountPrice());
        preparedStatement.setObject(29, dto.getTotalAmountBeforeTax());
        preparedStatement.setObject(30, dto.getTotalAmountAfterTax());
        preparedStatement.setObject(31, DbSanitizer.clean(dto.getDescription()));
        setJson(preparedStatement, 32, dto.getData());
        preparedStatement.setObject(33, DbSanitizer.clean(dto.getPoItem()));
        preparedStatement.setObject(34, dto.getFirstDeliveryDate() == null ? null : Timestamp.from(dto.getFirstDeliveryDate()), Types.TIMESTAMP);
        preparedStatement.setObject(35, dto.getLastDeliveryDate() == null ? null : Timestamp.from(dto.getLastDeliveryDate()), Types.TIMESTAMP);
        preparedStatement.setObject(36, dto.getLatestShippingDate() == null ? null : Timestamp.from(dto.getLatestShippingDate()), Types.TIMESTAMP);
        preparedStatement.setObject(37, DbSanitizer.clean(dto.getPol()));
        preparedStatement.setObject(38, DbSanitizer.clean(dto.getPod()));
        preparedStatement.setObject(39, dto.getOriginalPrice());
    }

    private void updatePrePared(PreparedStatement preparedStatement, RequestContext context, SoTransactionDTO dto) throws SQLException {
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
        preparedStatement.setObject(13, DbSanitizer.clean(dto.getTaxCode()));
        preparedStatement.setObject(14, dto.getTaxRate());
        preparedStatement.setObject(15, dto.getUnitCost());
        preparedStatement.setObject(16, dto.getPriceRuleId());
        preparedStatement.setObject(17, dto.getSellingPrice());
        preparedStatement.setObject(18, dto.getDiscountRuleId());
        preparedStatement.setObject(19, dto.getDiscountValue());
        preparedStatement.setObject(20, dto.getDiscountAmount());
        preparedStatement.setObject(21, dto.getDiscountPrice());
        preparedStatement.setObject(22, dto.getTotalAmountBeforeTax());
        preparedStatement.setObject(23, dto.getTotalAmountAfterTax());
        preparedStatement.setObject(24, DbSanitizer.clean(dto.getDescription()));
        setJson(preparedStatement, 25, dto.getData());
        preparedStatement.setObject(26, DbSanitizer.clean(dto.getPoItem()));
        preparedStatement.setObject(27, dto.getFirstDeliveryDate() == null ? null : Timestamp.from(dto.getFirstDeliveryDate()), Types.TIMESTAMP);
        preparedStatement.setObject(28, dto.getLastDeliveryDate() == null ? null : Timestamp.from(dto.getLastDeliveryDate()), Types.TIMESTAMP);
        preparedStatement.setObject(29, dto.getLatestShippingDate() == null ? null : Timestamp.from(dto.getLatestShippingDate()), Types.TIMESTAMP);
        preparedStatement.setObject(30, DbSanitizer.clean(dto.getPol()));
        preparedStatement.setObject(31, DbSanitizer.clean(dto.getPod()));
        preparedStatement.setObject(32, dto.getOriginalPrice());
        preparedStatement.setObject(33, context.getCompanyId());
        preparedStatement.setObject(34, dto.getId());
    }

}
