package com.xdp.condition.sdk.utils;

public final class RuleConstants {

    private RuleConstants() {
    }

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

}
