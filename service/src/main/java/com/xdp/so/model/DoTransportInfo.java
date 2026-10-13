package com.xdp.so.model;

import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.so.dto.DoTransportInfoDTO;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/**
 * Phương tiện & Lái xe của DO (tab Thông tin chung) — 1 dòng / 1 do_header.
 * Lái xe lấy từ MDM driver, phương tiện lấy từ MDM vehicle.
 */
@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "do_transport_info",
        indexes = {
                @Index(name = "do_transport_info_unique", columnList = "companyId, doHeaderId", unique = true)
        }
)
@EqualsAndHashCode(callSuper = false)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DoTransportInfo extends PersistableEntity<Long> {

    @Id
    Long id;

    @Column(nullable = false)
    Long doHeaderId;

    Long driverId;
    @Column(length = 100)
    String driverCode;

    Long vehicleId;
    @Column(length = 100)
    String vehicleCode;

    public static DoTransportInfo of(RequestContext context, Long doHeaderId, DoTransportInfoDTO dto) {
        DoTransportInfo entity = DoTransportInfo.builder()
                .id(SnowflakeId.getInstance().nextId())
                .doHeaderId(doHeaderId)
                .companyId(context.getCompanyId())
                .createBy(context.getRequester())
                .createDate(context.getRequestTime())
                .status(ApplicationConstants.ENTITY_ACTIVE)
                .build();
        entity.update(context, dto);
        return entity;
    }

    public void update(RequestContext context, DoTransportInfoDTO dto) {
        this.setDriverId(dto.getDriverId());
        this.setDriverCode(dto.getDriverCode());
        this.setVehicleId(dto.getVehicleId());
        this.setVehicleCode(dto.getVehicleCode());

        // Audit
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(context.getRequestTime());
    }

    public DoTransportInfoDTO toDTO() {
        return DoTransportInfoDTO.builder()
                .id(id)
                .doHeaderId(doHeaderId)
                .driverId(driverId)
                .driverCode(driverCode)
                .vehicleId(vehicleId)
                .vehicleCode(vehicleCode)
                .build();
    }
}
