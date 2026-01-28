package com.xdp.so.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.converter.HashMapConverter;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.CouchDbEntity;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.Constants;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.so.dto.request.SoGroupRequest;
import com.xdp.so.utils.ApplicationConstants;
import io.hypersistence.utils.hibernate.type.array.ListArrayType;
import jakarta.persistence.*;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.Type;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Entity
@Data
@RequiredArgsConstructor
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(allowSetters = true, value = {"companyId"})
@Table(indexes = {
        @Index(name = "so_group_idx", columnList = "companyId, parentId"),
        @Index(name = "so_group_code_idx", columnList = "companyId, code"),
})
@SuperBuilder
@IdClass(Identity.class)
public class SoGroup extends PersistableEntity<Long> implements CouchDbEntity {
    @Id
    private Long id;
    private Long parentId;
    private String code;
    private String name;
    private String description;
    private String type;
    @Type(ListArrayType.class)
    @Column(name = "orgs", columnDefinition = "bigint[]")
    private List<Long> orgs;

    @Convert(converter = HashMapConverter.class)
    @Column(columnDefinition = "jsonb")
    private Map<String, List<String>> involves;

    @Builder.Default
    private String permission = ApplicationConstants.Permission.READ_ONLY.name();

    public static SoGroup of(RequestContext context, SoGroupRequest dto) {
        return SoGroup.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .parentId(dto.getParentId())
                .code(dto.getCode())
                .name(dto.getName())
                .type(dto.getType())
                .involves(dto.getInvolves())
                .permission(dto.getPermission())
                .orgs(dto.getOrgs())
                .description(dto.getDescription())
                .createDate(context.getRequestTime())
                .modifiedDate(context.getRequestTime())
                .status(Constants.ENTITY_ACTIVE)
                .build();
    }

    public void changeStatus(RequestContext context, Integer status) {
        this.setStatus(status);
        this.setModifiedDate(context.getRequestTime());
        this.setUpdateBy(context.getRequester());
    }

    public void updateFrom(RequestContext context, SoGroupRequest request) {
        this.setName(request.getName());
        this.setDescription(request.getDescription());
        this.setCode(request.getCode());
        this.setInvolves(request.getInvolves());
        this.setType(request.getType());
        this.setOrgs(request.getOrgs());
        this.setParentId(request.getParentId());
        this.setPermission(request.getPermission());
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(context.getRequestTime());
        this.setStatus(request.getStatus() == null ? Constants.ENTITY_INACTIVE : request.getStatus());
    }

    public boolean isValid() {
        return getStatus() != null && getStatus() == Constants.ENTITY_ACTIVE
                && code != null && !code.trim().isEmpty()
                && type != null && !type.trim().isEmpty();
    }

    @Override
    public String getCouchId() {
        return id != null ? id.toString() : null;
    }
}
