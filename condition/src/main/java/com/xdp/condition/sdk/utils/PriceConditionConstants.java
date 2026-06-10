package com.xdp.condition.sdk.utils;

/**
 * Hằng số dùng cho Price/Discount Rule Framework (Phase 1-2): appType, calcType,
 * operator, side, sourceType, priceLayer/priorityLayer, scope, lifecycleStatus.
 * <p>
 * Toàn bộ giá trị dùng tiếng Anh chuẩn nghiệp vụ (business-standard English).
 */
public final class PriceConditionConstants {

    private PriceConditionConstants() {
    }

    // ===== appType (A1 - PriceConditionType: loại thành phần giá) =====
    /** Giá bán cơ sở */
    public static final String APP_BASE_PRICE = "BASE_PRICE";
    /** Chiết khấu */
    public static final String APP_DISCOUNT = "DISCOUNT";
    /** Phụ phí */
    public static final String APP_SURCHARGE = "SURCHARGE";
    /** Cước vận chuyển */
    public static final String APP_FREIGHT = "FREIGHT";
    /** Giá vốn (COGS) */
    public static final String APP_COST = "COST";
    /** Markup / biên lợi nhuận */
    public static final String APP_MARKUP = "MARKUP";
    /** Thuế */
    public static final String APP_TAX = "TAX";

    // ===== calcType (cách tính giá trị) =====
    /** Giá trị cố định / cơ sở */
    public static final String CALC_FIXED_AMOUNT = "FIXED_AMOUNT";
    /** Tính theo phần trăm */
    public static final String CALC_PERCENTAGE = "PERCENTAGE";
    /** Giá trị tuyệt đối (flat) */
    public static final String CALC_FLAT_VALUE = "FLAT_VALUE";
    /** Tính theo công thức */
    public static final String CALC_FORMULA = "FORMULA";
    /** Tính theo bậc thang (scale tiers) */
    public static final String CALC_TIERED = "TIERED";

    // ===== operator (toán tử áp dụng vào tổng) =====
    public static final String OPERATOR_ADD = "ADD";
    public static final String OPERATOR_SUBTRACT = "SUBTRACT";

    // ===== sourceType (nguồn dữ liệu) =====
    public static final String SOURCE_MANUAL = "MANUAL";
    public static final String SOURCE_FROM_LIST = "FROM_LIST";
    public static final String SOURCE_INTEGRATION = "INTEGRATION";
    public static final String SOURCE_AUTO = "AUTO";

    // ===== side (phạm vi áp dụng) =====
    public static final String SIDE_SALES = "SALES";
    public static final String SIDE_PURCHASING = "PURCHASING";
    public static final String SIDE_BOTH = "BOTH";

    // ===== priceLayer / priorityLayer (6-layer access sequence) =====
    public static final String LAYER_CONTRACT = "CONTRACT";
    public static final String LAYER_CUSTOMER = "CUSTOMER";
    public static final String LAYER_CHANNEL = "CHANNEL";
    public static final String LAYER_REGION = "REGION";
    public static final String LAYER_UOM = "UOM";
    public static final String LAYER_STANDARD = "STANDARD";

    // ===== scope (A2 - PriceConditionTable) =====
    public static final String SCOPE_PRICE = "PRICE";
    public static final String SCOPE_DISCOUNT = "DISCOUNT";
    public static final String SCOPE_SURCHARGE = "SURCHARGE";

    // ===== lifecycleStatus (master data versioning - PriceConditionType) =====
    public static final String STATUS_DRAFT = "DRAFT";
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_INACTIVE = "INACTIVE";
    public static final String STATUS_EXPIRED = "EXPIRED";
}
