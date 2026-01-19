package com.xdp.so.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.CouchDbEntity;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.Constants;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.so.dto.request.SaleOrgRequest;
import io.hypersistence.utils.hibernate.type.array.ListArrayType;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.Type;

import java.util.List;

@Entity
@Data
@RequiredArgsConstructor
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(allowSetters = true, value = {"companyId"})
@Table(indexes = {
        @Index(name = "so_org_idx", columnList = "companyId, parentId"),
        @Index(name = "so_org_code_idx", columnList = "companyId, code"),
})
@SuperBuilder
@IdClass(Identity.class)
public class SaleOrg extends PersistableEntity<Long> implements CouchDbEntity {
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


    public static SaleOrg of(RequestContext context, SaleOrgRequest dto) {
        return SaleOrg.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .parentId(dto.getParentId())
                .orgs(dto.getOrgs())
                .code(dto.getCode())
                .name(dto.getName())
                .type(dto.getType())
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

    public void updateFrom(RequestContext context, SaleOrgRequest request) {
        this.setName(request.getName());
        this.setDescription(request.getDescription());
        this.setCode(request.getCode());
        this.setType(request.getType());
        this.setOrgs(request.getOrgs());
        this.setParentId(request.getParentId());
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(context.getRequestTime());
        this.setStatus(request.getStatus() == null ? Constants.ENTITY_INACTIVE : request.getStatus());
    }

    public boolean isValid() {
        return getStatus() != null && getStatus() == Constants.ENTITY_ACTIVE
                && code != null && !code.trim().isEmpty()
                && type != null && !type.trim().isEmpty();
    }

    public static List<SaleOrg> of(RequestContext context, String type, List<SaleOrgRequest> requests) {
        return requests.stream()
                .map(request -> {
                    SaleOrg saleOrg = SaleOrg.builder()
                            .id(SnowflakeId.getInstance().nextId())
                            .companyId(context.getCompanyId())
                            .createBy(context.getRequester())
                            .updateBy(context.getRequester())
                            .parentId(request.getParentId())
                            .code(request.getCode())
                            .name(request.getName())
                            .type(type)
                            .description(request.getDescription())
                            .createDate(context.getRequestTime())
                            .modifiedDate(context.getRequestTime())
                            .status(Constants.ENTITY_ACTIVE)
                            .build();
                    return saleOrg;
                })
                .toList();
    }

    @Override
    public String getCouchId() {
        return id != null ? id.toString() : null;
    }
}
