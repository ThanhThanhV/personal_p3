package com.xdp.so.repository.custom;

import com.xdp.lib.dto.RequestContext;
import com.xdp.scm_inv.sdk.utils.DateUtils;
import com.xdp.scm_inv.sdk.utils.DbSanitizer;
import com.xdp.so.dto.SoHeaderDTO;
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
public class SoHeaderCustomRepo extends BaseHeaderCustomRepo<SoHeaderDTO> {

    @Override
    protected String getName() {
        return SoHeaderCustomRepo.class.getSimpleName();
    }

    @Override
    protected String getTableName() {
        return EntityType.so_header.getValue();
    }

    @Override
    public StringBuilder getInsertSql() {
        StringBuilder sql = new StringBuilder();
        String textSymbol = "(" + StringUtils.generateSymbolByQuantity(53, "?") + ")";
        sql.append("INSERT INTO {db_schema}.so_header( \n");
        sql.append("company_id, create_by, create_date, modified_date, status, update_by, version, \n");
        sql.append("id, code, name, type, sale_group_id, sale_org_id, sales_style, trans_code, trans_type, \n");
        sql.append("transaction, customer_code, customer_id, document_date, contract_no, debt_limit, applicable_price, currency, sap_so_doc, \n");
        sql.append("distribution_channel_id, division_id, sale_office_id, broker_id, ship_to_id, payment_method, payment_term_id, \n        incoterm_version, incoterm, pol, pod, exchange_type, exchange_rate_effect_date, exchange_rate, payment_deadline, shipping_date, invoice_cancel_date, \n");
        sql.append("total_amount_before_tax, total_amount_after_tax, requester, order_status, description, responsible_id, data, configs, cashflow_type_id, reference_document, is_keep_stock) \n");
        sql.append("VALUES ").append(textSymbol).append(" \n");

        return new StringBuilder(sql.toString().replace("{db_schema}", getDBSchema()));
    }

    @Override
    public StringBuilder getUpdateSql() {
        String sql = """
                UPDATE {db_schema}.so_header SET \s
                update_by = ?, modified_date = ?, version = ?, status = ?, \s
                name = ?, type = ?, sale_group_id = ?, sale_org_id = ?, sales_style = ?, trans_code = ?, trans_type = ?, \s
                transaction = ?, customer_code = ?, customer_id = ?, document_date = ?, contract_no = ?, debt_limit = ?, applicable_price = ?, currency = ?, sap_so_doc = ?, \s
                distribution_channel_id = ?, division_id = ?, sale_office_id = ?, broker_id = ?, ship_to_id = ?, payment_method = ?, payment_term_id = ?, \s
                incoterm_version = ?, incoterm = ?, pol = ?, pod = ?, exchange_type = ?, exchange_rate_effect_date = ?, exchange_rate = ?, payment_deadline = ?, shipping_date = ?, \s
                invoice_cancel_date = ?, total_amount_before_tax = ?, total_amount_after_tax = ?, requester = ?, \s
                order_status = ?, description = ?, responsible_id = ?, data = ?, configs = ?, cashflow_type_id = ?, reference_document = ?, is_keep_stock = ? \s
                WHERE company_id = ? AND id = ? \s
                """;

        return new StringBuilder(sql.replace("{db_schema}", getDBSchema()));
    }

    @Override
    public StringBuilder getDeleteSql() {
        String sql = "DELETE FROM {db_schema}.so_header WHERE company_id = ? AND id = ?";
        return new StringBuilder(sql.replace("{db_schema}", getDBSchema()));
    }

    @Override
    public StringBuilder getDeleteOtherSql() {
        return null;
    }

    public void updateAmount(Connection connection, RequestContext context, SoHeaderDTO record) {
        updateFields(connection, context, record,
                Map.of("total_amount_before_tax", record.getTotalAmountBeforeTax()));
    }

    public void updateStatus(Connection connection, RequestContext context, SoHeaderDTO record) {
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

    public void processSaveAll(Connection connection, RequestContext context, List<SoHeaderDTO> records) {
        XDPBaseBatchSaver.processSaveAll(
                connection,
                context,
                records,
                getName(),
                this,
                this::insertPrePared,
                this::updatePrePared,
                SoHeaderDTO::isNew, // Kiem tra dieu kien tao moi
                record -> record.setId(Optional.ofNullable(record.getId()).orElse(snowflakeId.nextId()))  // Bo sung them cua Insert neu chua co ID tu tao ID
        );
    }

    private void insertPrePared(PreparedStatement preparedStatement, RequestContext context, SoHeaderDTO dto) throws SQLException {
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
        preparedStatement.setObject(12, dto.getSaleGroupId());
        preparedStatement.setObject(13, dto.getSaleOrgId());
        preparedStatement.setObject(14, DbSanitizer.clean(dto.getSalesStyle()));
        preparedStatement.setObject(15, DbSanitizer.clean(dto.getTransCode()));
        preparedStatement.setObject(16, DbSanitizer.clean(dto.getTransType()));
        preparedStatement.setObject(17, DbSanitizer.clean(dto.getTransaction()));
        preparedStatement.setObject(18, DbSanitizer.clean(dto.getCustomerCode()));
        preparedStatement.setObject(19, dto.getCustomerId());
        preparedStatement.setObject(20, DateUtils.toTimestamp(dto.getDocumentDate()));
        preparedStatement.setObject(21, DbSanitizer.clean(dto.getContractNo()));
        preparedStatement.setObject(22, DbSanitizer.clean(dto.getDebtLimit()));
        preparedStatement.setObject(23, DbSanitizer.clean(dto.getApplicablePrice()));
        preparedStatement.setObject(24, DbSanitizer.clean(dto.getCurrency()));
        preparedStatement.setObject(25, DbSanitizer.clean(dto.getSapSoDoc()));
        preparedStatement.setObject(26, dto.getDistributionChannelId());
        preparedStatement.setObject(27, dto.getDivisionId());
        preparedStatement.setObject(28, dto.getSaleOfficeId());
        preparedStatement.setObject(29, dto.getBrokerId());
        preparedStatement.setObject(30, dto.getShipToId());
        preparedStatement.setObject(31, DbSanitizer.clean(dto.getPaymentMethod()));
        preparedStatement.setObject(32, dto.getPaymentTermId());
        preparedStatement.setObject(33, DbSanitizer.clean(dto.getIncotermVersion()));
        preparedStatement.setObject(34, DbSanitizer.clean(dto.getIncoterm()));
        preparedStatement.setObject(35, DbSanitizer.clean(dto.getPol()));
        preparedStatement.setObject(36, DbSanitizer.clean(dto.getPod()));
        preparedStatement.setObject(37, DbSanitizer.clean(dto.getExchangeType()));
        preparedStatement.setObject(38, DateUtils.toTimestamp(dto.getExchangeRateEffectDate()));
        preparedStatement.setObject(39, dto.getExchangeRate());
        preparedStatement.setObject(40, DateUtils.toTimestamp(dto.getPaymentDeadline()));
        preparedStatement.setObject(41, DateUtils.toTimestamp(dto.getShippingDate()));
        preparedStatement.setObject(42, DateUtils.toTimestamp(dto.getInvoiceCancelDate()));
        preparedStatement.setObject(43, dto.getTotalAmountBeforeTax());
        preparedStatement.setObject(44, dto.getTotalAmountAfterTax());
        preparedStatement.setObject(45, DbSanitizer.clean(dto.getRequester()));
        preparedStatement.setObject(46, DbSanitizer.clean(dto.getOrderStatus()));
        preparedStatement.setObject(47, DbSanitizer.clean(dto.getDescription()));
        preparedStatement.setObject(48, DbSanitizer.clean(dto.getResponsibleId()));
        setJson(preparedStatement, 49, dto.getData());
        setJson(preparedStatement, 50, dto.getConfigs());
        preparedStatement.setObject(51, dto.getCashflowTypeId());
        preparedStatement.setObject(52, DbSanitizer.clean(dto.getReferenceDocument()));
        preparedStatement.setObject(53, Boolean.TRUE.equals(dto.getIsKeepStock()));
    }

    private void updatePrePared(PreparedStatement preparedStatement, RequestContext context, SoHeaderDTO dto) throws SQLException {
        Timestamp now = new Timestamp(System.currentTimeMillis());

        preparedStatement.setObject(1, DbSanitizer.clean(context.getRequester()));
        preparedStatement.setObject(2, now, Types.TIMESTAMP);
        preparedStatement.setObject(3, Optional.ofNullable(dto.getVersion()).orElse(0L) + 1);
        preparedStatement.setObject(4, dto.getStatus());
        preparedStatement.setObject(5, DbSanitizer.clean(dto.getName()));
        preparedStatement.setObject(6, DbSanitizer.clean(dto.getType()));
        preparedStatement.setObject(7, dto.getSaleGroupId());
        preparedStatement.setObject(8, dto.getSaleOrgId());
        preparedStatement.setObject(9, DbSanitizer.clean(dto.getSalesStyle()));
        preparedStatement.setObject(10, DbSanitizer.clean(dto.getTransCode()));
        preparedStatement.setObject(11, DbSanitizer.clean(dto.getTransType()));
        preparedStatement.setObject(12, DbSanitizer.clean(dto.getTransaction()));
        preparedStatement.setObject(13, DbSanitizer.clean(dto.getCustomerCode()));
        preparedStatement.setObject(14, dto.getCustomerId());
        preparedStatement.setObject(15, DateUtils.toTimestamp(dto.getDocumentDate()));
        preparedStatement.setObject(16, DbSanitizer.clean(dto.getContractNo()));
        preparedStatement.setObject(17, DbSanitizer.clean(dto.getDebtLimit()));
        preparedStatement.setObject(18, DbSanitizer.clean(dto.getApplicablePrice()));
        preparedStatement.setObject(19, DbSanitizer.clean(dto.getCurrency()));
        preparedStatement.setObject(20, DbSanitizer.clean(dto.getSapSoDoc()));
        preparedStatement.setObject(21, dto.getDistributionChannelId());
        preparedStatement.setObject(22, dto.getDivisionId());
        preparedStatement.setObject(23, dto.getSaleOfficeId());
        preparedStatement.setObject(24, dto.getBrokerId());
        preparedStatement.setObject(25, dto.getShipToId());
        preparedStatement.setObject(26, DbSanitizer.clean(dto.getPaymentMethod()));
        preparedStatement.setObject(27, dto.getPaymentTermId());
        preparedStatement.setObject(28, DbSanitizer.clean(dto.getIncotermVersion()));
        preparedStatement.setObject(29, DbSanitizer.clean(dto.getIncoterm()));
        preparedStatement.setObject(30, DbSanitizer.clean(dto.getPol()));
        preparedStatement.setObject(31, DbSanitizer.clean(dto.getPod()));
        preparedStatement.setObject(32, DbSanitizer.clean(dto.getExchangeType()));
        preparedStatement.setObject(33, DateUtils.toTimestamp(dto.getExchangeRateEffectDate()));
        preparedStatement.setObject(34, dto.getExchangeRate());
        preparedStatement.setObject(35, DateUtils.toTimestamp(dto.getPaymentDeadline()));
        preparedStatement.setObject(36, DateUtils.toTimestamp(dto.getShippingDate()));
        preparedStatement.setObject(37, DateUtils.toTimestamp(dto.getInvoiceCancelDate()));
        preparedStatement.setObject(38, dto.getTotalAmountBeforeTax());
        preparedStatement.setObject(39, dto.getTotalAmountAfterTax());
        preparedStatement.setObject(40, DbSanitizer.clean(dto.getRequester()));
        preparedStatement.setObject(41, DbSanitizer.clean(dto.getOrderStatus()));
        preparedStatement.setObject(42, DbSanitizer.clean(dto.getDescription()));
        preparedStatement.setObject(43, DbSanitizer.clean(dto.getResponsibleId()));
        setJson(preparedStatement, 44, dto.getData());
        setJson(preparedStatement, 45, dto.getConfigs());
        preparedStatement.setObject(46, dto.getCashflowTypeId());
        preparedStatement.setObject(47, DbSanitizer.clean(dto.getReferenceDocument()));
        preparedStatement.setObject(48, Boolean.TRUE.equals(dto.getIsKeepStock()));
        preparedStatement.setObject(49, context.getCompanyId());
        preparedStatement.setObject(50, dto.getId());
    }
}
