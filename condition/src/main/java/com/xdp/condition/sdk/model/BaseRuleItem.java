package com.xdp.condition.sdk.model;

import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.Map;

@MappedSuperclass
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@FieldDefaults(level = AccessLevel.PROTECTED)
public abstract class BaseRuleItem extends PersistableEntity<Long> {

    @Id
    Long id;

    /**
     * ALL / ITEM_GROUP / ITEM
     */
    @Column(nullable = false, length = 30)
    String applyType;

    String itemGroup;

    Long itemPriceId;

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
        this.priority = this.priority == null ? 0 : this.priority;
        this.setStatus(this.getStatus() == null ? 1 : this.getStatus());
        this.setCreateBy(context.getRequester());
        this.setUpdateBy(context.getRequester());
        this.setCreateDate(now);
        this.setModifiedDate(now);
    }

    public void initUpdate(RequestContext context) {
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(context.getRequestTime());
    }

    void applyUpdate(RequestContext context, BaseRuleItem request) {
        this.applyType = request.getApplyType();
        this.itemGroup = request.getItemGroup();
        this.itemPriceId = request.getItemPriceId();
        this.priority = request.getPriority();
        this.description = request.getDescription();
        this.configs = request.getConfigs();

        initUpdate(context);
    }
}