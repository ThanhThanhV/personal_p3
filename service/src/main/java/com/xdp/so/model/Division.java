package com.xdp.so.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.Constants;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.lib.dto.RequestContext;
import com.xdp.so.dto.request.DivisionRequest;
import jakarta.persistence.*;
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
        @Index(name = "so_division_idx", columnList = "companyId, parentId"),
        @Index(name = "so_division_idx", columnList = "companyId, code"),
})
@SuperBuilder
@IdClass(Identity.class)
public class Division extends PersistableEntity<Long> {
    @Id
    private Long id;

    private Long parentId;
    private String code;
    private String name;
    private String description;
    private String type;

    public static Division of(RequestContext context, DivisionRequest dto) {
        Instant now = context.getRequestTime().toInstant();

        return Division.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .parentId(dto.getParentId())
                .code(dto.getCode())
                .name(dto.getName())
                .type(dto.getType())
                .description(dto.getDescription())
                .createDate(now)
                .modifiedDate(now)
                .status(Constants.ENTITY_ACTIVE)
                .build();
    }

    public void changeStatus(RequestContext context, Integer status) {
        Instant now = context.getRequestTime().toInstant();

        this.setStatus(status);
        this.setModifiedDate(now);
        this.setUpdateBy(context.getRequester());
    }

    public void updateFrom(RequestContext context, DivisionRequest request) {
        Instant now = context.getRequestTime().toInstant();

        this.setName(request.getName());
        this.setDescription(request.getDescription());
        this.setCode(request.getCode());
        this.setType(request.getType());
        this.setParentId(request.getParentId());
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(now);
        this.setStatus(request.getStatus() == null ? Constants.ENTITY_INACTIVE : request.getStatus());
    }

    public boolean isValid() {
        return getStatus() != null && getStatus() == Constants.ENTITY_ACTIVE
                && code != null && !code.trim().isEmpty()
                && type != null && !type.trim().isEmpty();
    }

    public static List<Division> of(RequestContext context, String type, List<DivisionRequest> requests) {
        Instant now = context.getRequestTime().toInstant();

        return requests.stream()
                .map(request -> {
                    Division division = Division.builder()
                            .id(SnowflakeId.getInstance().nextId())
                            .companyId(context.getCompanyId())
                            .createBy(context.getRequester())
                            .updateBy(context.getRequester())
                            .parentId(request.getParentId())
                            .code(request.getCode())
                            .name(request.getName())
                            .type(type)
                            .description(request.getDescription())
                            .createDate(now)
                            .modifiedDate(now)
                            .status(Constants.ENTITY_ACTIVE)
                            .build();
                    return division;
                })
                .toList();
    }
}
