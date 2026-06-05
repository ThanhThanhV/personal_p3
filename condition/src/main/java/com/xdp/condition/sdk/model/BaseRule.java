package com.xdp.condition.sdk.model;

import com.xdp.condition.sdk.utils.ConditionConstants;
import com.xdp.condition.sdk.utils.DateUtils;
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
import java.util.List;
import java.util.Map;

@MappedSuperclass
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@FieldDefaults(level = AccessLevel.PROTECTED)
public abstract class BaseRule extends PersistableEntity<Long> {

    @Id
    Long id;

    Long parentId;
    Long rootId;
    Integer level;

    @Column(columnDefinition = "ltree")
    String path;

    @Column(nullable = false, length = 100)
    String code;

    @Column(nullable = false)
    String name;

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant fromDate;

    @Column(columnDefinition = "TIMESTAMP WITH TIME ZONE")
    Instant toDate;

    Integer priority;

    /**
     * OVERRIDE / MERGE
     */
    String inheritMode;

    @Column(columnDefinition = "text")
    String description;

    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "text")
    Map<String, Object> configs;

    public void initCreate(RequestContext context) {
        Instant now = context.getRequestTime();

        this.id = SnowflakeId.getInstance().nextId();
        this.setCompanyId(context.getCompanyId());
        this.level = this.level == null ? 0 : this.level;
        this.priority = this.priority == null ? 0 : this.priority;
        this.inheritMode = this.inheritMode == null ? "OVERRIDE" : this.inheritMode;
        this.setStatus(this.getStatus() == null ? 1 : this.getStatus());
        this.setCreateBy(context.getRequester());
        this.setUpdateBy(context.getRequester());
        this.setCreateDate(now);
        this.setModifiedDate(now);

        normalizeEffectiveDate();
    }

    public void initUpdate(RequestContext context) {
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(context.getRequestTime());

        normalizeEffectiveDate();
    }

    public void applyUpdate(RequestContext context, BaseRule request) {
        this.parentId = request.getParentId();
        this.rootId = request.getRootId();
        this.level = request.getLevel();
        this.path = request.getPath();

        this.code = request.getCode();
        this.name = request.getName();
        this.fromDate = request.getFromDate();
        this.toDate = request.getToDate();
        this.priority = request.getPriority();
        this.inheritMode = request.getInheritMode();
        this.description = request.getDescription();
        this.configs = request.getConfigs();

        initUpdate(context);
    }

    protected void normalizeEffectiveDate() {
        if (this.fromDate != null) {
            this.fromDate = DateUtils.normalizeFromDate(this.fromDate);
        }

        if (this.toDate != null) {
            this.toDate = DateUtils.normalizeToDate(this.toDate);
        }

        if (this.fromDate != null
                && this.toDate != null
                && this.toDate.isBefore(this.fromDate)) {
            throw new BusinessException(ConditionConstants.ValidationCode.invalid_to_date_must_after_or_equal_from_date);
        }
    }

    public void validateParentDateContainsChildren(
            List<? extends BaseRule> children
    ) {
        if (ObjectUtils.isEmpty(children)) {
            return;
        }

        for (BaseRule child : children) {

            if (this.fromDate != null
                    && child.getFromDate() != null
                    && child.getFromDate().isBefore(this.fromDate)) {
                throw new BusinessException(ConditionConstants.ValidationCode.invalid_parent_from_date_must_lte_child_from_date);
            }

            if (this.toDate != null) {

                if (child.getToDate() == null) {
                    throw new BusinessException(ConditionConstants.ValidationCode.invalid_child_to_date_must_not_be_null_when_parent_has_to_date);
                }

                if (child.getToDate().isAfter(this.toDate)) {
                    throw new BusinessException(ConditionConstants.ValidationCode.invalid_parent_to_date_must_gte_child_to_date);
                }
            }
        }
    }

}