package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.TextUtils;
import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.MapUtils;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@MappedSuperclass
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@FieldDefaults(level = AccessLevel.PROTECTED)
public abstract class BaseRuleLine extends PersistableEntity<Long> {

    @Id
    Long id;

    /**
     * ALL / ITEM_GROUP / ITEM
     */
    @Column(nullable = false, length = 30)
    String applyType;

    Long itemId;

    @Column(length = 100)
    String itemCode;

    @Column(length = 100)
    String itemGroupCode;

    // Thong tin cua gia nguyen tac
    Long itemPriceId;

    /**
     * quantity / amount
     */
    @Column(length = 50)
    String transactionConditionType;

    Integer priority;

    @Column(columnDefinition = "text")
    String description;

    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    Map<String, Object> configs;

    public void initCreate(RequestContext context) {
        Instant now = context.getRequestTime();

        this.id = SnowflakeId.getInstance().nextId();
        this.setCompanyId(context.getCompanyId());
        this.setStatus(this.getStatus() == null ? 1 : this.getStatus());
        this.setCreateBy(context.getRequester());
        this.setUpdateBy(context.getRequester());
        this.setCreateDate(now);
        this.setModifiedDate(now);

        normalize();
        normalizeTarget();
    }

    public void initUpdate(RequestContext context) {
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(context.getRequestTime());

        normalize();
        normalizeTarget();
    }

    protected void applyUpdate(
            RequestContext context,
            BaseRuleLine entity
    ) {
        this.applyType = entity.getApplyType();

        this.itemId = entity.getItemId();
        this.itemCode = entity.getItemCode();
        this.itemGroupCode = entity.getItemGroupCode();
        this.itemPriceId = entity.getItemPriceId();

        this.transactionConditionType = entity.getTransactionConditionType();
        this.priority = entity.getPriority();
        this.description = entity.getDescription();
        this.configs = entity.getConfigs();

        initUpdate(context);
    }

    protected void normalize() {
        this.applyType = TextUtils.upper(this.applyType);

        this.itemCode = TextUtils.trim(this.itemCode);
        this.itemGroupCode = TextUtils.trim(this.itemGroupCode);

        this.transactionConditionType = resolveTransactionConditionType();
        this.priority = this.priority == null ? 0 : this.priority;

        if (this.configs == null) {
            this.configs = new HashMap<>();
        }

        validateApplyTarget();
        validateTransactionConditionType();
    }

    public String getEffectiveTransactionConditionType() {
        String conditionType = transactionConditionType;

        if (ObjectUtils.isEmpty(conditionType)
                && configs != null) {
            conditionType = MapUtils.getString(configs, ConditionConstants.TRANSACTION_CONDITION_TYPE);
        }

        return normalizeConditionType(conditionType);
    }

    protected void normalizeTarget() {
        this.applyType = TextUtils.upper(this.applyType);

        if (ConditionConstants.APPLY_TYPE_ALL.equals(this.applyType)) {
            this.itemPriceId = null;
            this.itemId = null;
            this.itemCode = null;
            this.itemGroupCode = null;
            return;
        }

        if (ConditionConstants.APPLY_TYPE_ITEM_GROUP.equals(this.applyType)) {
            this.itemPriceId = null;
            this.itemId = null;
            this.itemCode = null;
            this.itemGroupCode = TextUtils.upper(this.itemGroupCode);
            return;
        }

        if (ConditionConstants.APPLY_TYPE_ITEM.equals(this.applyType)) {
            this.itemCode = TextUtils.upper(this.itemCode);
            return;
        }

        throw new BusinessException(ConditionConstants.ValidationCode.base_rule_line_invalid_apply_type);
    }

    private String normalizeConditionType(
            String value
    ) {
        return ObjectUtils.isEmpty(value)
                ? ConditionConstants.QUANTITY
                : value.trim().toLowerCase();
    }

    private String resolveTransactionConditionType() {
        if (ObjectUtils.isNotEmpty(this.configs)) {
            Object type = this.configs.get(ConditionConstants.TRANSACTION_CONDITION_TYPE);
            if (type != null && !type.toString().isBlank()) {
                return TextUtils.lower(type.toString());
            }
        }

        if (ObjectUtils.isNotEmpty(this.transactionConditionType)) {
            return TextUtils.lower(this.transactionConditionType);
        }

        return ConditionConstants.QUANTITY;
    }

    private void validateTransactionConditionType() {
        if (!ConditionConstants.QUANTITY.equals(this.transactionConditionType)
                && !ConditionConstants.AMOUNT.equals(this.transactionConditionType)) {
            throw new BusinessException(ConditionConstants.ValidationCode.base_rule_line_invalid_transaction_condition_type);
        }
    }

    private void validateApplyTarget() {
        if (this.applyType == null || this.applyType.isBlank()) {
            throw new BusinessException(ConditionConstants.ValidationCode.base_rule_line_not_blank_apply_type);
        }

        if (ConditionConstants.APPLY_TYPE_ITEM.equals(this.applyType)) {
            boolean hasItem = this.itemId != null
                    || ObjectUtils.isNotEmpty(this.itemCode);

            if (!hasItem) {
                throw new BusinessException(ConditionConstants.ValidationCode.base_rule_line_not_blank_item);
            }
        }

        if (ConditionConstants.APPLY_TYPE_ITEM_GROUP.equals(this.applyType)
                && ObjectUtils.isEmpty(this.itemGroupCode)) {
            throw new BusinessException(ConditionConstants.ValidationCode.base_rule_line_not_blank_item_group);
        }
    }

}