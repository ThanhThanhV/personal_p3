package com.xdp.so.dto.search;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.xdp.so.utils.ApplicationConstants;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.apache.commons.lang3.ObjectUtils;

import java.math.BigDecimal;
import java.util.Date;

@Setter
@Getter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SoHeaderSearch extends BasicSearch {

    @Builder.Default
    String transType = "#";

    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date fromDate;

    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date toDate;

    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date fromShippingDate;

    @Temporal(TemporalType.TIMESTAMP)
    @JsonFormat(
            shape = JsonFormat.Shape.STRING,
            pattern = "yyyy-MM-dd'T'HH:mm:ssZ",
            timezone = "Asia/Ho_Chi_Minh"
    )
    Date toShippingDate;

    @Builder.Default
    BigDecimal fromTotalAmount = BigDecimal.valueOf(-1);

    @Builder.Default
    BigDecimal toTotalAmount = BigDecimal.valueOf(-1);

    public void setTransType(String transType) {
        this.transType = transType == null ? "#" : transType;
    }

    public void setFromTotalAmount(BigDecimal fromTotalAmount) {
        this.fromTotalAmount = fromTotalAmount == null ? BigDecimal.valueOf(-1) : fromTotalAmount;
    }

    public void setToTotalAmount(BigDecimal toTotalAmount) {
        this.toTotalAmount = toTotalAmount == null ? BigDecimal.valueOf(-1) : toTotalAmount;
    }

    public static void setDefaultData(SoHeaderSearch search) {
        if (search == null) {
            search = SoHeaderSearch.builder().build();
        }

        // keyword
        if (search.getKeyword() == null || search.getKeyword().isEmpty()) {
            search.setKeyword(ApplicationConstants.Symbol.HASHTAG.getValue());
        } else {
            search.setKeyword(search.getKeyword().toLowerCase());
        }

        // transaction
        if (search.getTransType() == null || search.getTransType().isEmpty()) {
            search.setTransType(ApplicationConstants.Symbol.HASHTAG.getValue());
        } else {
            search.setTransType(search.getTransType());
        }

        // status
        if (search.getStatus() == null) {
            search.setStatus(-1);
        }

        // fromTotalAmount
        if (ObjectUtils.isNotEmpty(search.getFromTotalAmount())) {
            search.setFromTotalAmount(BigDecimal.valueOf(-1));
        }

        // toTotalAmount
        if (ObjectUtils.isNotEmpty(search.getToTotalAmount())) {
            search.setToTotalAmount(BigDecimal.valueOf(-1));
        }
    }

}
