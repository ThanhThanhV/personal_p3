package com.xdp.so.stavian.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.xdp.lib.dto.RequestContext;
import com.xdp.lib.models.PersistableEntity;
import com.xdp.lib.utils.SnowflakeId;
import com.xdp.so.stavian.dto.request.StaSoHeaderExtRequest;
import com.xdp.so.stavian.utils.StavianConstants;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

/**
 * VÍ DỤ MẪU cho entity Stavian-specific (GAP-010/FR-007 — phần riêng Stavian của SoHeader:
 * brokerCustomerId, consigneeCustomerId, deliveryAddressId).
 *
 * Quy ước:
 * - Bảng đặt tên prefix "sta_" (đã chốt trong DINH-HUONG-KY-THUAT-MODULE-CORE-STAVIAN.md).
 * - Liên kết 1-1 tới entity Core (SoHeader) qua field {@code soHeaderId} (Long thuần,
 *   KHÔNG dùng @ManyToOne/@OneToOne sang com.xdp.so.model.SoHeader) — vì module stavian
 *   không depend vào module service (chỉ service mới depend vào stavian), nên không thể
 *   tham chiếu JPA entity của service. Khi cần dữ liệu SoHeader, gọi qua service layer ở
 *   module service (nơi có cả 2 dependency), KHÔNG join trực tiếp ở tầng entity.
 */
@Entity
@Data
@RequiredArgsConstructor
@EqualsAndHashCode(callSuper = false)
@JsonIgnoreProperties(allowSetters = true, value = {"companyId"})
@Table(name = "sta_so_header_ext", indexes = {
        @Index(name = "sta_so_header_ext_idx", columnList = "companyId,soHeaderId", unique = true),
})
@SuperBuilder
@IdClass(Identity.class)
public class StaSoHeaderExt extends PersistableEntity<Long> {

    @Id
    private Long id;

    /** FK logic (không phải JPA relation) tới SoHeader.id ở module service. */
    private Long soHeaderId;

    private Long brokerCustomerId;
    private Long consigneeCustomerId;
    private Long deliveryAddressId;

    public static StaSoHeaderExt of(RequestContext context, Long soHeaderId, StaSoHeaderExtRequest dto) {
        Instant now = context.getRequestTime();

        return StaSoHeaderExt.builder()
                .id(SnowflakeId.getInstance().nextId())
                .companyId(context.getCompanyId())
                .createBy(context.getRequester())
                .updateBy(context.getRequester())
                .soHeaderId(soHeaderId)
                .brokerCustomerId(dto.getBrokerCustomerId())
                .consigneeCustomerId(dto.getConsigneeCustomerId())
                .deliveryAddressId(dto.getDeliveryAddressId())
                .createDate(now)
                .modifiedDate(now)
                .status(StavianConstants.ENTITY_ACTIVE)
                .build();
    }

    public void updateFrom(RequestContext context, StaSoHeaderExtRequest dto) {
        this.setBrokerCustomerId(dto.getBrokerCustomerId());
        this.setConsigneeCustomerId(dto.getConsigneeCustomerId());
        this.setDeliveryAddressId(dto.getDeliveryAddressId());
        this.setUpdateBy(context.getRequester());
        this.setModifiedDate(context.getRequestTime());
    }
}
