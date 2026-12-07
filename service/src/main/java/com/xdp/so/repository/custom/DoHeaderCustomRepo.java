package com.xdp.so.repository.custom;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_inv.sdk.utils.DateUtils;
import com.xdp.scm_inv.sdk.utils.DbSanitizer;
import com.xdp.so.dto.DoHeaderDTO;
import com.xdp.so.utils.ApplicationConstants;
import com.xdp.so.utils.ApplicationConstants.EntityType;
import com.xdp.so.utils.StringUtils;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.sql.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;


@Service
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DoHeaderCustomRepo extends BaseHeaderCustomRepo<DoHeaderDTO> {

    @Override
    protected String getName() {
        return DoHeaderCustomRepo.class.getSimpleName();
    }

    @Override
    protected String getTableName() {
        return EntityType.do_header.getValue();
    }

    @Override
    public StringBuilder getInsertSql() {
        StringBuilder sql = new StringBuilder();
        String textSymbol = "(" + StringUtils.generateSymbolByQuantity(35, "?") + ")";
        sql.append("INSERT INTO {db_schema}.do_header( \n");
        sql.append("company_id, create_by, create_date, modified_date, status, update_by, version, \n");
        sql.append("id, code, name, type, ref_code, related_ref, sale_group_id, sale_org_id, sales_style, \n");
        sql.append("trans_code, trans_type, trans_date, transaction, period, customer_code, contract_no, \n");
        sql.append("document_no, document_date, currency, exchange_type, exchange_rate_effect_date, \n");
        sql.append("exchange_rate, total_amount, requester, delivery_status, description, responsible_id, is_keep_stock) \n");
        sql.append("VALUES ").append(textSymbol).append(" \n");

        return new StringBuilder(sql.toString().replace("{db_schema}", getDBSchema()));
    }

    @Override
    public StringBuilder getUpdateSql() {
        String sql = """
                UPDATE {db_schema}.do_header SET \s
                update_by = ?, modified_date = ?, version = ?, status = ?, \s
                name = ?, type = ?, ref_code = ?, related_ref = ?, sale_group_id = ?, sale_org_id = ?, sales_style = ?, \s
                trans_code = ?, trans_type = ?, trans_date = ?, transaction = ?, period = ?, customer_code = ?, contract_no = ?, \s
                document_no = ?, document_date = ?, currency = ?, exchange_type = ?, exchange_rate_effect_date = ?, \s
                exchange_rate = ?, total_amount = ?, requester = ?, delivery_status = ?, description = ?, responsible_id = ?, is_keep_stock = ? \s
                WHERE company_id = ? AND id = ? \s
                """;

        return new StringBuilder(sql.replace("{db_schema}", getDBSchema()));
    }

    @Override
    public StringBuilder getDeleteSql() {
        String sql = "DELETE FROM {db_schema}.do_header WHERE company_id = ? AND id = ?";
        return new StringBuilder(sql.replace("{db_schema}", getDBSchema()));
    }

    @Override
    public StringBuilder getDeleteOtherSql() {
        return null;
    }

    public void updateAmount(Connection connection, RequestContext context, DoHeaderDTO record) {
        updateFields(connection, context, record,
                Map.of("total_amount", record.getTotalAmount()));
    }

    public void updateStatus(Connection connection, RequestContext context, DoHeaderDTO record) {
        updateFields(connection, context, record,
                Map.of("status", record.getStatus()));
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

    public void processSaveAll(Connection connection, RequestContext context, List<DoHeaderDTO> records) {
        XDPBaseBatchSaver.processSaveAll(
                connection,
                context,
                records,
                getName(),
                this,
                this::insertPrePared,
                this::updatePrePared,
                DoHeaderDTO::isNew, // Kiem tra dieu kien tao moi
                record -> record.setId(Optional.ofNullable(record.getId()).orElse(snowflakeId.nextId()))  // Bo sung them cua Insert neu chua co ID tu tao ID
        );
    }

    private void insertPrePared(PreparedStatement preparedStatement, RequestContext context, DoHeaderDTO dto) throws SQLException {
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
        preparedStatement.setObject(10, DbSanitizer.clean(dto.getName()));
        preparedStatement.setObject(11, DbSanitizer.clean(dto.getType()));
        preparedStatement.setObject(12, DbSanitizer.clean(dto.getRefCode()));
        preparedStatement.setObject(13, DbSanitizer.clean(dto.getRelatedRef()));
        preparedStatement.setObject(14, dto.getSaleGroupId());
        preparedStatement.setObject(15, dto.getSaleOrgId());
        preparedStatement.setObject(16, DbSanitizer.clean(dto.getSalesStyle()));
        preparedStatement.setObject(17, DbSanitizer.clean(dto.getTransCode()));
        preparedStatement.setObject(18, DbSanitizer.clean(dto.getTransType()));
        preparedStatement.setObject(19, DateUtils.toTimestamp(dto.getTransDate()));
        preparedStatement.setObject(20, DbSanitizer.clean(dto.getTransaction()));
        preparedStatement.setObject(21, DbSanitizer.clean(dto.getPeriod()));
        preparedStatement.setObject(22, DbSanitizer.clean(dto.getCustomerCode()));
        preparedStatement.setObject(23, DbSanitizer.clean(dto.getContractNo()));
        preparedStatement.setObject(24, DbSanitizer.clean(dto.getDocumentNo()));
        preparedStatement.setObject(25, DateUtils.toTimestamp(dto.getDocumentDate()));
        preparedStatement.setObject(26, DbSanitizer.clean(dto.getCurrency()));
        preparedStatement.setObject(27, DbSanitizer.clean(dto.getExchangeType()));
        preparedStatement.setObject(28, DateUtils.toTimestamp(dto.getExchangeRateEffectDate()));
        preparedStatement.setObject(29, dto.getExchangeRate());
        preparedStatement.setObject(30, dto.getTotalAmount());
        preparedStatement.setObject(31, DbSanitizer.clean(dto.getRequester()));
        preparedStatement.setObject(32, DbSanitizer.clean(dto.getDeliveryStatus()));
        preparedStatement.setObject(33, DbSanitizer.clean(dto.getDescription()));
        preparedStatement.setObject(34, DbSanitizer.clean(dto.getResponsibleId()));
        preparedStatement.setObject(35, Boolean.TRUE.equals(dto.getIsKeepStock()));
    }

    private void updatePrePared(PreparedStatement preparedStatement, RequestContext context, DoHeaderDTO dto) throws SQLException {
        Timestamp now = new Timestamp(System.currentTimeMillis());

        preparedStatement.setObject(1, DbSanitizer.clean(context.getRequester()));
        preparedStatement.setObject(2, now, Types.TIMESTAMP);
        preparedStatement.setObject(3, Optional.ofNullable(dto.getVersion()).orElse(0L) + 1);
        preparedStatement.setObject(4, dto.getStatus());
        preparedStatement.setObject(5, DbSanitizer.clean(dto.getName()));
        preparedStatement.setObject(6, DbSanitizer.clean(dto.getType()));
        preparedStatement.setObject(7, DbSanitizer.clean(dto.getRefCode()));
        preparedStatement.setObject(8, DbSanitizer.clean(dto.getRelatedRef()));
        preparedStatement.setObject(9, dto.getSaleGroupId());
        preparedStatement.setObject(10, dto.getSaleOrgId());
        preparedStatement.setObject(11, DbSanitizer.clean(dto.getSalesStyle()));
        preparedStatement.setObject(12, DbSanitizer.clean(dto.getTransCode()));
        preparedStatement.setObject(13, DbSanitizer.clean(dto.getTransType()));
        preparedStatement.setObject(14, DateUtils.toTimestamp(dto.getTransDate()));
        preparedStatement.setObject(15, DbSanitizer.clean(dto.getTransaction()));
        preparedStatement.setObject(16, DbSanitizer.clean(dto.getPeriod()));
        preparedStatement.setObject(17, DbSanitizer.clean(dto.getCustomerCode()));
        preparedStatement.setObject(18, DbSanitizer.clean(dto.getContractNo()));
        preparedStatement.setObject(19, DbSanitizer.clean(dto.getDocumentNo()));
        preparedStatement.setObject(20, DateUtils.toTimestamp(dto.getDocumentDate()));
        preparedStatement.setObject(21, DbSanitizer.clean(dto.getCurrency()));
        preparedStatement.setObject(22, DbSanitizer.clean(dto.getExchangeType()));
        preparedStatement.setObject(23, DateUtils.toTimestamp(dto.getExchangeRateEffectDate()));
        preparedStatement.setObject(24, dto.getExchangeRate());
        preparedStatement.setObject(25, dto.getTotalAmount());
        preparedStatement.setObject(26, DbSanitizer.clean(dto.getRequester()));
        preparedStatement.setObject(27, DbSanitizer.clean(dto.getDeliveryStatus()));
        preparedStatement.setObject(28, DbSanitizer.clean(dto.getDescription()));
        preparedStatement.setObject(29, DbSanitizer.clean(dto.getResponsibleId()));
        preparedStatement.setObject(30, Boolean.TRUE.equals(dto.getIsKeepStock()));
        preparedStatement.setObject(31, context.getCompanyId());
        preparedStatement.setObject(32, dto.getId());
    }

}
