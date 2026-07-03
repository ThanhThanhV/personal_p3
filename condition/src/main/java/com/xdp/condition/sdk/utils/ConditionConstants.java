package com.xdp.condition.sdk.utils;

import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.utils.BusinessState;
import com.xdp.lib.utils.Constants;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Set;

public class ConditionConstants extends Constants {

    public static final int ACTIVE = 1;

    public static final String REF_PRICE_RULE = "PRICE_RULE";
    public static final String REF_DISCOUNT_RULE = "DISCOUNT_RULE";

    public static final String REF_PRICE_RULE_LINE = "PRICE_RULE_LINE";
    public static final String REF_DISCOUNT_RULE_LINE = "DISCOUNT_RULE_LINE";

    public static final String NODE_GROUP = "group";
    public static final String NODE_CONDITION = "condition";

    public static final String OP_AND = "AND";
    public static final String OP_OR = "OR";

    public static final String RANK = "LEVEL_DESC_PRIORITY_DESC_FROM_DATE_DESC";

    public static final String APPLY_TYPE_ALL = "ALL";
    public static final String APPLY_TYPE_ITEM = "ITEM";
    public static final String APPLY_TYPE_ITEM_PRICE = "ITEM_PRICE";
    public static final String APPLY_TYPE_ITEM_GROUP = "ITEM_GROUP";

    // Quantity / Amount
    public static final String QUANTITY = "quantity";
    public static final String AMOUNT = "amount";

    // Price list
    public static final String PRICE_SOURCE_PRICE_RULE = "PRICE_RULE";
    public static final String PRICE_SOURCE_ITEM_PRICE = "ITEM_PRICE";
    public static final String PRICE_SOURCE_ITEM_PRICE_NOT_FOUND = "ITEM_PRICE_NOT_FOUND";
    public static final String PRICE_SOURCE_ORIGINAL_PRICE = "ORIGINAL_PRICE";

    public static final String ORIGINAL_PRICE = "ORIGINAL_PRICE";
    public static final String PRICE_LIST = "PRICE_LIST";

    // Price adjustment (fix / percent)
    public static final String PRICE_RULE = "PRICE_RULE";
    public static final String FIX_PRICE = "FIX_PRICE";
    public static final String FIX_PRICE_VALUE = "FIX_PRICE_VALUE";
    public static final String PERCENT = "PERCENT";
    public static final String TRANSACTION_CONDITION_TYPE = "transactionConditionType";

    // Price policy rule methods
    public static final String SOURCE_PRICE        = "SOURCE_PRICE";
    public static final String SOURCE_PLUS_PERCENT = "SOURCE_PLUS_PERCENT";
    public static final String SOURCE_PLUS_AMOUNT  = "SOURCE_PLUS_AMOUNT";
    public static final String FORMULA             = "FORMULA";

    // Price policy publish modes
    public static final String PUBLISH_MODE_EXPIRE_AND_INSERT = "EXPIRE_AND_INSERT";
    public static final String PUBLISH_MODE_OVERRIDE_EXISTING  = "OVERRIDE_EXISTING";
    public static final String PUBLISH_MODE_SKIP_EXISTING      = "SKIP_EXISTING";
    public static final String PUBLISH_MODE_ERROR_IF_EXISTS    = "ERROR_IF_EXISTS";

    // Preview run type
    public static final String RUN_TYPE_PREVIEW = "PREVIEW";

    // state
    public static final String STATE_INIT           = "INIT";
    public static final String STATE_DRAFT           = "DRAFT";
    public static final String STATE_PENDING_APPROVE = "PENDING_APPROVE";
    public static final String STATE_APPROVED        = "APPROVED";
    public static final String STATE_REJECTED        = "REJECTED";
    public static final String STATE_CANCELED        = "CANCELED";

    // Action log actionType
    public static final String ACTION_SUBMIT          = "SUBMIT";
    public static final String ACTION_START_REQUEST   = "START_REQUEST";
    public static final String ACTION_APPROVE_PUBLISH = "APPROVE_PUBLISH";
    public static final String ACTION_RE_PUBLISH      = "RE_PUBLISH";
    public static final String ACTION_REJECT          = "REJECT";
    public static final String ACTION_CANCEL_REQUEST  = "CANCEL_REQUEST";

    // Log / action log state
    public static final String LOG_STATE_INIT    = "INIT";
    public static final String LOG_STATE_SUCCESS = "SUCCESS";
    public static final String LOG_STATE_ERROR   = "ERROR";

    // Publish run type and status
    public static final String RUN_TYPE_APPROVE         = "APPROVE";
    public static final String RUN_STATUS_RUNNING       = "RUNNING";
    public static final String RUN_STATUS_SUCCESS       = "SUCCESS";
    public static final String RUN_STATUS_PARTIAL_ERROR = "PARTIAL_ERROR";
    public static final String RUN_STATUS_FAILED        = "FAILED";

    // Preview / publish line status
    public static final String LINE_STATUS_SUCCESS = "SUCCESS";
    public static final String LINE_STATUS_ERROR   = "ERROR";
    public static final String LINE_STATUS_WARN    = "WARN";
    public static final String LINE_STATUS_SKIPPED = "SKIPPED";

    // Status sentinel: match all statuses (used in list queries)
    public static final int ALL_STATUSES = -1;

    @Getter
    @RequiredArgsConstructor
    public enum RuleConditionOperator {
        EQ(Set.of("=", "==", "===", "EQ")),
        NE(Set.of("!=", "<>", "NE")),
        IN(Set.of("IN")),
        NOT_IN(Set.of("NOT_IN", "NOT IN")),
        GT(Set.of(">", "GT")),
        GTE(Set.of(">=", "GTE")),
        LT(Set.of("<", "LT")),
        LTE(Set.of("<=", "LTE")),
        BETWEEN(Set.of("BETWEEN"));

        private final Set<String> symbols;

        public static RuleConditionOperator of(String operator) {
            if (operator == null || operator.isBlank()) {
                return EQ;
            }

            String normalized = operator.trim().toUpperCase();

            return Arrays.stream(values())
                    .filter(item -> item.symbols.contains(normalized))
                    .findFirst()
                    .orElseThrow(() -> new BusinessException("invalid_rule_condition_operator"));
        }
    }

    public enum RuleEngineType {
        PRICE,
        DISCOUNT,
        PROMOTION
    }

    public enum itemType {
        condition, group
    }

    // -------------------------------------------------------------------------
    // Formula Library
    // -------------------------------------------------------------------------

    /** Trạng thái vòng đời của một công thức (pricing_formula.formula_status). */
    public enum FormulaStatus {
        /** Nháp */
        DRAFT,
        /** Hoạt động */
        ACTIVE,
        /** Không hoạt động */
        INACTIVE;

        public static boolean isValid(String name) {
            return name != null && Arrays.stream(values()).anyMatch(s -> s.name().equals(name));
        }
    }

    /** Loại biến trong formula (pricing_formula_variable.variable_type). */
    public enum VariableType {
        /** Field lấy từ một nguồn dữ liệu ngoài (tham chiếu price_data_source). */
        DATA_SOURCE,
        /** Hằng số — giá trị cố định lưu trong constant_value. */
        CONSTANT;

        public static boolean isValid(String name) {
            return name != null && Arrays.stream(values()).anyMatch(t -> t.name().equals(name));
        }
    }

    /** Cách tổng hợp khi biến DATA_SOURCE trả nhiều dòng (aggregate_type). */
    public enum AggregateType {
        /** Cộng tổng tất cả dòng. */
        SUM,
        /** Lấy dòng đầu tiên. */
        FIRST,
        /** Lấy dòng mới nhất. */
        LATEST,
        /** Lấy giá trị lớn nhất. */
        MAX,
        /** Lấy giá trị nhỏ nhất. */
        MIN
    }

    /** Trạng thái vòng đời của một version công thức (pricing_formula_version.status). */
    public enum FormulaVersionStatus {
        /** Nháp */
        DRAFT,
        /** Hoạt động */
        ACTIVE,
        /** Không hoạt động */
        INACTIVE
    }

    /** Loại đối tượng được ghi trong audit log (pricing_formula_history.object_type). */
    public enum FormulaHistoryObjectType {
        /** Thay đổi trên nhóm công thức. */
        FORMULA_GROUP,
        /** Thay đổi trên header của công thức. */
        FORMULA,
        /** Thay đổi trên danh sách biến của công thức. */
        VARIABLE,
        /** Thay đổi trên một version cụ thể. */
        VERSION
    }

    /** Hành động được ghi trong audit log (pricing_formula_history.action). */
    public enum FormulaHistoryAction {
        /** Tạo mới đối tượng. */
        CREATE,
        /** Cập nhật thông tin đối tượng. */
        UPDATE,
        /** Thêm một biến mới vào thư viện biến. */
        ADD_VARIABLE,
        /** Sửa thông tin một biến. */
        UPDATE_VARIABLE,
        /** Xóa một biến khỏi thư viện biến. */
        DELETE_VARIABLE,
        /** Kích hoạt version: DRAFT → ACTIVE. */
        ACTIVATE,
        /** Lưu trữ version khi có version mới được activate. */
        ARCHIVE,
        /** Tạo bản sao DRAFT từ version hiện tại. */
        CLONE
    }

    @Getter
    public enum ValidationCode implements BusinessState {
        // Common Data
        data_not_found("0001", "common.data.not_found", "common.data.not_found"),
        data_call_not_found("0002", "common.data.call.not_found", "common.data.call.not_found"),
        data_error_when_query("0003", "common.data.error.when_query", "common.data.error.when_query"),
        data_error_when_call_service("0004", "common.data.error.call_service", "common.data.error.call_service"),
        data_error_when_save("0005", "common.data.error.when_save", "common.data.error.when_save"),
        data_error_when_delete("0006", "common.data.error.when_delete", "common.data.error.when_delete"),
        data_error_refresh_table_view("0007", "common.data.error.refresh.table_view", "common.data.error.refresh.table_view"),
        data_save_error("0008", "common.data.save.error", "common.data.save.error"),
        data_approved("0009", "common.data.approved", "common.data.approved"),
        data_has_closed("0010", "common.data.has_closed", "common.data.has_closed"),
        data_has_closed_period("0011", "common.data.has_closed.period", "common.data.has_closed.period"),
        // Not Change
        not_change_application("1001", "common.validate.not_change.application", "common.validate.not_change.application"),
        not_change_module("1002", "common.validate.not_change.module", "common.validate.not_change.module"),
        not_change_code("1003", "common.validate.not_change.code", "common.validate.not_change.code"),
        not_change_type("1004", "common.validate.not_change.type", "common.validate.not_change.type"),
        not_change_category_type("1005", "common.validate.not_change.category_type", "common.validate.not_change.category_type"),
        not_change_record("1006", "common.validate.not_change.record", "common.validate.not_change.record"),
        not_change_task_type("1007", "common.validate.not_change.task_type", "common.validate.not_change.task_type"),
        not_change_data("1008", "common.validate.not_change.data", "common.validate.not_change.data"),
        not_change_status("1009", "common.validate.not_change.status", "common.validate.not_change.status"),
        not_change_transaction_type("1010", "common.validate.not_change.transaction_type", "common.validate.not_change.transaction_type"),
        not_change_document_code("1011", "common.validate.not_change.document_code", "common.validate.not_change.document_code"),
        // Not Bank
        not_blank_application("1101", "common.validate.not_blank.application", "common.validate.not_blank.application"),
        not_blank_module("1102", "common.validate.not_blank.module", "common.validate.not_blank.module"),
        not_blank_code("1103", "common.validate.not_blank.code", "common.validate.not_blank.code"),
        not_blank_name("1104", "common.validate.not_blank.name", "common.validate.not_blank.name"),
        not_blank_type("1105", "common.validate.not_blank.type", "common.validate.not_blank.type"),
        not_blank_source("1106", "common.validate.not_blank.source", "common.validate.not_blank.source"),
        not_blank_description("1107", "common.validate.not_blank.description", "common.validate.not_blank.description"),
        not_blank_category_type("1108", "common.validate.not_blank.category_type", "common.validate.not_blank.category_type"),
        not_blank_entity("1109", "common.validate.not_blank.entity", "common.validate.not_blank.entity"),
        not_blank_entity_type("1110", "common.validate.not_blank.entity_type", "common.validate.not_blank.entity_type"),
        not_blank_company_id("1111", "common.validate.not_blank.company_id", "common.validate.not_blank.company_id"),
        not_blank_org_id("1112", "common.validate.not_blank.org_id", "common.validate.not_blank.org_id"),
        not_blank_emp_id("1113", "common.validate.not_blank.emp_id", "common.validate.not_blank.emp_id"),
        not_blank_ref_id("1114", "common.validate.not_blank.ref_id", "common.validate.not_blank.ref_id"),
        not_blank_ref_type("1115", "common.validate.not_blank.ref_type", "common.validate.not_blank.ref_type"),
        not_blank_group_id("1116", "common.validate.not_blank.group_id", "common.validate.not_blank.group_id"),
        not_blank_request_id("1117", "common.validate.not_blank.request_id", "common.validate.not_blank.request_id"),
        not_blank_observer_id("1118", "common.validate.not_blank.observer_id", "common.validate.not_blank.observer_id"),
        not_blank_responsible_id("1119", "common.validate.not_blank.responsible_id", "common.validate.not_blank.responsible_id"),
        not_blank_date("1120", "common.validate.not_blank.date", "common.validate.not_blank.date"),
        not_blank_start_date("1121", "common.validate.not_blank.start_date", "common.validate.not_blank.start_date"),
        not_blank_end_date("1122", "common.validate.not_blank.end_date", "common.validate.not_blank.end_date"),
        not_blank_from_date("1123", "common.validate.not_blank.from_date", "common.validate.not_blank.from_date"),
        not_blank_to_date("1124", "common.validate.not_blank.to_date", "common.validate.not_blank.to_date"),
        not_blank_deadline("1125", "common.validate.not_blank.deadline", "common.validate.not_blank.deadline"),
        // Not Found
        not_found_type("1201", "common.validate.not_found.type", "common.validate.not_found.type"),
        not_found_type_category("1202", "common.validate.not_found.type.category", "common.validate.not_found.type.category"),
        not_found_entity_type("1203", "common.validate.not_found.entity_type", "common.validate.not_found.entity_type"),
        not_found_ref_type("1204", "common.validate.not_found.ref_type", "common.validate.not_found.ref_type"),
        not_found_task_type("1205", "common.validate.not_found.task_type", "common.validate.not_found.task_type"),
        not_found_data("1206", "common.validate.not_found.data", "common.validate.not_found.data"),
        not_found_company("1207", "common.validate.not_found.company", "common.validate.not_found.company"),
        not_found_org("1208", "common.validate.not_found.org", "common.validate.not_found.org"),
        not_found_employee("1209", "common.validate.not_found.employee", "common.validate.not_found.employee"),
        not_found_status("1210", "common.validate.not_found.status", "common.validate.not_found.status"),
        not_found_state("1211", "common.validate.not_found.state", "common.validate.not_found.state"),
        not_found_application("1212", "common.validate.not_found.application", "common.validate.not_found.application"),
        not_found_config_generate_code("1213", "common.validate.not_found.config.generate_code", "common.validate.not_found.config.generate_code"),
        not_found_data_save("1214", "common.validate.not_found.data.save", "common.validate.not_found.data.save"),
        not_found_data_delete("1215", "common.validate.not_found.data.delete", "common.validate.not_found.data.delete"),
        not_found_data_parent("1216", "common.validate.not_found.data.parent", "common.validate.not_found.data.parent"),
        // Not Support
        not_support_status("1301", "common.validate.not_support.status", "common.validate.not_support.status"),
        not_support_state("1302", "common.validate.not_support.state", "common.validate.not_support.state"),
        not_support_state_alike("1303", "common.validate.not_support.state_alike", "common.validate.not_support.state_alike"),
        // Exists
        exists_code("1400", "common.validate.exists.code", "common.validate.exists.code"),
        exists_data("1401", "common.validate.exists.data", "common.validate.exists.data"),
        exists_data_detail("1402", "common.validate.exists.data_detail", "common.validate.exists.data_detail"),
        // Request
        request_invalid("1500", "common.validate.request.invalid", "common.validate.request.invalid"),
        request_required("1501", "common.validate.request.required", "common.validate.request.required"),
        request_in_workflow_or_finish("1502", "common.validate.request.workflow_or_finish", "common.validate.request.workflow_or_finish"),
        // Format
        format_field_code("1600", "common.validate.format.field_code", "common.validate.format.field_code"),
        // Invalid
        invalid_to_date_must_after_or_equal_from_date("1700", "common.validate.invalid.to_date_must_after_or_equal_from_date", "common.validate.invalid.to_date_must_after_or_equal_from_date"),
        invalid_child_from_date_must_inside_parent_date("1701", "common.validate.invalid.child_from_date_must_inside_parent_date", "common.validate.invalid.child_from_date_must_inside_parent_date"),
        invalid_child_to_date_must_inside_parent_date("1702", "common.validate.invalid.child_to_date_must_inside_parent_date", "common.validate.invalid.child_to_date_must_inside_parent_date"),
        invalid_parent_from_date_must_lte_child_from_date("1703", "common.validate.invalid.parent_from_date_must_lte_child_from_date", "common.validate.invalid.parent_from_date_must_lte_child_from_date"),
        invalid_child_to_date_must_not_be_null_when_parent_has_to_date("1704", "common.validate.invalid.child_to_date_must_not_be_null_when_parent_has_to_date", "common.validate.invalid.child_to_date_must_not_be_null_when_parent_has_to_date"),
        invalid_parent_to_date_must_gte_child_to_date("1705", "common.validate.invalid.parent_to_date_must_gte_child_to_date", "common.validate.invalid.parent_to_date_must_gte_child_to_date"),
        // Workflow
        workflow_config_not_found("1800", "workflow_config.validate.not_found", "workflow_config.validate.not_found"),
        workflow_config_not_blank_code("1801", "workflow_config.validate.not_blank.code", "workflow_config.validate.not_blank.code"),
        workflow_config_not_blank_type("1802", "workflow_config.validate.not_blank.type", "workflow_config.validate.not_blank.type"),
        // SO Header
        so_header_not_found("3000", "so_header.validate.not_found", "so_header.validate.not_found"),
        so_header_not_blank_trans_code("3101", "so_header.validate.not_blank.trans_code", "so_header.validate.not_blank.trans_code"),
        so_header_not_blank_transaction("3102", "so_header.validate.not_blank.transaction", "so_header.validate.not_blank.transaction"),
        so_header_not_blank_sales_style("3103", "so_header.validate.not_blank.sales_style", "so_header.validate.not_blank.sales_style"),
        so_header_not_blank_exchange_rate("3104", "so_header.validate.not_blank.exchange_rate", "so_header.validate.not_blank.exchange_rate"),
        so_header_not_blank_currency("3105", "so_header.validate.not_blank.currency", "so_header.validate.not_blank.currency"),
        so_header_not_change_code("3200", "so_header.validate.not_change.code", "so_header.validate.not_change.code"),
        // SO Transaction
        so_transaction_not_found("4000", "so_transaction.validate.not_found", "so_transaction.validate.not_found"),
        so_transaction_not_found_item_code("4001", "so_transaction.validate.not_found.item_code", "so_transaction.validate.not_found.item_code"),
        so_transaction_not_blank_so_header_id("4100", "so_transaction.validate.not_blank.so_header_id", "so_transaction.validate.not_blank.po_header_id"),
        so_transaction_not_blank_item_code("4101", "so_transaction.validate.not_blank.item_code", "so_transaction.validate.not_blank.item_code"),
        so_transaction_not_blank_site_code("4102", "so_transaction.validate.not_blank.site_code", "so_transaction.validate.not_blank.site_code"),
        so_transaction_not_blank_warehouse_code("4103", "so_transaction.validate.not_blank.warehouse_code", "so_transaction.validate.not_blank.warehouse_code"),
        so_transaction_not_blank_unit("4104", "so_transaction.validate.not_blank.unit", "so_transaction.validate.not_blank.unit"),
        so_transaction_not_blank_quantity("4105", "so_transaction.validate.not_blank.quantity", "so_transaction.validate.not_blank.quantity"),
        so_transaction_not_change_so_header_id("4200", "so_transaction.validate.not_change.so_header_id", "so_transaction.validate.not_blank.so_header_id"),
        so_transaction_not_change_code("4201", "so_transaction.validate.not_change.code", "so_transaction.validate.not_blank.code"),
        so_transaction_check_exceed_delivered_quantity("4300", "so_transaction.validate.check_exceed.delivered_quantity", "so_transaction.validate.check_exceed.delivered_quantity"),
        // DO Header
        do_header_not_found("5000", "do_header.validate.not_found", "do_header.validate.not_found"),
        do_header_not_blank_transaction("5100", "do_header.validate.not_blank.transaction", "do_header.validate.not_blank.transaction"),
        do_header_not_blank_sales_style("5101", "do_header.validate.not_blank.sales_style", "do_header.validate.not_blank.sales_style"),
        do_header_not_blank_exchange_rate("5102", "do_header.validate.not_blank.exchange_rate", "do_header.validate.not_blank.exchange_rate"),
        do_header_not_blank_currency("5103", "do_header.validate.not_blank.currency", "do_header.validate.not_blank.currency"),
        do_header_not_blank_trans_code("5104", "do_header.validate.not_blank.trans_code", "do_header.validate.not_blank.trans_code"),
        do_header_not_blank_trans_type("5105", "do_header.validate.not_blank.trans_type", "do_header.validate.not_blank.trans_type"),
        do_header_not_blank_trans_date("5106", "do_header.validate.not_blank.trans_date", "do_header.validate.not_blank.trans_date"),
        do_header_not_blank_period("5107", "do_header.validate.not_blank.period", "do_header.validate.not_blank.period"),
        do_header_not_change_code("5200", "do_header.validate.not_change.code", "do_header.validate.not_change.code"),
        // SO Transaction
        do_transaction_not_found("6000", "do_transaction.validate.not_found", "do_transaction.validate.not_found"),
        do_transaction_not_found_item_code("6001", "do_transaction.validate.not_found.item_code", "do_transaction.validate.not_found.item_code"),
        do_transaction_not_blank_id("6100", "do_transaction.validate.not_blank.id", "do_transaction.validate.not_blank.id"),
        do_transaction_not_blank_type("6101", "do_transaction.validate.not_blank.type", "do_transaction.validate.not_blank.type"),
        do_transaction_not_blank_so_header_id("6102", "do_transaction.validate.not_blank.so_header_id", "do_transaction.validate.not_blank.so_header_id"),
        do_transaction_not_blank_so_transaction_id("6103", "do_transaction.validate.not_blank.so_transaction_id", "do_transaction.validate.not_blank.so_transaction_id"),
        do_transaction_not_blank_do_header_id("6104", "do_transaction.validate.not_blank.do_header_id", "do_transaction.validate.not_blank.do_header_id"),
        do_transaction_not_blank_item_code("6105", "do_transaction.validate.not_blank.item_code", "do_transaction.validate.not_blank.item_code"),
        do_transaction_not_blank_site_code("6106", "do_transaction.validate.not_blank.site_code", "do_transaction.validate.not_blank.site_code"),
        do_transaction_not_blank_warehouse_code("6107", "do_transaction.validate.not_blank.warehouse_code", "do_transaction.validate.not_blank.warehouse_code"),
        do_transaction_not_blank_unit("6108", "do_transaction.validate.not_blank.unit", "do_transaction.validate.not_blank.unit"),
        do_transaction_not_blank_quantity("6109", "do_transaction.validate.not_blank.quantity", "do_transaction.validate.not_blank.quantity"),
        do_transaction_not_change_do_header_id("6200", "do_transaction.validate.not_change.do_header_id", "do_transaction.validate.not_change.do_header_id"),
        do_transaction_not_change_so_header_id("6201", "do_transaction.validate.not_change.so_header_id", "do_transaction.validate.not_change.so_header_id"),
        do_transaction_not_change_so_transaction_id("6202", "do_transaction.validate.not_change.so_transaction_id", "do_transaction.validate.not_change.so_transaction_id"),
        // Ref Usage
        ref_usage_validate_not_found_source("7000", "ref_usage.validate.not_found.source", "ref_usage.validate.not_found.source"),
        ref_usage_validate_not_found_item("7001", "ref_usage.validate.not_found.item", "ref_usage.validate.not_found.item"),
        ref_usage_validate_not_found_item_exchange("7001", "ref_usage.validate.not_found.item_exchange", "ref_usage.validate.not_found.item_exchange"),
        ref_usage_validate_not_blank_source_type("7100", "ref_usage.validate.not_blank.source_type", "ref_usage.validate.not_blank.source_type"),
        ref_usage_validate_not_blank_source_code("7101", "ref_usage.validate.not_blank.source_code", "ref_usage.validate.not_blank.source_code"),
        ref_usage_validate_not_blank_target_type("7102", "ref_usage.validate.not_blank.target_type", "ref_usage.validate.not_blank.target_type"),
        ref_usage_validate_not_blank_target_code("7103", "ref_usage.validate.not_blank.target_code", "ref_usage.validate.not_blank.target_code"),
        ref_usage_validate_check_value_quantity("7200", "ref_usage.validate.check_value.quantity", "ref_usage.validate.check_value.quantity"),
        // Price Rule
        price_rule_not_found("8000", "price_rule.validate.not_found", "price_rule.validate.not_found"),
        price_rule_not_found_parent("8001", "price_rule.validate.not_found.parent", "price_rule.validate.not_found.parent"),
        price_rule_not_blank_code("8100", "price_rule.validate.not_blank.code", "price_rule.validate.not_blank.code"),
        price_rule_not_blank_name("8101", "price_rule.validate.not_blank.name", "price_rule.validate.not_blank.name"),
        price_rule_invalid_time_overlap("8200", "price_rule.validate.invalid.time_overlap", "price_rule.validate.invalid.time_overlap"),
        // Price Rule Line
        price_rule_line_not_found("9000", "price_rule_line.validate.not_found", "price_rule_line.validate.not_found"),
        price_rule_line_not_blank_row("9100", "price_rule_line.validate.not_blank.row", "price_rule_line.validate.not_blank.row"),
        price_rule_line_not_blank_apply_type("9101", "price_rule_line.validate.not_blank.apply_type", "price_rule_line.validate.not_blank.apply_type"),
        price_rule_line_not_blank_item_group_code("9102", "price_rule_line.validate.not_blank.item_group_code", "price_rule_line.validate.not_blank.item_group_code"),
        price_rule_line_not_blank_item_code("9103", "price_rule_line.validate.not_blank.item_code", "price_rule_line.validate.not_blank.item_code"),
        price_rule_line_not_blank_price_type("9104", "price_rule_line.validate.not_blank.price_type", "price_rule_line.validate.not_blank.price_type"),
        price_rule_line_not_blank_price_value("9105", "price_rule_line.validate.not_blank.price_value", "price_rule_line.validate.not_blank.price_value"),
        price_rule_line_not_blank_price_rule_id("9106", "price_rule_line.validate.not_blank.price_rule_id", "price_rule_line.validate.not_blank.price_rule_id"),
        price_rule_line_invalid_price_type("9200", "price_rule_line.validate.invalid.price_type", "price_rule_line.validate.invalid.price_type"),
        price_rule_line_invalid_price_value_must_gte_zero("9201", "price_rule_line.validate.invalid.price_value_must_gte_zero", "price_rule_line.validate.invalid.price_value_must_gte_zero"),
        price_rule_line_invalid_price_percent_must_lte_100("9202", "price_rule_line.validate.invalid.price_percent_must_lte_100", "price_rule_line.validate.invalid.price_percent_must_lte_100"),
        // Discount Rule
        discount_rule_not_found("10000", "discount_rule.validate.not_found", "discount_rule.validate.not_found"),
        discount_rule_not_found_parent("10001", "discount_rule.validate.not_found.parent", "discount_rule.validate.not_found.parent"),
        discount_rule_not_blank_code("10100", "discount_rule.validate.not_blank.code", "discount_rule.validate.not_blank.code"),
        discount_rule_not_blank_name("10101", "discount_rule.validate.not_blank.name", "discount_rule.validate.not_blank.name"),
        discount_rule_invalid_time_overlap("10102", "discount_rule.validate.invalid.time_overlap", "discount_rule.validate.invalid.time_overlap"),
        // Discount Rule Line
        discount_rule_line_not_found("11000", "discount_rule_line.validate.not_found", "discount_rule_line.validate.not_found"),
        discount_rule_line_not_blank_row("11001", "discount_rule_line.validate.not_blank.row", "discount_rule_line.validate.not_blank.row"),
        discount_rule_line_not_blank_apply_type("11100", "discount_rule_line.validate.not_blank.apply_type", "discount_rule_line.validate.not_blank.apply_type"),
        discount_rule_line_not_blank_item_group_code("11101", "discount_rule_line.validate.not_blank.item_group_code", "discount_rule_line.validate.not_blank.item_group_code"),
        discount_rule_line_not_blank_item_code("11102", "discount_rule_line.validate.not_blank.item_code", "discount_rule_line.validate.not_blank.item_code"),
        discount_rule_line_not_blank_discount_type("11103", "discount_rule_line.validate.not_blank.discount_type", "discount_rule_line.validate.not_blank.discount_type"),
        discount_rule_line_not_blank_discount_value("11104", "discount_rule_line.validate.not_blank.discount_value", "discount_rule_line.validate.not_blank.discount_value"),
        discount_rule_line_not_blank_discount_rule_id("11105", "discount_rule_line.validate.not_blank.discount_rule_id", "discount_rule_line.validate.not_blank.discount_rule_id"),
        discount_rule_line_invalid_discount_type("11200", "discount_rule_line.validate.invalid.discount_type", "discount_rule_line.validate.invalid.discount_type"),
        discount_rule_line_invalid_discount_value_must_gte_zero("11201", "discount_rule_line.validate.invalid.discount_value_must_gte_zero", "discount_rule_line.validate.invalid.discount_value_must_gte_zero"),
        discount_rule_line_invalid_discount_percent_must_lte_100("11202", "discount_rule_line.validate.invalid.discount_percent_must_lte_100", "discount_rule_line.validate.invalid.discount_percent_must_lte_100"),
        // Base Rule Line
        base_rule_line_not_blank_apply_type("12000", "base_rule_line.validate.not_blank.apply_type", "base_rule_line.validate.not_blank.apply_type"),
        base_rule_line_not_blank_item("12001", "base_rule_line.validate.not_blank.item", "base_rule_line.validate.not_blank.item"),
        base_rule_line_not_blank_item_group("12002", "base_rule_line.validate.not_blank.item_group", "base_rule_line.validate.not_blank.item_group"),
        base_rule_line_invalid_transaction_condition_type("12100", "base_rule_line.validate.invalid.transaction_condition_type", "base_rule_line.validate.invalid.transaction_condition_type"),
        base_rule_line_invalid_apply_type("12101", "base_rule_line.validate.invalid.apply_type", "base_rule_line.validate.invalid.apply_type"),
        // Rule Line Tier
        rule_line_tier_not_found("13000", "rule_line_tier.validate.not_found", "rule_line_tier.validate.not_found"),
        rule_line_tier_not_blank_row("13100", "rule_line_tier.validate.not_blank.row", "rule_line_tier.validate.not_blank.row"),
        rule_line_tier_not_blank_condition_type("13101", "rule_line_tier.validate.not_blank.condition_type", "rule_line_tier.validate.not_blank.condition_type"),
        rule_line_tier_not_blank_from_value("13102", "rule_line_tier.validate.not_blank.from_value", "rule_line_tier.validate.not_blank.from_value"),
        rule_line_tier_not_blank_to_value("13103", "rule_line_tier.validate.not_blank.to_value", "rule_line_tier.validate.not_blank.to_value"),
        rule_line_tier_not_blank_action_value("13104", "rule_line_tier.validate.not_blank.action_value", "rule_line_tier.validate.not_blank.action_value"),
        rule_line_tier_not_blank_action_type("13105", "rule_line_tier.validate.not_blank.action_type", "rule_line_tier.validate.not_blank.action_type"),
        rule_line_tier_equals_to_value_greater_from_value("13200", "rule_line_tier.validate.equals.to_value.greater.from_value", "rule_line_tier.validate.equals.to_value.greater.from_value"),
        rule_line_tier_invalid_range_value_overlap("13300", "rule_line_tier.validate.invalid.range.value_overlap", "rule_line_tier.validate.invalid.range.value_overlap"),
        rule_line_tier_invalid_action_value_gte_zero("13301", "rule_line_tier.validate.invalid.action_value.gte_zero", "rule_line_tier.validate.invalid.action_value.gte_zero"),
        rule_line_tier_invalid_action_value_percent_must_lte_100("13302", "rule_line_tier.validate.invalid.action_value.percent_must_lte_100", "rule_line_tier.validate.invalid.action_value.percent_must_lte_100"),
        rule_line_tier_invalid_condition_type("13303", "rule_line_tier.validate.invalid.condition_type", "rule_line_tier.validate.invalid.condition_type"),
        rule_line_tier_invalid_action_type("13304", "rule_line_tier.validate.invalid.action_type", "rule_line_tier.validate.invalid.action_type"),
        rule_line_tier_invalid_must_match_line_transaction_condition_type("13305", "rule_line_tier.validate.invalid.must_match_line.transaction_condition_type", "rule_line_tier.validate.invalid.must_match_line.transaction_condition_type"),
        //
        // Common validation codes
        import_error("3000", "import_error", "import_error"),
        not_found("3001", "not_found", "not_found"),
        entity_not_found("3002", "entity_not_found", "entity_not_found"),
        from_date_invalid("3003", "from_date_invalid", "from_date_invalid"),
        to_date_invalid("3004", "to_date_invalid", "to_date_invalid"),
        from_to_date_invalid("3005", "from_to_date_invalid", "from_to_date_invalid"),
        item_price_date_invalid("3006", "item_price_date_invalid", "item_price_date_invalid"),
        item_price_id_invalid("3007", "item_price_id_invalid", "item_price_id_invalid"),
        item_price_code_invalid("3007", "item_price_code_invalid", "item_price_code_invalid"),
        currency_invalid("3008", "currency_invalid", "currency_invalid"),
        price_invalid("3009", "price_invalid", "price_invalid"),
        code_invalid("3010", "code_invalid", "code_invalid"),
        name_invalid("3011", "name_invalid", "name_invalid"),
        condition_type_invalid("3012", "condition_type_invalid", "condition_type_invalid"),
        condition_id_invalid("3013", "condition_id_invalid", "condition_id_invalid"),
        condition_code_invalid("3014", "condition_code_invalid", "condition_code_invalid"),
        discount_type_invalid("3015", "discount_type_invalid", "discount_type_invalid"),
        discount_value_invalid("3016", "discount_value_invalid", "discount_value_invalid"),
        condition_invalid("3017", "condition_invalid", "condition_invalid"),
        status_is_not_draft("3018", "status_is_not_draft", "status_is_not_draft"),
        discount_scope_invalid("3015", "discount_scope_invalid", "discount_scope_invalid"),
        config_invalid("3019", "config_invalid", "config_invalid"),
        price_condition_code_invalid("3020", "price_condition_code_invalid", "price_condition_code_invalid"),
        code_is_existed("3021", "code_is_existed", "code_is_existed"),
        group_tier_id_invalid("3022", "group_tier_id_invalid", "group_tier_id_invalid"),
        entity_code_invalid("3023", "entity_code_invalid", "entity_code_invalid"),
        group_tier_entity_invalid("3024", "group_tier_entity_invalid", "group_tier_entity_invalid"),
        group_tier_entity_status_inactive_cant_change("3025", "group_tier_entity_status_inactive_cant_change", "group_tier_entity_status_inactive_cant_change"),
        operator_support_invalid("3026", "operator_support_invalid", "operator_support_invalid"),
        field_key_invalid("3027", "field_key_invalid", "field_key_invalid"),
        cant_update_source_type_sync("3028", "cant_update_source_type_sync", "cant_update_source_type_sync"),
        business_key_invalid("3029", "business_key_invalid", "business_key_invalid"),
        condition_type_api_cant_not_create("3030", "condition_type_api_cant_not_create", "condition_type_api_cant_not_create"),

        // Category validation codes
        category_type_code_exits("3002", "category_type_code_exits", "category_type_code_exits"),
        category_type_required("3003", "category_type_required", "category_type_required"),
        category_code_required("3004", "category_code_required", "category_code_required"),
        category_name_required("3005", "category_name_required", "category_name_required"),
        // PurGroup validation codes
        purgroup_type_code_exits("3006", "purgroup_type_code_exits", "purgroup_type_code_exits"),
        purgroup_type_required("3007", "purgroup_type_required", "purgroup_type_required"),
        purgroup_code_required("3008", "purgroup_code_required", "purgroup_code_required"),

        // PurOrg validation codes
        purorg_type_code_exits("3009", "purorg_type_code_exits", "purorg_type_code_exits"),
        purorg_type_required("3010", "purorg_type_required", "purorg_type_required"),
        purorg_code_required("3010", "purorg_code_required", "purorg_code_required"),

        // Type validation codes
        type_code_exits("3011", "type_code_exits", "type_code_exits"),
        type_code_required("3012", "type_code_required", "type_code_required"),

        // Workflow validation codes
        type_required("3013", "type_required", "type_required"),
        workflow_code_required("3014", "workflow_code_required", "workflow_code_required"),
        entity_required("3015", "entity_required", "entity_required"),
        config_duplicate("3016", "config_duplicate", "config_duplicate"),
        not_found_config_workflow("3017", "not_found_config_workflow", "not_found_config_workflow"),

        // CodeGenerator validation codes
        invalid_code_pattern("3018", "invalid_code_pattern", "invalid_code_pattern"),
        code_generator_already_exists("3019", "code_generator_already_exists", "code_generator_already_exists"),
        generator_not_found("3021", "generator_not_found", "generator_not_found"),
        dynamic_generator_exists_but_not_found("3022", "dynamic_generator_exists_but_not_found", "dynamic_generator_exists_but_not_found"),

        // Calculator validation codes
        calculator_method_not_found("3020", "calculator_method_not_found", "calculator_method_not_found"),

        // Model validation codes
        invalid_generator_type("3023", "invalid_generator_type", "invalid_generator_type"),
        entity_cannot_be_null("3024", "entity_cannot_be_null", "entity_cannot_be_null"),
        invalid_generator_state("3025", "invalid_generator_state", "invalid_generator_state"),
        pattern_cannot_be_null("3026", "pattern_cannot_be_null", "pattern_cannot_be_null"),
        invalid_sequence_config("3027", "invalid_sequence_config", "invalid_sequence_config"),

        // DeliveryTerms validation codes
        delivery_terms_type_code_exists("3028", "delivery_terms_type_code_exists", "delivery_terms_type_code_exists"),
        delivery_terms_code_required("3029", "delivery_terms_code_required", "delivery_terms_code_required"),
        delivery_terms_type_required("3030", "delivery_terms_type_required", "delivery_terms_type_required"),
        delivery_terms_not_found("3031", "delivery_terms_not_found", "delivery_terms_not_found"),

        // DistributionChannel validation codes
        distribution_channel_type_code_exits("3032", "distribution_channel_type_code_exits", "distribution_channel_type_code_exits"),
        distribution_channel_code_required("3033", "distribution_channel_code_required", "distribution_channel_code_required"),
        distribution_channel_type_required("3034", "distribution_channel_type_required", "distribution_channel_type_required"),
        distribution_channel_name_required("3035", "distribution_channel_name_required", "distribution_channel_name_required"),

        // Division validation codes
        division_type_code_exits("3036", "division_type_code_exits", "division_type_code_exits"),
        division_code_required("3037", "division_code_required", "division_code_required"),
        division_type_required("3038", "division_type_required", "division_type_required"),
        division_name_required("3039", "division_name_required", "division_name_required"),

        // SaleOrg validation codes
        sale_org_type_code_exits("3040", "sale_org_type_code_exits", "sale_org_type_code_exits"),
        sale_org_code_required("3041", "sale_org_code_required", "sale_org_code_required"),
        sale_org_type_required("3042", "sale_org_type_required", "sale_org_type_required"),
        sale_org_name_required("3043", "sale_org_name_required", "sale_org_name_required"),

        // SoType validation codes
        so_type_code_exits("3044", "so_type_code_exits", "so_type_code_exits"),
        so_type_code_required("3045", "so_type_code_required", "so_type_code_required"),
        so_type_name_required("3046", "so_type_name_required", "so_type_name_required"),

        // Formula Variable
        formula_variable_not_found("6000", "formula_variable.validate.not_found", "formula_variable.validate.not_found"),
        formula_variable_code_blank("6001", "formula_variable.validate.not_blank.code", "formula_variable.validate.not_blank.code"),
        formula_variable_code_exists("6002", "formula_variable.validate.exists.code", "formula_variable.validate.exists.code"),
        formula_variable_source_not_found("6003", "formula_variable.validate.not_found.source", "formula_variable.validate.not_found.source"),
        formula_variable_value_field_not_found("6004", "formula_variable.validate.not_found.value_field", "formula_variable.validate.not_found.value_field"),
        formula_variable_value_field_not_formula("6005", "formula_variable.validate.invalid.value_field_not_formula", "formula_variable.validate.invalid.value_field_not_formula"),
        formula_variable_constant_value_blank("6006", "formula_variable.validate.not_blank.constant_value", "formula_variable.validate.not_blank.constant_value"),
        formula_variable_code_invalid("6007", "formula_variable.validate.invalid.code", "formula_variable.validate.invalid.code"),
        formula_variable_type_invalid("6008", "formula_variable.validate.invalid.type", "formula_variable.validate.invalid.type"),

        // Formula Version
        formula_version_not_found("6010", "formula_version.validate.not_found", "formula_version.validate.not_found"),
        formula_version_must_be_draft("6011", "formula_version.validate.must_be_draft", "formula_version.validate.must_be_draft"),
        formula_version_must_be_active("6012", "formula_version.validate.must_be_active", "formula_version.validate.must_be_active"),
        formula_version_in_use_by_policy("6013", "formula_version.validate.in_use_by_policy", "formula_version.validate.in_use_by_policy"),
        formula_version_expression_blank("6014", "formula_version.validate.not_blank.expression", "formula_version.validate.not_blank.expression"),
        formula_version_effective_range_invalid("6015", "formula_version.validate.invalid.effective_range", "formula_version.validate.invalid.effective_range"),

        // Formula — deactivation guard
        formula_has_active_policies("6020", "formula.validate.has_active_policies", "formula.validate.has_active_policies"),
        formula_status_invalid("6021", "formula.validate.invalid.status", "formula.validate.invalid.status"),
        formula_group_not_found("6022", "formula.validate.not_found.group", "formula.validate.not_found.group"),

        // Price Policy
        price_policy_not_found("7000", "price_policy.validate.not_found", "price_policy.validate.not_found"),
        price_policy_code_blank("7001", "price_policy.validate.not_blank.code", "price_policy.validate.not_blank.code"),
        price_policy_name_blank("7002", "price_policy.validate.not_blank.name", "price_policy.validate.not_blank.name"),
        price_policy_source_blank("7003", "price_policy.validate.not_blank.source_code", "price_policy.validate.not_blank.source_code"),
        price_policy_currency_blank("7004", "price_policy.validate.not_blank.currency", "price_policy.validate.not_blank.currency"),
        price_policy_code_existed("7005", "price_policy.validate.exists.code", "price_policy.validate.exists.code"),
        price_policy_invalid_state("7006", "price_policy.validate.invalid.state", "price_policy.validate.invalid.state"),

        // Price Policy Rule
        price_policy_rule_not_found("7010", "price_policy_rule.validate.not_found", "price_policy_rule.validate.not_found"),
        price_policy_rule_method_blank("7011", "price_policy_rule.validate.not_blank.method", "price_policy_rule.validate.not_blank.method"),
        price_policy_rule_base_field_required("7012", "price_policy_rule.validate.required.base_field", "price_policy_rule.validate.required.base_field"),
        price_policy_rule_fixed_price_required("7013", "price_policy_rule.validate.required.fixed_price", "price_policy_rule.validate.required.fixed_price"),
        price_policy_rule_price_range_invalid("7014", "price_policy_rule.validate.invalid.price_range", "price_policy_rule.validate.invalid.price_range"),
        price_policy_rule_markup_percent_required("7015", "price_policy_rule.validate.required.markup_percent", "price_policy_rule.validate.required.markup_percent"),
        price_policy_rule_markup_amount_required("7016", "price_policy_rule.validate.required.markup_amount", "price_policy_rule.validate.required.markup_amount"),
        price_policy_rule_formula_code_required("7017", "price_policy_rule.validate.required.formula_code", "price_policy_rule.validate.required.formula_code"),
        price_policy_rule_formula_version_required("7018", "price_policy_rule.validate.required.formula_version", "price_policy_rule.validate.required.formula_version"),
        price_policy_rule_source_code_required("7019", "price_policy_rule.validate.required.source_code", "price_policy_rule.validate.required.source_code"),
        price_policy_rule_join_field_required("7020", "price_policy_rule.validate.required.join_field", "price_policy_rule.validate.required.join_field"),
        price_policy_rule_join_field_item_id_required("7021", "price_policy_rule.validate.required.join_field_item_id", "price_policy_rule.validate.required.join_field_item_id"),
        price_policy_rule_join_field_item_key_required("7022", "price_policy_rule.validate.required.join_field_item_key", "price_policy_rule.validate.required.join_field_item_key"),

        // PriceConditionType validation codes (ERR-PRICE-006-xx)
        price_condition_type_code_required("ERR-PRICE-006-01", "price_condition_type_code_required", "price_condition_type_code_required"),
        price_condition_type_code_exists("ERR-PRICE-006-02", "price_condition_type_code_exists", "price_condition_type_code_exists"),
        price_condition_type_name_required("ERR-PRICE-006-03", "price_condition_type_name_required", "price_condition_type_name_required"),
        price_condition_type_app_type_invalid("ERR-PRICE-006-04", "price_condition_type_app_type_invalid", "price_condition_type_app_type_invalid"),
        price_condition_type_in_use("ERR-PRICE-006-05", "price_condition_type_in_use", "price_condition_type_in_use"),
        price_condition_type_side_required("ERR-PRICE-006-06", "price_condition_type_side_required", "price_condition_type_side_required"),
        price_condition_type_calc_type_required("ERR-PRICE-006-07", "price_condition_type_calc_type_required", "price_condition_type_calc_type_required"),
        price_condition_type_operator_required("ERR-PRICE-006-08", "price_condition_type_operator_required", "price_condition_type_operator_required"),
        price_condition_type_valid_to_before_valid_from("ERR-PRICE-006-09", "price_condition_type_valid_to_before_valid_from", "price_condition_type_valid_to_before_valid_from"),

        // Price Data Source — length validation
        price_data_source_source_code_too_long("ERR-PRICE-DS-001", "price_data_source.validate.too_long.source_code", "price_data_source.validate.too_long.source_code"),
        price_data_source_source_name_too_long("ERR-PRICE-DS-002", "price_data_source.validate.too_long.source_name", "price_data_source.validate.too_long.source_name"),

        // Price Policy — length validation
        price_policy_code_too_long("ERR-PRICE-PP-001", "price_policy.validate.too_long.code", "price_policy.validate.too_long.code"),
        price_policy_name_too_long("ERR-PRICE-PP-002", "price_policy.validate.too_long.name", "price_policy.validate.too_long.name"),
        price_policy_group_too_long("ERR-PRICE-PP-003", "price_policy.validate.too_long.policy_group", "price_policy.validate.too_long.policy_group"),

        // ConditionType — length validation
        condition_type_code_too_long("ERR-CT-001", "condition_type.validate.too_long.code", "condition_type.validate.too_long.code"),
        condition_type_name_too_long("ERR-CT-002", "condition_type.validate.too_long.name", "condition_type.validate.too_long.name"),
        condition_type_field_key_too_long("ERR-CT-003", "condition_type.validate.too_long.field_key", "condition_type.validate.too_long.field_key"),
        condition_type_application_too_long("ERR-CT-004", "condition_type.validate.too_long.application", "condition_type.validate.too_long.application"),

        // Condition (custom item) — length validation
        condition_code_too_long("ERR-C-001", "condition.validate.too_long.code", "condition.validate.too_long.code"),
        condition_name_too_long("ERR-C-002", "condition.validate.too_long.name", "condition.validate.too_long.name"),
        condition_description_too_long("ERR-C-005", "condition.validate.too_long.description", "condition.validate.too_long.description"),
        condition_type_api_code_not_configured("ERR-C-003", "condition_type.validate.api_code_not_configured", "condition_type.validate.api_code_not_configured"),
        condition_type_api_call_failed("ERR-C-004", "condition_type.validate.api_call_failed", "condition_type.validate.api_call_failed"),

        ;


        String code;
        String title;
        String msg;

        ValidationCode(String code, String title, String msg) {
            this.code = code;
            this.msg = msg;
            this.title = title;
        }

        ValidationCode(String msg) {
            this.msg = msg;
        }
    }

    // Workflow integration — khop voi platform convention (com.xdp.so.utils.ApplicationConstants)
    public static final Integer STATUS_APPROVED  = 1;
    public static final Integer STATUS_PENDING  = 2;
    public static final Integer STATUS_REJECTED  = 3;
    public static final Integer STATUS_CANCELLED = 4;
    public static final Integer INIT  = 5;

    public enum WorkflowRootType {
        PRICE_POLICY
    }

    @Getter
    public enum Application {
        SCM_SO_SERVICE("scm-so-service");

        private final String value;

        Application(String value) {
            this.value = value;
        }
    }


    @Getter
    public enum Entity {
        price_policy("price_policy");

        private final String value;

        Entity(String value) {
            this.value = value;
        }

        public static Entity fromValue(String value) {
            for (Entity entity : Entity.values()) {
                if (entity.getValue().equalsIgnoreCase(value)) {
                    return entity;
                }
            }
            throw new IllegalArgumentException("Không tìm thấy Entity cho giá trị: " + value);
        }
    }

}
