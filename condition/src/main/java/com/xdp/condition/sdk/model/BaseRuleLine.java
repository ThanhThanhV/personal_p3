package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.utils.RuleConstants;
import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.exceptions.BusinessException;
import com.xdp.lib.models.PersistableEntity;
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
    }

    public void initUpdate(RequestContext context) {
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(context.getRequestTime());

        normalize();
    }

    protected void applyUpdate(
            RequestContext context,
            BaseRuleLine request
    ) {
        this.applyType = request.getApplyType();

        this.itemId = request.getItemId();
        this.itemCode = request.getItemCode();
        this.itemGroupCode = request.getItemGroupCode();

        this.transactionConditionType = request.getTransactionConditionType();
        this.priority = request.getPriority();
        this.description = request.getDescription();
        this.configs = request.getConfigs();

        initUpdate(context);
    }

    protected void normalize() {
        this.applyType = normalizeText(this.applyType);

        this.itemCode = normalizeText(this.itemCode);
        this.itemGroupCode = normalizeText(this.itemGroupCode);

        this.transactionConditionType = resolveTransactionConditionType();
        this.priority = this.priority == null ? 0 : this.priority;

        if (ObjectUtils.isEmpty(this.configs)) {
            this.configs = new HashMap<>();
        }

        validateApplyTarget();
    }

    private String resolveTransactionConditionType() {
        if (ObjectUtils.isNotEmpty(this.configs)) {
            Object type = this.configs.get(RuleConstants.TRANSACTION_CONDITION_TYPE);
            if (type != null && !type.toString().isBlank()) {
                return type.toString().trim();
            }
        }

        if (this.transactionConditionType != null
                && !this.transactionConditionType.isBlank()) {
            return this.transactionConditionType.trim();
        }

        return RuleConstants.QUANTITY; // "quantity"
    }

    private void validateApplyTarget() {
        if (this.applyType == null || this.applyType.isBlank()) {
            throw new BusinessException("1997", "apply_type_required");
        }

        if (RuleConstants.APPLY_TYPE_ITEM.equals(this.applyType)) {
            boolean hasItem = this.itemId != null
                    || ObjectUtils.isNotEmpty(this.itemCode);

            if (!hasItem) {
                throw new BusinessException("1997", "rule_line_item_required");
            }
        }

        if (RuleConstants.APPLY_TYPE_ITEM_GROUP.equals(this.applyType)
                && ObjectUtils.isEmpty(this.itemGroupCode)) {
            throw new BusinessException("1997", "rule_line_item_group_required");
        }
    }

    private String normalizeText(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

}