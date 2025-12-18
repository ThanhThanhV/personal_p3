package com.xdp.so.model.condition;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.scm_so.sdk.dto.GroupTierEntityDTO;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.Date;

@EqualsAndHashCode(callSuper = false)
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
public class GroupTierEntity extends PersistableEntity<Long> {
    @Id
    private Long id;
    private Long groupTierId;
    private String entityCode;
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
    private Date fromDate;
    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ssZ", timezone = "Asia/Ho_Chi_Minh")
    private Date toDate;

    public static GroupTierEntity of(RequestContext context, GroupTierEntityDTO dto, String entityCode) {
        return GroupTierEntity.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .groupTierId(dto.getGroupTierId())
                .fromDate(dto.getFromDate())
                .toDate(dto.getToDate())
                .entityCode(entityCode)
                .createBy(context.getRequester())
                .createDate(new Date())
                .updateBy(context.getRequester())
                .modifiedDate(new Date())
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .build();
    }
}
