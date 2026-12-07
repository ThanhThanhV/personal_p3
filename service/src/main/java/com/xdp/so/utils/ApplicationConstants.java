package com.xdp.so.utils;

import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.utils.BusinessState;
import com.xdp.lib.utils.Constants;
import lombok.Getter;
import org.apache.commons.lang3.ObjectUtils;

import java.math.BigDecimal;

public class ApplicationConstants extends Constants {

    public static final String EPSILON_VALUE = "0.000001";

    public static final double EPSILON = Double.parseDouble(EPSILON_VALUE);

    public static final BigDecimal EPSILON_BD = new BigDecimal(EPSILON_VALUE);

    // Status Workflow
    public static final Integer STATUS_APPROVED = 1;
    public static final Integer STATUS_PENDING = 2;
    public static final Integer STATUS_REJECTED = 3;
    public static final Integer STATUS_CANCELLED = 4;
    public static final Integer STATUS_NEW = 5;
    public static final Integer STATUS_RE_OPEN = 6;
    public static final Integer STATUS_EXPIRED = 7;
    public static final Integer STATUS_REQUEST = 8;
    // Entity Status
    public static final Integer ENTITY_ACTIVE = 1;
    public static final Integer ENTITY_INACTIVE = 0;

    @Getter
    public enum Application {
        MD_SERVICE("md-service"),
        SCM_SO_SERVICE("scm-so-service");

        private final String value;

        Application(String value) {
            this.value = value;
        }
    }

    public enum PriceConditionMappingType {
        condition, itemPrice, loyaltyGroup
    }

    public enum ReaderType {
        excel, rest, list
    }

    public enum LotSplitType {
        UNIT,      // Tách theo số lượng cụ thể
        PERCENT    // Tách theo tỷ lệ phần trăm
    }


    /**
     * GRN - Goods Receipt Note Phiếu nhập kho
     * GI - Goods Issue Xuất kho
     * ADJUSTMENT - Điều chỉnh tồn kho
     * TRANSFER - Điều chuyển
     * SPLIT - Tách lot
     * MERGE - Gộp lot
     * CREATE - Tạo lot mới
     */
    public enum InventoryType {
        GRN, GI, ADJUSTMENT, TRANSFER, SPLIT, MERGE, CREATE
    }

    /**
     * LOT
     */
    public enum TransactionType {
        LOT, ADJUSTMENT
    }

    public enum RuleActionType {
        DISCOUNT_ITEM_PRICE,
        BUY_X_GET_Y_FREE
    }

    public enum DiscountItemPriceType {
        PERCENT, AMOUNT, FIXED, GIFT
    }

    public enum Command {
        INCREASE, DECREASE
    }

    /**
     * so type
     */
    public enum StockCheckAction {
        WARNING, BLOCK;
    }

    /**
     * CREATE - Tạo lô mới
     * MERGE - Gộp lô
     * SPLIT - Tách lô
     * TRANSFER - Điều chuyển từ lô tới lô
     * CLOSE - Đóng lô
     * ADJUSTMENT - Điều chỉnh lô
     */
    public enum LotAction {
        CREATE, MERGE, SPLIT, TRANSFER, CLOSE, ADJUSTMENT
    }

    /**
     * common - quy tắc sinh mã chung
     * per_object - quy tắc cho từng đối tượng
     */
    public enum SequencePolicy {
        common, per_object
    }

    public enum SequenceReset {
        daily, none, over_max_sequence
    }

    public enum TransactionCode {
        _SOT_, _DOT_
    }

    @Getter
    public enum Entity {
        so_header("so_header"),
        so_transaction("so_transaction"),
        do_header("do_header"),
        do_transaction("do_transaction"),
        ref_usage("ref_usage");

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

    @Getter
    public enum ItemType {
        item("item"), // Hang hoa
        asset("asset"), // Tai san
        service("service"), // Dich vu / Chi phi
        raw_material("raw_material"), // Nguyen vat lieu
        semi_finished("semi_finished"), // Ban thanh pham
        finished_goods("finished_goods"), // Thanh pham
        tools_equipment("tools_equipment"); // Cong cu, dung cu

        private final String value;

        ItemType(String value) {
            this.value = value;
        }

        public static boolean isAssetOrService(String value) {
            if (value == null) {
                return false;
            }
            return asset.value.equalsIgnoreCase(value) || service.value.equalsIgnoreCase(value);
        }

        public static boolean isSemiFinishedOrGoods(String value) {
            if (value == null) {
                return false;
            }
            return semi_finished.value.equalsIgnoreCase(value) || finished_goods.value.equalsIgnoreCase(value);
        }

        public static boolean isItem(String value) {
            if (value == null) {
                return false;
            }
            return item.value.equalsIgnoreCase(value);
        }
    }

    public enum LogSyncDataStatus {
        APPROVED, ERROR, INIT, SUCCESS
    }

    @Getter
    public enum BusinessType {
        SO("SO"),
        DO("DO");

        private final String value;

        BusinessType(String value) {
            this.value = value;
        }

        public static BusinessType fromValue(String value) {
            for (BusinessType businessType : BusinessType.values()) {
                if (businessType.getValue().equalsIgnoreCase(value)) {
                    return businessType;
                }
            }
            throw new IllegalArgumentException("Không tìm thấy Business Type cho giá trị: " + value);
        }
    }

    @Getter
    public enum GenCodeType {
        TRANSCODE("TRANSCODE"),
        SO_HEADER("SO_HEADER"),
        PO_HEADER("DO_HEADER");

        private final String value;

        GenCodeType(String value) {
            this.value = value;
        }

        public static GenCodeType fromValue(String value) {
            for (GenCodeType genCodeType : GenCodeType.values()) {
                if (genCodeType.getValue().equalsIgnoreCase(value)) {
                    return genCodeType;
                }
            }
            throw new IllegalArgumentException("Không tìm thấy Gen Code Type cho giá trị: " + value);
        }
    }

    @Getter
    public enum Symbol {
        SLASH("/", "slash"),
        COLON(":", "colon"),
        DOT(".", "dot"),
        COMMA(",", "comma"),
        HASHTAG("#", "hashtag");

        private final String value;
        private final String name;

        Symbol(String value, String name) {
            this.value = value;
            this.name = name;
        }

        public static Symbol fromValue(String value) {
            for (Symbol s : values()) {
                if (s.value.equals(value)) return s;
            }
            throw new IllegalArgumentException("Không tìm thấy Symbol cho giá trị: " + value);
        }
    }

    @Getter
    public enum EntityType {
        so_header("so_header"), // Phieu nhap Ban hang
        so_transaction("so_transaction"), // Giao dich Ban hang
        do_header("do_header"), // Phieu nhap Giao hang
        do_transaction("do_transaction"); // Giao dich Giao hang

        private final String value;

        EntityType(String value) {
            this.value = value;
        }

        public static EntityType fromValue(String value) {
            for (EntityType entityType : EntityType.values()) {
                if (entityType.getValue().equalsIgnoreCase(value)) {
                    return entityType;
                }
            }
            throw new IllegalArgumentException("Không tìm thấy Entity Type cho giá trị: " + value);
        }
    }

    @Getter
    public enum ODOO {
        VALUE_ODOO("ODOO", "ODOO"),
        WAREHOUSE("WHMS", "WHMS"),
        SITE("MS", "MS"),
        SALE_GROUP_GJB("GJB", "GJB"),
        SALE_ORG_JB("JB", "JB"),
        SELL("SELL", "SI"), // Xuat kho ban hang
        RETURN("RETURN", "SR"); // Nhap hang ban tra lai

        private final String value;
        private final String type;

        ODOO(String value, String type) {
            this.value = value;
            this.type = type;
        }

        public static ODOO fromValue(String value) {
            if (value == null) {
                return null;
            }
            for (ODOO odoo : ODOO.values()) {
                if (odoo.value.equalsIgnoreCase(value)) {
                    return odoo;
                }
            }
            throw new IllegalArgumentException("Không tìm thấy ODOO cho giá trị: " + value);
        }

        public static String getTypeByValue(String value) {
            if (value == null) {
                return ODOO.SELL.type;
            }
            for (ODOO odoo : ODOO.values()) {
                if (odoo.value.equalsIgnoreCase(value)) {
                    return odoo.type;
                }
            }
            return null;
        }

        public static ODOO fromValueRequired(String value) {
            if (ObjectUtils.isEmpty(value)) {
                throw new BusinessException(ApplicationConstants.ValidationCode.not_blank_type);
            }

            if (!SELL.value.equalsIgnoreCase(value) && !RETURN.value.equalsIgnoreCase(value)) {
                throw new BusinessException(ApplicationConstants.ValidationCode.not_support_type, value);
            }

            return SELL.value.equalsIgnoreCase(value) ? SELL : RETURN;
        }

    }

    public enum Permission {
        READ_ONLY,
        READ_GROUP
    }

    public enum EventHandler {
        ProdRequestWithSO;
    }

    @Getter
    public enum AllocationPolicy {
        AUTO("AUTO"), // Giu ngay
        NONE("NONE"); // Khong giu

        private final String value;

        AllocationPolicy(String value) {
            this.value = value;
        }

        public static AllocationPolicy fromValue(String value) {
            for (AllocationPolicy reservationPolicy : AllocationPolicy.values()) {
                if (reservationPolicy.getValue().equalsIgnoreCase(value)) {
                    return reservationPolicy;
                }
            }
            throw new IllegalArgumentException("Không tìm thấy Allocation Policy cho giá trị: " + value);
        }
    }

    @Getter
    public enum MODULE_ID {
        GL(1L),
        AR(2L),
        INV(3L),
        FA(4L),
        AP(5L),
        ALL(6L),
        PO(7L),
        POR(-7L),
        SO(8L),
        DOR(-8L);

        private final Long value;

        MODULE_ID(Long v) {
            this.value = v;
        }

        public Long v() {
            return this.value;
        }
    }

    public enum WorkflowRootType {
        SO, DO
    }

    @Getter
    public enum KeyMapper {
        id("id"), code("code"), states("states"), isInit("isInit"), isComplete("isComplete"), to("to"), subject("subject"), content("content"), title("title"),
        from("from"), cid("cid"), application("application"), refId("refId"), refType("refType"), web("web"), email("email"), status("status"), type("type"),
        startDate("startDate"), endDate("endDate"), parentCode("parentCode"), data("data"), name("name"), parentId("parentId"), description("description"), keyword("keyword"),
        rootId("rootId"), task("task"), log("log"), info("info"), projectCode("projectCode"), message("message"), totalEffort("totalEffort"), percentComplete("percentComplete"),
        startTime("startTime"), endTime("endTime"), effort("effort"), percent("percent"), parent("parent"), week("week");

        final String key;

        KeyMapper(String key) {
            this.key = key;
        }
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
        not_found_data_save_with("1215", "common.validate.not_found.data.save_with", "common.validate.not_found.data.save_with"),
        not_found_data_delete("1216", "common.validate.not_found.data.delete", "common.validate.not_found.data.delete"),
        not_found_data_parent("1217", "common.validate.not_found.data.parent", "common.validate.not_found.data.parent"),
        // Not Support
        not_support_status("1301", "common.validate.not_support.status", "common.validate.not_support.status"),
        not_support_state("1302", "common.validate.not_support.state", "common.validate.not_support.state"),
        not_support_state_alike("1303", "common.validate.not_support.state_alike", "common.validate.not_support.state_alike"),
        not_support_type("1400", "common.validate.not_support.type", "common.validate.not_support.type"),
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
        // Workflow
        workflow_config_not_found("1800", "workflow_config.validate.not_found", "workflow_config.validate.not_found"),
        workflow_config_not_blank_code("1801", "workflow_config.validate.not_blank.code", "workflow_config.validate.not_blank.code"),
        workflow_config_not_blank_type("1802", "workflow_config.validate.not_blank.type", "workflow_config.validate.not_blank.type"),
        // SO Header
        so_header_not_found("3000", "so_header.validate.not_found", "so_header.validate.not_found"),
        so_header_validate_not_found_transaction("3001", "so_header.validate.not_found.transaction", "so_header.validate.not_found.transaction"),
        so_header_validate_not_found_transaction_type("3002", "so_header.validate.not_found.transaction_type", "so_header.validate.not_found.transaction_type"),
        so_header_validate_not_found_trans_code("3003", "so_header.validate.not_found.trans_code", "so_header.validate.not_found.trans_code"),
        so_header_not_blank_trans_code("3101", "so_header.validate.not_blank.trans_code", "so_header.validate.not_blank.trans_code"),
        so_header_not_blank_transaction("3102", "so_header.validate.not_blank.transaction", "so_header.validate.not_blank.transaction"),
        so_header_not_blank_sales_style("3103", "so_header.validate.not_blank.sales_style", "so_header.validate.not_blank.sales_style"),
        so_header_not_blank_exchange_rate("3104", "so_header.validate.not_blank.exchange_rate", "so_header.validate.not_blank.exchange_rate"),
        so_header_not_blank_currency("3105", "so_header.validate.not_blank.currency", "so_header.validate.not_blank.currency"),
        so_header_not_change_code("3200", "so_header.validate.not_change.code", "so_header.validate.not_change.code"),
        so_header_responsible_not_in_sale_group("3201", "so_header.validate.responsible_not_in_sale_group", "so_header.validate.responsible_not_in_sale_group"),
        // SO Header - Warehouse reservation
        so_inventory_scope_missing("3202", "so_header.inventory.scope_missing", "so_header.inventory.scope_missing"),
        so_inventory_rejected("3203", "so_header.inventory.rejected", "so_header.inventory.rejected"),
        so_inventory_unavailable("3204", "so_header.inventory.unavailable", "so_header.inventory.unavailable"),
        so_inventory_scope_invalid("3205", "so_header.inventory.scope_invalid", "so_header.inventory.scope_invalid"),
        so_inventory_site_inactive("3212", "so_header.inventory.site_inactive", "so_header.inventory.site_inactive"),
        so_inventory_policy_invalid("3208", "so_header.inventory.policy_invalid", "so_header.inventory.policy_invalid"),
        so_inventory_line_invalid("3209", "so_header.inventory.line_invalid", "so_header.inventory.line_invalid"),
        so_submit_state_invalid("3210", "so_header.submit.state_invalid", "so_header.submit.state_invalid"),
        so_submit_lines_missing("3211", "so_header.submit.lines_missing", "so_header.submit.lines_missing"),
        // SO Transaction
        so_transaction_not_found("4000", "so_transaction.validate.not_found", "so_transaction.validate.not_found"),
        so_transaction_not_found_item_code("4001", "so_transaction.validate.not_found.item_code", "so_transaction.validate.not_found.item_code"),
        so_transaction_not_blank_so_header_id("4100", "so_transaction.validate.not_blank.so_header_id", "so_transaction.validate.not_blank.po_header_id"),
        so_transaction_not_blank_item_code("4101", "so_transaction.validate.not_blank.item_code", "so_transaction.validate.not_blank.item_code"),
        so_transaction_not_blank_site_code("4102", "so_transaction.validate.not_blank.site_code", "so_transaction.validate.not_blank.site_code"),
        so_transaction_not_blank_warehouse_code("4103", "so_transaction.validate.not_blank.warehouse_code", "so_transaction.validate.not_blank.warehouse_code"),
        so_transaction_not_blank_unit("4104", "so_transaction.validate.not_blank.unit", "so_transaction.validate.not_blank.unit"),
        so_transaction_not_blank_quantity("4105", "so_transaction.validate.not_blank.quantity", "so_transaction.validate.not_blank.quantity"),
        so_transaction_not_blank_price_rule_id("4106", "so_transaction.validate.not_blank.price_rule_id", "so_transaction.validate.not_blank.price_rule_id"),
        so_transaction_not_blank_selling_price("4107", "so_transaction.validate.not_blank.selling_price", "so_transaction.validate.not_blank.selling_price"),
        so_transaction_not_blank_discount_price("4108", "so_transaction.validate.not_blank.discount_price", "so_transaction.validate.not_blank.discount_price"),
        so_transaction_not_blank_lot_no("4109", "so_transaction.validate.not_blank.lot_no", "so_transaction.validate.not_blank.lot_no"),
        so_transaction_not_change_so_header_id("4200", "so_transaction.validate.not_change.so_header_id", "so_transaction.validate.not_blank.so_header_id"),
        so_transaction_not_change_code("4201", "so_transaction.validate.not_change.code", "so_transaction.validate.not_blank.code"),
        so_transaction_check_exceed_delivered_quantity("4300", "so_transaction.validate.check_exceed.delivered_quantity", "so_transaction.validate.check_exceed.delivered_quantity"),
        so_transaction_not_found_item_warehouse("4301", "so_transaction.validate.not_found.item_warehouse", "so_transaction.validate.not_found.item_warehouse"),
        so_transaction_check_value_quantity_exceed_item_warehouse("4302", "so_transaction.check_value.quantity.exceed.item_warehouse", "so_transaction.check_value.quantity.exceed.item_warehouse"),
        so_transaction_stock_check_service_unavailable("4303", "so_transaction.stock_check.service_unavailable", "so_transaction.stock_check.service_unavailable"),
        // DO Header
        do_header_not_found("5000", "do_header.validate.not_found", "do_header.validate.not_found"),
        do_header_validate_not_found_transaction("5001", "do_header.validate.not_found.transaction", "do_header.validate.not_found.transaction"),
        do_header_validate_not_found_transaction_type("5002", "do_header.validate.not_found.transaction_type", "do_header.validate.not_found.transaction_type"),
        do_header_validate_not_found_trans_code("5003", "do_header.validate.not_found.trans_code", "do_header.validate.not_found.trans_code"),
        do_header_validate_not_found_data_related_ref("5004", "do_header.validate.not_found.data.related_ref", "do_header.validate.not_found.data.related_ref"),
        do_header_not_blank_transaction("5100", "do_header.validate.not_blank.transaction", "do_header.validate.not_blank.transaction"),
        do_header_not_blank_sales_style("5101", "do_header.validate.not_blank.sales_style", "do_header.validate.not_blank.sales_style"),
        do_header_not_blank_exchange_rate("5102", "do_header.validate.not_blank.exchange_rate", "do_header.validate.not_blank.exchange_rate"),
        do_header_not_blank_currency("5103", "do_header.validate.not_blank.currency", "do_header.validate.not_blank.currency"),
        do_header_not_blank_trans_code("5104", "do_header.validate.not_blank.trans_code", "do_header.validate.not_blank.trans_code"),
        do_header_not_blank_trans_type("5105", "do_header.validate.not_blank.trans_type", "do_header.validate.not_blank.trans_type"),
        do_header_not_blank_trans_date("5106", "do_header.validate.not_blank.trans_date", "do_header.validate.not_blank.trans_date"),
        do_header_not_blank_period("5107", "do_header.validate.not_blank.period", "do_header.validate.not_blank.period"),
        do_header_not_blank_ref_code("5108", "do_header.validate.not_blank.ref_code", "do_header.validate.not_blank.ref_code"),
        do_header_not_blank_type_return_related_ref("5109", "do_header.validate.not_blank.type.return.related_ref", "do_header.validate.not_blank.type.return.related_ref"),
        do_header_not_change_code("5200", "do_header.validate.not_change.code", "do_header.validate.not_change.code"),
        do_header_exists_data("5300", "do_header.validate.exists.data", "do_header.validate.exists.data"),
        do_header_invalid_same_type("5401", "do_header.validate.invalid.same_type", "do_header.validate.invalid.same_type"),
        do_header_invalid_same_ref_code_with_related_ref("5402", "do_header.validate.invalid.same.ref_code.with.related_ref", "do_header.validate.invalid.same.ref_code.with.related_ref"),
        // DO Header - Warehouse reservation
        do_inventory_rejected("5203", "do_header.inventory.rejected", "do_header.inventory.rejected"),
        do_inventory_unavailable("5204", "do_header.inventory.unavailable", "do_header.inventory.unavailable"),
        // SO Transaction
        do_transaction_not_found("6000", "do_transaction.validate.not_found", "do_transaction.validate.not_found"),
        do_transaction_not_found_item("6001", "do_transaction.validate.not_found.item", "do_transaction.validate.not_found.item"),
        do_transaction_not_found_item_code("6002", "do_transaction.validate.not_found.item_code", "do_transaction.validate.not_found.item_code"),
        do_transaction_not_found_unit("6003", "do_transaction.validate.not_found.unit", "do_transaction.validate.not_found.unit"),
        do_transaction_not_found_warehouse("6004", "do_transaction.validate.not_found.warehouse", "do_transaction.validate.not_found.warehouse"),
        do_transaction_not_found_site("6005", "do_transaction.validate.not_found.site", "do_transaction.validate.not_found.site"),
        do_transaction_not_found_item_warehouse("6006", "do_transaction.validate.not_found.item_warehouse", "do_transaction.validate.not_found.item_warehouse"),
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
        do_transaction_not_blank_unit_cost("6110", "do_transaction.validate.not_blank.unit_cost", "do_transaction.validate.not_blank.unit_cost"),
        do_transaction_not_change_do_header_id("6200", "do_transaction.validate.not_change.do_header_id", "do_transaction.validate.not_change.do_header_id"),
        do_transaction_not_change_so_header_id("6201", "do_transaction.validate.not_change.so_header_id", "do_transaction.validate.not_change.so_header_id"),
        do_transaction_not_change_so_transaction_id("6202", "do_transaction.validate.not_change.so_transaction_id", "do_transaction.validate.not_change.so_transaction_id"),
        do_transaction_check_value_quantity_exceed_item_warehouse("6300", "do_transaction.check_value.quantity.exceed.item_warehouse", "do_transaction.check_value.quantity.exceed.item_warehouse"),
        // Ref Usage
        ref_usage_validate_not_found("9000", "ref_usage.validate.not_found", "ref_usage.validate.not_found"),
        ref_usage_validate_not_found_source("9001", "ref_usage.validate.not_found.source", "ref_usage.validate.not_found.source"),
        ref_usage_validate_not_found_source_with_key("9002", "ref_usage.validate.not_found.source_with_key", "ref_usage.validate.not_found.source_with_key"),
        ref_usage_validate_not_found_item("9003", "ref_usage.validate.not_found.item", "ref_usage.validate.not_found.item"),
        ref_usage_validate_not_found_item_with_id("9004", "ref_usage.validate.not_found.item_with_id", "ref_usage.validate.not_found.item_with_id"),
        ref_usage_validate_not_found_item_with_code("9005", "ref_usage.validate.not_found.item_with_code", "ref_usage.validate.not_found.item_with_code"),
        ref_usage_validate_not_found_item_exchange("9006", "ref_usage.validate.not_found.item_exchange", "ref_usage.validate.not_found.item_exchange"),
        ref_usage_validate_not_blank_source_type("9100", "ref_usage.validate.not_blank.source_type", "ref_usage.validate.not_blank.source_type"),
        ref_usage_validate_not_blank_source_code("9101", "ref_usage.validate.not_blank.source_code", "ref_usage.validate.not_blank.source_code"),
        ref_usage_validate_not_blank_target_type("9102", "ref_usage.validate.not_blank.target_type", "ref_usage.validate.not_blank.target_type"),
        ref_usage_validate_not_blank_target_code("9103", "ref_usage.validate.not_blank.target_code", "ref_usage.validate.not_blank.target_code"),
        ref_usage_validate_not_blank_target_item("9104", "ref_usage.validate.not_blank.target_item", "ref_usage.validate.not_blank.target_item"),
        ref_usage_validate_exists_data("9200", "ref_usage_validate.exists.data", "ref_usage_validate.exists.data"),
        ref_usage_validate_exists_data_with_key("9201", "ref_usage_validate.exists.data.with.key", "ref_usage_validate.exists.data.with.key"),
        ref_usage_validate_check_value_quantity("9300", "ref_usage.validate.check_value.quantity", "ref_usage.validate.check_value.quantity"),
        ref_usage_validate_check_value_remain_quantity("9302", "ref_usage.validate.check_value.remain_quantity", "ref_usage.validate.check_value.remain_quantity"),
        ref_usage_validate_check_value_cancel_overflow("9303", "ref_usage.validate.check_value.cancel_overflow", "ref_usage.validate.check_value.cancel_overflow"),
        ref_usage_inventory_location_not_supported("9304", "ref_usage.inventory.location.not_supported", "ref_usage.inventory.location.not_supported"),
        // Category
        category_not_found("10000", "category.validate.not_found", "category.validate.not_found"),
        category_not_blank_code("10100", "category.validate.not_blank.code", "category.validate.not_blank.code"),
        category_not_blank_name("10101", "category.validate.not_blank.name", "category.validate.not_blank.name"),
        category_not_blank_type("10102", "category.validate.not_blank.type", "category.validate.not_blank.type"),
        category_exists_code("10200", "category.validate.exists.code", "category.validate.exists.code"),
        // So Type
        so_type_not_found("11000", "so_type.validate.not_found", "so_type.validate.not_found"),
        so_type_not_blank_code("11100", "so_type.validate.not_blank.code", "so_type.validate.not_blank.code"),
        so_type_not_blank_name("11101", "so_type.validate.not_blank.name", "so_type.validate.not_blank.name"),
        so_type_exists_code("11200", "so_type.validate.exists.code", "so_type.validate.exists.code"),
        // So Group
        so_group_not_found("12000", "so_group.validate.not_found", "so_group.validate.not_found"),
        so_group_not_blank_code("12100", "so_group.validate.not_blank.code", "so_group.validate.not_blank.code"),
        so_group_not_blank_name("12101", "so_group.validate.not_blank.name", "so_group.validate.not_blank.name"),
        so_group_not_blank_type("12102", "so_group.validate.not_blank.type", "so_group.validate.not_blank.type"),
        so_group_exists_code("12200", "so_group.validate.exists.code", "so_group.validate.exists.code"),
        // Sale Org
        sale_org_not_found("13000", "sale_org.validate.not_found", "sale_org.validate.not_found"),
        sale_org_not_blank_code("13100", "sale_org.validate.not_blank.code", "sale_org.validate.not_blank.code"),
        sale_org_not_blank_name("13101", "sale_org.validate.not_blank.name", "sale_org.validate.not_blank.name"),
        sale_org_not_blank_type("13102", "sale_org.validate.not_blank.type", "sale_org.validate.not_blank.type"),
        sale_org_exists_code("13200", "sale_org.validate.exists.code", "sale_org.validate.exists.code"),
        // Delivery Terms
        delivery_terms_not_found("14000", "delivery_terms.validate.not_found", "delivery_terms.validate.not_found"),
        delivery_terms_not_blank_code("14100", "delivery_terms.validate.not_blank.code", "delivery_terms.validate.not_blank.code"),
        delivery_terms_not_blank_name("14101", "delivery_terms.validate.not_blank.name", "delivery_terms.validate.not_blank.name"),
        delivery_terms_exists_code("14200", "delivery_terms.validate.exists.code", "delivery_terms.validate.exists.code"),
        // Distribution Channel
        distribution_channel_not_found("15000", "distribution_channel.validate.not_found", "distribution_channel.validate.not_found"),
        distribution_channel_not_blank_code("15100", "distribution_channel.validate.not_blank.code", "distribution_channel.validate.not_blank.code"),
        distribution_channel_not_blank_name("15101", "distribution_channel.validate.not_blank.name", "distribution_channel.validate.not_blank.name"),
        distribution_channel_not_blank_type("15102", "distribution_channel.validate.not_blank.type", "distribution_channel.validate.not_blank.type"),
        distribution_channel_exists_code("15200", "distribution_channel.validate.exists.code", "distribution_channel.validate.exists.code"),
        // Division
        division_not_found("16000", "division.validate.not_found", "division.validate.not_found"),
        division_not_blank_code("16100", "division.validate.not_blank.code", "division.validate.not_blank.code"),
        division_not_blank_name("16101", "division.validate.not_blank.name", "division.validate.not_blank.name"),
        division_not_blank_type("16102", "division.validate.not_blank.type", "division.validate.not_blank.type"),
        division_exists_code("16200", "division.validate.exists.code", "division.validate.exists.code"),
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
        promotion_rule_pricing_invalid("3031", "promotion_rule_pricing_invalid", "promotion_rule_pricing_invalid"),
        promotion_rule_pricing_existed("3032", "promotion_rule_pricing_existed", "promotion_rule_pricing_existed"),
        cant_update_sale_order_when_items_existed("3033", "cant_update_sale_order_when_items_existed", "cant_update_sale_order_when_items_existed"),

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
}
