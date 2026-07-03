package com.xdp.so.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.Constants;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.so.dto.request.TypeRequest;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.List;


@Entity
@Data
@RequiredArgsConstructor
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(allowSetters = true, value = {"companyId"})
@Table(indexes = {
        @Index(name = "so_type_idx", columnList = "companyId,code"),
})
@SuperBuilder
@IdClass(Identity.class)
public class SoType extends PersistableEntity<Long> {
    @Id
    private Long id;
    private String code;
    private String name;
    private String description;
    private Long cancelDay;

    //loại giao dịch lấy từ MD
    private String transType;

    // Bật/tắt kiểm tra tồn kho
    @Builder.Default
    private Boolean stockCheckEnabled = false;

    @Builder.Default
    private String stockCheckAction = ApplicationConstants.StockCheckAction.WARNING.name();

    public static SoType of(RequestContext context, TypeRequest dto) {
        Instant now = context.getRequestTime();

        return SoType.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .code(dto.getCode())
                .name(dto.getName())
                .transType(dto.getTransType())
                .stockCheckEnabled(dto.getStockCheckEnabled() != null ? dto.getStockCheckEnabled() : Boolean.FALSE)
                .stockCheckAction(dto.getStockCheckAction() != null ? dto.getStockCheckAction() : ApplicationConstants.StockCheckAction.WARNING.name())
                .cancelDay(dto.getCancelDay())
                .description(dto.getDescription())
                .createDate(now)
                .modifiedDate(now)
                .status(Constants.ENTITY_ACTIVE)
                .build();
    }

    public void changeStatus(RequestContext context, Integer status) {
        Instant now = context.getRequestTime();

        this.setStatus(status);
        this.setModifiedDate(now);
        this.setUpdateBy(context.getRequester());
    }

    public void updateFrom(RequestContext context, TypeRequest request) {
        Instant now = context.getRequestTime();

        this.setName(request.getName());
        this.setDescription(request.getDescription());
        this.setCode(request.getCode());
        this.setTransType(request.getTransType());
        if (request.getStockCheckEnabled() != null) {
            this.setStockCheckEnabled(request.getStockCheckEnabled());
        }
        if (request.getStockCheckAction() != null) {
            this.setStockCheckAction(request.getStockCheckAction());
        }
        this.setCancelDay(request.getCancelDay());
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(now);
        this.setStatus(request.getStatus() == null ? Constants.ENTITY_INACTIVE : request.getStatus());
    }

    public boolean isValid() {
        return getStatus() != null && getStatus() == Constants.ENTITY_ACTIVE
                && code != null && !code.trim().isEmpty();
    }

    public static List<SoType> of(RequestContext context, List<TypeRequest> requests) {
        Instant now = context.getRequestTime();

        return requests.stream()
                .map(request -> {
                    SoType soType = SoType.builder()
                            .id(SnowflakeId.getInstance().nextId())
                            .companyId(context.getCompanyId())
                            .createBy(context.getRequester())
                            .updateBy(context.getRequester())
                            .code(request.getCode())
                            .name(request.getName())
                            .transType(request.getTransType())
                            .cancelDay(request.getCancelDay())
                            .description(request.getDescription())
                            .createDate(now)
                            .modifiedDate(now)
                            .status(Constants.ENTITY_ACTIVE)
                            .build();
                    return soType;
                })
                .toList();
    }
}
