package com.xdp.so.stavian.model;

import com.xdp.lib.models.PersistableEntity;
import io.hypersistence.utils.hibernate.type.json.JsonType;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.Type;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Entity
@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "sta_so_header_ext",
        indexes = @Index(name = "sta_so_header_ext_unique", columnList = "soHeaderId", unique = true)
)
@EqualsAndHashCode(callSuper = false)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StaSoHeaderExt extends PersistableEntity<Long> {

    @Id
    Long id;

    @Column(nullable = false)
    Long soHeaderId;

    String brokerCustomerCode;
    String consigneeCustomerCode;
    String deliveryAddressCode;
    Long incotermVersionId;
    Long incotermTermId;
    Long originPointId;
    Long destinationPointId;
    Instant firstDeliveryDate;
    Instant lastDeliveryDate;
    Instant latestShippingDate;

    /** #4 — Điều kiện áp dụng (header-level applicability) {groupLogic, groups[...]}. Copy từ strategy của BID; editable. */
    @Type(JsonType.class)
    @Column(columnDefinition = "jsonb")
    Map<String, Object> conditionGroups;

    /** #4 — Thành phần giá (price components) [{componentCode, dataSource, formulaType, formula, fixedValue}] — mirror strategy. */
    @Type(JsonType.class)
    @Column(columnDefinition = "jsonb")
    List<Map<String, Object>> componentStructure;

    /** #4 — Công thức giá bán (sell price formula) — biểu thức string, mirror strategy. */
    @Column(columnDefinition = "text")
    String sellPriceFormula;

    /** #7/#8 — liên kết BID nguồn: bidId = Quote.id (sale-service), bidCode = Quote.quoteNumber. 1 BID ↔ 1 SO. */
    Long bidId;
    String bidCode;

    /** #8 — liên kết PO: mỗi BID/SO gắn ĐÚNG 1 PO (1 PO có thể phục vụ nhiều BID/SO). poCode = mã PO CRM. */
    Long poId;
    String poCode;
}
