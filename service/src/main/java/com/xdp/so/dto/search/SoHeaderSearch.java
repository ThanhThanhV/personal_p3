package com.xdp.so.dto.search;

// import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SoHeaderSearch extends BasicSearch {

    @Builder.Default
    Set<String> customerCodes = Set.of("#");

    @Builder.Default
    Set<String> soHeaderCodes = Set.of("#");

    @Builder.Default
    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant fromShippingDate = Instant.EPOCH;

    /*@JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )*/
    Instant toShippingDate;

    @Builder.Default
    BigDecimal fromTotalAmount = BigDecimal.valueOf(-1);

    @Builder.Default
    BigDecimal toTotalAmount = BigDecimal.valueOf(-1);

    Long cashflowTypeId;

    /** Lọc theo Loại đơn hàng (so_header.type) */
    @Builder.Default
    Set<String> types = Set.of("#");

    public void setTypes(Set<String> types) {
        this.types = ObjectUtils.isEmpty(types) ? Set.of("#") : types;
    }

    /** FE gửi 1 giá trị (Select đơn) */
    public void setType(String type) {
        this.types = ObjectUtils.isEmpty(type) ? Set.of("#") : Set.of(type);
    }

    public void setCustomerCodes(Set<String> customerCodes) {
        this.customerCodes = ObjectUtils.isEmpty(customerCodes) ? Set.of("#") : customerCodes;
    }

    /** FE gửi 1 giá trị (Select đơn) */
    public void setCustomerCode(String customerCode) {
        this.customerCodes = ObjectUtils.isEmpty(customerCode) ? Set.of("#") : Set.of(customerCode);
    }

    public void setSoHeaderCodes(Set<String> soHeaderCodes) {
        this.soHeaderCodes = ObjectUtils.isEmpty(soHeaderCodes) ? Set.of("#") : soHeaderCodes;
    }

    public void setFromTotalAmount(BigDecimal fromTotalAmount) {
        this.fromTotalAmount = ObjectUtils.isEmpty(fromTotalAmount) ? BigDecimal.valueOf(-1) : fromTotalAmount;
    }

    public void setToTotalAmount(BigDecimal toTotalAmount) {
        this.toTotalAmount = ObjectUtils.isEmpty(toTotalAmount) ? BigDecimal.valueOf(-1) : toTotalAmount;
    }

}
